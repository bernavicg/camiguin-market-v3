package com.camiguinmarket.data.remote

import com.camiguinmarket.data.ChatMessage
import com.camiguinmarket.data.Conversation
import com.camiguinmarket.data.Listing
import com.camiguinmarket.data.MessageStatus
import com.camiguinmarket.data.Sender
import com.camiguinmarket.data.conversationIdFor
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.ValueEventListener
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Buyer and seller messaging on the Realtime Database.
 *
 * Layout:
 *   conversations/{cid}                     thread header + per user markers
 *   conversations/{cid}/messages/{mid}      the messages
 *   userConversations/{uid}/{cid}           index used for the Messages tab
 *
 * Read cost stays small: the index lists thread ids, and only those threads get listeners.
 */
class ChatRepository {

    fun conversationsFlow(uid: String): Flow<List<Conversation>> = callbackFlow {
        val indexRef = Db.root.child("userConversations").child(uid)
        val listeners = mutableMapOf<String, Pair<DatabaseReference, ValueEventListener>>()
        val cache = mutableMapOf<String, Conversation>()

        fun emit() {
            trySend(cache.values.filter { uid in it.participantUids() }
                .sortedByDescending { it.lastMessageAtMillis })
        }

        val indexListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val ids = snapshot.children.mapNotNull { it.key }
                val stale = listeners.keys.filter { it !in ids }
                stale.forEach { id ->
                    listeners.remove(id)?.let { (ref, listener) -> ref.removeEventListener(listener) }
                    cache.remove(id)
                }
                ids.filter { it !in listeners }.forEach { id ->
                    val ref = Db.conversations.child(id)
                    val listener = object : ValueEventListener {
                        override fun onDataChange(data: DataSnapshot) {
                            data.toConversation()?.let { conversation ->
                                cache[id] = conversation
                                emit()
                            }
                        }

                        override fun onCancelled(error: DatabaseError) = Unit
                    }
                    ref.addValueEventListener(listener)
                    listeners[id] = ref to listener
                }
                emit()
            }

            override fun onCancelled(error: DatabaseError) {
                // Do not propagate: a denied/failed read must not crash the app.
                close()
            }
        }

        indexRef.addValueEventListener(indexListener)
        awaitClose {
            indexRef.removeEventListener(indexListener)
            listeners.values.forEach { (ref, listener) -> ref.removeEventListener(listener) }
        }
    }

    fun messagesFlow(conversationId: String): Flow<List<ChatMessage>> =
        Db.conversations.child(conversationId).child("messages").limitToLast(200).valueFlow()
            .map { snapshot ->
                snapshot.children.mapNotNull { it.toMessage() }
                    .sortedBy { it.sentAtMillis }
            }

    /** Creates the thread on first contact. Safe to call often; the id is stable. */
    suspend fun ensureConversation(listing: Listing, buyerUid: String, buyerName: String) {
        val sellerUid = listing.storeId
        if (buyerUid == sellerUid) return
        val cid = conversationIdFor(listing.id, buyerUid)
        val ref = Db.conversations.child(cid)
        val exists = ref.get().await().exists()
        if (exists) return

        ref.setValue(
            mapOf(
                "id" to cid,
                "listingId" to listing.id,
                "listingTitle" to listing.title,
                "buyerUid" to buyerUid,
                "sellerUid" to sellerUid,
                "buyerName" to buyerName,
                "sellerName" to listing.storeName,
                "lastMessage" to "",
                "lastMessageAt" to 0L,
                "lastSenderUid" to "",
                "participants" to mapOf(buyerUid to true, sellerUid to true),
            ),
        ).await()

        Db.root.child("userConversations").updateChildren(
            mapOf(
                "$buyerUid/$cid" to true,
                "$sellerUid/$cid" to true,
            ),
        ).await()
    }

    suspend fun send(conversation: Conversation, senderUid: String, text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return false
        val now = System.currentTimeMillis()
        val other = conversation.otherPartyUid(senderUid)
        val ref = Db.conversations.child(conversation.id)
        val messageId = ref.child("messages").push().key ?: return false

        ref.updateChildren(
            mapOf(
                "messages/$messageId/senderUid" to senderUid,
                "messages/$messageId/sender" to if (senderUid == conversation.buyerUid) "BUYER" else "SELLER",
                "messages/$messageId/text" to trimmed,
                "messages/$messageId/sentAt" to now,
                "lastMessage" to trimmed,
                "lastMessageAt" to now,
                "lastSenderUid" to senderUid,
            ),
        ).await()

        // The sender bumps the unread counter of the other side. Rules allow this only
        // while lastSenderUid is the sender.
        val counter = ref.child("unread").child(other)
        val current = counter.get().await()
        val count = (current.value as? Number)?.toInt() ?: 0
        counter.setValue(count + 1).await()
        return true
    }

    /** Marks the thread as delivered when it shows up on this device. */
    suspend fun markDelivered(conversation: Conversation, uid: String) {
        val ref = Db.conversations.child(conversation.id)
        ref.child("delivered").child(uid).setValue(System.currentTimeMillis()).await()
    }

    /** Marks the thread as seen and clears the unread badge. */
    suspend fun markSeen(conversation: Conversation, uid: String) {
        val ref = Db.conversations.child(conversation.id)
        ref.child("lastSeen").child(uid).setValue(System.currentTimeMillis()).await()
        ref.child("unread").child(uid).setValue(0).await()
    }
}

internal fun DataSnapshot.toConversation(): Conversation? {
    if (!exists()) return null
    val id = key ?: return null
    return Conversation(
        id = id,
        listingId = string("listingId"),
        listingTitle = string("listingTitle"),
        buyerUid = string("buyerUid"),
        sellerUid = string("sellerUid"),
        buyerName = string("buyerName"),
        sellerName = string("sellerName"),
        lastMessage = string("lastMessage"),
        lastMessageAtMillis = long("lastMessageAt"),
        lastSenderUid = string("lastSenderUid"),
        unread = child("unread").children.associate { node ->
            (node.key ?: "") to ((node.value as? Number)?.toInt() ?: 0)
        },
        lastSeen = child("lastSeen").children.associate { node ->
            (node.key ?: "") to ((node.value as? Number)?.toLong() ?: 0L)
        },
        delivered = child("delivered").children.associate { node ->
            (node.key ?: "") to ((node.value as? Number)?.toLong() ?: 0L)
        },
    )
}

internal fun DataSnapshot.toMessage(): ChatMessage? {
    if (!exists()) return null
    val senderUid = string("senderUid")
    if (senderUid.isBlank()) return null
    val sentAt = long("sentAt")
    val sender = when (string("sender")) {
        "BUYER" -> Sender.BUYER
        "SELLER" -> Sender.SELLER
        else -> Sender.SELLER
    }
    return ChatMessage(
        sender = sender,
        text = string("text"),
        timeLabel = SimpleDateFormat("hh:mm a", Locale.US).format(Date(sentAt)),
        id = key.orEmpty(),
        senderUid = senderUid,
        sentAtMillis = sentAt,
        status = MessageStatus.SENT,
    )
}

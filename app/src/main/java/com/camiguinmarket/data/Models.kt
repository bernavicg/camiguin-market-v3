package com.camiguinmarket.data

import java.text.NumberFormat
import java.util.Locale

/** Product categories used across the app. */
enum class Category(val label: String, val emoji: String) {
    FRESH_SEAFOOD("Fresh Seafood", "🐟"),
    FARM_HARVEST("Farm Harvest", "🍇"),
    DELICACIES("Delicacies", "🥐"),
    VEHICLES_AND_BOATS("Vehicles & Boats", "🛵"),
    RENTALS_AND_SERVICES("Rentals & Services", "⛵"),
    GADGETS_AND_HOME("Gadgets & Home", "📱");

    companion object {
        fun fromLabel(label: String): Category? = entries.firstOrNull { it.label == label }
    }
}

/** The five municipalities of Camiguin plus the island-wide filter. */
enum class Municipality(val label: String) {
    ALL("All Island"),
    MAMBAJAO("Mambajao"),
    CATARMAN("Catarman"),
    SAGAY("Sagay"),
    GUINSILIBAN("Guinsiliban"),
    MAHINOG("Mahinog");

    companion object {
        val towns: List<Municipality> = entries.filter { it != ALL }
    }
}

enum class SortOption(val label: String) {
    NEWEST("Newest First"),
    PRICE_LOW("Lowest Price"),
    PRICE_HIGH("Highest Price"),
    EXPIRING("Expiring Soonest"),
}

/** Verification state of the signed-in account. */
enum class AuthStage {
    LOADING,
    SIGNED_OUT,
    NEEDS_VERIFICATION,
    READY,
}

data class Store(
    val id: String,
    val ownerUid: String = "",
    val name: String,
    val municipality: String,
    val specialty: String,
    val rating: String,
    val verified: Boolean,
    val contact: String,
    val bio: String,
    val totalViews: Int = 0,
    val inquiries: Int = 0,
    val meetups: Int = 0,
)

data class Listing(
    val id: String,
    val storeId: String,
    val storeName: String,
    val title: String,
    val category: String,
    val price: Int,
    val unit: String,
    val municipality: String,
    val condition: String,
    val isPerishable: Boolean,
    val expiresAtMillis: Long?,
    val postedAtMillis: Long,
    val contact: String,
    val description: String,
    val sold: Boolean = false,
    /** Original photo URLs in storage. Max 5 per listing. */
    val photos: List<String> = emptyList(),
)

data class ProfileInfo(
    val name: String,
    val municipality: String,
    val contact: String,
    val bio: String,
)

enum class Sender { BUYER, SELLER }

/** Delivery state of one chat message, derived from the receiver's last-seen time. */
enum class MessageStatus { SENDING, SENT, DELIVERED, SEEN }

data class ChatMessage(
    val sender: Sender,
    val text: String,
    val timeLabel: String,
    val id: String = "",
    val senderUid: String = "",
    val sentAtMillis: Long = 0L,
    val status: MessageStatus = MessageStatus.SENT,
)

/** One buyer/seller thread for a listing. Stored under conversations/{id}. */
data class Conversation(
    val id: String = "",
    val listingId: String = "",
    val listingTitle: String = "",
    val buyerUid: String = "",
    val sellerUid: String = "",
    val buyerName: String = "",
    val sellerName: String = "",
    val lastMessage: String = "",
    val lastMessageAtMillis: Long = 0L,
    val lastSenderUid: String = "",
    val unread: Map<String, Int> = emptyMap(),
    /** Timestamp each participant last had the thread on screen. */
    val lastSeen: Map<String, Long> = emptyMap(),
    /** Timestamp each participant last received the thread. */
    val delivered: Map<String, Long> = emptyMap(),
) {
    fun unreadFor(uid: String): Int = unread[uid] ?: 0

    fun participantUids(): List<String> = listOf(buyerUid, sellerUid)

    fun otherPartyName(uid: String): String =
        if (uid == buyerUid) {
            sellerName.ifBlank { "Seller" }
        } else {
            buyerName.ifBlank { "Buyer" }
        }

    fun otherPartyUid(uid: String): String = if (uid == buyerUid) sellerUid else buyerUid

    /** Delivery state of the signed-in user's messages, based on the other party's markers. */
    fun statusFor(uid: String, sentAtMillis: Long): MessageStatus {
        val other = otherPartyUid(uid)
        val seen = lastSeen[other] ?: 0L
        val delivered = delivered[other] ?: 0L
        return when {
            seen >= sentAtMillis -> MessageStatus.SEEN
            delivered >= sentAtMillis -> MessageStatus.DELIVERED
            else -> MessageStatus.SENT
        }
    }
}

/** Stable conversation id so one buyer and one seller share a single thread per listing. */
fun conversationIdFor(listingId: String, buyerUid: String): String = "${listingId}__$buyerUid"

/** Result of the countdown check for a perishable listing. */
data class Freshness(
    val isPerishable: Boolean,
    val isExpired: Boolean,
    val isUrgent: Boolean,
    val label: String,
)

fun freshnessOf(listing: Listing, nowMillis: Long): Freshness {
    val expiresAt = listing.expiresAtMillis
    if (!listing.isPerishable || expiresAt == null) {
        return Freshness(isPerishable = false, isExpired = false, isUrgent = false, label = "")
    }
    val remaining = expiresAt - nowMillis
    if (remaining <= 0L) {
        return Freshness(true, true, false, "Expired")
    }
    val totalMinutes = remaining / 60_000L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    val label = when {
        hours >= 24L -> "Expires in ${hours / 24}d ${hours % 24}h"
        hours >= 1L -> "Expires in ${hours}h ${minutes}m"
        else -> "Expires in ${minutes}m"
    }
    return Freshness(
        isPerishable = true,
        isExpired = false,
        isUrgent = remaining < 6L * 3_600_000L,
        label = label,
    )
}

fun formatPrice(price: Int): String =
    "₱" + NumberFormat.getIntegerInstance(Locale.US).format(price)

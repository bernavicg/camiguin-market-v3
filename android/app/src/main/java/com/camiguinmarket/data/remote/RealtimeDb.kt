package com.camiguinmarket.data.remote

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.Query
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** Realtime Database entry points. The database URL comes from google-services.json. */
object Db {
    val root: DatabaseReference get() = FirebaseDatabase.getInstance().reference
    val users: DatabaseReference get() = root.child("users")
    val stores: DatabaseReference get() = root.child("stores")
    val listings: DatabaseReference get() = root.child("listings")
    val conversations: DatabaseReference get() = root.child("conversations")
}

/** Observes one node or query as a stream of snapshots. */
fun Query.valueFlow(): Flow<DataSnapshot> = callbackFlow {
    val listener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            trySend(snapshot)
        }

        override fun onCancelled(error: DatabaseError) {
            // Do not propagate: a denied/failed read must not crash the app. The flow
            // simply completes; callers treat missing data as empty.
            close()
        }
    }
    addValueEventListener(listener)
    awaitClose { removeEventListener(listener) }
}

// --- Small snapshot readers -------------------------------------------------

fun DataSnapshot.string(key: String): String = (child(key).value as? String).orEmpty()

fun DataSnapshot.long(key: String): Long = (child(key).value as? Number)?.toLong() ?: 0L

fun DataSnapshot.int(key: String): Int = (child(key).value as? Number)?.toInt() ?: 0

fun DataSnapshot.bool(key: String): Boolean =
    (child(key).value as? Boolean) ?: (child(key).value as? String)?.toBoolean() ?: false

fun DataSnapshot.stringList(key: String): List<String> {
    val node = child(key)
    if (!node.exists()) return emptyList()
    return node.children.mapNotNull { it.value as? String }
}

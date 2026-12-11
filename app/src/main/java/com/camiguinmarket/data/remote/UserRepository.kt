package com.camiguinmarket.data.remote

import com.camiguinmarket.data.ProfileInfo
import com.camiguinmarket.data.Store
import com.google.firebase.database.DataSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/** Reads and writes the account profile and the seller storefront. */
class UserRepository {

    fun profileFlow(uid: String): Flow<ProfileInfo?> =
        Db.users.child(uid).valueFlow().map { snapshot ->
            if (!snapshot.exists()) null else ProfileInfo(
                name = snapshot.string("name").ifBlank { snapshot.string("email") },
                municipality = snapshot.string("municipality").ifBlank { "Mambajao" },
                contact = snapshot.string("contact"),
                bio = snapshot.string("bio"),
            )
        }

    fun storesFlow(): Flow<List<Store>> = Db.stores.valueFlow().map { snapshot ->
        snapshot.children.mapNotNull { child -> child.takeIf { it.exists() }?.toStore() }
    }

    fun storeFlow(uid: String): Flow<Store?> =
        Db.stores.child(uid).valueFlow().map { snapshot ->
            if (!snapshot.exists()) null else snapshot.toStore()
        }

    suspend fun ensureAccount(uid: String, email: String, displayName: String) {
        val ref = Db.users.child(uid)
        val snapshot = try {
            ref.get().await()
        } catch (error: Exception) {
            null
        }
        if (snapshot != null && snapshot.exists()) return

        val name = displayName.ifBlank { email.substringBefore("@") }
        ref.setValue(
            mapOf(
                "uid" to uid,
                "email" to email,
                "name" to name,
                "municipality" to "Mambajao",
                "contact" to "",
                "bio" to "New seller on Camiguin Market.",
                "createdAt" to System.currentTimeMillis(),
            ),
        ).await()

        Db.stores.child(uid).setValue(
            mapOf(
                "id" to uid,
                "ownerUid" to uid,
                "name" to "$name's Store",
                "municipality" to "Mambajao",
                "specialty" to "Island goods",
                "rating" to "New",
                "verified" to false,
                "contact" to "",
                "bio" to "Tell buyers what you sell.",
                "totalViews" to 0,
                "inquiries" to 0,
                "meetups" to 0,
            ),
        ).await()
    }

    suspend fun saveProfile(
        uid: String,
        name: String,
        municipality: String,
        contact: String,
        bio: String,
    ) {
        val updates = mapOf(
            "users/$uid/name" to name,
            "users/$uid/municipality" to municipality,
            "users/$uid/contact" to contact,
            "users/$uid/bio" to bio,
            "stores/$uid/name" to name.ifBlank { "My Store" },
            "stores/$uid/municipality" to municipality,
            "stores/$uid/contact" to contact,
            "stores/$uid/bio" to bio,
        )
        Db.root.updateChildren(updates).await()
    }
}

internal fun DataSnapshot.toStore(): Store = Store(
    id = key.orEmpty(),
    ownerUid = string("ownerUid"),
    name = string("name"),
    municipality = string("municipality"),
    specialty = string("specialty"),
    rating = string("rating"),
    verified = bool("verified"),
    contact = string("contact"),
    bio = string("bio"),
    totalViews = int("totalViews"),
    inquiries = int("inquiries"),
    meetups = int("meetups"),
)

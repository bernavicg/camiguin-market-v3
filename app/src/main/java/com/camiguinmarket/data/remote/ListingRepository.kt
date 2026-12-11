package com.camiguinmarket.data.remote

import com.camiguinmarket.data.Listing
import com.google.firebase.database.DataSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/** Listings live under /listings and are readable by every signed-in user. */
class ListingRepository {

    fun listingsFlow(): Flow<List<Listing>> = Db.listings.valueFlow().map { snapshot ->
        snapshot.children.mapNotNull { it.toListing() }.sortedByDescending { it.postedAtMillis }
    }

    suspend fun publish(listing: Listing) {
        Db.listings.child(listing.id).setValue(listing.toMap()).await()
    }

    suspend fun setSold(id: String, sold: Boolean) {
        Db.listings.child(id).child("sold").setValue(sold).await()
    }

    suspend fun renew(id: String, expiresAtMillis: Long) {
        Db.listings.child(id).child("expiresAt").setValue(expiresAtMillis).await()
    }

    suspend fun delete(id: String) {
        Db.listings.child(id).removeValue().await()
    }
}

internal fun DataSnapshot.toListing(): Listing? {
    val id = key ?: return null
    if (!exists()) return null
    return Listing(
        id = id,
        storeId = string("storeId"),
        storeName = string("storeName"),
        title = string("title"),
        category = string("category"),
        price = int("price"),
        unit = string("unit"),
        municipality = string("municipality"),
        condition = string("condition"),
        isPerishable = bool("isPerishable"),
        expiresAtMillis = if (child("expiresAt").exists()) long("expiresAt") else null,
        postedAtMillis = long("postedAt"),
        contact = string("contact"),
        description = string("description"),
        sold = bool("sold"),
        photos = stringList("photos"),
    )
}

internal fun Listing.toMap(): Map<String, Any?> = mapOf(
    "id" to id,
    "storeId" to storeId,
    "storeName" to storeName,
    "title" to title,
    "category" to category,
    "price" to price,
    "unit" to unit,
    "municipality" to municipality,
    "condition" to condition,
    "isPerishable" to isPerishable,
    "expiresAt" to expiresAtMillis,
    "postedAt" to postedAtMillis,
    "contact" to contact,
    "description" to description,
    "sold" to sold,
    "photos" to photos,
)

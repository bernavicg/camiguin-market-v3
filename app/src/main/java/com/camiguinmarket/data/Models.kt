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

data class Store(
    val id: String,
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
)

data class ProfileInfo(
    val name: String,
    val municipality: String,
    val contact: String,
    val bio: String,
)

enum class Sender { BUYER, SELLER }

data class ChatMessage(
    val sender: Sender,
    val text: String,
    val timeLabel: String,
)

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

package com.camiguinmarket.ui

import com.camiguinmarket.data.AuthStage
import com.camiguinmarket.data.Category
import com.camiguinmarket.data.ChatMessage
import com.camiguinmarket.data.Conversation
import com.camiguinmarket.data.Freshness
import com.camiguinmarket.data.Listing
import com.camiguinmarket.data.Municipality
import com.camiguinmarket.data.ProfileInfo
import com.camiguinmarket.data.SortOption
import com.camiguinmarket.data.Store
import com.camiguinmarket.data.freshnessOf

enum class MarketTab(val label: String) {
    HOME("Home"),
    CATEGORIES("Categories"),
    STORES("Stores"),
    MESSAGES("Messages"),
    MY_LISTINGS("My Listings"),
    PROFILE("Profile"),
}

data class NewListingForm(
    val title: String = "",
    val category: Category = Category.FRESH_SEAFOOD,
    val price: String = "",
    val municipality: Municipality = Municipality.MAMBAJAO,
    val condition: String = "Fresh / Perishable",
    val freshnessHours: Long = 12L,
    val unit: String = "/ kg",
    val description: String = "",
    val photos: List<String> = emptyList(),
)

data class MarketUiState(
    val tab: MarketTab = MarketTab.HOME,
    val municipality: Municipality = Municipality.ALL,
    val categoryFilter: Category? = null,
    val homeQuery: String = "",
    val hideExpired: Boolean = true,
    val sort: SortOption = SortOption.NEWEST,
    val listings: List<Listing> = emptyList(),
    val stores: List<Store> = emptyList(),
    val myStore: Store? = null,
    val profile: ProfileInfo? = null,
    val favorites: Set<String> = emptySet(),
    val chats: Map<String, List<ChatMessage>> = emptyMap(),
    val conversations: List<Conversation> = emptyList(),
    val selectedListingId: String? = null,
    val selectedStoreId: String? = null,
    val selectedConversationId: String? = null,
    val showPostSheet: Boolean = false,
    val nowMillis: Long = System.currentTimeMillis(),
    val message: String? = null,
    // Account and session
    val authStage: AuthStage = AuthStage.LOADING,
    val accountEmail: String = "",
    val accountName: String = "",
    val accountUid: String = "",
    val busy: Boolean = false,
    // Draft photos for the post sheet
    val draftPhotos: List<String> = emptyList(),
    val uploadingPhotos: Boolean = false,
) {
    val selectedListing: Listing?
        get() = listings.firstOrNull { it.id == selectedListingId }

    val selectedStore: Store?
        get() = stores.firstOrNull { it.id == selectedStoreId } ?: myStore?.takeIf { it.id == selectedStoreId }

    val myListings: List<Listing>
        get() = listings.filter { it.storeId == myStore?.id }

    val selectedConversation: Conversation?
        get() = conversations.firstOrNull { it.id == selectedConversationId }

    val unreadTotal: Int
        get() = conversations.sumOf { it.unreadFor(accountUid) }
}

fun MarketUiState.matchesFilters(listing: Listing): Boolean {
    if (municipality != Municipality.ALL && listing.municipality != municipality.label) return false
    if (categoryFilter != null && listing.category != categoryFilter.label) return false
    if (homeQuery.isNotBlank()) {
        val needle = homeQuery.trim().lowercase()
        val haystacks = listOf(listing.title, listing.storeName, listing.category, listing.municipality)
        if (haystacks.none { it.lowercase().contains(needle) }) return false
    }
    if (hideExpired) {
        val freshness = freshnessOf(listing, nowMillis)
        if (freshness.isPerishable && freshness.isExpired) return false
    }
    return true
}

fun MarketUiState.visibleListings(): List<Listing> {
    val filtered = listings.filter { matchesFilters(it) }
    return when (sort) {
        SortOption.NEWEST -> filtered.sortedByDescending { it.postedAtMillis }
        SortOption.PRICE_LOW -> filtered.sortedBy { it.price }
        SortOption.PRICE_HIGH -> filtered.sortedByDescending { it.price }
        SortOption.EXPIRING -> filtered.sortedBy { it.expiresAtMillis ?: Long.MAX_VALUE }
    }
}

/** Fresh, unsold perishable items used in the "Fresh Catch & Harvests" section. */
fun MarketUiState.freshHighlights(): List<Listing> =
    listings.filter { listing ->
        !listing.sold &&
            listing.isPerishable &&
            !freshnessOf(listing, nowMillis).isExpired &&
            (municipality == Municipality.ALL || listing.municipality == municipality.label)
    }.sortedBy { it.expiresAtMillis ?: Long.MAX_VALUE }.take(4)

fun MarketUiState.visibleStores(): List<Store> =
    stores.filter { store ->
        municipality == Municipality.ALL || store.municipality == municipality.label
    }

fun MarketUiState.freshnessOfSelected(): Freshness? =
    selectedListing?.let { freshnessOf(it, nowMillis) }

fun MarketUiState.savedListings(): List<Listing> = listings.filter { it.id in favorites }

fun MarketUiState.inquiries(): List<Listing> =
    listings.filter { !chats[it.id].isNullOrEmpty() }.sortedByDescending { it.postedAtMillis }

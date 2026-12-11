package com.camiguinmarket.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.camiguinmarket.data.Category
import com.camiguinmarket.data.ChatMessage
import com.camiguinmarket.data.InMemoryMarketRepository
import com.camiguinmarket.data.Listing
import com.camiguinmarket.data.MarketRepository
import com.camiguinmarket.data.Municipality
import com.camiguinmarket.data.Sender
import com.camiguinmarket.data.SortOption
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MarketViewModel(
    private val repository: MarketRepository = InMemoryMarketRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        MarketUiState(
            listings = repository.listings(),
            stores = repository.stores(),
            myStore = repository.myStore(),
            profile = repository.profile(),
        ),
    )
    val uiState: StateFlow<MarketUiState> = _uiState.asStateFlow()

    fun selectTab(tab: MarketTab) {
        _uiState.update { it.copy(tab = tab, selectedStoreId = null) }
    }

    fun selectMunicipality(municipality: Municipality) {
        _uiState.update { it.copy(municipality = municipality) }
    }

    fun selectCategory(category: Category?) {
        _uiState.update { it.copy(categoryFilter = category) }
    }

    fun updateHomeQuery(query: String) {
        _uiState.update { it.copy(homeQuery = query) }
    }

    fun setHideExpired(hide: Boolean) {
        _uiState.update { it.copy(hideExpired = hide) }
    }

    fun setSort(sort: SortOption) {
        _uiState.update { it.copy(sort = sort) }
    }

    fun toggleFavorite(listingId: String) {
        _uiState.update { state ->
            val favorites = if (listingId in state.favorites) {
                state.favorites - listingId
            } else {
                state.favorites + listingId
            }
            state.copy(favorites = favorites)
        }
    }

    fun openListing(listingId: String) {
        _uiState.update { it.copy(selectedListingId = listingId) }
    }

    fun closeListing() {
        _uiState.update { it.copy(selectedListingId = null) }
    }

    fun openStore(storeId: String) {
        _uiState.update { it.copy(selectedStoreId = storeId) }
    }

    fun closeStore() {
        _uiState.update { it.copy(selectedStoreId = null) }
    }

    fun openPostSheet() {
        _uiState.update { it.copy(showPostSheet = true) }
    }

    fun closePostSheet() {
        _uiState.update { it.copy(showPostSheet = false) }
    }

    fun publishListing(form: NewListingForm) {
        val priceValue = form.price.toIntOrNull()
        if (form.title.isBlank() || priceValue == null || priceValue <= 0) {
            _uiState.update { it.copy(message = "Add a product name and a valid price.") }
            return
        }
        val now = System.currentTimeMillis()
        val store = _uiState.value.myStore ?: return
        val isPerishable = form.condition == "Fresh / Perishable"
        val listing = Listing(
            id = "item-${now}",
            storeId = store.id,
            storeName = store.name,
            title = form.title.trim(),
            category = form.category.label,
            price = priceValue,
            unit = form.unit.trim(),
            municipality = form.municipality.label,
            condition = form.condition,
            isPerishable = isPerishable,
            expiresAtMillis = if (isPerishable) now + form.freshnessHours * 3_600_000L else null,
            postedAtMillis = now,
            contact = store.contact,
            description = form.description.trim().ifBlank { "Meetup at ${repository.meetupSpot(form.municipality.label)}." },
        )
        _uiState.update {
            it.copy(
                listings = listOf(listing) + it.listings,
                showPostSheet = false,
                tab = MarketTab.MY_LISTINGS,
                message = "Listing published to your store!",
            )
        }
    }

    fun markSold(listingId: String) {
        _uiState.update { state ->
            val listings = state.listings.map { listing ->
                if (listing.id == listingId) listing.copy(sold = !listing.sold) else listing
            }
            state.copy(listings = listings)
        }
    }

    fun renewListing(listingId: String) {
        val now = System.currentTimeMillis()
        _uiState.update { state ->
            val listings = state.listings.map { listing ->
                if (listing.id == listingId && listing.isPerishable) {
                    val base = maxOf(listing.expiresAtMillis ?: now, now)
                    listing.copy(expiresAtMillis = base + 12L * 3_600_000L)
                } else {
                    listing
                }
            }
            state.copy(listings = listings, message = "Freshness timer extended by 12 hours.")
        }
    }

    fun deleteListing(listingId: String) {
        _uiState.update { state ->
            state.copy(
                listings = state.listings.filterNot { it.id == listingId },
                favorites = state.favorites - listingId,
            )
        }
    }

    fun saveProfile(name: String, municipality: Municipality, contact: String, bio: String) {
        _uiState.update { state ->
            val updatedProfile = state.profile?.copy(
                name = name.trim(),
                municipality = municipality.label,
                contact = contact.trim(),
                bio = bio.trim(),
            )
            val updatedStore = state.myStore?.copy(
                municipality = municipality.label,
                contact = contact.trim(),
            )
            state.copy(profile = updatedProfile, myStore = updatedStore, message = "Profile saved!")
        }
    }

    fun sendMessage(text: String) {
        val listingId = _uiState.value.selectedListingId ?: return
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val listing = _uiState.value.listings.firstOrNull { it.id == listingId } ?: return

        appendChat(listingId, ChatMessage(Sender.BUYER, trimmed, timeLabel()))

        viewModelScope.launch {
            delay(1200)
            val reply = if (trimmed.contains("gcash", ignoreCase = true)) {
                "Yes, we accept GCash or cash on meetup! Just contact ${listing.contact}."
            } else {
                "Good day! This is still available at ${listing.storeName} (${listing.municipality}). " +
                    "We can meet at ${repository.meetupSpot(listing.municipality)}."
            }
            appendChat(listingId, ChatMessage(Sender.SELLER, reply, timeLabel()))
        }
    }

    private fun appendChat(listingId: String, message: ChatMessage) {
        _uiState.update { state ->
            val existing = state.chats[listingId].orEmpty()
            state.copy(chats = state.chats + (listingId to (existing + message)))
        }
    }

    fun resetDemo() {
        _uiState.update {
            it.copy(
                listings = repository.listings(),
                stores = repository.stores(),
                myStore = repository.myStore(),
                profile = repository.profile(),
                favorites = emptySet(),
                chats = emptyMap(),
                message = "Demo data restored!",
            )
        }
    }

    fun tick(nowMillis: Long = System.currentTimeMillis()) {
        _uiState.update { it.copy(nowMillis = nowMillis) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private fun timeLabel(): String =
        SimpleDateFormat("hh:mm a", Locale.US).format(Date())
}

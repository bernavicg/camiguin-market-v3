package com.camiguinmarket.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.camiguinmarket.data.AuthStage
import com.camiguinmarket.data.Category
import com.camiguinmarket.data.ChatMessage
import com.camiguinmarket.data.Conversation
import com.camiguinmarket.data.Listing
import com.camiguinmarket.data.MessageStatus
import com.camiguinmarket.data.Municipality
import com.camiguinmarket.data.Sender
import com.camiguinmarket.data.SortOption
import com.camiguinmarket.CrashReporter
import com.camiguinmarket.data.auth.AuthRepository
import com.camiguinmarket.data.conversationIdFor
import com.camiguinmarket.data.media.PhotoStore
import com.camiguinmarket.data.remote.ChatRepository
import com.camiguinmarket.data.remote.ListingRepository
import com.camiguinmarket.data.remote.UserRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MarketViewModel(
    private val auth: AuthRepository = AuthRepository(),
    private val users: UserRepository = UserRepository(),
    private val listingRepo: ListingRepository = ListingRepository(),
    private val chat: ChatRepository = ChatRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(MarketUiState())
    val uiState: StateFlow<MarketUiState> = _uiState.asStateFlow()

    private var uid: String? = null
    private var dataStartedFor: String? = null
    private val dataJobs = mutableListOf<Job>()
    private var messagesJob: Job? = null
    private val deliveredMarked = mutableSetOf<String>()

    init {
        observeSession()
    }

    // --- Session ---------------------------------------------------------

    private fun observeSession() {
        viewModelScope.launch {
            CrashReporter.step(name = "observeSession start")
            runCatching { auth.authState().collect { user ->
                CrashReporter.step(name = "authState user=${user?.uid} verified=${user?.isEmailVerified}")
                uid = user?.uid
                if (user == null) {
                    CrashReporter.step(name = "signed out")
                    stopData()
                    _uiState.update {
                        MarketUiState(authStage = AuthStage.SIGNED_OUT)
                    }
                    return@collect
                }
                val verified = user.isEmailVerified
                CrashReporter.step(name = "verified=$verified")
                _uiState.update {
                    it.copy(
                        authStage = if (verified) AuthStage.READY else AuthStage.NEEDS_VERIFICATION,
                        accountEmail = user.email.orEmpty(),
                        accountName = user.displayName.orEmpty(),
                        accountUid = user.uid,
                    )
                }
                if (verified) {
                    CrashReporter.step(name = "calling startData")
                    startData(user.uid, user.email.orEmpty(), user.displayName.orEmpty())
                } else {
                    CrashReporter.step(name = "needs verification")
                    stopData()
                }
            }
            }.onFailure { error ->
                CrashReporter.step(name = "observeSession failure: ${error::class.simpleName}: ${error.message}")
                _uiState.update { it.copy(message = error.message ?: "Session error.") }
            }
        }
    }

    private fun startData(accountUid: String, email: String, name: String) {
        CrashReporter.step(name = "startData")
        if (dataStartedFor == accountUid) return
        dataStartedFor = accountUid
        dataJobs.forEach { it.cancel() }
        dataJobs.clear()

        dataJobs += viewModelScope.launch {
            CrashReporter.step(name = "ensureAccount start")
            runCatching { users.ensureAccount(accountUid, email, name) }
                .onSuccess { CrashReporter.step(name = "ensureAccount done") }
                .onFailure { error ->
                    CrashReporter.step(name = "ensureAccount failure: ${error::class.simpleName}: ${error.message}")
                    _uiState.update { it.copy(message = error.message ?: "Could not set up your account.") }
                }
        }
        dataJobs += viewModelScope.launch {
            CrashReporter.step(name = "listingsFlow start")
            runCatching {
                listingRepo.listingsFlow().collect { listings ->
                    CrashReporter.step(name = "listings received: ${listings.size}")
                    _uiState.update { it.copy(listings = listings) }
                }
            }.onFailure { error ->
                CrashReporter.step(name = "listingsFlow failure: ${error::class.simpleName}: ${error.message}")
                _uiState.update { it.copy(message = error.message ?: "Could not load listings.") }
            }
        }
        dataJobs += viewModelScope.launch {
            CrashReporter.step(name = "storesFlow start")
            runCatching {
                users.storesFlow().collect { stores ->
                    CrashReporter.step(name = "stores received: ${stores.size}")
                    _uiState.update { it.copy(stores = stores) }
                }
            }.onFailure { error ->
                CrashReporter.step(name = "storesFlow failure: ${error::class.simpleName}: ${error.message}")
                _uiState.update { it.copy(message = error.message ?: "Could not load stores.") }
            }
        }
        dataJobs += viewModelScope.launch {
            CrashReporter.step(name = "profileFlow start")
            runCatching {
                users.profileFlow(accountUid).collect { profile ->
                    CrashReporter.step(name = "profile received")
                    _uiState.update { it.copy(profile = profile) }
                }
            }.onFailure { error ->
                CrashReporter.step(name = "profileFlow failure: ${error::class.simpleName}: ${error.message}")
                _uiState.update { it.copy(message = error.message ?: "Could not load your profile.") }
            }
        }
        dataJobs += viewModelScope.launch {
            CrashReporter.step(name = "storeFlow start")
            runCatching {
                users.storeFlow(accountUid).collect { store ->
                    CrashReporter.step(name = "store received")
                    _uiState.update { it.copy(myStore = store) }
                }
            }.onFailure { error ->
                CrashReporter.step(name = "storeFlow failure: ${error::class.simpleName}: ${error.message}")
                _uiState.update { it.copy(message = error.message ?: "Could not load your store.") }
            }
        }
        dataJobs += viewModelScope.launch {
            CrashReporter.step(name = "conversationsFlow start")
            runCatching {
                chat.conversationsFlow(accountUid).collect { conversations ->
                    CrashReporter.step(name = "conversations received: ${conversations.size}")
                    _uiState.update { it.copy(conversations = conversations) }
                    conversations.forEach { conversation ->
                        if (conversation.unreadFor(accountUid) > 0 &&
                            deliveredMarked.add(conversation.id)
                        ) {
                            runCatching { chat.markDelivered(conversation, accountUid) }
                        }
                    }
                }
            }.onFailure { error ->
                CrashReporter.step(name = "conversationsFlow failure: ${error::class.simpleName}: ${error.message}")
                _uiState.update { it.copy(message = error.message ?: "Could not load messages.") }
            }
        }
    }

    private fun stopData() {
        dataJobs.forEach { it.cancel() }
        dataJobs.clear()
        messagesJob?.cancel()
        messagesJob = null
        deliveredMarked.clear()
        dataStartedFor = null
    }

    // --- Account actions -------------------------------------------------

    fun signIn(email: String, password: String) = withBusy {
        auth.signIn(email, password)
        _uiState.update { it.copy(message = "Signed in.") }
    }

    fun register(name: String, email: String, password: String) = withBusy {
        if (name.isBlank()) throw IllegalArgumentException("Enter your name.")
        if (password.length < 6) throw IllegalArgumentException("Use at least 6 characters.")
        auth.register(email, password, name)
        auth.sendEmailVerification()
        _uiState.update {
            it.copy(message = "Account created. Check $email to verify your address.")
        }
    }

    fun resendVerification() = withBusy {
        auth.sendEmailVerification()
        _uiState.update { it.copy(message = "Verification email sent. Check your inbox.") }
    }

    fun resetPassword(email: String) = withBusy {
        if (email.isBlank()) throw IllegalArgumentException("Enter your email first.")
        auth.sendPasswordReset(email)
        _uiState.update { it.copy(message = "Password reset link sent to $email.") }
    }

    /** Called when the user taps "I verified my email". */
    fun refreshVerification() = withBusy {
        val user = auth.reload()
        if (user != null && user.isEmailVerified) {
            _uiState.update { it.copy(authStage = AuthStage.READY) }
            startData(user.uid, user.email.orEmpty(), user.displayName.orEmpty())
        } else {
            _uiState.update { it.copy(message = "Email not verified yet. Open the link we sent.") }
        }
    }

    fun signOut() {
        stopData()
        auth.signOut()
    }

    private fun withBusy(block: suspend () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(busy = true) }
            try {
                block()
            } catch (error: Exception) {
                _uiState.update { it.copy(message = auth.friendlyError(error)) }
            } finally {
                _uiState.update { it.copy(busy = false) }
            }
        }
    }

    // --- Navigation ------------------------------------------------------

    fun selectTab(tab: MarketTab) {
        _uiState.update { it.copy(tab = tab, selectedStoreId = null) }
        if (tab != MarketTab.MESSAGES) {
            _uiState.update { it.copy(selectedConversationId = null) }
            stopMessagesForTab()
        }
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
        watchMessages(conversationIdFor(listingId, uid.orEmpty()), listingId)
    }

    fun closeListing() {
        _uiState.update { it.copy(selectedListingId = null) }
        stopMessagesForTab()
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

    // --- Messaging -------------------------------------------------------

    fun selectConversation(conversationId: String) {
        _uiState.update { it.copy(selectedConversationId = conversationId, tab = MarketTab.MESSAGES) }
        val accountUid = uid ?: return
        val conversation = _uiState.value.conversations.firstOrNull { it.id == conversationId } ?: return
        viewModelScope.launch { runCatching { chat.markSeen(conversation, accountUid) } }
        watchMessages(conversationId, conversation.listingId)
    }

    fun closeConversation() {
        _uiState.update { it.copy(selectedConversationId = null) }
        stopMessagesForTab()
    }

    private fun watchMessages(conversationId: String, listingId: String) {
        val accountUid = uid ?: return
        messagesJob?.cancel()
        messagesJob = viewModelScope.launch {
            runCatching { chat.messagesFlow(conversationId).collect { messages ->
                val conversation = _uiState.value.conversations.firstOrNull { it.id == conversationId }
                val mapped = messages.map { message ->
                    message.copy(
                        sender = if (message.senderUid == accountUid) Sender.BUYER else Sender.SELLER,
                        status = if (message.senderUid == accountUid) {
                            conversation?.statusFor(accountUid, message.sentAtMillis) ?: MessageStatus.SENT
                        } else {
                            MessageStatus.SEEN
                        },
                    )
                }
                _uiState.update { it.copy(chats = it.chats + (listingId to mapped)) }
            }
            }.onFailure { error ->
                _uiState.update { it.copy(message = error.message ?: "Could not load messages.") }
            }
        }
    }

    private fun stopMessagesForTab() {
        messagesJob?.cancel()
        messagesJob = null
    }

    fun sendMessage(text: String) {
        val accountUid = uid ?: return
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val state = _uiState.value

        viewModelScope.launch {
            try {
                val conversation = resolveConversation(state, accountUid) ?: return@launch
                chat.send(conversation, accountUid, trimmed)
            } catch (error: Exception) {
                _uiState.update { it.copy(message = error.message ?: "Message not sent.") }
            }
        }
    }

    private suspend fun resolveConversation(state: MarketUiState, accountUid: String): Conversation? {
        val open = state.conversations.firstOrNull { it.id == state.selectedConversationId }
        if (open != null) return open

        val listing = state.selectedListing ?: return null
        if (listing.storeId == accountUid) return null

        val buyerName = state.profile?.name ?: state.accountName
        chat.ensureConversation(listing, accountUid, buyerName)
        return Conversation(
            id = conversationIdFor(listing.id, accountUid),
            listingId = listing.id,
            listingTitle = listing.title,
            buyerUid = accountUid,
            sellerUid = listing.storeId,
            buyerName = buyerName,
            sellerName = listing.storeName,
        )
    }

    // --- Listings --------------------------------------------------------

    fun addDraftPhotos(items: List<Pair<ByteArray, String>>) {
        if (items.isEmpty()) return
        if (!PhotoStore.isConfigured) {
            _uiState.update { it.copy(message = "Photo upload is not set up yet.") }
            return
        }
        val room = PhotoStore.maxPhotos - _uiState.value.draftPhotos.size
        if (room <= 0) {
            _uiState.update { it.copy(message = "You can add up to ${PhotoStore.maxPhotos} photos.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(uploadingPhotos = true) }
            val token = runCatching { auth.idToken() }.getOrNull()
            if (token.isNullOrBlank()) {
                _uiState.update { it.copy(uploadingPhotos = false, message = "Sign in again to upload photos.") }
                return@launch
            }
            items.take(room).forEach { (bytes, contentType) ->
                runCatching { PhotoStore.upload(bytes, contentType, token) }
                    .onSuccess { url ->
                        _uiState.update { it.copy(draftPhotos = it.draftPhotos + url) }
                    }
                    .onFailure { error ->
                        _uiState.update { it.copy(message = error.message ?: "Photo upload failed.") }
                    }
            }
            _uiState.update { it.copy(uploadingPhotos = false) }
        }
    }

    fun removeDraftPhoto(url: String) {
        _uiState.update { it.copy(draftPhotos = it.draftPhotos - url) }
    }

    fun publishListing(form: NewListingForm) {
        val priceValue = form.price.toIntOrNull()
        if (form.title.isBlank() || priceValue == null || priceValue <= 0) {
            _uiState.update { it.copy(message = "Add a product name and a valid price.") }
            return
        }
        val store = _uiState.value.myStore
        if (store == null) {
            _uiState.update { it.copy(message = "Your store is still loading. Try again.") }
            return
        }
        val now = System.currentTimeMillis()
        val isPerishable = form.condition == "Fresh / Perishable"
        val listing = Listing(
            id = "item-$now",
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
            description = form.description.trim().ifBlank {
                "Meetup at ${meetupSpot(form.municipality.label)}."
            },
            photos = form.photos.take(PhotoStore.maxPhotos),
        )
        viewModelScope.launch {
            runCatching { listingRepo.publish(listing) }
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            showPostSheet = false,
                            tab = MarketTab.MY_LISTINGS,
                            draftPhotos = emptyList(),
                            message = "Listing published to your store!",
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(message = error.message ?: "Could not publish the listing.") }
                }
        }
    }

    fun markSold(listingId: String) {
        val listing = _uiState.value.listings.firstOrNull { it.id == listingId } ?: return
        viewModelScope.launch {
            runCatching { listingRepo.setSold(listingId, !listing.sold) }
                .onFailure { _uiState.update { state -> state.copy(message = it.message) } }
        }
    }

    fun renewListing(listingId: String) {
        val listing = _uiState.value.listings.firstOrNull { it.id == listingId } ?: return
        if (!listing.isPerishable) return
        val now = System.currentTimeMillis()
        val base = maxOf(listing.expiresAtMillis ?: now, now)
        viewModelScope.launch {
            runCatching { listingRepo.renew(listingId, base + 12L * 3_600_000L) }
                .onSuccess {
                    _uiState.update { it.copy(message = "Freshness timer extended by 12 hours.") }
                }
                .onFailure { _uiState.update { state -> state.copy(message = it.message) } }
        }
    }

    fun deleteListing(listingId: String) {
        viewModelScope.launch {
            runCatching { listingRepo.delete(listingId) }
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(favorites = state.favorites - listingId)
                    }
                }
                .onFailure { _uiState.update { state -> state.copy(message = it.message) } }
        }
    }

    fun saveProfile(name: String, municipality: Municipality, contact: String, bio: String) {
        val accountUid = uid ?: return
        viewModelScope.launch {
            runCatching { users.saveProfile(accountUid, name.trim(), municipality.label, contact.trim(), bio.trim()) }
                .onSuccess { _uiState.update { it.copy(message = "Profile saved!") } }
                .onFailure { error ->
                    _uiState.update { it.copy(message = error.message ?: "Could not save the profile.") }
                }
        }
    }

    fun resetFilters() {
        _uiState.update {
            it.copy(
                favorites = emptySet(),
                municipality = Municipality.ALL,
                categoryFilter = null,
                homeQuery = "",
                message = "Filters cleared.",
            )
        }
    }

    fun tick(nowMillis: Long = System.currentTimeMillis()) {
        _uiState.update { it.copy(nowMillis = nowMillis) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }
}

private fun meetupSpot(municipality: String): String = when (municipality) {
    "Mambajao" -> "Mambajao Public Market / Yumbing Boulevard"
    "Catarman" -> "Catarman Town Plaza near the Church"
    "Sagay" -> "Sagay Port Terminal"
    "Guinsiliban" -> "Guinsiliban Municipal Hall"
    "Mahinog" -> "Benoni Port Terminal"
    else -> "$municipality Public Market"
}

internal fun timeLabel(millis: Long): String =
    SimpleDateFormat("hh:mm a", Locale.US).format(Date(millis))

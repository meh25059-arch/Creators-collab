package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChatMessage
import com.example.data.CoCreateRepository
import com.example.data.Conversation
import com.example.data.EscrowOrder
import com.example.data.PrivateContactInfo
import com.example.data.ReelPost
import com.example.data.ServicePackage
import com.example.data.ShowcaseDirectory
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class DiscoverFilters(
    val query: String = "",
    val niche: String = "All",
    val maxBudgetInr: Long = 5000L,
    val maxDeliveryHours: Long = 168L,
    val redTickOnly: Boolean = false
)

class CoCreateViewModel(
    private val repository: CoCreateRepository,
    val currentUserId: String
) : ViewModel() {

    private fun <T> Flow<T>.toSafeUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                emit(UiState.Error(root.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val myProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeOwnProfile(currentUserId).toSafeUiState("profile")

    val privateInfo: StateFlow<UiState<PrivateContactInfo?>> =
        repository.observePrivateInfo(currentUserId).toSafeUiState("private info")

    val followingIds: StateFlow<Set<String>> =
        repository.observeFollowingIds(currentUserId)
            .catch { error ->
                val fs = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(emptySet())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val walletTransactions: StateFlow<List<WalletTransaction>> =
        repository.observeWalletTransactions(currentUserId)
            .catch { error ->
                val fs = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val directoryUsers: StateFlow<List<UserProfile>> =
        repository.observeDirectoryUsers()
            .map { live ->
                val liveIds = live.map { it.uid }.toSet()
                live + ShowcaseDirectory.editors.filterNot { it.uid in liveIds }
            }
            .catch { error ->
                val fs = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(ShowcaseDirectory.editors)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ShowcaseDirectory.editors)

    val feedReels: StateFlow<List<ReelPost>> =
        repository.observeReels()
            .map { live -> live + ShowcaseDirectory.reels }
            .catch { error ->
                val fs = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(ShowcaseDirectory.reels)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ShowcaseDirectory.reels)

    val conversations: StateFlow<List<Conversation>> =
        repository.observeConversations(currentUserId)
            .catch { error ->
                val fs = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val orders: StateFlow<List<EscrowOrder>> =
        repository.observeOrders(currentUserId)
            .catch { error ->
                val fs = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeMessages: StateFlow<List<ChatMessage>> = _activeConversationId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeMessages(currentUserId, convId)
        }
        .catch { error ->
            val fs = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fs == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _filters = MutableStateFlow(DiscoverFilters())
    val filters: StateFlow<DiscoverFilters> = _filters.asStateFlow()

    private val _selectedProfile = MutableStateFlow<UserProfile?>(null)
    val selectedProfile: StateFlow<UserProfile?> = _selectedProfile.asStateFlow()

    private val _likedReelIds = MutableStateFlow<Set<String>>(emptySet())
    val likedReelIds: StateFlow<Set<String>> = _likedReelIds.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun showNotice(message: String) {
        _snackbarMessage.value = message
    }

    fun updateFilters(transform: (DiscoverFilters) -> DiscoverFilters) {
        _filters.update(transform)
    }

    fun openProfileSheet(profile: UserProfile?) {
        _selectedProfile.value = profile
    }

    fun setActiveConversation(conversationId: String?) {
        _activeConversationId.value = conversationId
        if (conversationId != null) {
            val conv = conversations.value.firstOrNull { it.id == conversationId }
            if (conv != null && conv.unreadCountFor(currentUserId) > 0) {
                viewModelScope.launch { repository.markConversationRead(conv) }
            }
        }
    }

    fun createProfile(
        displayName: String,
        handle: String,
        role: String,
        niche: String,
        bio: String,
        phone: String,
        location: String,
        startingRateInr: Long
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createInitialProfile(
                displayName, handle, role, niche, bio, phone, location, startingRateInr
            )
            _isBusy.value = false
            result.onSuccess { showNotice("Welcome to CoCreate.") }
                .onFailure { showNotice(it.localizedMessage ?: "Failed to create profile") }
        }
    }

    fun toggleFollow(target: UserProfile) {
        val me = (myProfile.value as? UiState.Success)?.data ?: return
        val isFollowing = target.uid in followingIds.value
        val isShowcase = target.uid.startsWith("showcase_")
        viewModelScope.launch {
            val result = repository.toggleFollow(target, isFollowing, me, isShowcase)
            result.onSuccess {
                showNotice(if (isFollowing) "Unfollowed @${target.handle}" else "Following @${target.handle}")
            }.onFailure {
                showNotice(it.localizedMessage ?: "Could not update follow status")
            }
        }
    }

    fun toggleReelLike(reel: ReelPost) {
        val wasLiked = reel.id in _likedReelIds.value
        _likedReelIds.update { if (wasLiked) it - reel.id else it + reel.id }
        viewModelScope.launch {
            repository.toggleReelLike(reel, wasLiked)
        }
    }

    fun publishPost(
        postType: String,
        title: String,
        caption: String,
        niche: String,
        budgetInr: Long,
        deliveryHours: Long,
        thumbnailPreset: String,
        mediaLabel: String,
        onSuccess: () -> Unit
    ) {
        val me = (myProfile.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.publishPost(
                me, postType, title, caption, niche, budgetInr, deliveryHours, thumbnailPreset, mediaLabel
            )
            _isBusy.value = false
            result.onSuccess {
                showNotice(if (postType == "HIRING_REQUEST") "Hiring request live." else "Reel Demo published.")
                onSuccess()
            }.onFailure {
                showNotice(it.localizedMessage ?: "Upload failed")
            }
        }
    }

    fun startChatWith(peer: UserProfile, onOpenConversation: (String) -> Unit) {
        val me = (myProfile.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.ensureConversation(me, peer)
            _isBusy.value = false
            result.onSuccess { convId ->
                _activeConversationId.value = convId
                onOpenConversation(convId)
            }.onFailure {
                showNotice(it.localizedMessage ?: "Unable to start chat")
            }
        }
    }

    fun sendChatMessage(
        conversation: Conversation,
        messageType: String,
        text: String,
        stickerId: String = "",
        mediaPreset: String = "",
        watermarked: Boolean = false
    ) {
        if (text.isBlank() && messageType == "TEXT") return
        viewModelScope.launch {
            repository.sendMessage(
                conversation = conversation,
                messageType = messageType,
                text = text,
                stickerId = stickerId,
                mediaPreset = mediaPreset,
                watermarked = watermarked
            ).onFailure {
                showNotice(it.localizedMessage ?: "Message failed to send")
            }
        }
    }

    fun updateTyping(conversation: Conversation, isTyping: Boolean) {
        viewModelScope.launch {
            repository.setTypingStatus(conversation, isTyping)
        }
    }

    fun createEscrowOrder(
        conversation: Conversation,
        packageTitle: String,
        amountInr: Long,
        onDone: () -> Unit = {}
    ) {
        val me = (myProfile.value as? UiState.Success)?.data ?: return
        val priv = (privateInfo.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createEscrowOrder(conversation, me, priv, packageTitle, amountInr)
            _isBusy.value = false
            result.onSuccess {
                showNotice("₹$amountInr locked in CoCreate Escrow.")
                onDone()
            }.onFailure {
                showNotice(it.localizedMessage ?: "Could not create escrow order")
            }
        }
    }

    fun advanceOrderStatus(order: EscrowOrder, newStatus: String, revisionNote: String = "") {
        val priv = (privateInfo.value as? UiState.Success)?.data
        val convMessages = activeMessages.value.filter { it.watermarked }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateOrderStatus(order, newStatus, revisionNote, priv, convMessages)
            _isBusy.value = false
            result.onSuccess {
                val msg = if (newStatus == "COMPLETED") {
                    "Payment released (₹${order.editorPayoutInr} net after 8% fee). Watermark unlocked!"
                } else {
                    "Order updated to ${newStatus.replace('_', ' ')}"
                }
                showNotice(msg)
            }.onFailure {
                showNotice(it.localizedMessage ?: "Order update failed")
            }
        }
    }

    fun unlockMessageWatermark(conversationId: String, messageId: String) {
        viewModelScope.launch {
            repository.unlockWatermarkedMessage(conversationId, messageId)
                .onSuccess { showNotice("Preview watermark unlocked.") }
                .onFailure { showNotice(it.localizedMessage ?: "Failed to unlock preview") }
        }
    }

    fun updatePrivacy(showEmail: Boolean, showPhone: Boolean, showLocation: Boolean) {
        val priv = (privateInfo.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.updatePrivacySettings(showEmail, showPhone, showLocation, priv)
                .onSuccess { showNotice("Privacy controls updated.") }
                .onFailure { showNotice(it.localizedMessage ?: "Update failed") }
        }
    }

    fun saveContactDetails(phone: String, location: String, upiId: String) {
        val me = (myProfile.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.updateContactDetails(phone, location, upiId, me)
                .onSuccess { showNotice("Contact & UPI saved privately.") }
                .onFailure { showNotice(it.localizedMessage ?: "Save failed") }
        }
    }

    fun toggleProFastTrack(enable: Boolean) {
        viewModelScope.launch {
            repository.toggleRedTickPro(enable)
                .onSuccess {
                    showNotice(if (enable) "Pro Fast-Track active — Red Tick unlocked." else "Pro Fast-Track paused.")
                }
                .onFailure { showNotice(it.localizedMessage ?: "Could not update tier") }
        }
    }

    fun addServicePackage(title: String, priceInr: Long, deliveryHours: Long, description: String) {
        val me = (myProfile.value as? UiState.Success)?.data ?: return
        if (title.isBlank() || priceInr < 50L) {
            showNotice("Enter a package title and minimum ₹50 price.")
            return
        }
        viewModelScope.launch {
            repository.addServicePackage(
                me.packages,
                ServicePackage(title, priceInr, deliveryHours.coerceIn(1L, 720L), description.take(160))
            ).onSuccess { showNotice("Rate card added.") }
                .onFailure { showNotice(it.localizedMessage ?: "Failed to add package") }
        }
    }

    fun deposit(amountInr: Long, method: String = "UPI") {
        val priv = (privateInfo.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.depositFunds(priv, amountInr, method)
                .onSuccess { showNotice("Deposited ₹$amountInr into Escrow Wallet.") }
                .onFailure { showNotice(it.localizedMessage ?: "Deposit failed") }
        }
    }

    fun withdraw(amountInr: Long, method: String = "UPI") {
        val priv = (privateInfo.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.withdrawFunds(priv, amountInr, method)
                .onSuccess { showNotice("Withdrew ₹$amountInr via $method.") }
                .onFailure { showNotice(it.localizedMessage ?: "Withdrawal failed") }
        }
    }
}

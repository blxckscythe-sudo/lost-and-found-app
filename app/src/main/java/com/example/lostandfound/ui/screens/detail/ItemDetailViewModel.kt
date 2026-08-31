/**
 * Header: Backs ItemDetailScreen — looks up a single item live from the repository and owns every action on it.
 * Covers marking resolved, submitting/approving/declining claims (auto-creating a Conversation on submit), deleting the item, reporting the reporter, and blocking them, all with offline-queueing support.
 * Constructed with a specific itemId via ItemDetailViewModelFactory since it needs a runtime argument the default viewModel() factory can't supply.
 */

package com.example.lostandfound.ui.screens.detail

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.lostandfound.data.AuthRepository
import com.example.lostandfound.data.AuthRepositoryProvider
import com.example.lostandfound.data.ClaimRepository
import com.example.lostandfound.data.ClaimRepositoryProvider
import com.example.lostandfound.data.ConversationRepository
import com.example.lostandfound.data.ConversationRepositoryProvider
import com.example.lostandfound.data.ItemRepository
import com.example.lostandfound.data.ItemRepositoryProvider
import com.example.lostandfound.data.NetworkStatusRepository
import com.example.lostandfound.data.NetworkStatusRepositoryProvider
import com.example.lostandfound.data.ReportRepository
import com.example.lostandfound.data.ReportRepositoryProvider
import com.example.lostandfound.data.UserRepository
import com.example.lostandfound.data.UserRepositoryProvider
import com.example.lostandfound.model.AppUser
import com.example.lostandfound.model.Claim
import com.example.lostandfound.model.ClaimStatus
import com.example.lostandfound.model.Item
import com.example.lostandfound.model.Report
import com.example.lostandfound.model.ReportReason
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Looks up a single item by id and stays subscribed to the repository so updates (the
 * Firestore listener) are reflected live. Also owns resolving-status actions and, for the
 * item's reporter, the claims received against it.
 */
class ItemDetailViewModel(
    private val itemId: String,
    private val repository: ItemRepository = ItemRepositoryProvider.repository,
    private val authRepository: AuthRepository = AuthRepositoryProvider.repository,
    private val userRepository: UserRepository = UserRepositoryProvider.repository,
    private val claimRepository: ClaimRepository = ClaimRepositoryProvider.repository,
    private val conversationRepository: ConversationRepository = ConversationRepositoryProvider.repository,
    private val reportRepository: ReportRepository = ReportRepositoryProvider.repository,
    private val networkStatusRepository: NetworkStatusRepository = NetworkStatusRepositoryProvider.repository
) : ViewModel() {

    /** Runs [action] and awaits it when online. When offline, fires it in the background
     *  (Firestore queues the write locally and the cached data reflects it immediately) and
     *  reports success right away rather than blocking the UI on a server ack that won't
     *  arrive until reconnected — the app-wide offline banner already communicates that
     *  changes will sync later. */
    private suspend fun executeOrQueue(action: suspend () -> Unit): Result<Unit> {
        return if (networkStatusRepository.isOnline.value) {
            runCatching { action() }
        } else {
            viewModelScope.launch { runCatching { action() } }
            Result.success(Unit)
        }
    }

    val item: StateFlow<Item?> = repository.items
        .map { list -> list.find { it.id == itemId } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = repository.getItem(itemId)
        )

    val claims: StateFlow<List<Claim>> = claimRepository.observeClaimsForItem(itemId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentUserUid: String? get() = authRepository.currentUser.value?.uid
    val currentUser: AppUser? get() = authRepository.currentUser.value

    var isMarkingResolved by mutableStateOf(false)
        private set

    var isSubmittingClaim by mutableStateOf(false)
        private set
    var claimError by mutableStateOf<String?>(null)
        private set

    fun markResolved() {
        isMarkingResolved = true
        viewModelScope.launch {
            executeOrQueue { repository.markResolved(itemId) }
            isMarkingResolved = false
        }
    }

    /** Submits a claim from the current signed-in user, invoking [onSubmitted] on success. */
    fun submitClaim(message: String, onSubmitted: () -> Unit) {
        if (message.isBlank()) return
        val user = authRepository.currentUser.value ?: return
        isSubmittingClaim = true
        claimError = null
        viewModelScope.launch {
            val claimantName = userRepository.getProfileOnce(user.uid)?.displayName
                ?.ifBlank { null }
                ?: user.displayName.ifBlank { null }
                ?: "Anonymous"

            val result = executeOrQueue {
                val savedClaim = claimRepository.submitClaim(
                    Claim(
                        itemId = itemId,
                        claimantUid = user.uid,
                        claimantName = claimantName,
                        claimantEmail = user.email,
                        message = message.trim()
                    )
                )
                // Best-effort — a hiccup creating the chat thread shouldn't fail the claim
                // itself; the "Message" button just won't have anything to open until it exists.
                item.value?.let { currentItem ->
                    runCatching { conversationRepository.getOrCreateConversationForClaim(savedClaim, currentItem) }
                }
            }
            isSubmittingClaim = false
            result
                .onSuccess { onSubmitted() }
                .onFailure { claimError = it.message ?: "Failed to submit claim" }
        }
    }

    fun approveClaim(claimId: String) {
        viewModelScope.launch {
            executeOrQueue { claimRepository.updateClaimStatus(claimId, ClaimStatus.Approved) }
        }
    }

    fun declineClaim(claimId: String) {
        viewModelScope.launch {
            executeOrQueue { claimRepository.updateClaimStatus(claimId, ClaimStatus.Declined) }
        }
    }

    var isDeleting by mutableStateOf(false)
        private set
    var deleteError by mutableStateOf<String?>(null)
        private set

    /** Owner-only. Permanently removes the item, invoking [onDeleted] on success. */
    fun deleteItem(onDeleted: () -> Unit) {
        isDeleting = true
        deleteError = null
        viewModelScope.launch {
            val result = executeOrQueue { repository.deleteItem(itemId) }
            isDeleting = false
            result
                .onSuccess { onDeleted() }
                .onFailure { deleteError = it.message ?: "Failed to delete item" }
        }
    }

    var isSubmittingReport by mutableStateOf(false)
        private set
    var reportError by mutableStateOf<String?>(null)
        private set

    /** Non-owner-only. Files an abuse report against the item's reporter. */
    fun submitReport(reason: ReportReason, details: String, onSubmitted: () -> Unit) {
        val reportedUid = item.value?.reporterUid.orEmpty()
        val reportingUid = currentUserUid ?: return
        isSubmittingReport = true
        reportError = null
        viewModelScope.launch {
            val result = executeOrQueue {
                reportRepository.submitReport(
                    Report(
                        reportedItemId = itemId,
                        reportedUid = reportedUid,
                        reportingUid = reportingUid,
                        reason = reason,
                        details = details.trim()
                    )
                )
            }
            isSubmittingReport = false
            result
                .onSuccess { onSubmitted() }
                .onFailure { reportError = it.message ?: "Failed to submit report" }
        }
    }

    var isBlocking by mutableStateOf(false)
        private set
    var blockError by mutableStateOf<String?>(null)
        private set

    /** Non-owner-only. Blocks the item's reporter for the current user; their items then
     *  disappear from this user's Home feed. */
    fun blockReporter(onBlocked: () -> Unit) {
        val reportedUid = item.value?.reporterUid.orEmpty()
        val uid = currentUserUid ?: return
        if (reportedUid.isBlank()) return
        isBlocking = true
        blockError = null
        viewModelScope.launch {
            val result = executeOrQueue { userRepository.blockUser(uid, reportedUid) }
            isBlocking = false
            result
                .onSuccess { onBlocked() }
                .onFailure { blockError = it.message ?: "Failed to block user" }
        }
    }
}

class ItemDetailViewModelFactory(private val itemId: String) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return ItemDetailViewModel(itemId) as T
    }
}

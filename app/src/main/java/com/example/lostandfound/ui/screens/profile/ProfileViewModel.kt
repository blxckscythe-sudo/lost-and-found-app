/**
 * Header: Backs ProfileScreen.
 * Exposes the signed-in user's live profile, handles saving a new display name and a split country-code + local-number phone number, and self-heals profile documents that failed to be created at sign-in time.
 * Delegates persistence to UserRepository and display-name mirroring to AuthRepository.
 */

package com.example.lostandfound.ui.screens.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lostandfound.data.AuthRepository
import com.example.lostandfound.data.AuthRepositoryProvider
import com.example.lostandfound.data.NetworkStatusRepository
import com.example.lostandfound.data.NetworkStatusRepositoryProvider
import com.example.lostandfound.data.UserRepository
import com.example.lostandfound.data.UserRepositoryProvider
import com.example.lostandfound.model.UserProfile
import com.example.lostandfound.util.formatInternationalPhoneNumber
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Backs [ProfileScreen]: the signed-in user's live profile, display-name editing, and a
 *  self-heal for profile docs that failed to get created at sign-in time. */
class ProfileViewModel(
    private val authRepository: AuthRepository = AuthRepositoryProvider.repository,
    private val userRepository: UserRepository = UserRepositoryProvider.repository,
    private val networkStatusRepository: NetworkStatusRepository = NetworkStatusRepositoryProvider.repository
) : ViewModel() {

    private val uid = authRepository.currentUser.value?.uid.orEmpty()

    val profile: StateFlow<UserProfile?> = userRepository.observeProfile(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        // Self-heals accounts whose profile doc creation failed at sign-in time (e.g. a
        // transient backend issue) instead of leaving Profile stuck loading forever.
        // ensureProfileExists() no-ops if the doc is already there.
        authRepository.currentUser.value?.let { user ->
            viewModelScope.launch {
                runCatching { userRepository.ensureProfileExists(user) }
            }
        }
    }

    var isSaving by mutableStateOf(false)
        private set
    var saveError by mutableStateOf<String?>(null)
        private set

    fun saveName(newName: String) {
        if (newName.isBlank() || uid.isBlank()) return
        isSaving = true
        saveError = null
        viewModelScope.launch {
            if (networkStatusRepository.isOnline.value) {
                runCatching { userRepository.updateDisplayName(uid, newName.trim()) }
                    .onFailure { saveError = it.message ?: "Failed to save name" }
                authRepository.updateAuthDisplayName(newName.trim())
            } else {
                // Firestore queues this locally; the cached profile reflects it right away.
                // The app-wide offline banner already communicates it'll sync when reconnected.
                viewModelScope.launch { runCatching { userRepository.updateDisplayName(uid, newName.trim()) } }
                viewModelScope.launch { authRepository.updateAuthDisplayName(newName.trim()) }
            }
            isSaving = false
        }
    }

    var isSavingPhone by mutableStateOf(false)
        private set
    var savePhoneError by mutableStateOf<String?>(null)
        private set

    /** [dialCode]/[localNumber] are combined into a single formatted international number before
     *  being written — see [com.example.lostandfound.ui.components.PhoneNumberField]. */
    fun savePhoneNumber(dialCode: String, localNumber: String) {
        if (uid.isBlank()) return
        val formatted = formatInternationalPhoneNumber(dialCode, localNumber) ?: ""
        isSavingPhone = true
        savePhoneError = null
        viewModelScope.launch {
            if (networkStatusRepository.isOnline.value) {
                runCatching { userRepository.updateProfileFields(uid, mapOf("phoneNumber" to formatted)) }
                    .onFailure { savePhoneError = it.message ?: "Failed to save phone number" }
            } else {
                // Firestore queues this locally; the cached profile reflects it right away.
                viewModelScope.launch {
                    runCatching { userRepository.updateProfileFields(uid, mapOf("phoneNumber" to formatted)) }
                }
            }
            isSavingPhone = false
        }
    }
}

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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProfileViewModel(
    authRepository: AuthRepository = AuthRepositoryProvider.repository,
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
            } else {
                // Firestore queues this locally; the cached profile reflects it right away.
                // The app-wide offline banner already communicates it'll sync when reconnected.
                viewModelScope.launch { runCatching { userRepository.updateDisplayName(uid, newName.trim()) } }
            }
            isSaving = false
        }
    }
}

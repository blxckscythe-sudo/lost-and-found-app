/**
 * Header: Backs StartScreen.
 * Silently starts (or reuses) an anonymous guest session via AuthRepository so reporting an item never requires registering first.
 * Ensures a Firestore profile exists for the new guest uid before invoking onReady.
 */

package com.example.lostandfound.ui.screens.start

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lostandfound.data.AuthRepository
import com.example.lostandfound.data.AuthRepositoryProvider
import com.example.lostandfound.data.UserRepository
import com.example.lostandfound.data.UserRepositoryProvider
import kotlinx.coroutines.launch

/** Backs [StartScreen]: starts a guest session on demand so reporting an item never requires
 *  registering first. */
class StartViewModel(
    private val authRepository: AuthRepository = AuthRepositoryProvider.repository,
    private val userRepository: UserRepository = UserRepositoryProvider.repository
) : ViewModel() {

    var isStartingGuestReport by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set

    /** Silently starts (or reuses) a guest session so reporting an item never requires
     *  registering first, then invokes [onReady]. */
    fun startGuestReport(onReady: () -> Unit) {
        if (authRepository.currentUser.value != null) {
            onReady()
            return
        }
        isStartingGuestReport = true
        errorMessage = null
        viewModelScope.launch {
            val result = authRepository.signInAnonymously()
            result.onSuccess { user -> runCatching { userRepository.ensureProfileExists(user) } }
            isStartingGuestReport = false
            result
                .onSuccess { onReady() }
                .onFailure { errorMessage = it.message ?: "Couldn't start — please try again" }
        }
    }
}

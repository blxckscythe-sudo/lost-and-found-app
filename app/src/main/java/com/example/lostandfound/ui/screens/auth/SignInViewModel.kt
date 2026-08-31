/**
 * Header: Backs SignInScreen — handles Google sign-in, including linking an anonymous guest session in place.
 * Manages the one-time optional phone-number prompt shown after a fresh Google sign-in, gated by PhonePromptPreference.
 * Delegates to AuthRepository for the actual sign-in and to UserRepository to ensure/update the resulting profile.
 */

package com.example.lostandfound.ui.screens.auth

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lostandfound.data.AuthRepository
import com.example.lostandfound.data.AuthRepositoryProvider
import com.example.lostandfound.data.UserRepository
import com.example.lostandfound.data.UserRepositoryProvider
import com.example.lostandfound.util.PhonePromptPreference
import kotlinx.coroutines.launch

/** Backs the top-level Sign In screen, which only offers the Google option directly. */
class SignInViewModel(
    private val repository: AuthRepository = AuthRepositoryProvider.repository,
    private val userRepository: UserRepository = UserRepositoryProvider.repository
) : ViewModel() {

    var isLoading by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set

    /** Non-null right after a Google sign-in whose profile has no phone number yet and hasn't
     *  been offered the one-time optional phone prompt before — the screen shows
     *  [com.example.lostandfound.ui.components.PhoneNumberPromptDialog] instead of navigating
     *  away immediately when this is set. */
    var pendingPhonePromptUid by mutableStateOf<String?>(null)
        private set

    fun signInWithGoogle(idToken: String, context: Context, onComplete: () -> Unit) {
        isLoading = true
        errorMessage = null
        viewModelScope.launch {
            // A guest (anonymous) session upgrades in place via linking, so their prior
            // activity stays attributed to the same uid; everyone else gets a normal sign-in.
            val result = if (repository.currentUser.value?.isAnonymous == true) {
                repository.linkCurrentAnonymousUserWithGoogleIdToken(idToken)
            } else {
                repository.signInWithGoogleIdToken(idToken)
            }
            result.onSuccess { user ->
                runCatching {
                    val profile = userRepository.ensureProfileExists(user)
                    if (profile.phoneNumber.isBlank() && !PhonePromptPreference.hasPrompted(context, user.uid)) {
                        pendingPhonePromptUid = user.uid
                    }
                }
            }
            isLoading = false
            result
                .onSuccess { onComplete() }
                .onFailure { errorMessage = it.message ?: "Google sign-in failed" }
        }
    }

    fun savePhoneFromPrompt(phoneNumber: String) {
        val uid = pendingPhonePromptUid ?: return
        viewModelScope.launch {
            runCatching { userRepository.updateProfileFields(uid, mapOf("phoneNumber" to phoneNumber)) }
        }
        pendingPhonePromptUid = null
    }

    fun dismissPhonePrompt() {
        pendingPhonePromptUid = null
    }

    fun onGoogleSignInFailed(message: String?) {
        errorMessage = message ?: "Google sign-in was cancelled"
    }
}

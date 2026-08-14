package com.example.lostandfound.ui.screens.auth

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

/** Backs the Email sign-in/sign-up screen, toggling between login and register modes. */
class EmailAuthViewModel(
    private val repository: AuthRepository = AuthRepositoryProvider.repository,
    private val userRepository: UserRepository = UserRepositoryProvider.repository
) : ViewModel() {

    var email by mutableStateOf("")
        private set
    var password by mutableStateOf("")
        private set
    var firstName by mutableStateOf("")
        private set
    var lastName by mutableStateOf("")
        private set
    var phoneNumber by mutableStateOf("")
        private set
    var isRegisterMode by mutableStateOf(false)
        private set
    var isLoading by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set

    fun onEmailChange(value: String) {
        email = value
    }

    fun onPasswordChange(value: String) {
        password = value
    }

    fun onFirstNameChange(value: String) {
        firstName = value
    }

    fun onLastNameChange(value: String) {
        lastName = value
    }

    fun onPhoneNumberChange(value: String) {
        phoneNumber = value
    }

    fun toggleMode() {
        isRegisterMode = !isRegisterMode
        errorMessage = null
    }

    fun submit(onSuccess: () -> Unit) {
        if (email.isBlank() || password.isBlank()) {
            errorMessage = "Enter both an email and a password"
            return
        }
        if (isRegisterMode && (firstName.isBlank() || lastName.isBlank())) {
            errorMessage = "Enter your first and last name"
            return
        }
        isLoading = true
        errorMessage = null
        viewModelScope.launch {
            val result = if (isRegisterMode) {
                // A guest (anonymous) session upgrades in place via linking, so their prior
                // activity stays attributed to the same uid; everyone else gets a fresh account.
                if (repository.currentUser.value?.isAnonymous == true) {
                    repository.linkCurrentAnonymousUserWithEmail(email.trim(), password)
                } else {
                    repository.signUpWithEmail(email.trim(), password)
                }
            } else {
                repository.signInWithEmail(email.trim(), password)
            }
            result.onSuccess { user ->
                runCatching {
                    userRepository.ensureProfileExists(user)
                    if (isRegisterMode) {
                        val fullName = "${firstName.trim()} ${lastName.trim()}".trim()
                        userRepository.updateProfileFields(
                            user.uid,
                            mapOf(
                                "firstName" to firstName.trim(),
                                "lastName" to lastName.trim(),
                                "displayName" to fullName,
                                "phoneNumber" to phoneNumber.trim()
                            )
                        )
                    }
                }
            }
            isLoading = false
            result
                .onSuccess { onSuccess() }
                .onFailure { errorMessage = it.message ?: "Authentication failed" }
        }
    }
}

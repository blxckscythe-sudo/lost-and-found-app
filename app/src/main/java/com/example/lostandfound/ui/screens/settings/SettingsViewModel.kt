/**
 * Header: Backs SettingsScreen, the app's largest ViewModel covering every account/preference control in one place.
 * Handles profile editing (name/photo/password), general preferences (search radius/units/cache), theme, per-field notification/privacy toggles, data export, and account deletion.
 * Account deletion reauthenticates first, then cascades through the user's items/claims/profile before deleting the Auth account itself.
 */

package com.example.lostandfound.ui.screens.settings

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.lostandfound.data.AuthRepository
import com.example.lostandfound.data.AuthRepositoryProvider
import com.example.lostandfound.data.ClaimRepository
import com.example.lostandfound.data.ClaimRepositoryProvider
import com.example.lostandfound.data.CloudinaryUploader
import com.example.lostandfound.data.ItemRepository
import com.example.lostandfound.data.ItemRepositoryProvider
import com.example.lostandfound.data.ThemeModeRepository
import com.example.lostandfound.data.ThemeModeRepositoryProvider
import com.example.lostandfound.data.UserRepository
import com.example.lostandfound.data.UserRepositoryProvider
import com.example.lostandfound.model.Claim
import com.example.lostandfound.model.Item
import com.example.lostandfound.model.UserProfile
import com.example.lostandfound.ui.theme.ThemeMode
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Backs [SettingsScreen]. Grouped by the screen's sections: profile editing (name/photo/
 * password), general preferences (search radius/units/cache), appearance (theme), per-field
 * notification/privacy toggles, data export, and account deletion (which reauthenticates, then
 * cascades through the user's items/claims/profile before deleting the Auth account itself).
 */
class SettingsViewModel(
    application: Application,
    private val userRepository: UserRepository = UserRepositoryProvider.repository,
    private val authRepository: AuthRepository = AuthRepositoryProvider.repository,
    private val themeModeRepository: ThemeModeRepository = ThemeModeRepositoryProvider.repository,
    private val itemRepository: ItemRepository = ItemRepositoryProvider.repository,
    private val claimRepository: ClaimRepository = ClaimRepositoryProvider.repository
) : AndroidViewModel(application) {

    private val uploader = CloudinaryUploader(application)
    private val uid: String = authRepository.currentUser.value?.uid.orEmpty()

    val profile: StateFlow<UserProfile?> = userRepository.observeProfile(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val isPasswordAccount: Boolean get() = authRepository.isPasswordAccount()

    // ---- Appearance ----
    val themeMode: StateFlow<ThemeMode> = themeModeRepository.themeMode
    fun onThemeModeChange(mode: ThemeMode) = themeModeRepository.setThemeMode(mode)

    // ---- Profile Settings ----
    var isSavingName by mutableStateOf(false)
        private set
    var nameSaveError by mutableStateOf<String?>(null)
        private set

    fun saveName(newName: String) {
        if (newName.isBlank() || uid.isBlank()) return
        isSavingName = true
        nameSaveError = null
        viewModelScope.launch {
            runCatching { userRepository.updateDisplayName(uid, newName.trim()) }
                .onFailure { nameSaveError = it.message ?: "Failed to save name" }
            authRepository.updateAuthDisplayName(newName.trim())
            isSavingName = false
        }
    }

    var isUploadingPhoto by mutableStateOf(false)
        private set
    var photoError by mutableStateOf<String?>(null)
        private set

    fun uploadProfilePhoto(uri: Uri) {
        isUploadingPhoto = true
        photoError = null
        viewModelScope.launch {
            runCatching {
                val url = uploader.upload(uri)
                userRepository.updateProfileFields(uid, mapOf("photoUrl" to url))
            }.onFailure { photoError = it.message ?: "Failed to upload photo" }
            isUploadingPhoto = false
        }
    }

    var isChangingPassword by mutableStateOf(false)
        private set
    var passwordChangeError by mutableStateOf<String?>(null)
        private set

    fun changePassword(currentPassword: String, newPassword: String, onSuccess: () -> Unit) {
        isChangingPassword = true
        passwordChangeError = null
        viewModelScope.launch {
            val reauth = authRepository.reauthenticateWithPassword(currentPassword)
            if (reauth.isFailure) {
                passwordChangeError = "Current password is incorrect"
                isChangingPassword = false
                return@launch
            }
            val result = authRepository.updatePassword(newPassword)
            isChangingPassword = false
            result
                .onSuccess { onSuccess() }
                .onFailure { passwordChangeError = it.message ?: "Failed to update password" }
        }
    }

    // ---- General ----
    fun updateSearchRadius(km: Int) {
        viewModelScope.launch { userRepository.updateProfileFields(uid, mapOf("searchRadiusKm" to km)) }
    }

    fun updateUseMetricUnits(useMetric: Boolean) {
        viewModelScope.launch { userRepository.updateProfileFields(uid, mapOf("useMetricUnits" to useMetric)) }
    }

    var isClearingCache by mutableStateOf(false)
        private set
    var clearCacheMessage by mutableStateOf<String?>(null)
        private set

    fun clearCache() {
        isClearingCache = true
        clearCacheMessage = null
        viewModelScope.launch {
            runCatching { FirebaseFirestore.getInstance().clearPersistence().await() }
                .onSuccess { clearCacheMessage = "Cache cleared." }
                .onFailure {
                    clearCacheMessage = "Couldn't clear cache while the app is active — " +
                        "close and reopen the app, then try again."
                }
            isClearingCache = false
        }
    }

    // ---- Notifications & Privacy toggles (generic — one Firestore field each) ----
    fun updateProfileField(key: String, value: Any?) {
        viewModelScope.launch { userRepository.updateProfileFields(uid, mapOf(key to value)) }
    }

    // ---- Data & Privacy: export ----
    fun exportMyData(onReady: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            runCatching {
                val myItems = itemRepository.items.value.filter { it.reporterUid == uid }
                val myClaims = claimRepository.observeClaimsByUser(uid).first()
                val myProfile = userRepository.getProfileOnce(uid)
                val json = buildExportJson(myProfile, myItems, myClaims)

                val app = getApplication<Application>()
                val dir = File(app.cacheDir, "exports").apply { mkdirs() }
                val file = File(dir, "my_data.json")
                file.writeText(json.toString(2))
                FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
            }.onSuccess(onReady).onFailure { onError(it.message ?: "Failed to export data") }
        }
    }

    private fun buildExportJson(profile: UserProfile?, items: List<Item>, claims: List<Claim>): JSONObject {
        val root = JSONObject()
        profile?.let {
            root.put(
                "profile",
                JSONObject().apply {
                    put("uid", it.uid)
                    put("displayName", it.displayName)
                    put("email", it.email)
                }
            )
        }
        root.put(
            "items",
            JSONArray().apply {
                items.forEach { item ->
                    put(
                        JSONObject().apply {
                            put("id", item.id)
                            put("title", item.title)
                            put("description", item.description)
                            put("isLost", item.isLost)
                            put("location", item.location)
                            put("category", item.category.name)
                            put("createdAt", item.createdAt)
                            put("isResolved", item.isResolved)
                        }
                    )
                }
            }
        )
        root.put(
            "claims",
            JSONArray().apply {
                claims.forEach { claim ->
                    put(
                        JSONObject().apply {
                            put("id", claim.id)
                            put("itemId", claim.itemId)
                            put("message", claim.message)
                            put("status", claim.status.name)
                            put("timestamp", claim.timestamp)
                        }
                    )
                }
            }
        )
        return root
    }

    // ---- Data & Privacy: delete account ----
    enum class DeleteAccountStep { Idle, Confirming, Reauthenticating, Deleting }

    var deleteAccountStep by mutableStateOf(DeleteAccountStep.Idle)
        private set
    var deleteAccountError by mutableStateOf<String?>(null)
        private set

    fun startDeleteAccount() {
        deleteAccountStep = DeleteAccountStep.Confirming
        deleteAccountError = null
    }

    fun cancelDeleteAccount() {
        deleteAccountStep = DeleteAccountStep.Idle
        deleteAccountError = null
    }

    fun confirmDeleteAccountWithPassword(password: String, onDone: () -> Unit) {
        viewModelScope.launch {
            deleteAccountStep = DeleteAccountStep.Reauthenticating
            val reauth = authRepository.reauthenticateWithPassword(password)
            if (reauth.isFailure) {
                deleteAccountError = "Incorrect password"
                deleteAccountStep = DeleteAccountStep.Confirming
                return@launch
            }
            performAccountDeletion(onDone)
        }
    }

    fun confirmDeleteAccountWithGoogle(idToken: String, onDone: () -> Unit) {
        viewModelScope.launch {
            deleteAccountStep = DeleteAccountStep.Reauthenticating
            val reauth = authRepository.reauthenticateWithGoogleIdToken(idToken)
            if (reauth.isFailure) {
                deleteAccountError = "Google re-authentication failed"
                deleteAccountStep = DeleteAccountStep.Confirming
                return@launch
            }
            performAccountDeletion(onDone)
        }
    }

    private suspend fun performAccountDeletion(onDone: () -> Unit) {
        deleteAccountStep = DeleteAccountStep.Deleting
        runCatching {
            val myItems = itemRepository.items.value.filter { it.reporterUid == uid }
            myItems.forEach { itemRepository.deleteItem(it.id) }
            val myClaims = claimRepository.observeClaimsByUser(uid).first()
            myClaims.forEach { claimRepository.deleteClaim(it.id) }
            userRepository.deleteProfile(uid)
            authRepository.deleteCurrentUser().getOrThrow()
        }.onSuccess {
            onDone()
        }.onFailure {
            deleteAccountError = it.message ?: "Failed to delete account"
            deleteAccountStep = DeleteAccountStep.Confirming
        }
    }
}

/** Mirrors [com.example.lostandfound.ui.screens.additem.AddItemViewModelFactory] — the default
 *  `viewModel()` factory can't handle the extra repository params. */
class SettingsViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return SettingsViewModel(application) as T
    }
}

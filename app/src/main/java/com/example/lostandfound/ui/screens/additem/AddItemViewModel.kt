/**
 * Header: Backs AddItemScreen for both the Add Item and Edit Item flows.
 * Holds the full form state — title, photos, location, category, date/time, reward, a split country-code + local-number contact phone, coordinates — and saves the item, uploading photos to Cloudinary first.
 * When constructed with an existingItem it edits that item in place instead of creating a new one, sharing this same ViewModel for both flows.
 */

package com.example.lostandfound.ui.screens.additem

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.lostandfound.data.AuthRepository
import com.example.lostandfound.data.AuthRepositoryProvider
import com.example.lostandfound.data.CloudinaryUploader
import com.example.lostandfound.data.ItemRepository
import com.example.lostandfound.data.ItemRepositoryProvider
import com.example.lostandfound.data.NetworkStatusRepository
import com.example.lostandfound.data.NetworkStatusRepositoryProvider
import com.example.lostandfound.data.UserRepository
import com.example.lostandfound.data.UserRepositoryProvider
import com.example.lostandfound.model.Item
import com.example.lostandfound.model.ItemCategory
import com.example.lostandfound.util.formatInternationalPhoneNumber
import com.example.lostandfound.util.splitInternationalPhoneNumber
import com.example.lostandfound.util.todayDateString
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Up to this many photos can be attached to a single report. */
const val MAX_PHOTOS_PER_ITEM = 5

/** Holds the Add Item form state. When [existingItem] is non-null, the form is pre-filled from
 *  it and [save] updates that item in place instead of creating a new one — this is the Edit
 *  Item flow, sharing this same screen/ViewModel rather than duplicating the form. */
class AddItemViewModel(
    application: Application,
    private val existingItem: Item? = null,
    private val repository: ItemRepository = ItemRepositoryProvider.repository,
    private val authRepository: AuthRepository = AuthRepositoryProvider.repository,
    private val userRepository: UserRepository = UserRepositoryProvider.repository,
    private val networkStatusRepository: NetworkStatusRepository = NetworkStatusRepositoryProvider.repository
) : AndroidViewModel(application) {

    private val uploader = CloudinaryUploader(application)

    val isEditMode: Boolean get() = existingItem != null

    /** Distinct, non-blank locations already used on existing items, for local autocomplete
     *  suggestions — no geocoding/places API involved. */
    val knownLocations: StateFlow<List<String>> = repository.items
        .map { items -> items.map { it.location }.filter { it.isNotBlank() }.distinct() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    var title by mutableStateOf(existingItem?.title ?: "")
        private set
    var description by mutableStateOf(existingItem?.description ?: "")
        private set
    var location by mutableStateOf(existingItem?.location ?: "")
        private set
    var isLost by mutableStateOf(existingItem?.isLost ?: true)
        private set
    var titleError by mutableStateOf(false)
        private set

    /** Already-uploaded photo URLs carried over from [existingItem] (edit mode only). */
    var existingPhotoUrls by mutableStateOf(existingItem?.photoUrls ?: emptyList())
        private set

    /** Newly picked local photos not yet uploaded. */
    var photoUris by mutableStateOf<List<Uri>>(emptyList())
        private set
    var category by mutableStateOf(existingItem?.category ?: ItemCategory.Other)
        private set
    var date by mutableStateOf(existingItem?.date ?: todayDateString())
        private set
    var time by mutableStateOf(existingItem?.time ?: "")
        private set
    var reward by mutableStateOf(existingItem?.reward ?: "")
        private set
    private val initialContactPhoneSplit = splitInternationalPhoneNumber(existingItem?.contactPhone ?: "")
    var contactPhoneCountryCode by mutableStateOf(initialContactPhoneSplit.first)
        private set
    var contactPhoneLocalNumber by mutableStateOf(initialContactPhoneSplit.second)
        private set
    var latitude by mutableStateOf(existingItem?.latitude)
        private set
    var longitude by mutableStateOf(existingItem?.longitude)
        private set
    var isSaving by mutableStateOf(false)
        private set
    var saveError by mutableStateOf<String?>(null)
        private set

    init {
        // Create mode only — prefill from the registered user's profile phone, if any. Edit mode
        // already has existingItem.contactPhone above, and guests without a profile just see blank.
        if (existingItem == null) {
            viewModelScope.launch {
                val uid = authRepository.currentUser.value?.uid.orEmpty()
                val profilePhone = userRepository.getProfileOnce(uid)?.phoneNumber
                if (!profilePhone.isNullOrBlank() && contactPhoneLocalNumber.isBlank()) {
                    val (code, local) = splitInternationalPhoneNumber(profilePhone)
                    contactPhoneCountryCode = code
                    contactPhoneLocalNumber = local
                }
            }
        }
    }

    fun onTitleChange(value: String) {
        title = value
        if (value.isNotBlank()) titleError = false
    }

    fun onDescriptionChange(value: String) {
        description = value
    }

    fun onLocationChange(value: String) {
        location = value
    }

    fun onStatusChange(lost: Boolean) {
        isLost = lost
    }

    fun onCategoryChange(value: ItemCategory) {
        category = value
    }

    fun onDateChange(value: String) {
        date = value
    }

    fun onTimeChange(value: String) {
        time = value
    }

    fun onClearTime() {
        time = ""
    }

    fun onRewardChange(value: String) {
        reward = value
    }

    fun onContactPhoneCountryCodeChange(value: String) {
        contactPhoneCountryCode = value
    }

    fun onContactPhoneLocalNumberChange(value: String) {
        contactPhoneLocalNumber = value
    }

    fun onCoordinatesChange(lat: Double, lng: Double) {
        latitude = lat
        longitude = lng
    }

    /** Adds newly picked photos, capped at [MAX_PHOTOS_PER_ITEM] total (existing + new). */
    fun addPhotos(newUris: List<Uri>) {
        val room = MAX_PHOTOS_PER_ITEM - existingPhotoUrls.size - photoUris.size
        if (room <= 0) return
        photoUris = photoUris + newUris.take(room)
    }

    fun removePhoto(uri: Uri) {
        photoUris = photoUris - uri
    }

    /** Removes an already-uploaded photo carried over from [existingItem] (edit mode only). */
    fun removeExistingPhoto(url: String) {
        existingPhotoUrls = existingPhotoUrls - url
    }

    /** Validates and saves the item (uploading photos first), invoking [onSaved] on success. */
    fun save(onSaved: () -> Unit) {
        if (title.isBlank()) {
            titleError = true
            return
        }

        val isOnline = networkStatusRepository.isOnline.value
        if (!isOnline && photoUris.isNotEmpty()) {
            // Cloudinary has no offline queue — uploading would just hang/fail without a
            // connection, unlike the Firestore write itself, which queues locally.
            saveError = "Photos can't be uploaded while offline — reconnect and try again."
            return
        }

        isSaving = true
        saveError = null
        viewModelScope.launch {
            try {
                val finalPhotoUrls = existingPhotoUrls + photoUris.map { uploader.upload(it) }
                val current = existingItem
                val formattedContactPhone = if (isLost) {
                    formatInternationalPhoneNumber(contactPhoneCountryCode, contactPhoneLocalNumber) ?: ""
                } else {
                    ""
                }

                suspend fun performWrite() {
                    if (current != null) {
                        repository.updateItem(
                            current.copy(
                                title = title.trim(),
                                description = description.trim(),
                                isLost = isLost,
                                location = location.trim(),
                                date = date,
                                time = time,
                                category = category,
                                reward = if (isLost) reward.trim() else "",
                                contactPhone = formattedContactPhone,
                                latitude = latitude,
                                longitude = longitude,
                                photoUrls = finalPhotoUrls
                            )
                        )
                    } else {
                        val user = authRepository.currentUser.value
                        val uid = user?.uid.orEmpty()
                        val reporterName = userRepository.getProfileOnce(uid)?.displayName
                            ?.ifBlank { null }
                            ?: user?.displayName?.ifBlank { null }
                            ?: "Anonymous"
                        repository.addItem(
                            Item(
                                title = title.trim(),
                                description = description.trim(),
                                isLost = isLost,
                                location = location.trim(),
                                date = date,
                                time = time,
                                category = category,
                                // Reward only ever applies to Lost reports, regardless of what
                                // was typed before the status toggle was switched to Found.
                                reward = if (isLost) reward.trim() else "",
                                contactPhone = formattedContactPhone,
                                latitude = latitude,
                                longitude = longitude,
                                photoUrls = finalPhotoUrls,
                                reporterName = reporterName,
                                reporterUid = uid
                            )
                        )
                    }
                }

                if (isOnline) {
                    performWrite()
                } else {
                    // Firestore queues this locally and the cached item list reflects it right
                    // away — don't block the UI's "done" transition on server acknowledgement,
                    // which won't arrive until reconnected. The app-wide offline banner already
                    // communicates "will sync when reconnected".
                    viewModelScope.launch { runCatching { performWrite() } }
                }
                isSaving = false
                onSaved()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                isSaving = false
                saveError = e.message ?: "Failed to save item. Please try again."
            }
        }
    }
}

/**
 * The default `viewModel()` factory reflectively looks for an exact single-arg `(Application)`
 * constructor on AndroidViewModel subclasses, which AddItemViewModel doesn't have (it also
 * takes repositories). Constructing it explicitly avoids that crash. [existingItemId] non-null
 * switches the form into Edit mode, prefilled from the cached item with that id.
 */
class AddItemViewModelFactory(
    private val application: Application,
    private val existingItemId: String? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val existingItem = existingItemId?.let { ItemRepositoryProvider.repository.getItem(it) }
        return AddItemViewModel(application, existingItem = existingItem) as T
    }
}

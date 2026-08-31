/**
 * Header: Renders the Add/Edit Item form — title, description, location with autocomplete, map pin, category, date/time pickers, reward/contact fields, and photo capture/selection.
 * Shares one composable for both Add and Edit modes, switching behavior based on whether AddItemViewModel was given an existing item.
 * Saves via AddItemViewModel and calls onItemSaved to return to the previous screen.
 */

package com.example.lostandfound.ui.screens.additem

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.lostandfound.model.ItemCategory
import com.example.lostandfound.ui.components.PhoneNumberField
import com.example.lostandfound.ui.components.map.LocationPickerMap
import com.example.lostandfound.util.createCameraPhotoUri
import com.example.lostandfound.util.dateMillisToDateString
import com.example.lostandfound.util.dateStringToPickerMillis
import com.example.lostandfound.ui.theme.brandedTopAppBarColors
import com.example.lostandfound.util.formatDateForDisplay
import com.example.lostandfound.util.formatTimeForDisplay
import com.google.android.gms.maps.model.LatLng

/**
 * Add Item form. On save, uploads any selected photos to Cloudinary, writes the new item via
 * [AddItemViewModel], and calls [onItemSaved] to return to Home.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddItemScreen(
    onItemSaved: () -> Unit,
    onCancel: () -> Unit,
    existingItemId: String? = null,
    viewModel: AddItemViewModel = viewModel(
        factory = AddItemViewModelFactory(
            LocalContext.current.applicationContext as Application,
            existingItemId = existingItemId
        )
    )
) {
    val context = LocalContext.current
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    val knownLocations by viewModel.knownLocations.collectAsStateWithLifecycle()

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris -> viewModel.addPhotos(uris) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            viewModel.addPhotos(listOf(uri))
        }
        pendingCameraUri = null
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = createCameraPhotoUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        }
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    fun launchCamera() {
        val hasPermission = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            val uri = createCameraPhotoUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = brandedTopAppBarColors(),
                title = { Text(if (viewModel.isEditMode) "Edit Item" else "Report an Item") }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = viewModel.isLost,
                    onClick = { viewModel.onStatusChange(true) },
                    label = { Text("Lost") }
                )
                FilterChip(
                    selected = !viewModel.isLost,
                    onClick = { viewModel.onStatusChange(false) },
                    label = { Text("Found") }
                )
            }

            OutlinedTextField(
                value = viewModel.title,
                onValueChange = viewModel::onTitleChange,
                label = { Text("Title") },
                isError = viewModel.titleError,
                supportingText = {
                    if (viewModel.titleError) Text("Title is required")
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !viewModel.isSaving
            )

            OutlinedTextField(
                value = viewModel.description,
                onValueChange = viewModel::onDescriptionChange,
                label = { Text("Description") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                enabled = !viewModel.isSaving
            )

            Column {
                OutlinedTextField(
                    value = viewModel.location,
                    onValueChange = viewModel::onLocationChange,
                    label = { Text("Location") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !viewModel.isSaving
                )

                val suggestions = remember(viewModel.location, knownLocations) {
                    if (viewModel.location.isBlank()) {
                        emptyList()
                    } else {
                        knownLocations
                            .filter {
                                !it.equals(viewModel.location, ignoreCase = true) &&
                                    it.contains(viewModel.location, ignoreCase = true)
                            }
                            .take(5)
                    }
                }
                if (suggestions.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    ) {
                        Column {
                            suggestions.forEach { suggestion ->
                                Text(
                                    text = suggestion,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.onLocationChange(suggestion) }
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Pin on map (optional)", style = MaterialTheme.typography.labelLarge)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                ) {
                    val lat = viewModel.latitude
                    val lng = viewModel.longitude
                    LocationPickerMap(
                        initialPosition = if (lat != null && lng != null) LatLng(lat, lng) else null,
                        onLocationSelected = { point ->
                            viewModel.onCoordinatesChange(point.latitude, point.longitude)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Category", style = MaterialTheme.typography.labelLarge)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    ItemCategory.entries.forEach { entry ->
                        FilterChip(
                            selected = viewModel.category == entry,
                            onClick = { viewModel.onCategoryChange(entry) },
                            label = { Text(entry.name) },
                            enabled = !viewModel.isSaving
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { showDatePicker = true }, enabled = !viewModel.isSaving) {
                    Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        text = formatDateForDisplay(viewModel.date) ?: "Select date",
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                OutlinedButton(onClick = { showTimePicker = true }, enabled = !viewModel.isSaving) {
                    Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        text = formatTimeForDisplay(viewModel.time) ?: "Add time",
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                if (viewModel.time.isNotBlank()) {
                    IconButton(onClick = viewModel::onClearTime, enabled = !viewModel.isSaving) {
                        Icon(Icons.Default.Close, contentDescription = "Clear time")
                    }
                }
            }

            if (viewModel.isLost) {
                OutlinedTextField(
                    value = viewModel.reward,
                    onValueChange = viewModel::onRewardChange,
                    label = { Text("Reward (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !viewModel.isSaving
                )

                PhoneNumberField(
                    dialCode = viewModel.contactPhoneCountryCode,
                    onDialCodeChange = viewModel::onContactPhoneCountryCodeChange,
                    localNumber = viewModel.contactPhoneLocalNumber,
                    onLocalNumberChange = viewModel::onContactPhoneLocalNumberChange,
                    label = "Contact phone number (optional)",
                    showClearButton = true,
                    enabled = !viewModel.isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val totalPhotos = viewModel.existingPhotoUrls.size + viewModel.photoUris.size
                Text(
                    text = "Photos ($totalPhotos/$MAX_PHOTOS_PER_ITEM)",
                    style = MaterialTheme.typography.labelLarge
                )

                if (viewModel.existingPhotoUrls.isNotEmpty() || viewModel.photoUris.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(viewModel.existingPhotoUrls, key = { it }) { url ->
                            PhotoThumbnail(
                                model = url,
                                onRemove = { viewModel.removeExistingPhoto(url) },
                                enabled = !viewModel.isSaving
                            )
                        }
                        items(viewModel.photoUris, key = { it.toString() }) { uri ->
                            PhotoThumbnail(
                                model = uri,
                                onRemove = { viewModel.removePhoto(uri) },
                                enabled = !viewModel.isSaving
                            )
                        }
                    }
                }

                val canAddMore = totalPhotos < MAX_PHOTOS_PER_ITEM && !viewModel.isSaving
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { galleryLauncher.launch("image/*") }, enabled = canAddMore) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = null)
                        Text(text = "Gallery", modifier = Modifier.padding(start = 8.dp))
                    }
                    OutlinedButton(onClick = { launchCamera() }, enabled = canAddMore) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null)
                        Text(text = "Camera", modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f),
                    enabled = !viewModel.isSaving
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = { viewModel.save(onSaved = onItemSaved) },
                    modifier = Modifier.weight(1f),
                    enabled = !viewModel.isSaving
                ) {
                    if (viewModel.isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                    } else {
                        Text("Save")
                    }
                }
            }

            viewModel.saveError?.let { message ->
                Text(text = message, color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = dateStringToPickerMillis(viewModel.date)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        viewModel.onDateChange(dateMillisToDateString(millis))
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState()
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val formatted = "%02d:%02d".format(timePickerState.hour, timePickerState.minute)
                    viewModel.onTimeChange(formatted)
                    showTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            },
            text = { TimePicker(state = timePickerState) }
        )
    }
}

/** One selected/uploaded photo preview with a small remove button in its top-right corner. */
@Composable
private fun PhotoThumbnail(model: Any, onRemove: () -> Unit, enabled: Boolean) {
    Box(modifier = Modifier.size(80.dp)) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.size(80.dp)
        ) {
            AsyncImage(model = model, contentDescription = null, modifier = Modifier.size(80.dp))
        }
        if (enabled) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(20.dp)
            ) {
                IconButton(onClick = onRemove, modifier = Modifier.size(20.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Remove photo", modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}

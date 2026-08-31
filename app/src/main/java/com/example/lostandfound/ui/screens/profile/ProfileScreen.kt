/**
 * Header: Renders the Profile screen — a read-only-leaning summary of the signed-in user's photo and email.
 * Also offers editable display name and phone number (entered as a country code + local number), plus a Sign Out action.
 * Backed by ProfileViewModel; deeper editing controls (photo, password, preferences) live in Settings instead.
 */

package com.example.lostandfound.ui.screens.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.lostandfound.data.AuthRepositoryProvider
import com.example.lostandfound.ui.components.PhoneNumberField
import com.example.lostandfound.ui.theme.brandedTopAppBarColors
import com.example.lostandfound.util.splitInternationalPhoneNumber

/** Read-only-leaning summary of the signed-in user's info (photo, name, email) and Sign Out.
 *  Editable profile controls (photo upload, password change) now live in Settings. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onSignOut: () -> Unit,
    viewModel: ProfileViewModel = viewModel()
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                colors = brandedTopAppBarColors(),
                title = { Text("Profile") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        val currentProfile = profile
        if (currentProfile == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        var nameInput by remember(currentProfile.displayName) { mutableStateOf(currentProfile.displayName) }
        val initialPhoneSplit = remember(currentProfile.phoneNumber) {
            splitInternationalPhoneNumber(currentProfile.phoneNumber)
        }
        var phoneCountryCode by remember(currentProfile.phoneNumber) { mutableStateOf(initialPhoneSplit.first) }
        var phoneLocalNumber by remember(currentProfile.phoneNumber) { mutableStateOf(initialPhoneSplit.second) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (currentProfile.photoUrl != null) {
                AsyncImage(
                    model = currentProfile.photoUrl,
                    contentDescription = "Profile photo",
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                )
            } else {
                Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = null,
                    modifier = Modifier.size(96.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(text = currentProfile.email, style = MaterialTheme.typography.bodyMedium)

            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                label = { Text("Display name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { viewModel.saveName(nameInput) },
                enabled = !viewModel.isSaving && nameInput.isNotBlank() && nameInput != currentProfile.displayName,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save")
            }

            viewModel.saveError?.let { message ->
                Text(text = message, color = MaterialTheme.colorScheme.error)
            }

            HorizontalDivider()

            PhoneNumberField(
                dialCode = phoneCountryCode,
                onDialCodeChange = { phoneCountryCode = it },
                localNumber = phoneLocalNumber,
                onLocalNumberChange = { phoneLocalNumber = it },
                label = "Phone number (optional)",
                showClearButton = true,
                enabled = !viewModel.isSavingPhone,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { viewModel.savePhoneNumber(phoneCountryCode, phoneLocalNumber) },
                enabled = !viewModel.isSavingPhone,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Phone Number")
            }

            viewModel.savePhoneError?.let { message ->
                Text(text = message, color = MaterialTheme.colorScheme.error)
            }

            HorizontalDivider()

            OutlinedButton(
                onClick = {
                    AuthRepositoryProvider.repository.signOut()
                    onSignOut()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Text(text = "Sign Out", modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

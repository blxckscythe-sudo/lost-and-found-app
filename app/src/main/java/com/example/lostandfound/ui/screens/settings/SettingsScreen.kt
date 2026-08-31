/**
 * Header: Renders the Settings screen — the central hub for account/privacy/support controls.
 * Organized into Profile Settings, General, Appearance, Notifications, Privacy & Security, Account, and Support & About sections.
 * Backed by SettingsViewModel; links out to Blocked Users, Report a Problem, and the static info screens.
 */

package com.example.lostandfound.ui.screens.settings

import android.app.Application
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.lostandfound.BuildConfig
import com.example.lostandfound.R
import com.example.lostandfound.data.AuthRepositoryProvider
import com.example.lostandfound.ui.theme.ThemeMode
import com.example.lostandfound.ui.theme.brandedTopAppBarColors
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import kotlinx.coroutines.launch

/** Central hub for all account/privacy/support controls, reached from the drawer. Organized
 *  into the sections a typical Settings screen has: Profile Settings, General, Appearance,
 *  Notifications, Privacy & Security, Account, Support & About. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onBlockedUsersClick: () -> Unit,
    onHelpClick: () -> Unit,
    onReportProblemClick: () -> Unit,
    onTermsClick: () -> Unit,
    onPrivacyPolicyClick: () -> Unit,
    onCommunityGuidelinesClick: () -> Unit,
    onSignedOut: () -> Unit,
    viewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModelFactory(LocalContext.current.applicationContext as Application)
    )
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                colors = brandedTopAppBarColors(),
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.padding(top = 16.dp)) {
                SectionHeader("Profile Settings")

                val currentProfile = profile
                var nameInput by remember(currentProfile?.displayName) {
                    mutableStateOf(currentProfile?.displayName ?: "")
                }
                var showPasswordDialog by remember { mutableStateOf(false) }

                val photoPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.GetContent()
                ) { uri -> uri?.let(viewModel::uploadProfilePhoto) }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (currentProfile?.photoUrl != null) {
                        AsyncImage(
                            model = currentProfile.photoUrl,
                            contentDescription = "Profile photo",
                            modifier = Modifier.size(88.dp).clip(CircleShape)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = null,
                            modifier = Modifier.size(88.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = { photoPickerLauncher.launch("image/*") },
                        enabled = !viewModel.isUploadingPhoto
                    ) {
                        if (viewModel.isUploadingPhoto) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp))
                        } else {
                            Text("Change photo")
                        }
                    }
                    viewModel.photoError?.let {
                        Text(text = it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Display name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                )
                Button(
                    onClick = { viewModel.saveName(nameInput) },
                    enabled = !viewModel.isSavingName && nameInput.isNotBlank() &&
                        nameInput != currentProfile?.displayName,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                ) {
                    Text("Save")
                }
                viewModel.nameSaveError?.let {
                    Text(text = it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                if (viewModel.isPasswordAccount) {
                    OutlinedButton(
                        onClick = { showPasswordDialog = true },
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                    ) {
                        Text("Change Password")
                    }
                } else {
                    Text(
                        text = "Not available for Google sign-in accounts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }

                if (showPasswordDialog) {
                    ChangePasswordDialog(
                        viewModel = viewModel,
                        onDismiss = { showPasswordDialog = false }
                    )
                }
            }

            HorizontalDivider()

            Column {
                SectionHeader("General")

                val radiusKm = profile?.searchRadiusKm ?: 10
                val useMetric = profile?.useMetricUnits ?: true
                var radiusSliderValue by remember(radiusKm) { mutableStateOf(radiusKm.toFloat()) }

                val unitLabel = if (useMetric) "km" else "mi"
                val displayRadius = if (useMetric) radiusSliderValue.toInt() else (radiusSliderValue * 0.621371f).toInt()
                Text(
                    text = "Default search radius: $displayRadius $unitLabel",
                    style = MaterialTheme.typography.bodyMedium
                )
                Slider(
                    value = radiusSliderValue,
                    onValueChange = { radiusSliderValue = it },
                    onValueChangeFinished = { viewModel.updateSearchRadius(radiusSliderValue.toInt()) },
                    valueRange = 1f..50f,
                    steps = 48
                )
                Text(
                    text = "Not yet used for real distance filtering — reports only store text " +
                        "locations. Saved for future use.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "Units",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(top = 12.dp)
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = useMetric,
                        onClick = { viewModel.updateUseMetricUnits(true) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) { Text("Kilometers") }
                    SegmentedButton(
                        selected = !useMetric,
                        onClick = { viewModel.updateUseMetricUnits(false) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) { Text("Miles") }
                }

                OutlinedButton(
                    onClick = viewModel::clearCache,
                    enabled = !viewModel.isClearingCache,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                ) {
                    Text("Clear Cache")
                }
                viewModel.clearCacheMessage?.let {
                    Text(text = it, style = MaterialTheme.typography.bodySmall)
                }
            }

            HorizontalDivider()

            Column {
                SectionHeader("Appearance")
                val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = themeMode == mode,
                            onClick = { viewModel.onThemeModeChange(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = ThemeMode.entries.size)
                        ) {
                            Text(
                                when (mode) {
                                    ThemeMode.Light -> "Light"
                                    ThemeMode.Dark -> "Dark"
                                    ThemeMode.System -> "System"
                                }
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            Column {
                SectionHeader("Notifications")
                Text(
                    text = "Notification delivery coming soon — these just save your preference for now.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                NotificationToggleRow(
                    label = "New match alerts",
                    checked = profile?.notifyNewMatches ?: true,
                    onCheckedChange = { viewModel.updateProfileField("notifyNewMatches", it) }
                )
                NotificationToggleRow(
                    label = "Messages",
                    checked = profile?.notifyMessages ?: true,
                    onCheckedChange = { viewModel.updateProfileField("notifyMessages", it) }
                )
                NotificationToggleRow(
                    label = "Item status updates",
                    checked = profile?.notifyItemStatusUpdates ?: true,
                    onCheckedChange = { viewModel.updateProfileField("notifyItemStatusUpdates", it) }
                )
                NotificationToggleRow(
                    label = "Push notifications",
                    checked = profile?.notifyPushEnabled ?: true,
                    onCheckedChange = { viewModel.updateProfileField("notifyPushEnabled", it) }
                )
                NotificationToggleRow(
                    label = "Email notifications",
                    checked = profile?.notifyEmailEnabled ?: true,
                    onCheckedChange = { viewModel.updateProfileField("notifyEmailEnabled", it) }
                )
                NotificationToggleRow(
                    label = "Notification sound/vibration",
                    checked = profile?.notifySoundVibration ?: true,
                    onCheckedChange = { viewModel.updateProfileField("notifySoundVibration", it) }
                )
            }

            HorizontalDivider()

            Column {
                SectionHeader("Privacy & Security")

                Surface(onClick = onBlockedUsersClick, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Block, contentDescription = null)
                        Text(text = "Blocked Users", modifier = Modifier.weight(1f))
                        Icon(Icons.Default.ChevronRight, contentDescription = null)
                    }
                }

                NotificationToggleRow(
                    label = "Public profile (show my name on reports)",
                    checked = profile?.isProfilePublic ?: true,
                    onCheckedChange = { viewModel.updateProfileField("isProfilePublic", it) }
                )
                Text(
                    text = "When off, new or edited reports show \"Anonymous reporter\" instead " +
                        "of your name. Doesn't change reports already posted.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "Data & Privacy",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                )

                val context = LocalContext.current
                var exportError by remember { mutableStateOf<String?>(null) }
                OutlinedButton(
                    onClick = {
                        viewModel.exportMyData(
                            onReady = { uri ->
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share your data"))
                            },
                            onError = { exportError = it }
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Download my data", modifier = Modifier.padding(start = 8.dp))
                }
                exportError?.let {
                    Text(text = it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                OutlinedButton(
                    onClick = viewModel::startDeleteAccount,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Delete my account", modifier = Modifier.padding(start = 8.dp))
                }

                if (viewModel.deleteAccountStep != SettingsViewModel.DeleteAccountStep.Idle) {
                    DeleteAccountDialog(viewModel = viewModel, onAccountDeleted = onSignedOut)
                }
            }

            HorizontalDivider()

            Column {
                SectionHeader("Account")

                SettingsNavRow(
                    icon = Icons.Default.Edit,
                    label = "Edit Profile",
                    onClick = { coroutineScope.launch { scrollState.animateScrollTo(0) } }
                )
                SettingsNavRow(
                    icon = Icons.AutoMirrored.Filled.Logout,
                    label = "Log Out",
                    onClick = {
                        AuthRepositoryProvider.repository.signOut()
                        onSignedOut()
                    }
                )
            }

            HorizontalDivider()

            Column {
                SectionHeader("Support & About")

                SettingsNavRow(icon = Icons.AutoMirrored.Filled.HelpOutline, label = "Help / FAQ", onClick = onHelpClick)
                SettingsNavRow(icon = Icons.Default.ReportProblem, label = "Report a Problem", onClick = onReportProblemClick)
                SettingsNavRow(icon = Icons.AutoMirrored.Filled.Article, label = "Terms of Service", onClick = onTermsClick)
                SettingsNavRow(icon = Icons.Default.PrivacyTip, label = "Privacy Policy", onClick = onPrivacyPolicyClick)
                SettingsNavRow(icon = Icons.Default.Groups, label = "Community Guidelines", onClick = onCommunityGuidelinesClick)

                Text(
                    text = "Version ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp, bottom = 24.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingsNavRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null)
            Text(text = label, modifier = Modifier.weight(1f))
            Icon(Icons.Default.ChevronRight, contentDescription = null)
        }
    }
}

/** Confirms permanent account deletion, reauthenticating first (password prompt, or a Google
 *  sign-in round trip for Google accounts) since Firebase requires a "recent" sign-in for it. */
@Composable
private fun DeleteAccountDialog(viewModel: SettingsViewModel, onAccountDeleted: () -> Unit) {
    val context = LocalContext.current
    val webClientId = stringResource(R.string.default_web_client_id)
    val googleSignInClient = remember {
        val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(webClientId)
            .requestEmail()
            .build()
        GoogleSignIn.getClient(context, options)
    }
    val googleReauthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { activityResult ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(activityResult.data)
        try {
            val account = task.getResult(ApiException::class.java)
            val idToken = account.idToken
            if (idToken != null) {
                viewModel.confirmDeleteAccountWithGoogle(idToken, onDone = onAccountDeleted)
            }
        } catch (e: ApiException) {
            // Reauth cancelled/failed — leave the dialog open so they can retry.
        }
    }

    val isBusy = viewModel.deleteAccountStep != SettingsViewModel.DeleteAccountStep.Confirming
    var password by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isBusy) viewModel.cancelDeleteAccount() },
        title = { Text("Delete your account?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "This permanently deletes your account, reports, and claims. This can't be undone."
                )
                if (isBusy) {
                    CircularProgressIndicator()
                } else if (viewModel.isPasswordAccount) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Current password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedButton(
                        onClick = { googleReauthLauncher.launch(googleSignInClient.signInIntent) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Continue with Google to confirm")
                    }
                }
                viewModel.deleteAccountError?.let {
                    Text(text = it, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            if (viewModel.isPasswordAccount) {
                TextButton(
                    onClick = { viewModel.confirmDeleteAccountWithPassword(password, onDone = onAccountDeleted) },
                    enabled = !isBusy && password.isNotBlank()
                ) {
                    Text("Delete")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = viewModel::cancelDeleteAccount, enabled = !isBusy) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun NotificationToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

/** Current + new password fields for an email/password account, reauthenticating with the
 *  current password before applying the change. */
@Composable
private fun ChangePasswordDialog(viewModel: SettingsViewModel, onDismiss: () -> Unit) {
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change Password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = currentPassword,
                    onValueChange = { currentPassword = it },
                    label = { Text("Current password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !viewModel.isChangingPassword
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text("New password (min. 6 characters)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !viewModel.isChangingPassword
                )
                viewModel.passwordChangeError?.let {
                    Text(text = it, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { viewModel.changePassword(currentPassword, newPassword, onSuccess = onDismiss) },
                enabled = !viewModel.isChangingPassword && currentPassword.isNotBlank() && newPassword.length >= 6
            ) {
                Text("Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !viewModel.isChangingPassword) { Text("Cancel") }
        }
    )
}

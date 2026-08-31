/**
 * Header: Renders the full Item Detail screen — photos, metadata, and map pin.
 * Shows a "Mark Resolved" action and incoming claims list (with a Message button per claim) for the reporter, or a claim/message/report/block menu for everyone else.
 * Backed by ItemDetailViewModel; gates claim submission behind RegistrationRequiredDialog for guest sessions.
 */

package com.example.lostandfound.ui.screens.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lostandfound.model.Claim
import com.example.lostandfound.model.ClaimStatus
import com.example.lostandfound.model.ReportReason
import com.example.lostandfound.ui.components.ClaimStatusLabel
import com.example.lostandfound.ui.components.PhotoGallery
import com.example.lostandfound.ui.components.RegistrationRequiredDialog
import com.example.lostandfound.ui.components.ResolvedBadge
import com.example.lostandfound.ui.components.StatusChip
import com.example.lostandfound.ui.components.isFullyRegistered
import com.example.lostandfound.ui.components.map.ReadOnlySingleMap
import com.example.lostandfound.ui.theme.brandedTopAppBarColors
import com.example.lostandfound.util.formatDateTimeForDisplay
import com.google.android.gms.maps.model.LatLng

/**
 * Full item detail view: photos, metadata, and the reporter's map pin if set. Shows a "Mark
 * Resolved" action and incoming claims to the reporter, or a claim/report/block menu to
 * everyone else — gating registration-required actions (claiming) behind [RegistrationRequiredDialog].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemDetailScreen(
    itemId: String,
    onBack: () -> Unit,
    onEditClick: (String) -> Unit = {},
    onRegisterRequiredNavigate: () -> Unit = {},
    onMessageClick: (String) -> Unit = {},
    viewModel: ItemDetailViewModel = viewModel(factory = ItemDetailViewModelFactory(itemId))
) {
    val item by viewModel.item.collectAsStateWithLifecycle()
    val claims by viewModel.claims.collectAsStateWithLifecycle()
    var showClaimDialog by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showBlockDialog by remember { mutableStateOf(false) }
    var showRegistrationDialog by remember { mutableStateOf(false) }

    val currentItemForMenu = item
    val isOwnReportForMenu = currentItemForMenu != null &&
        currentItemForMenu.reporterUid.isNotBlank() &&
        currentItemForMenu.reporterUid == viewModel.currentUserUid
    val isSignedInForMenu = viewModel.currentUserUid != null

    Scaffold(
        topBar = {
            TopAppBar(
                colors = brandedTopAppBarColors(),
                title = { Text("Item Details") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (currentItemForMenu != null && (isOwnReportForMenu || isSignedInForMenu)) {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More options")
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            if (isOwnReportForMenu) {
                                DropdownMenuItem(
                                    text = { Text("Edit") },
                                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        onEditClick(itemId)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete") },
                                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        showDeleteDialog = true
                                    }
                                )
                            } else if (isSignedInForMenu) {
                                DropdownMenuItem(
                                    text = { Text("Report") },
                                    leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        showReportDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Block User") },
                                    leadingIcon = { Icon(Icons.Default.Block, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        showBlockDialog = true
                                    }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        val currentItem = item
        if (currentItem == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("This item could not be found.")
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PhotoGallery(photoUrls = currentItem.photoUrls)

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusChip(isLost = currentItem.isLost)
                if (currentItem.isResolved) {
                    ResolvedBadge()
                }
            }

            Text(text = currentItem.title, style = MaterialTheme.typography.headlineSmall)

            Text(
                text = currentItem.location.ifBlank { "Unknown location" },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val itemLat = currentItem.latitude
            val itemLng = currentItem.longitude
            if (itemLat != null && itemLng != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                ) {
                    ReadOnlySingleMap(
                        position = LatLng(itemLat, itemLng),
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Text(
                text = currentItem.category.name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            formatDateTimeForDisplay(currentItem.date, currentItem.time)?.let { formatted ->
                Text(
                    text = (if (currentItem.isLost) "Lost on " else "Found on ") + formatted,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (currentItem.isLost && currentItem.reward.isNotBlank()) {
                Text(
                    text = "Reward: ${currentItem.reward}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (currentItem.isLost && currentItem.contactPhone.isNotBlank()) {
                Text(
                    text = "Contact: ${currentItem.contactPhone}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider()

            Text(
                text = currentItem.description.ifBlank { "No description provided." },
                style = MaterialTheme.typography.bodyLarge
            )

            if (currentItem.reporterName.isNotBlank()) {
                Text(
                    text = "Reported by: ${currentItem.reporterName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val isOwnReport = currentItem.reporterUid.isNotBlank() &&
                currentItem.reporterUid == viewModel.currentUserUid
            if (isOwnReport && !currentItem.isResolved) {
                Button(
                    onClick = { viewModel.markResolved() },
                    enabled = !viewModel.isMarkingResolved,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (viewModel.isMarkingResolved) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                    } else {
                        Text("Mark as Resolved")
                    }
                }
            }

            if (!isOwnReport) {
                val myClaim = claims.find { it.claimantUid == viewModel.currentUserUid }
                if (myClaim != null) {
                    // A claim already exists for this user on this item — a conversation was
                    // created automatically when it was submitted, so let them jump straight in.
                    Button(
                        onClick = { onMessageClick(myClaim.id) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "  Message ${currentItem.reporterName.ifBlank { "reporter" }}"
                        )
                    }
                } else {
                    // Visible to anyone browsing (no auth needed to view), but submitting a claim
                    // is one of the actions that needs a real account, not just a guest session.
                    OutlinedButton(
                        onClick = {
                            if (isFullyRegistered(viewModel.currentUser)) {
                                showClaimDialog = true
                            } else {
                                showRegistrationDialog = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (currentItem.isLost) "I found this" else "This is mine")
                    }
                }
            }

            if (isOwnReport && claims.isNotEmpty()) {
                HorizontalDivider()
                Text(text = "Claims", style = MaterialTheme.typography.titleMedium)
                claims.forEach { claim ->
                    ClaimRow(
                        claim = claim,
                        onApprove = { viewModel.approveClaim(claim.id) },
                        onDecline = { viewModel.declineClaim(claim.id) },
                        onMessageClick = { onMessageClick(claim.id) }
                    )
                }
            }
        }
    }

    if (showClaimDialog) {
        val currentItem = item
        var message by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showClaimDialog = false },
            title = {
                Text(if (currentItem?.isLost == true) "Describe what you found" else "Describe why it's yours")
            },
            text = {
                Column {
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        placeholder = {
                            Text(
                                if (currentItem?.isLost == true) {
                                    "Details about when/where you found it"
                                } else {
                                    "Describe how you know this is yours"
                                }
                            )
                        },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !viewModel.isSubmittingClaim
                    )
                    viewModel.claimError?.let {
                        Text(text = it, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.submitClaim(message) { showClaimDialog = false }
                    },
                    enabled = !viewModel.isSubmittingClaim && message.isNotBlank()
                ) {
                    Text("Submit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClaimDialog = false }, enabled = !viewModel.isSubmittingClaim) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete this report?") },
            text = {
                Column {
                    Text("Are you sure you want to delete this report? This can't be undone.")
                    viewModel.deleteError?.let {
                        Text(text = it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.deleteItem(onBack) },
                    enabled = !viewModel.isDeleting
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }, enabled = !viewModel.isDeleting) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showReportDialog) {
        var reason by remember { mutableStateOf(ReportReason.Spam) }
        var reasonMenuExpanded by remember { mutableStateOf(false) }
        var details by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Report this item") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column {
                        Text(text = "Reason", style = MaterialTheme.typography.labelLarge)
                        Box {
                            OutlinedButton(onClick = { reasonMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                                Text(reason.name, modifier = Modifier.weight(1f))
                            }
                            DropdownMenu(expanded = reasonMenuExpanded, onDismissRequest = { reasonMenuExpanded = false }) {
                                ReportReason.entries.forEach { entry ->
                                    DropdownMenuItem(
                                        text = { Text(entry.name) },
                                        onClick = {
                                            reason = entry
                                            reasonMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it },
                        label = { Text("Details (optional)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !viewModel.isSubmittingReport
                    )
                    viewModel.reportError?.let {
                        Text(text = it, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.submitReport(reason, details) { showReportDialog = false }
                    },
                    enabled = !viewModel.isSubmittingReport
                ) {
                    Text("Submit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }, enabled = !viewModel.isSubmittingReport) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showBlockDialog) {
        AlertDialog(
            onDismissRequest = { showBlockDialog = false },
            title = { Text("Block this user?") },
            text = {
                Column {
                    Text("You won't see items from this reporter on Home anymore. You can unblock them later from Profile.")
                    viewModel.blockError?.let {
                        Text(text = it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.blockReporter(onBack) },
                    enabled = !viewModel.isBlocking
                ) {
                    Text("Block")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBlockDialog = false }, enabled = !viewModel.isBlocking) {
                    Text("Cancel")
                }
            }
        )
    }

    RegistrationRequiredDialog(
        show = showRegistrationDialog,
        onDismiss = { showRegistrationDialog = false },
        onRegisterClick = {
            showRegistrationDialog = false
            onRegisterRequiredNavigate()
        }
    )
}

/** One claim in the reporter's "Claims" list — name, message, and status, with Approve/Decline
 *  actions while [ClaimStatus.Pending], or the claimant's contact email once approved. */
@Composable
private fun ClaimRow(
    claim: Claim,
    onApprove: () -> Unit,
    onDecline: () -> Unit,
    onMessageClick: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = claim.claimantName, style = MaterialTheme.typography.titleSmall)
                ClaimStatusLabel(status = claim.status)
            }
            Text(text = claim.message, style = MaterialTheme.typography.bodyMedium)

            if (claim.status == ClaimStatus.Approved) {
                Text(
                    text = "Contact: ${claim.claimantEmail}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (claim.status == ClaimStatus.Pending) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onApprove) { Text("Approve") }
                    OutlinedButton(onClick = onDecline) { Text("Decline") }
                }
            }

            OutlinedButton(onClick = onMessageClick) {
                Icon(
                    Icons.AutoMirrored.Filled.Send,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Text("  Message ${claim.claimantName.ifBlank { "claimant" }}")
            }
        }
    }
}

/**
 * Header: Renders the Home screen — search/filter/sort controls over a real-time item list, plus a FAB to add a report.
 * Shows one-time location/notification permission-rationale prompts and hosts the hamburger-triggered navigation drawer.
 * Backed by HomeViewModel; the app's landing screen once a session (including guests) exists.
 */

package com.example.lostandfound.ui.screens.home

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lostandfound.data.AuthRepositoryProvider
import com.example.lostandfound.model.ItemCategory
import com.example.lostandfound.ui.components.FoundStatusIcon
import com.example.lostandfound.ui.components.ItemRow
import com.example.lostandfound.ui.components.LostStatusIcon
import com.example.lostandfound.ui.components.NavigationDrawerContent
import com.example.lostandfound.ui.components.RegistrationRequiredDialog
import com.example.lostandfound.ui.components.ResolvedStatusIcon
import com.example.lostandfound.ui.components.isFullyRegistered
import com.example.lostandfound.ui.theme.brandedTopAppBarColors
import com.example.lostandfound.util.LocationPermissionPrompt
import com.example.lostandfound.util.NotificationPermissionPrompt
import kotlinx.coroutines.launch

/**
 * Home: search + filter + sort controls over a real-time item list, plus a FAB to add a new
 * report. Tapping a row opens Item Detail. Primary navigation (Profile, Settings, My Reports,
 * My Claims, Blocked Users, Help, Log Out) is reached via the hamburger-triggered side drawer.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onAddItemClick: () -> Unit,
    onItemClick: (String) -> Unit,
    onProfileClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onMyReportsClick: () -> Unit,
    onMyClaimsClick: () -> Unit,
    onMessagesClick: () -> Unit,
    onBlockedUsersClick: () -> Unit,
    onHelpClick: () -> Unit,
    onRegisterRequiredNavigate: () -> Unit = {},
    onSignedOut: () -> Unit,
    viewModel: HomeViewModel = viewModel()
) {
    val items by viewModel.filteredItems.collectAsStateWithLifecycle()
    val hasAnyItems by viewModel.hasAnyItems.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val statusFilter by viewModel.statusFilter.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val showResolved by viewModel.showResolved.collectAsStateWithLifecycle()
    val categoryFilter by viewModel.categoryFilter.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val itemDistancesKm by viewModel.itemDistancesKm.collectAsStateWithLifecycle()
    val hasUnreadMessages by viewModel.hasUnreadMessages.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val drawerScope = rememberCoroutineScope()
    var showRegistrationDialog by remember { mutableStateOf(false) }

    // Registration-required destinations (My Reports/My Claims/Profile) go through this gate
    // instead of navigating directly when the current session is a guest or fully signed out.
    fun requireRegistration(onAllowed: () -> Unit) {
        if (isFullyRegistered(currentUser)) onAllowed() else showRegistrationDialog = true
    }

    val context = LocalContext.current
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var showLocationRationale by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results -> hasLocationPermission = results.values.any { it } }

    // Ask once, ever — not on every visit to Home — and only if not already granted.
    LaunchedEffect(Unit) {
        if (!hasLocationPermission && !LocationPermissionPrompt.hasPrompted(context)) {
            showLocationRationale = true
        }
    }

    if (showLocationRationale) {
        AlertDialog(
            onDismissRequest = {
                showLocationRationale = false
                LocationPermissionPrompt.markPrompted(context)
            },
            title = { Text("Allow location access?") },
            text = {
                Text(
                    "Lost & Found can use your approximate location for future nearby-item " +
                        "features. This is optional — everything works fine without it."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showLocationRationale = false
                    LocationPermissionPrompt.markPrompted(context)
                    locationPermissionLauncher.launch(
                        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                    )
                }) { Text("Continue") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showLocationRationale = false
                    LocationPermissionPrompt.markPrompted(context)
                }) { Text("Not now") }
            }
        )
    }

    // POST_NOTIFICATIONS is a runtime permission only from Android 13 (API 33) on — earlier
    // versions grant it automatically, so there's nothing to ask for and the token can be
    // registered right away.
    var hasNotificationPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var showNotificationRationale by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> hasNotificationPermission = granted }

    LaunchedEffect(hasNotificationPermission) {
        if (hasNotificationPermission) {
            viewModel.registerFcmToken()
        } else if (!NotificationPermissionPrompt.hasPrompted(context)) {
            showNotificationRationale = true
        }
    }

    if (showNotificationRationale) {
        AlertDialog(
            onDismissRequest = {
                showNotificationRationale = false
                NotificationPermissionPrompt.markPrompted(context)
            },
            title = { Text("Allow notifications?") },
            text = {
                Text(
                    "Lost & Found can let you know when someone claims your item, or when a " +
                        "claim you submitted is approved or declined."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showNotificationRationale = false
                    NotificationPermissionPrompt.markPrompted(context)
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }) { Text("Continue") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showNotificationRationale = false
                    NotificationPermissionPrompt.markPrompted(context)
                }) { Text("Not now") }
            }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            NavigationDrawerContent(
                profile = profile,
                onProfileClick = {
                    drawerScope.launch { drawerState.close() }
                    requireRegistration(onProfileClick)
                },
                onSettingsClick = {
                    drawerScope.launch { drawerState.close() }
                    onSettingsClick()
                },
                onMyReportsClick = {
                    drawerScope.launch { drawerState.close() }
                    requireRegistration(onMyReportsClick)
                },
                onMyClaimsClick = {
                    drawerScope.launch { drawerState.close() }
                    requireRegistration(onMyClaimsClick)
                },
                onMessagesClick = {
                    drawerScope.launch { drawerState.close() }
                    requireRegistration(onMessagesClick)
                },
                hasUnreadMessages = hasUnreadMessages,
                onBlockedUsersClick = {
                    drawerScope.launch { drawerState.close() }
                    onBlockedUsersClick()
                },
                onHelpClick = {
                    drawerScope.launch { drawerState.close() }
                    onHelpClick()
                },
                onLogOutClick = {
                    drawerScope.launch { drawerState.close() }
                    AuthRepositoryProvider.repository.signOut()
                    onSignedOut()
                }
            )
        }
    ) {
    Scaffold(
        modifier = Modifier.fillMaxHeight(),
        topBar = {
            TopAppBar(
                colors = brandedTopAppBarColors(),
                title = { Text("Lost & Found") },
                actions = {
                    IconButton(onClick = { requireRegistration(onMyReportsClick) }) {
                        Icon(Icons.AutoMirrored.Filled.Assignment, contentDescription = "My Reports")
                    }
                    IconButton(onClick = { requireRegistration(onMyClaimsClick) }) {
                        Icon(Icons.AutoMirrored.Filled.FactCheck, contentDescription = "My Claims")
                    }
                    IconButton(onClick = { drawerScope.launch { drawerState.open() } }) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddItemClick) {
                Icon(Icons.Default.Add, contentDescription = "Add item")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = viewModel::onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                placeholder = { Text("Search title, description, location") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true
            )

            FilterAndSortRow(
                statusFilter = statusFilter,
                onStatusFilterChange = viewModel::onStatusFilterChange,
                showResolved = showResolved,
                onShowResolvedChange = viewModel::onShowResolvedChange,
                categoryFilter = categoryFilter,
                onCategoryFilterChange = viewModel::onCategoryFilterChange,
                sortOrder = sortOrder,
                onSortOrderChange = viewModel::onSortOrderChange
            )

            if (hasLocationPermission) {
                LocationAccessNotice()
            }

            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (hasAnyItems) {
                            "No items match your search"
                        } else {
                            "No items yet. Tap + to report a lost or found item."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = 4.dp,
                        bottom = innerPadding.calculateBottomPadding() + 8.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(items, key = { it.id }) { item ->
                        ItemRow(
                            item = item,
                            onClick = { onItemClick(item.id) },
                            distanceKm = itemDistancesKm[item.id]
                        )
                    }
                }
            }
        }
    }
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

/**
 * Small, low-emphasis notice shown once location permission is granted, pointing at "Nearest
 * first" sorting now that real device-location-based distance sorting is available. Items
 * without map-picker coordinates (older reports, or a typed-only location) still sort after
 * ones with coordinates, alphabetically — see [HomeViewModel]'s `applySort`.
 */
@Composable
private fun LocationAccessNotice(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Location access is on — try \"Nearest first\" in the sort menu to see " +
                    "items closest to you.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

/** Status/category filter chips plus the sort dropdown, stacked above the item list. */
@Composable
private fun FilterAndSortRow(
    statusFilter: StatusFilter,
    onStatusFilterChange: (StatusFilter) -> Unit,
    showResolved: Boolean,
    onShowResolvedChange: (Boolean) -> Unit,
    categoryFilter: ItemCategory?,
    onCategoryFilterChange: (ItemCategory?) -> Unit,
    sortOrder: SortOrder,
    onSortOrderChange: (SortOrder) -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            StatusFilter.entries.forEach { filter ->
                val icon = when (filter) {
                    StatusFilter.Lost -> LostStatusIcon
                    StatusFilter.Found -> FoundStatusIcon
                    StatusFilter.All -> null
                }
                FilterChip(
                    selected = statusFilter == filter,
                    onClick = { onStatusFilterChange(filter) },
                    label = { Text(filter.name) },
                    leadingIcon = icon?.let { { Icon(it, contentDescription = null, modifier = Modifier.size(16.dp)) } }
                )
            }
            FilterChip(
                selected = showResolved,
                onClick = { onShowResolvedChange(!showResolved) },
                label = { Text("Show Resolved") },
                leadingIcon = { Icon(ResolvedStatusIcon, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
                .horizontalScroll(rememberScrollState())
        ) {
            FilterChip(
                selected = categoryFilter == null,
                onClick = { onCategoryFilterChange(null) },
                label = { Text("All Categories") }
            )
            ItemCategory.entries.forEach { category ->
                FilterChip(
                    selected = categoryFilter == category,
                    onClick = { onCategoryFilterChange(category) },
                    label = { Text(category.name) }
                )
            }
        }

        var sortMenuExpanded by remember { mutableStateOf(false) }
        Box(modifier = Modifier.padding(top = 4.dp)) {
            TextButton(onClick = { sortMenuExpanded = true }) {
                Text(sortOrder.label)
                Icon(Icons.Default.ArrowDropDown, contentDescription = "Sort options")
            }
            DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                SortOrder.entries.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.label) },
                        onClick = {
                            onSortOrderChange(option)
                            sortMenuExpanded = false
                        }
                    )
                }
            }
        }
    }
}

/**
 * Header: Backs HomeScreen — combines the live item list with search/status/category filters and sort order into filteredItems.
 * Owns device-location fetching for "Nearest first" sorting, FCM token registration, and the unread-messages flag for the drawer's badge.
 * The central ViewModel for the app's main list screen, composing ItemRepository, UserRepository, and ConversationRepository.
 */

package com.example.lostandfound.ui.screens.home

import android.location.Location
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lostandfound.data.AuthRepository
import com.example.lostandfound.data.AuthRepositoryProvider
import com.example.lostandfound.data.ConversationRepository
import com.example.lostandfound.data.ConversationRepositoryProvider
import com.example.lostandfound.data.DeviceLocationProvider
import com.example.lostandfound.data.DeviceLocationProviderProvider
import com.example.lostandfound.data.FcmTokenProvider
import com.example.lostandfound.data.FcmTokenProviderProvider
import com.example.lostandfound.data.ItemRepository
import com.example.lostandfound.data.ItemRepositoryProvider
import com.example.lostandfound.data.UserRepository
import com.example.lostandfound.data.UserRepositoryProvider
import com.example.lostandfound.model.AppUser
import com.example.lostandfound.model.Item
import com.example.lostandfound.model.ItemCategory
import com.example.lostandfound.model.UserProfile
import com.example.lostandfound.util.haversineDistanceKm
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private data class HomeFilters(
    val query: String,
    val status: StatusFilter,
    val sort: SortOrder,
    val showResolved: Boolean,
    val category: ItemCategory?
)

/**
 * Backs [HomeScreen]: combines the live item list with search/status/category filters and sort
 * order into [filteredItems], and owns the device-location fetch behind "Nearest first" sorting
 * plus registering this device's FCM token for push notifications.
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val repository: ItemRepository = ItemRepositoryProvider.repository,
    private val authRepository: AuthRepository = AuthRepositoryProvider.repository,
    private val userRepository: UserRepository = UserRepositoryProvider.repository,
    private val deviceLocationProvider: DeviceLocationProvider = DeviceLocationProviderProvider.provider,
    private val fcmTokenProvider: FcmTokenProvider = FcmTokenProviderProvider.provider,
    private val conversationRepository: ConversationRepository = ConversationRepositoryProvider.repository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _statusFilter = MutableStateFlow(StatusFilter.All)
    val statusFilter: StateFlow<StatusFilter> = _statusFilter

    private val _sortOrder = MutableStateFlow(SortOrder.NewestFirst)
    val sortOrder: StateFlow<SortOrder> = _sortOrder

    private val _showResolved = MutableStateFlow(false)
    val showResolved: StateFlow<Boolean> = _showResolved

    /** Null means "all categories". */
    private val _categoryFilter = MutableStateFlow<ItemCategory?>(null)
    val categoryFilter: StateFlow<ItemCategory?> = _categoryFilter

    /** True if there are items at all, before search/filter are applied — distinguishes the
     *  "no items yet" empty state from the "no items match your search" one. */
    val hasAnyItems: StateFlow<Boolean> = repository.items
        .combine(_searchQuery) { items, _ -> items.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val filtersFlow = combine(
        _searchQuery,
        _statusFilter,
        _sortOrder,
        _showResolved,
        _categoryFilter
    ) { query, status, sort, showResolved, category ->
        HomeFilters(query, status, sort, showResolved, category)
    }

    /** Exposed so the drawer can gate registration-required destinations (My Reports/My
     *  Claims/Profile) — a guest (anonymous) session is non-null here but not fully registered. */
    val currentUser: StateFlow<AppUser?> = authRepository.currentUser

    /** The signed-in user's own profile — powers the navigation drawer header (photo + name). */
    val profile: StateFlow<UserProfile?> = authRepository.currentUser
        .flatMapLatest { user ->
            if (user == null) flowOf(null) else userRepository.observeProfile(user.uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** True if any of the current user's conversations has a message they haven't opened yet —
     *  powers the unread dot on the drawer's Messages entry. */
    val hasUnreadMessages: StateFlow<Boolean> = authRepository.currentUser
        .flatMapLatest { user ->
            if (user == null) {
                flowOf(false)
            } else {
                conversationRepository.observeConversationsForUser(user.uid)
                    .map { conversations -> conversations.any { it.isUnreadFor(user.uid) } }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    /** Reporters the current user has blocked — their items are excluded from Home below. */
    private val blockedUidsFlow: StateFlow<List<String>> = profile
        .map { it?.blockedUids ?: emptyList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Null until "Nearest first" is selected at least once (fetched lazily, not on every
     *  Home load) or if permission/a fix isn't available — [applySort] degrades gracefully to
     *  an alphabetical order in that case, same as [SortOrder.LocationAZ]. */
    private val _lastKnownLocation = MutableStateFlow<Location?>(null)

    val filteredItems: StateFlow<List<Item>> = combine(
        repository.items,
        filtersFlow,
        blockedUidsFlow,
        _lastKnownLocation
    ) { items, filters, blockedUids, location ->
        items
            .filter { item ->
                matchesQuery(item, filters.query) &&
                    matchesStatus(item, filters.status) &&
                    (filters.showResolved || !item.isResolved) &&
                    (filters.category == null || item.category == filters.category) &&
                    !blockedUids.contains(item.reporterUid)
            }
            .let { list -> applySort(list, filters.sort, location) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Distance (km) from the device's last known location to each coordinate-having item,
     *  keyed by item id — only populated while "Nearest first" is the active sort and a device
     *  fix is available, so Home can show "X km away" on each row. Empty otherwise. */
    val itemDistancesKm: StateFlow<Map<String, Double>> = combine(
        repository.items,
        _sortOrder,
        _lastKnownLocation
    ) { items, sort, location ->
        if (sort != SortOrder.NearestFirst || location == null) {
            emptyMap()
        } else {
            items.mapNotNull { item ->
                val lat = item.latitude
                val lon = item.longitude
                if (lat == null || lon == null) {
                    null
                } else {
                    item.id to haversineDistanceKm(location.latitude, location.longitude, lat, lon)
                }
            }.toMap()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onStatusFilterChange(filter: StatusFilter) {
        _statusFilter.value = filter
    }

    fun onSortOrderChange(order: SortOrder) {
        _sortOrder.value = order
        // Fetched lazily — only once "Nearest first" is actually picked, not on every Home load.
        if (order == SortOrder.NearestFirst && _lastKnownLocation.value == null) {
            viewModelScope.launch {
                _lastKnownLocation.value = deviceLocationProvider.getLastKnownLocation()
            }
        }
    }

    fun onShowResolvedChange(show: Boolean) {
        _showResolved.value = show
    }

    /** Fetches this device's current FCM token and stores it on the signed-in user's profile,
     *  so Cloud Functions can push claim notifications to it. Called by Home once notification
     *  permission is confirmed granted (already granted pre-Android-13, or just accepted via the
     *  rationale dialog) — safe to call repeatedly, e.g. on every Home load, since it's a cheap
     *  no-op write when the token hasn't changed. */
    fun registerFcmToken() {
        viewModelScope.launch {
            val uid = authRepository.currentUser.value?.uid ?: return@launch
            val token = fcmTokenProvider.getToken() ?: return@launch
            runCatching { userRepository.updateFcmToken(uid, token) }
        }
    }

    fun onCategoryFilterChange(category: ItemCategory?) {
        _categoryFilter.value = category
    }

    private fun matchesQuery(item: Item, query: String): Boolean {
        if (query.isBlank()) return true
        return item.title.contains(query, ignoreCase = true) ||
            item.description.contains(query, ignoreCase = true) ||
            item.location.contains(query, ignoreCase = true)
    }

    private fun matchesStatus(item: Item, status: StatusFilter): Boolean = when (status) {
        StatusFilter.All -> true
        StatusFilter.Lost -> item.isLost
        StatusFilter.Found -> !item.isLost
    }

    private fun applySort(items: List<Item>, sort: SortOrder, location: Location?): List<Item> = when (sort) {
        SortOrder.NewestFirst -> items.sortedByDescending { it.createdAt }
        SortOrder.OldestFirst -> items.sortedBy { it.createdAt }
        // Free-text fallback for items with no map-picker coordinates (older reports, or users
        // who only typed a location) — also NearestFirst's own fallback when no device fix is
        // available, so the sort is never broken/dead, just less precise.
        SortOrder.LocationAZ -> items.sortedBy { it.location.lowercase() }
        SortOrder.NearestFirst -> if (location == null) {
            items.sortedBy { it.location.lowercase() }
        } else {
            items.sortedWith(
                compareBy<Item> { it.latitude == null || it.longitude == null }
                    .thenBy { item ->
                        val lat = item.latitude
                        val lon = item.longitude
                        if (lat != null && lon != null) {
                            haversineDistanceKm(location.latitude, location.longitude, lat, lon)
                        } else {
                            Double.MAX_VALUE
                        }
                    }
                    .thenBy { it.location.lowercase() }
            )
        }
    }
}

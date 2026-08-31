@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.lostandfound.ui.screens.home

import app.cash.turbine.test
import com.example.lostandfound.model.AppUser
import com.example.lostandfound.model.Item
import com.example.lostandfound.model.ItemCategory
import com.example.lostandfound.model.UserProfile
import com.example.lostandfound.testutil.FakeAuthRepository
import com.example.lostandfound.testutil.FakeConversationRepository
import com.example.lostandfound.testutil.FakeDeviceLocationProvider
import com.example.lostandfound.testutil.FakeFcmTokenProvider
import com.example.lostandfound.testutil.FakeItemRepository
import com.example.lostandfound.testutil.FakeUserRepository
import com.example.lostandfound.testutil.MainDispatcherRule
import com.example.lostandfound.testutil.fakeLocation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Covers [HomeViewModel]'s search/status/category/blocked filtering, all four sort orders
 *  (including distance-based "Nearest first"), and FCM token registration. */
class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val user = AppUser(uid = "me", displayName = "Me", email = "me@x.com", photoUrl = null)

    private fun item(
        id: String,
        title: String = "Item $id",
        location: String = "Loc $id",
        isLost: Boolean = true,
        isResolved: Boolean = false,
        category: ItemCategory = ItemCategory.Other,
        reporterUid: String = "someone",
        createdAt: Long = 0L,
        lat: Double? = null,
        lon: Double? = null
    ) = Item(
        id = id, title = title, description = "", isLost = isLost, location = location,
        isResolved = isResolved, category = category, reporterUid = reporterUid,
        createdAt = createdAt, latitude = lat, longitude = lon
    )

    /** [HomeViewModel.filteredItems] / [HomeViewModel.itemDistancesKm] are `stateIn(..,
     *  WhileSubscribed(5000), ..)` — their `.value` only reflects reality while something is
     *  actively collecting them, so every test keeps a background collector alive for the
     *  duration of the test (auto-cancelled by [TestScope.backgroundScope] at the end). */
    private fun TestScope.buildViewModel(
        items: List<Item>,
        profile: UserProfile? = UserProfile(uid = "me"),
        location: android.location.Location? = null
    ): HomeViewModel {
        val itemRepo = FakeItemRepository(items)
        val authRepo = FakeAuthRepository(user)
        val userRepo = FakeUserRepository(profile?.let { mapOf("me" to it) } ?: emptyMap())
        val locationProvider = FakeDeviceLocationProvider(location)
        val viewModel = HomeViewModel(
            itemRepo, authRepo, userRepo, locationProvider,
            conversationRepository = FakeConversationRepository()
        )
        backgroundScope.launch { viewModel.filteredItems.collect {} }
        backgroundScope.launch { viewModel.itemDistancesKm.collect {} }
        return viewModel
    }

    @Test
    fun `search query matches title, description, or location case-insensitively`() = runTest {
        val viewModel = buildViewModel(
            listOf(
                item("1", title = "Blue Backpack"),
                item("2", title = "Red Wallet", location = "backpack aisle"),
                item("3", title = "Green Hat")
            )
        )

        viewModel.onSearchQueryChange("backpack")
        advanceUntilIdle()

        val results = viewModel.filteredItems.value
        assertEquals(setOf("1", "2"), results.map { it.id }.toSet())
    }

    @Test
    fun `status filter narrows to lost or found`() = runTest {
        val viewModel = buildViewModel(
            listOf(item("1", isLost = true), item("2", isLost = false))
        )

        viewModel.onStatusFilterChange(StatusFilter.Found)
        advanceUntilIdle()

        assertEquals(listOf("2"), viewModel.filteredItems.value.map { it.id })
    }

    @Test
    fun `resolved items are hidden unless showResolved is enabled`() = runTest {
        val viewModel = buildViewModel(
            listOf(item("1", isResolved = false), item("2", isResolved = true))
        )
        advanceUntilIdle()
        assertEquals(listOf("1"), viewModel.filteredItems.value.map { it.id })

        viewModel.onShowResolvedChange(true)
        advanceUntilIdle()

        assertEquals(setOf("1", "2"), viewModel.filteredItems.value.map { it.id }.toSet())
    }

    @Test
    fun `category filter narrows to matching category`() = runTest {
        val viewModel = buildViewModel(
            listOf(
                item("1", category = ItemCategory.Electronics),
                item("2", category = ItemCategory.Keys)
            )
        )

        viewModel.onCategoryFilterChange(ItemCategory.Keys)
        advanceUntilIdle()

        assertEquals(listOf("2"), viewModel.filteredItems.value.map { it.id })
    }

    @Test
    fun `items from blocked reporters are excluded`() = runTest {
        val viewModel = buildViewModel(
            items = listOf(item("1", reporterUid = "blockedUser"), item("2", reporterUid = "niceUser")),
            profile = UserProfile(uid = "me", blockedUids = listOf("blockedUser"))
        )
        advanceUntilIdle()

        assertEquals(listOf("2"), viewModel.filteredItems.value.map { it.id })
    }

    @Test
    fun `newest first sorts by createdAt descending`() = runTest {
        val viewModel = buildViewModel(
            listOf(item("1", createdAt = 100), item("2", createdAt = 300), item("3", createdAt = 200))
        )

        viewModel.onSortOrderChange(SortOrder.NewestFirst)
        advanceUntilIdle()

        assertEquals(listOf("2", "3", "1"), viewModel.filteredItems.value.map { it.id })
    }

    @Test
    fun `location A-Z sorts alphabetically by location text`() = runTest {
        val viewModel = buildViewModel(
            listOf(item("1", location = "Zebra Hall"), item("2", location = "Apple Wing"))
        )

        viewModel.onSortOrderChange(SortOrder.LocationAZ)
        advanceUntilIdle()

        assertEquals(listOf("2", "1"), viewModel.filteredItems.value.map { it.id })
    }

    @Test
    fun `nearest first without a device fix falls back to alphabetical`() = runTest {
        val viewModel = buildViewModel(
            items = listOf(item("1", location = "Zebra Hall", lat = 1.0, lon = 1.0), item("2", location = "Apple Wing")),
            location = null
        )

        viewModel.onSortOrderChange(SortOrder.NearestFirst)
        advanceUntilIdle()

        assertEquals(listOf("2", "1"), viewModel.filteredItems.value.map { it.id })
        assertTrue(viewModel.itemDistancesKm.value.isEmpty())
    }

    @Test
    fun `nearest first sorts coordinate items by real distance, then no-coordinate items alphabetically after`() = runTest {
        // Device at (0,0). "far" is ~1.5deg away, "near" is ~0.1deg away, "noCoords" has no pin.
        val viewModel = buildViewModel(
            items = listOf(
                item("far", location = "Far Place", lat = 1.5, lon = 0.0),
                item("near", location = "Near Place", lat = 0.1, lon = 0.0),
                item("noCoordsB", location = "Zzz Street"),
                item("noCoordsA", location = "Aaa Street")
            ),
            location = fakeLocation(0.0, 0.0)
        )

        viewModel.onSortOrderChange(SortOrder.NearestFirst)
        advanceUntilIdle()

        assertEquals(
            listOf("near", "far", "noCoordsA", "noCoordsB"),
            viewModel.filteredItems.value.map { it.id }
        )
    }

    @Test
    fun `itemDistancesKm is populated only while nearest first is active and a fix exists`() = runTest {
        val viewModel = buildViewModel(
            items = listOf(item("1", lat = 0.1, lon = 0.0)),
            location = fakeLocation(0.0, 0.0)
        )

        viewModel.itemDistancesKm.test {
            assertEquals(emptyMap<String, Double>(), awaitItem())

            viewModel.onSortOrderChange(SortOrder.NearestFirst)
            advanceUntilIdle()

            val distances = awaitItem()
            assertEquals(1, distances.size)
            assertTrue(distances["1"]!! > 0.0)

            viewModel.onSortOrderChange(SortOrder.NewestFirst)
            assertEquals(emptyMap<String, Double>(), awaitItem())
        }
    }

    @Test
    fun `registerFcmToken stores the device token on the signed-in user's profile`() = runTest {
        val userRepo = FakeUserRepository(mapOf("me" to UserProfile(uid = "me")))
        val viewModel = HomeViewModel(
            repository = FakeItemRepository(),
            authRepository = FakeAuthRepository(user),
            userRepository = userRepo,
            deviceLocationProvider = FakeDeviceLocationProvider(),
            fcmTokenProvider = FakeFcmTokenProvider("token-123"),
            conversationRepository = FakeConversationRepository()
        )

        viewModel.registerFcmToken()
        advanceUntilIdle()

        assertEquals("token-123", userRepo.getProfileOnce("me")?.fcmToken)
    }

    @Test
    fun `registerFcmToken with no signed-in user is a no-op`() = runTest {
        val userRepo = FakeUserRepository()
        val viewModel = HomeViewModel(
            repository = FakeItemRepository(),
            authRepository = FakeAuthRepository(initialUser = null),
            userRepository = userRepo,
            deviceLocationProvider = FakeDeviceLocationProvider(),
            fcmTokenProvider = FakeFcmTokenProvider("token-123"),
            conversationRepository = FakeConversationRepository()
        )

        viewModel.registerFcmToken()
        advanceUntilIdle()

        assertEquals(null, userRepo.getProfileOnce("me"))
    }

    @Test
    fun `registerFcmToken when the token fetch fails is a no-op`() = runTest {
        val userRepo = FakeUserRepository(mapOf("me" to UserProfile(uid = "me")))
        val viewModel = HomeViewModel(
            repository = FakeItemRepository(),
            authRepository = FakeAuthRepository(user),
            userRepository = userRepo,
            deviceLocationProvider = FakeDeviceLocationProvider(),
            fcmTokenProvider = FakeFcmTokenProvider(null),
            conversationRepository = FakeConversationRepository()
        )

        viewModel.registerFcmToken()
        advanceUntilIdle()

        assertEquals(null, userRepo.getProfileOnce("me")?.fcmToken)
    }
}

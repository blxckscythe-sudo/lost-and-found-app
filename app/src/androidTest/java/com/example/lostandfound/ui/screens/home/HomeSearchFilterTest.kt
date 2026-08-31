package com.example.lostandfound.ui.screens.home

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lostandfound.model.AppUser
import com.example.lostandfound.model.Item
import com.example.lostandfound.testutil.FakeAuthRepository
import com.example.lostandfound.testutil.FakeConversationRepository
import com.example.lostandfound.testutil.FakeDeviceLocationProvider
import com.example.lostandfound.testutil.FakeItemRepository
import com.example.lostandfound.testutil.FakeUserRepository
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Covers Home's search box actually narrowing the visible item list through the real
 *  [HomeScreen] UI. */
@RunWith(AndroidJUnit4::class)
class HomeSearchFilterTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val user = AppUser(uid = "me", displayName = "Me", email = "me@x.com", photoUrl = null)

    @Test
    fun searchingNarrowsTheVisibleItemsToMatchingOnes() {
        val items = FakeItemRepository(
            listOf(
                Item(id = "1", title = "Blue Backpack", reporterUid = "other"),
                Item(id = "2", title = "Red Wallet", reporterUid = "other"),
                Item(id = "3", title = "Green Hat", reporterUid = "other")
            )
        )
        val viewModel = HomeViewModel(
            repository = items,
            authRepository = FakeAuthRepository(user),
            userRepository = FakeUserRepository(),
            deviceLocationProvider = FakeDeviceLocationProvider(),
            conversationRepository = FakeConversationRepository()
        )

        composeTestRule.setContent { HomeScreenTestHost(viewModel) }

        composeTestRule.onNodeWithText("Blue Backpack").assertExists()
        composeTestRule.onNodeWithText("Red Wallet").assertExists()
        composeTestRule.onNodeWithText("Green Hat").assertExists()

        composeTestRule.onNodeWithText("Search title, description, location").performTextInput("wallet")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Red Wallet").assertExists()
        composeTestRule.onNodeWithText("Blue Backpack").assertDoesNotExist()
        composeTestRule.onNodeWithText("Green Hat").assertDoesNotExist()
    }

    @Test
    fun searchingForSomethingThatMatchesNothingShowsNoResults() {
        val items = FakeItemRepository(listOf(Item(id = "1", title = "Blue Backpack", reporterUid = "other")))
        val viewModel = HomeViewModel(
            repository = items,
            authRepository = FakeAuthRepository(user),
            userRepository = FakeUserRepository(),
            deviceLocationProvider = FakeDeviceLocationProvider(),
            conversationRepository = FakeConversationRepository()
        )

        composeTestRule.setContent { HomeScreenTestHost(viewModel) }

        composeTestRule.onNodeWithText("Search title, description, location").performTextInput("nonexistent item xyz")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Blue Backpack").assertDoesNotExist()
    }
}

/** Wires [HomeScreen] with a given [viewModel] and no-op callbacks for the nav actions this
 *  test doesn't exercise. */
@androidx.compose.runtime.Composable
private fun HomeScreenTestHost(viewModel: HomeViewModel) {
    HomeScreen(
        onAddItemClick = {},
        onItemClick = {},
        onProfileClick = {},
        onSettingsClick = {},
        onMyReportsClick = {},
        onMyClaimsClick = {},
        onMessagesClick = {},
        onBlockedUsersClick = {},
        onHelpClick = {},
        onSignedOut = {},
        viewModel = viewModel
    )
}

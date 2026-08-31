package com.example.lostandfound.ui.screens.detail

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lostandfound.model.AppUser
import com.example.lostandfound.model.Item
import com.example.lostandfound.testutil.FakeAuthRepository
import com.example.lostandfound.testutil.FakeClaimRepository
import com.example.lostandfound.testutil.FakeConversationRepository
import com.example.lostandfound.testutil.FakeItemRepository
import com.example.lostandfound.testutil.FakeNetworkStatusRepository
import com.example.lostandfound.testutil.FakeReportRepository
import com.example.lostandfound.testutil.FakeUserRepository
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Covers the report owner marking their own item resolved through the real
 *  [ItemDetailScreen] UI. */
@RunWith(AndroidJUnit4::class)
class MarkResolvedFlowTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val owner = AppUser(uid = "owner", displayName = "Owner", email = "o@x.com", photoUrl = null)

    @Test
    fun ownerMarkingTheirItemResolvedUpdatesTheRepositoryAndTheUi() {
        val items = FakeItemRepository(listOf(Item(id = "item1", title = "Lost Wallet", reporterUid = "owner")))
        val viewModel = ItemDetailViewModel(
            itemId = "item1",
            repository = items,
            authRepository = FakeAuthRepository(owner),
            userRepository = FakeUserRepository(),
            claimRepository = FakeClaimRepository(),
            conversationRepository = FakeConversationRepository(),
            reportRepository = FakeReportRepository(),
            networkStatusRepository = FakeNetworkStatusRepository(online = true)
        )

        composeTestRule.setContent {
            ItemDetailScreen(itemId = "item1", onBack = {}, viewModel = viewModel)
        }

        composeTestRule.onNodeWithText("Mark as Resolved").assertExists()
        composeTestRule.onNodeWithText("Mark as Resolved").performClick()
        composeTestRule.waitForIdle()

        assertTrue(items.getItem("item1")!!.isResolved)
        composeTestRule.onNodeWithText("Mark as Resolved").assertDoesNotExist()
    }
}

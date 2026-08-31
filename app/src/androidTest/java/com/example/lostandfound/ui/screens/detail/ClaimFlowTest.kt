package com.example.lostandfound.ui.screens.detail

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lostandfound.model.AppUser
import com.example.lostandfound.model.Claim
import com.example.lostandfound.model.ClaimStatus
import com.example.lostandfound.model.Item
import com.example.lostandfound.testutil.FakeAuthRepository
import com.example.lostandfound.testutil.FakeClaimRepository
import com.example.lostandfound.testutil.FakeConversationRepository
import com.example.lostandfound.testutil.FakeItemRepository
import com.example.lostandfound.testutil.FakeNetworkStatusRepository
import com.example.lostandfound.testutil.FakeReportRepository
import com.example.lostandfound.testutil.FakeUserRepository
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Covers a non-owner submitting a claim and the owner approving it, through the real
 *  [ItemDetailScreen] UI (two separate sessions on the same item, as they would be in practice). */
@RunWith(AndroidJUnit4::class)
class ClaimFlowTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val owner = AppUser(uid = "owner", displayName = "Owner", email = "o@x.com", photoUrl = null)
    private val claimant = AppUser(uid = "claimant", displayName = "Claimant", email = "c@x.com", photoUrl = null)

    @Test
    fun nonOwnerCanSubmitAClaim() {
        val items = FakeItemRepository(listOf(Item(id = "item1", title = "Lost Wallet", isLost = true, reporterUid = "owner")))
        val claims = FakeClaimRepository()
        val viewModel = ItemDetailViewModel(
            itemId = "item1",
            repository = items,
            authRepository = FakeAuthRepository(claimant),
            userRepository = FakeUserRepository(),
            claimRepository = claims,
            conversationRepository = FakeConversationRepository(),
            reportRepository = FakeReportRepository(),
            networkStatusRepository = FakeNetworkStatusRepository(online = true)
        )

        composeTestRule.setContent {
            ItemDetailScreen(itemId = "item1", onBack = {}, viewModel = viewModel)
        }

        composeTestRule.onNodeWithText("I found this").performClick()
        composeTestRule.onNodeWithText("Details about when/where you found it").performTextInput("Found it near the fountain")
        composeTestRule.onNodeWithText("Submit").performClick()
        composeTestRule.waitForIdle()

        val submitted = claims.claimsValue.singleOrNull()
        assertEquals("claimant", submitted?.claimantUid)
        assertEquals(ClaimStatus.Pending, submitted?.status)
    }

    @Test
    fun ownerCanApproveAPendingClaim() {
        val items = FakeItemRepository(listOf(Item(id = "item1", title = "Lost Wallet", reporterUid = "owner")))
        val claims = FakeClaimRepository(
            listOf(Claim(id = "claim1", itemId = "item1", claimantUid = "claimant", claimantName = "Claimant", message = "It's mine", status = ClaimStatus.Pending))
        )
        val viewModel = ItemDetailViewModel(
            itemId = "item1",
            repository = items,
            authRepository = FakeAuthRepository(owner),
            userRepository = FakeUserRepository(),
            claimRepository = claims,
            conversationRepository = FakeConversationRepository(),
            reportRepository = FakeReportRepository(),
            networkStatusRepository = FakeNetworkStatusRepository(online = true)
        )

        composeTestRule.setContent {
            ItemDetailScreen(itemId = "item1", onBack = {}, viewModel = viewModel)
        }

        composeTestRule.onNodeWithText("Claimant").assertExists()
        composeTestRule.onNodeWithText("Approve").performClick()
        composeTestRule.waitForIdle()

        assertEquals(ClaimStatus.Approved, claims.claimsValue.single().status)
        composeTestRule.onNodeWithText("APPROVED").assertExists()
    }
}

@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.lostandfound.ui.screens.detail

import com.example.lostandfound.model.AppUser
import com.example.lostandfound.model.Claim
import com.example.lostandfound.model.ClaimStatus
import com.example.lostandfound.model.Item
import com.example.lostandfound.model.ReportReason
import com.example.lostandfound.testutil.FakeAuthRepository
import com.example.lostandfound.testutil.FakeClaimRepository
import com.example.lostandfound.testutil.FakeConversationRepository
import com.example.lostandfound.testutil.FakeItemRepository
import com.example.lostandfound.testutil.FakeNetworkStatusRepository
import com.example.lostandfound.testutil.FakeReportRepository
import com.example.lostandfound.testutil.FakeUserRepository
import com.example.lostandfound.testutil.MainDispatcherRule
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Covers [ItemDetailViewModel]'s resolve/claim/report/block/delete actions, including their
 *  offline (queued-write) paths. */
class ItemDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val claimant = AppUser(uid = "claimant", displayName = "Claimant", email = "c@x.com", photoUrl = null)

    private class Fixture(
        val itemRepo: FakeItemRepository = FakeItemRepository(listOf(Item(id = "item1", title = "Lost Wallet", reporterUid = "owner"))),
        val authRepo: FakeAuthRepository = FakeAuthRepository(),
        val userRepo: FakeUserRepository = FakeUserRepository(),
        val claimRepo: FakeClaimRepository = FakeClaimRepository(),
        val conversationRepo: FakeConversationRepository = FakeConversationRepository(),
        val reportRepo: FakeReportRepository = FakeReportRepository(),
        val networkRepo: FakeNetworkStatusRepository = FakeNetworkStatusRepository(online = true)
    ) {
        fun TestScope.build(): ItemDetailViewModel {
            val viewModel = ItemDetailViewModel(
                itemId = "item1",
                repository = itemRepo,
                authRepository = authRepo,
                userRepository = userRepo,
                claimRepository = claimRepo,
                conversationRepository = conversationRepo,
                reportRepository = reportRepo,
                networkStatusRepository = networkRepo
            )
            backgroundScope.launch { viewModel.item.collect {} }
            backgroundScope.launch { viewModel.claims.collect {} }
            return viewModel
        }
    }

    @Test
    fun `markResolved flips item resolved flag when online`() = runTest {
        val fixture = Fixture()
        val viewModel = with(fixture) { build() }

        viewModel.markResolved()
        advanceUntilIdle()

        assertFalse(viewModel.isMarkingResolved)
        assertTrue(fixture.itemRepo.getItem("item1")!!.isResolved)
    }

    @Test
    fun `markResolved while offline still applies immediately via queued write`() = runTest {
        val fixture = Fixture(networkRepo = FakeNetworkStatusRepository(online = false))
        val viewModel = with(fixture) { build() }

        viewModel.markResolved()
        advanceUntilIdle()

        assertTrue(fixture.itemRepo.getItem("item1")!!.isResolved)
    }

    @Test
    fun `submitClaim with blank message is a no-op`() = runTest {
        val fixture = Fixture(authRepo = FakeAuthRepository(claimant))
        val viewModel = with(fixture) { build() }

        var submitted = false
        viewModel.submitClaim("   ") { submitted = true }
        advanceUntilIdle()

        assertFalse(submitted)
        assertTrue(fixture.claimRepo.claimsValue.isEmpty())
    }

    @Test
    fun `submitClaim with no signed-in user is a no-op`() = runTest {
        val fixture = Fixture(authRepo = FakeAuthRepository(initialUser = null))
        val viewModel = with(fixture) { build() }

        var submitted = false
        viewModel.submitClaim("please return this") { submitted = true }
        advanceUntilIdle()

        assertFalse(submitted)
    }

    @Test
    fun `submitClaim success records claim under the current user`() = runTest {
        val fixture = Fixture(authRepo = FakeAuthRepository(claimant))
        val viewModel = with(fixture) { build() }

        var submitted = false
        viewModel.submitClaim("this is mine") { submitted = true }
        advanceUntilIdle()

        assertTrue(submitted)
        assertFalse(viewModel.isSubmittingClaim)
        assertNull(viewModel.claimError)
        assertEquals(1, fixture.claimRepo.claimsValue.size)
        assertEquals("claimant", fixture.claimRepo.claimsValue.single().claimantUid)
    }

    @Test
    fun `submitClaim success creates a conversation between claimant and reporter`() = runTest {
        val fixture = Fixture(authRepo = FakeAuthRepository(claimant))
        val viewModel = with(fixture) { build() }

        viewModel.submitClaim("this is mine") {}
        advanceUntilIdle()

        val conversation = fixture.conversationRepo.conversationsValue.single()
        assertEquals("claimant", conversation.claimantUid)
        assertEquals("owner", conversation.reporterUid)
        assertEquals("item1", conversation.itemId)
    }

    @Test
    fun `submitClaim failure surfaces an error message`() = runTest {
        val fixture = Fixture(authRepo = FakeAuthRepository(claimant))
        fixture.claimRepo.submitClaimError = Exception("network down")
        val viewModel = with(fixture) { build() }

        viewModel.submitClaim("this is mine") {}
        advanceUntilIdle()

        assertEquals("network down", viewModel.claimError)
        assertFalse(viewModel.isSubmittingClaim)
    }

    @Test
    fun `approveClaim updates the claim status to Approved`() = runTest {
        val fixture = Fixture(
            claimRepo = FakeClaimRepository(listOf(Claim(id = "claim1", itemId = "item1", status = ClaimStatus.Pending)))
        )
        val viewModel = with(fixture) { build() }

        viewModel.approveClaim("claim1")
        advanceUntilIdle()

        assertEquals(ClaimStatus.Approved, fixture.claimRepo.claimsValue.single().status)
    }

    @Test
    fun `declineClaim updates the claim status to Declined`() = runTest {
        val fixture = Fixture(
            claimRepo = FakeClaimRepository(listOf(Claim(id = "claim1", itemId = "item1", status = ClaimStatus.Pending)))
        )
        val viewModel = with(fixture) { build() }

        viewModel.declineClaim("claim1")
        advanceUntilIdle()

        assertEquals(ClaimStatus.Declined, fixture.claimRepo.claimsValue.single().status)
    }

    @Test
    fun `deleteItem success removes the item and invokes onDeleted`() = runTest {
        val fixture = Fixture()
        val viewModel = with(fixture) { build() }

        var deleted = false
        viewModel.deleteItem { deleted = true }
        advanceUntilIdle()

        assertTrue(deleted)
        assertNull(fixture.itemRepo.getItem("item1"))
    }

    @Test
    fun `submitReport files against the item's reporter`() = runTest {
        val fixture = Fixture(authRepo = FakeAuthRepository(claimant))
        val viewModel = with(fixture) { build() }

        var submitted = false
        viewModel.submitReport(ReportReason.Scam, "scammer") { submitted = true }
        advanceUntilIdle()

        assertTrue(submitted)
        val report = fixture.reportRepo.submittedReports.single()
        assertEquals("owner", report.reportedUid)
        assertEquals("claimant", report.reportingUid)
    }

    @Test
    fun `blockReporter with no signed-in user is a no-op`() = runTest {
        val fixture = Fixture(authRepo = FakeAuthRepository(initialUser = null))
        val viewModel = with(fixture) { build() }

        var blocked = false
        viewModel.blockReporter { blocked = true }
        advanceUntilIdle()

        assertFalse(blocked)
    }

    @Test
    fun `blockReporter adds the reporter to the current user's block list`() = runTest {
        val fixture = Fixture(authRepo = FakeAuthRepository(claimant))
        val viewModel = with(fixture) { build() }

        var blocked = false
        viewModel.blockReporter { blocked = true }
        advanceUntilIdle()

        assertTrue(blocked)
        assertTrue(fixture.userRepo.getProfileOnce("claimant")!!.blockedUids.contains("owner"))
    }
}

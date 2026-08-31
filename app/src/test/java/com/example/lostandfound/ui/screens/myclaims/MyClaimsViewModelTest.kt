@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.lostandfound.ui.screens.myclaims

import com.example.lostandfound.model.AppUser
import com.example.lostandfound.model.Claim
import com.example.lostandfound.model.Item
import com.example.lostandfound.testutil.FakeAuthRepository
import com.example.lostandfound.testutil.FakeClaimRepository
import com.example.lostandfound.testutil.FakeItemRepository
import com.example.lostandfound.testutil.MainDispatcherRule
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Covers [MyClaimsViewModel]'s per-user filtering and its item-title join. */
class MyClaimsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val user = AppUser(uid = "me", displayName = "Me", email = "me@x.com", photoUrl = null)

    @Test
    fun `only claims submitted by the current user are included, joined with item titles`() = runTest {
        val claims = FakeClaimRepository(
            listOf(
                Claim(id = "c1", itemId = "item1", claimantUid = "me"),
                Claim(id = "c2", itemId = "item2", claimantUid = "someone-else")
            )
        )
        val items = FakeItemRepository(listOf(Item(id = "item1", title = "Lost Wallet")))
        val viewModel = MyClaimsViewModel(claims, items, FakeAuthRepository(user))
        backgroundScope.launch { viewModel.myClaims.collect {} }
        advanceUntilIdle()

        val rows = viewModel.myClaims.value
        assertEquals(1, rows.size)
        assertEquals("c1", rows.single().claim.id)
        assertEquals("Lost Wallet", rows.single().itemTitle)
    }

    @Test
    fun `claim against a since-deleted item falls back to a placeholder title`() = runTest {
        val claims = FakeClaimRepository(listOf(Claim(id = "c1", itemId = "missing-item", claimantUid = "me")))
        val items = FakeItemRepository(emptyList())
        val viewModel = MyClaimsViewModel(claims, items, FakeAuthRepository(user))
        backgroundScope.launch { viewModel.myClaims.collect {} }
        advanceUntilIdle()

        assertEquals("Unknown item", viewModel.myClaims.value.single().itemTitle)
    }

    @Test
    fun `no signed-in user yields an empty list`() = runTest {
        val claims = FakeClaimRepository(listOf(Claim(id = "c1", itemId = "item1", claimantUid = "me")))
        val items = FakeItemRepository(emptyList())
        val viewModel = MyClaimsViewModel(claims, items, FakeAuthRepository(initialUser = null))
        backgroundScope.launch { viewModel.myClaims.collect {} }
        advanceUntilIdle()

        assertEquals(emptyList<Any>(), viewModel.myClaims.value)
    }
}

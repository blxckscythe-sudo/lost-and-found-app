@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.lostandfound.ui.screens.profile

import com.example.lostandfound.model.AppUser
import com.example.lostandfound.model.UserProfile
import com.example.lostandfound.testutil.FakeAuthRepository
import com.example.lostandfound.testutil.FakeNetworkStatusRepository
import com.example.lostandfound.testutil.FakeUserRepository
import com.example.lostandfound.testutil.MainDispatcherRule
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

/** Covers [ProfileViewModel]'s profile self-heal and display-name save, online and offline. */
class ProfileViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val user = AppUser(uid = "uid1", displayName = "Old Name", email = "a@b.com", photoUrl = null)

    @Test
    fun `init self-heals a missing profile document`() = runTest {
        val users = FakeUserRepository()
        ProfileViewModel(FakeAuthRepository(user), users, FakeNetworkStatusRepository())
        advanceUntilIdle()

        assertEquals(1, users.ensureProfileExistsCallCount)
    }

    @Test
    fun `saveName with blank name is a no-op`() = runTest {
        val users = FakeUserRepository(mapOf("uid1" to UserProfile(uid = "uid1", displayName = "Old Name")))
        val viewModel = ProfileViewModel(FakeAuthRepository(user), users, FakeNetworkStatusRepository())

        viewModel.saveName("   ")
        advanceUntilIdle()

        assertFalse(viewModel.isSaving)
        assertEquals(0, users.updateDisplayNameCalls.size)
    }

    @Test
    fun `saveName with no signed-in user is a no-op`() = runTest {
        val users = FakeUserRepository()
        val viewModel = ProfileViewModel(FakeAuthRepository(initialUser = null), users, FakeNetworkStatusRepository())

        viewModel.saveName("New Name")
        advanceUntilIdle()

        assertEquals(0, users.updateDisplayNameCalls.size)
    }

    @Test
    fun `saveName while online updates the display name and clears saving flag`() = runTest {
        val users = FakeUserRepository(mapOf("uid1" to UserProfile(uid = "uid1", displayName = "Old Name")))
        val auth = FakeAuthRepository(user)
        val viewModel = ProfileViewModel(auth, users, FakeNetworkStatusRepository(online = true))

        viewModel.saveName("New Name")
        advanceUntilIdle()

        assertFalse(viewModel.isSaving)
        assertNull(viewModel.saveError)
        assertEquals(listOf("uid1" to "New Name"), users.updateDisplayNameCalls)
        assertEquals(listOf("New Name"), auth.updateAuthDisplayNameCalls)
    }

    @Test
    fun `saveName while offline still queues the write`() = runTest {
        val users = FakeUserRepository(mapOf("uid1" to UserProfile(uid = "uid1", displayName = "Old Name")))
        val viewModel = ProfileViewModel(FakeAuthRepository(user), users, FakeNetworkStatusRepository(online = false))

        viewModel.saveName("New Name")
        advanceUntilIdle()

        assertEquals(listOf("uid1" to "New Name"), users.updateDisplayNameCalls)
    }

    @Test
    fun `saveName trims surrounding whitespace`() = runTest {
        val users = FakeUserRepository(mapOf("uid1" to UserProfile(uid = "uid1")))
        val viewModel = ProfileViewModel(FakeAuthRepository(user), users, FakeNetworkStatusRepository(online = true))

        viewModel.saveName("  Padded Name  ")
        advanceUntilIdle()

        assertEquals("Padded Name", users.updateDisplayNameCalls.single().second)
    }
}

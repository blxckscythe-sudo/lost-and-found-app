@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.lostandfound.ui.screens.auth

import android.content.Context
import com.example.lostandfound.model.AppUser
import com.example.lostandfound.model.UserProfile
import com.example.lostandfound.testutil.FakeAuthRepository
import com.example.lostandfound.testutil.FakeUserRepository
import com.example.lostandfound.testutil.MainDispatcherRule
import io.mockk.mockk
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Covers [SignInViewModel]'s Google sign-in flow, including the one-time phone prompt and
 *  anonymous-session linking. */
class SignInViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val context: Context = mockk(relaxed = true)
    private val testUser = AppUser(uid = "uid1", displayName = "Ada", email = "a@b.com", photoUrl = null)

    @Test
    fun `google sign-in success with no phone number queues phone prompt`() = runTest {
        val auth = FakeAuthRepository().apply { googleSignInResult = Result.success(testUser) }
        val users = FakeUserRepository(mapOf("uid1" to UserProfile(uid = "uid1", phoneNumber = "")))
        val viewModel = SignInViewModel(auth, users)

        var completed = false
        viewModel.signInWithGoogle("token", context) { completed = true }
        advanceUntilIdle()

        assertTrue(completed)
        assertEquals("uid1", viewModel.pendingPhonePromptUid)
    }

    @Test
    fun `google sign-in success with existing phone number does not prompt`() = runTest {
        val auth = FakeAuthRepository().apply { googleSignInResult = Result.success(testUser) }
        val users = FakeUserRepository(mapOf("uid1" to UserProfile(uid = "uid1", phoneNumber = "555-1234")))
        val viewModel = SignInViewModel(auth, users)

        viewModel.signInWithGoogle("token", context) {}
        advanceUntilIdle()

        assertNull(viewModel.pendingPhonePromptUid)
    }

    @Test
    fun `google sign-in failure surfaces error and does not complete`() = runTest {
        val auth = FakeAuthRepository().apply {
            googleSignInResult = Result.failure(Exception("network error"))
        }
        val viewModel = SignInViewModel(auth, FakeUserRepository())

        var completed = false
        viewModel.signInWithGoogle("token", context) { completed = true }
        advanceUntilIdle()

        assertFalse(completed)
        assertEquals("network error", viewModel.errorMessage)
        assertFalse(viewModel.isLoading)
    }

    @Test
    fun `dismissPhonePrompt clears pending uid`() = runTest {
        val auth = FakeAuthRepository().apply { googleSignInResult = Result.success(testUser) }
        val users = FakeUserRepository(mapOf("uid1" to UserProfile(uid = "uid1", phoneNumber = "")))
        val viewModel = SignInViewModel(auth, users)
        viewModel.signInWithGoogle("token", context) {}
        advanceUntilIdle()
        assertEquals("uid1", viewModel.pendingPhonePromptUid)

        viewModel.dismissPhonePrompt()

        assertNull(viewModel.pendingPhonePromptUid)
    }

    @Test
    fun `savePhoneFromPrompt with no pending uid is a no-op`() = runTest {
        val viewModel = SignInViewModel(FakeAuthRepository(), FakeUserRepository())

        viewModel.savePhoneFromPrompt("555-1234")
        advanceUntilIdle()

        assertNull(viewModel.pendingPhonePromptUid)
    }

    @Test
    fun `onGoogleSignInFailed with null message uses default text`() {
        val viewModel = SignInViewModel(FakeAuthRepository(), FakeUserRepository())

        viewModel.onGoogleSignInFailed(null)

        assertEquals("Google sign-in was cancelled", viewModel.errorMessage)
    }

    @Test
    fun `anonymous user signing in with google links instead of fresh sign-in`() = runTest {
        val anonymousUser = testUser.copy(isAnonymous = true)
        val auth = FakeAuthRepository(initialUser = anonymousUser).apply {
            linkGoogleResult = Result.success(testUser)
            googleSignInResult = Result.failure(Exception("should not be called"))
        }
        val users = FakeUserRepository(mapOf("uid1" to UserProfile(uid = "uid1", phoneNumber = "555")))
        val viewModel = SignInViewModel(auth, users)

        var completed = false
        viewModel.signInWithGoogle("token", context) { completed = true }
        advanceUntilIdle()

        assertTrue(completed)
        assertNull(viewModel.errorMessage)
    }
}

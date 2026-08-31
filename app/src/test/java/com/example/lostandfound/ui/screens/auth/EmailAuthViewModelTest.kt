@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.lostandfound.ui.screens.auth

import com.example.lostandfound.model.AppUser
import com.example.lostandfound.testutil.FakeAuthRepository
import com.example.lostandfound.testutil.FakeUserRepository
import com.example.lostandfound.testutil.MainDispatcherRule
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Covers [EmailAuthViewModel]'s sign-in/register validation, the Auth-display-name mirror
 *  (see the "Anonymous" claimant bug this guards against), and anonymous-session linking. */
class EmailAuthViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val testUser = AppUser(uid = "uid1", displayName = "", email = "a@b.com", photoUrl = null)

    @Test
    fun `submit with blank email shows error and does not call repository`() = runTest {
        val auth = FakeAuthRepository()
        val viewModel = EmailAuthViewModel(auth, FakeUserRepository())
        viewModel.onPasswordChange("password123")

        var onSuccessCalled = false
        viewModel.submit { onSuccessCalled = true }
        advanceUntilIdle()

        assertEquals("Enter both an email and a password", viewModel.errorMessage)
        assertFalse(onSuccessCalled)
    }

    @Test
    fun `register mode with blank name shows error`() = runTest {
        val auth = FakeAuthRepository()
        val viewModel = EmailAuthViewModel(auth, FakeUserRepository())
        viewModel.toggleMode()
        viewModel.onEmailChange("a@b.com")
        viewModel.onPasswordChange("password123")

        viewModel.submit {}
        advanceUntilIdle()

        assertEquals("Enter your first and last name", viewModel.errorMessage)
    }

    @Test
    fun `sign in success clears loading and invokes onSuccess`() = runTest {
        val auth = FakeAuthRepository().apply { signInResult = Result.success(testUser) }
        val viewModel = EmailAuthViewModel(auth, FakeUserRepository())
        viewModel.onEmailChange("a@b.com")
        viewModel.onPasswordChange("password123")

        var onSuccessCalled = false
        viewModel.submit { onSuccessCalled = true }
        advanceUntilIdle()

        assertTrue(onSuccessCalled)
        assertFalse(viewModel.isLoading)
        assertNull(viewModel.errorMessage)
    }

    @Test
    fun `sign in failure surfaces error message and does not invoke onSuccess`() = runTest {
        val auth = FakeAuthRepository().apply {
            signInResult = Result.failure(Exception("bad credentials"))
        }
        val viewModel = EmailAuthViewModel(auth, FakeUserRepository())
        viewModel.onEmailChange("a@b.com")
        viewModel.onPasswordChange("wrongpassword")

        var onSuccessCalled = false
        viewModel.submit { onSuccessCalled = true }
        advanceUntilIdle()

        assertFalse(onSuccessCalled)
        assertEquals("bad credentials", viewModel.errorMessage)
        assertFalse(viewModel.isLoading)
    }

    @Test
    fun `register success creates profile and saves name fields`() = runTest {
        val auth = FakeAuthRepository().apply { signUpResult = Result.success(testUser) }
        val users = FakeUserRepository()
        val viewModel = EmailAuthViewModel(auth, users)
        viewModel.toggleMode()
        viewModel.onEmailChange("a@b.com")
        viewModel.onPasswordChange("password123")
        viewModel.onFirstNameChange("Ada")
        viewModel.onLastNameChange("Lovelace")

        var onSuccessCalled = false
        viewModel.submit { onSuccessCalled = true }
        advanceUntilIdle()

        assertTrue(onSuccessCalled)
        assertEquals(1, users.ensureProfileExistsCallCount)
    }

    @Test
    fun `register success mirrors the entered name onto the Firebase Auth profile`() = runTest {
        // Firebase Auth never sets displayName on its own for email/password sign-up, so this
        // must happen explicitly at registration — otherwise AppUser.displayName stays blank
        // forever and any fallback to it (e.g. claim submission) lands on "Anonymous".
        val auth = FakeAuthRepository().apply { signUpResult = Result.success(testUser) }
        val users = FakeUserRepository()
        val viewModel = EmailAuthViewModel(auth, users)
        viewModel.toggleMode()
        viewModel.onEmailChange("a@b.com")
        viewModel.onPasswordChange("password123")
        viewModel.onFirstNameChange("Ada")
        viewModel.onLastNameChange("Lovelace")

        viewModel.submit {}
        advanceUntilIdle()

        assertEquals(listOf("Ada Lovelace"), auth.updateAuthDisplayNameCalls)
    }

    @Test
    fun `anonymous user registering links instead of signing up fresh`() = runTest {
        val anonymousUser = testUser.copy(isAnonymous = true)
        val auth = FakeAuthRepository(initialUser = anonymousUser).apply {
            linkEmailResult = Result.success(testUser)
            signUpResult = Result.failure(Exception("should not be called"))
        }
        val viewModel = EmailAuthViewModel(auth, FakeUserRepository())
        viewModel.toggleMode()
        viewModel.onEmailChange("a@b.com")
        viewModel.onPasswordChange("password123")
        viewModel.onFirstNameChange("Ada")
        viewModel.onLastNameChange("Lovelace")

        var onSuccessCalled = false
        viewModel.submit { onSuccessCalled = true }
        advanceUntilIdle()

        assertTrue(onSuccessCalled)
        assertNull(viewModel.errorMessage)
    }

    @Test
    fun `toggleMode clears any existing error message`() {
        val viewModel = EmailAuthViewModel(FakeAuthRepository(), FakeUserRepository())
        viewModel.onPasswordChange("password123")
        viewModel.submit {}
        assertTrue(viewModel.errorMessage != null)

        viewModel.toggleMode()

        assertNull(viewModel.errorMessage)
    }
}

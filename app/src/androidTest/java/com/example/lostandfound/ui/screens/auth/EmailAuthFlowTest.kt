package com.example.lostandfound.ui.screens.auth

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lostandfound.model.AppUser
import com.example.lostandfound.testutil.FakeAuthRepository
import com.example.lostandfound.testutil.FakeUserRepository
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Covers the critical sign-up-then-sign-in path through the real [EmailAuthScreen] UI, backed
 *  by fake repositories so no network/Firebase call is involved. */
@RunWith(AndroidJUnit4::class)
class EmailAuthFlowTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val registeredUser = AppUser(uid = "uid1", displayName = "Ada Lovelace", email = "ada@example.com", photoUrl = null)

    @Test
    fun signUpSucceedsAndNavigatesForward() {
        val auth = FakeAuthRepository().apply { signUpResult = Result.success(registeredUser) }
        val users = FakeUserRepository()
        var signedUp = false

        composeTestRule.setContent {
            EmailAuthScreen(
                onSignedIn = { signedUp = true },
                onBack = {},
                viewModel = EmailAuthViewModel(auth, users)
            )
        }

        composeTestRule.onNodeWithText("Don't have an account? Register").performClick()
        composeTestRule.onNodeWithText("First name").performTextInput("Ada")
        composeTestRule.onNodeWithText("Last name").performTextInput("Lovelace")
        composeTestRule.onNodeWithText("Email").performTextInput("ada@example.com")
        composeTestRule.onNodeWithText("Password").performTextInput("hunter2pass")
        // "Create Account" also appears as the TopAppBar title in register mode — require a
        // click action to target the submit button specifically.
        composeTestRule.onNode(hasText("Create Account") and hasClickAction()).performClick()

        composeTestRule.waitForIdle()
        assertTrue("expected onSignedIn to fire after a successful registration", signedUp)
    }

    @Test
    fun signInSucceedsAndNavigatesForward() {
        val auth = FakeAuthRepository().apply { signInResult = Result.success(registeredUser) }
        var signedIn = false

        composeTestRule.setContent {
            EmailAuthScreen(
                onSignedIn = { signedIn = true },
                onBack = {},
                viewModel = EmailAuthViewModel(auth, FakeUserRepository())
            )
        }

        // Sign-in is the screen's default mode — no mode toggle needed.
        composeTestRule.onNodeWithText("Email").performTextInput("ada@example.com")
        composeTestRule.onNodeWithText("Password").performTextInput("hunter2pass")
        // "Sign In" also appears as the TopAppBar title — require a click action to target the
        // submit button specifically.
        composeTestRule.onNode(hasText("Sign In") and hasClickAction()).performClick()

        composeTestRule.waitForIdle()
        assertTrue("expected onSignedIn to fire after a successful sign-in", signedIn)
    }

    @Test
    fun signInFailureShowsErrorAndDoesNotNavigate() {
        val auth = FakeAuthRepository().apply { signInResult = Result.failure(Exception("Invalid credentials")) }
        var signedIn = false

        composeTestRule.setContent {
            EmailAuthScreen(
                onSignedIn = { signedIn = true },
                onBack = {},
                viewModel = EmailAuthViewModel(auth, FakeUserRepository())
            )
        }

        composeTestRule.onNodeWithText("Email").performTextInput("ada@example.com")
        composeTestRule.onNodeWithText("Password").performTextInput("wrongpassword")
        // "Sign In" also appears as the TopAppBar title — require a click action to target the
        // submit button specifically.
        composeTestRule.onNode(hasText("Sign In") and hasClickAction()).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Invalid credentials").assertExists()
        assertTrue("onSignedIn must not fire on failure", !signedIn)
    }
}

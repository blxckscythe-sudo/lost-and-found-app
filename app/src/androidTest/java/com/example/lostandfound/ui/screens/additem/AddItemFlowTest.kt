package com.example.lostandfound.ui.screens.additem

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lostandfound.model.AppUser
import com.example.lostandfound.model.UserProfile
import com.example.lostandfound.testutil.FakeAuthRepository
import com.example.lostandfound.testutil.FakeItemRepository
import com.example.lostandfound.testutil.FakeNetworkStatusRepository
import com.example.lostandfound.testutil.FakeUserRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Covers reporting a new item end to end through the real [AddItemScreen] UI. */
@RunWith(AndroidJUnit4::class)
class AddItemFlowTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val user = AppUser(uid = "uid1", displayName = "Reporter", email = "a@b.com", photoUrl = null)

    @Test
    fun savingANewFoundItemAddsItToTheRepository() {
        val application = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application
        val items = FakeItemRepository()
        val viewModel = AddItemViewModel(
            application = application,
            existingItem = null,
            repository = items,
            authRepository = FakeAuthRepository(user),
            userRepository = FakeUserRepository(mapOf("uid1" to UserProfile(uid = "uid1", displayName = "Reporter"))),
            networkStatusRepository = FakeNetworkStatusRepository(online = true)
        )
        var saved = false

        composeTestRule.setContent {
            AddItemScreen(onItemSaved = { saved = true }, onCancel = {}, viewModel = viewModel)
        }

        composeTestRule.onNodeWithText("Found").performClick()
        composeTestRule.onNodeWithText("Title").performTextInput("Found Keys")
        composeTestRule.onNodeWithText("Description").performTextInput("Silver keychain near the library")
        composeTestRule.onNodeWithText("Location").performTextInput("Main Library")
        composeTestRule.onNodeWithText("Save").performScrollTo().performClick()

        composeTestRule.waitForIdle()
        assertTrue("expected onItemSaved to fire after a successful save", saved)
        val savedItem = items.items.value.singleOrNull()
        assertTrue("expected exactly one saved item", savedItem != null)
        assertEquals("Found Keys", savedItem!!.title)
        assertEquals(false, savedItem.isLost)
        assertEquals("uid1", savedItem.reporterUid)
    }

    @Test
    fun savingWithoutATitleShowsAValidationErrorAndDoesNotSave() {
        val application = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application
        val items = FakeItemRepository()
        val viewModel = AddItemViewModel(
            application = application,
            existingItem = null,
            repository = items,
            authRepository = FakeAuthRepository(user),
            userRepository = FakeUserRepository(),
            networkStatusRepository = FakeNetworkStatusRepository(online = true)
        )
        var saved = false

        composeTestRule.setContent {
            AddItemScreen(onItemSaved = { saved = true }, onCancel = {}, viewModel = viewModel)
        }

        composeTestRule.onNodeWithText("Save").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Title is required").performScrollTo().assertExists()
        assertTrue("must not save with a blank title", !saved)
        assertTrue(items.items.value.isEmpty())
    }
}

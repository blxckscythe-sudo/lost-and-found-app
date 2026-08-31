@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.lostandfound.ui.screens.additem

import android.app.Application
import android.net.Uri
import com.example.lostandfound.model.AppUser
import com.example.lostandfound.model.Item
import com.example.lostandfound.model.ItemCategory
import com.example.lostandfound.model.UserProfile
import com.example.lostandfound.testutil.FakeAuthRepository
import com.example.lostandfound.testutil.FakeItemRepository
import com.example.lostandfound.testutil.FakeNetworkStatusRepository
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

/** Covers [AddItemViewModel]'s validation, photo cap, online/offline save paths, and edit mode. */
class AddItemViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val application: Application = mockk(relaxed = true)
    private val user = AppUser(uid = "uid1", displayName = "Reporter", email = "a@b.com", photoUrl = null)

    private fun buildViewModel(
        existingItem: Item? = null,
        items: FakeItemRepository = FakeItemRepository(),
        authRepo: FakeAuthRepository = FakeAuthRepository(user),
        userRepo: FakeUserRepository = FakeUserRepository(mapOf("uid1" to UserProfile(uid = "uid1", displayName = "Profile Name"))),
        networkRepo: FakeNetworkStatusRepository = FakeNetworkStatusRepository(online = true)
    ) = AddItemViewModel(application, existingItem, items, authRepo, userRepo, networkRepo)

    @Test
    fun `save with blank title sets titleError and does not write`() = runTest {
        val items = FakeItemRepository()
        val viewModel = buildViewModel(items = items)

        var saved = false
        viewModel.save { saved = true }
        advanceUntilIdle()

        assertTrue(viewModel.titleError)
        assertFalse(saved)
        assertTrue(items.items.value.isEmpty())
    }

    @Test
    fun `onTitleChange with non-blank value clears a prior title error`() {
        val viewModel = buildViewModel()
        viewModel.save {}
        assertTrue(viewModel.titleError)

        viewModel.onTitleChange("Found Keys")

        assertFalse(viewModel.titleError)
    }

    @Test
    fun `addPhotos is capped at MAX_PHOTOS_PER_ITEM total`() {
        val viewModel = buildViewModel()
        val uris = (1..10).map { mockk<Uri>() }

        viewModel.addPhotos(uris)

        assertEquals(MAX_PHOTOS_PER_ITEM, viewModel.photoUris.size)
    }

    @Test
    fun `removePhoto removes only the targeted uri`() {
        val viewModel = buildViewModel()
        val uriA = mockk<Uri>()
        val uriB = mockk<Uri>()
        viewModel.addPhotos(listOf(uriA, uriB))

        viewModel.removePhoto(uriA)

        assertEquals(listOf(uriB), viewModel.photoUris)
    }

    @Test
    fun `onCoordinatesChange sets latitude and longitude`() {
        val viewModel = buildViewModel()

        viewModel.onCoordinatesChange(12.5, -8.25)

        assertEquals(12.5, viewModel.latitude)
        assertEquals(-8.25, viewModel.longitude)
    }

    @Test
    fun `save while online writes a new item attributed to the current user's profile name`() = runTest {
        val items = FakeItemRepository()
        val viewModel = buildViewModel(items = items)
        viewModel.onTitleChange("Found Keys")
        viewModel.onDescriptionChange("Silver keychain")
        viewModel.onLocationChange("Library")
        viewModel.onCategoryChange(ItemCategory.Keys)

        var saved = false
        viewModel.save { saved = true }
        advanceUntilIdle()

        assertTrue(saved)
        assertFalse(viewModel.isSaving)
        assertNull(viewModel.saveError)
        val savedItem = items.items.value.single()
        assertEquals("Found Keys", savedItem.title)
        assertEquals("Profile Name", savedItem.reporterName)
        assertEquals("uid1", savedItem.reporterUid)
    }

    @Test
    fun `save clears reward and contactPhone when status is Found`() = runTest {
        val items = FakeItemRepository()
        val viewModel = buildViewModel(items = items)
        viewModel.onTitleChange("Found Keys")
        viewModel.onStatusChange(false)
        viewModel.onRewardChange("50")
        viewModel.onContactPhoneLocalNumberChange("5551234")

        viewModel.save {}
        advanceUntilIdle()

        val savedItem = items.items.value.single()
        assertEquals("", savedItem.reward)
        assertEquals("", savedItem.contactPhone)
    }

    @Test
    fun `save combines country code and local number into a formatted contactPhone when status is Lost`() = runTest {
        val items = FakeItemRepository()
        val viewModel = buildViewModel(items = items)
        viewModel.onTitleChange("Lost Wallet")
        viewModel.onStatusChange(true)
        viewModel.onRewardChange("50")
        viewModel.onContactPhoneCountryCodeChange("+1")
        viewModel.onContactPhoneLocalNumberChange("5551234")

        viewModel.save {}
        advanceUntilIdle()

        val savedItem = items.items.value.single()
        assertEquals("50", savedItem.reward)
        assertEquals("+1 5551 234", savedItem.contactPhone)
    }

    @Test
    fun `save with pending photos while offline sets an error and does not write`() = runTest {
        val items = FakeItemRepository()
        val viewModel = buildViewModel(items = items, networkRepo = FakeNetworkStatusRepository(online = false))
        viewModel.onTitleChange("Found Keys")
        viewModel.addPhotos(listOf(mockk<Uri>()))

        var saved = false
        viewModel.save { saved = true }
        advanceUntilIdle()

        assertFalse(saved)
        assertTrue(viewModel.saveError!!.contains("offline"))
        assertTrue(items.items.value.isEmpty())
    }

    @Test
    fun `save while offline without photos still queues the write`() = runTest {
        val items = FakeItemRepository()
        val viewModel = buildViewModel(items = items, networkRepo = FakeNetworkStatusRepository(online = false))
        viewModel.onTitleChange("Found Keys")

        var saved = false
        viewModel.save { saved = true }
        advanceUntilIdle()

        assertTrue(saved)
        assertEquals(1, items.items.value.size)
    }

    @Test
    fun `edit mode updates the existing item in place, preserving its id`() = runTest {
        val existing = Item(id = "item1", title = "Old Title", reporterUid = "uid1", reporterName = "Reporter")
        val items = FakeItemRepository(listOf(existing))
        val viewModel = buildViewModel(existingItem = existing, items = items)

        assertTrue(viewModel.isEditMode)
        viewModel.onTitleChange("New Title")

        var saved = false
        viewModel.save { saved = true }
        advanceUntilIdle()

        assertTrue(saved)
        val updated = items.getItem("item1")!!
        assertEquals("New Title", updated.title)
        assertEquals("item1", updated.id)
    }
}

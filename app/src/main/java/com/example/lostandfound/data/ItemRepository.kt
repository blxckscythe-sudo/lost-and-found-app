/**
 * Header: Defines the abstraction over lost/found item storage — add, get, update, resolve, delete, and a live list.
 * Declares the CRUD surface the UI layer depends on without knowing about Firestore or any other backing store.
 * Implemented by FirestoreItemRepository and exposed app-wide via ItemRepositoryProvider.
 */

package com.example.lostandfound.data

import com.example.lostandfound.model.Item
import kotlinx.coroutines.flow.StateFlow

/**
 * Abstraction over where items are stored. Phase 1 ships [InMemoryItemRepository]; Phase 3
 * swaps in a Firestore-backed implementation behind this same interface so the UI layer
 * (ViewModels/Composables) never has to change.
 */
interface ItemRepository {
    /** All known items, most-recently-added first. */
    val items: StateFlow<List<Item>>

    /** Adds [item] to the store and returns the persisted item (with its final id). */
    suspend fun addItem(item: Item): Item

    /** Looks up a single item by id, or null if it doesn't exist. */
    fun getItem(id: String): Item?

    /** Flags an item as resolved. */
    suspend fun markResolved(itemId: String)

    /** Overwrites the editable fields of an existing item. Does not touch [Item.id],
     *  [Item.reporterUid], [Item.reporterName], [Item.isResolved], or [Item.createdAt]. */
    suspend fun updateItem(item: Item)

    /** Removes an item permanently. Does not cascade-delete its claims or Cloudinary photos. */
    suspend fun deleteItem(itemId: String)
}

/** Provides the single, app-wide [ItemRepository] instance. */
object ItemRepositoryProvider {
    val repository: ItemRepository by lazy { FirestoreItemRepository() }
}

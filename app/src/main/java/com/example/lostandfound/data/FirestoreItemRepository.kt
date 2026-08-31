/**
 * Header: Firestore-backed implementation of ItemRepository, reading/writing the "items" collection.
 * Maintains a real-time snapshot listener and maps Item <-> Firestore documents via toFirestoreMap/toItem helpers.
 * Instantiated behind ItemRepositoryProvider so ViewModels never touch Firestore directly.
 */

package com.example.lostandfound.data

import com.example.lostandfound.model.Item
import com.example.lostandfound.model.ItemCategory
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.tasks.await

private const val ITEMS_COLLECTION = "items"

/** Firestore-backed [ItemRepository]. Replaces the Phase 1 in-memory store entirely. */
class FirestoreItemRepository : ItemRepository {

    private val db = FirebaseFirestore.getInstance()
    private val itemsCollection = db.collection(ITEMS_COLLECTION)

    private val _items = MutableStateFlow<List<Item>>(emptyList())
    override val items: StateFlow<List<Item>> = _items

    init {
        // Real-time listener: any add/edit anywhere shows up here without a manual refresh.
        itemsCollection
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null) {
                    _items.value = snapshot.documents.mapNotNull { it.toItem() }
                }
            }
    }

    override suspend fun addItem(item: Item): Item {
        val docRef = itemsCollection.document()
        val saved = item.copy(id = docRef.id)
        docRef.set(saved.toFirestoreMap()).await()
        return saved
    }

    override fun getItem(id: String): Item? = _items.value.find { it.id == id }

    override suspend fun markResolved(itemId: String) {
        itemsCollection.document(itemId).update("isResolved", true).await()
    }

    override suspend fun updateItem(item: Item) {
        itemsCollection.document(item.id).update(item.toFirestoreUpdateMap()).await()
    }

    override suspend fun deleteItem(itemId: String) {
        itemsCollection.document(itemId).delete().await()
    }
}

/** Full field set for a newly-created item, including a server-stamped [Item.createdAt]. */
private fun Item.toFirestoreMap(): Map<String, Any?> = mapOf(
    "title" to title,
    "description" to description,
    "isLost" to isLost,
    "location" to location,
    "date" to date,
    "time" to time,
    "category" to category.name,
    "reward" to reward,
    "photoUrls" to photoUrls,
    "reporterName" to reporterName,
    "reporterUid" to reporterUid,
    "isResolved" to isResolved,
    "createdAt" to FieldValue.serverTimestamp(),
    "contactPhone" to contactPhone,
    "latitude" to latitude,
    "longitude" to longitude
)

/** Editable-fields-only map for [FirestoreItemRepository.updateItem] — deliberately omits
 *  `createdAt` (reusing [toFirestoreMap] would restamp it and break Home's Newest-first sort)
 *  and `reporterUid`/`reporterName`/`isResolved`, which edit never touches. */
private fun Item.toFirestoreUpdateMap(): Map<String, Any?> = mapOf(
    "title" to title,
    "description" to description,
    "isLost" to isLost,
    "location" to location,
    "date" to date,
    "time" to time,
    "category" to category.name,
    "reward" to reward,
    "photoUrls" to photoUrls,
    "contactPhone" to contactPhone,
    "latitude" to latitude,
    "longitude" to longitude
)

/** Parses a Firestore document into an [Item], or null if it's missing the required [title]
 *  field (defends against a malformed/partial document rather than crashing the listener). */
private fun DocumentSnapshot.toItem(): Item? {
    val title = getString("title") ?: return null
    return Item(
        id = id,
        title = title,
        description = getString("description") ?: "",
        isLost = getBoolean("isLost") ?: true,
        location = getString("location") ?: "",
        date = getString("date") ?: "",
        time = getString("time") ?: "",
        category = getString("category")
            ?.let { runCatching { ItemCategory.valueOf(it) }.getOrNull() }
            ?: ItemCategory.Other,
        reward = getString("reward") ?: "",
        photoUrls = (get("photoUrls") as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
        reporterName = getString("reporterName") ?: "",
        reporterUid = getString("reporterUid") ?: "",
        isResolved = getBoolean("isResolved") ?: false,
        createdAt = getTimestamp("createdAt")?.toDate()?.time ?: 0L,
        contactPhone = getString("contactPhone") ?: "",
        latitude = getDouble("latitude"),
        longitude = getDouble("longitude")
    )
}

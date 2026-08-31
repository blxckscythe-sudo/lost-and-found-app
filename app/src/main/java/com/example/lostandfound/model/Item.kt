/**
 * Header: Defines ItemCategory and the Item data class representing a single lost/found report.
 * Covers title, description, location/coordinates, photos, reporter info, contact phone, and resolution state.
 * Stored in the "items" Firestore collection via FirestoreItemRepository; the central model driving Home, Add/Edit Item, and Item Detail.
 */

package com.example.lostandfound.model

/**
 * Category of a lost/found item. Backed by [name] when persisted to Firestore so new
 * categories can be appended without a migration.
 */
enum class ItemCategory {
    Electronics,
    Pets,
    Documents,
    Jewelry,
    Keys,
    Bags,
    Clothing,
    Other
}

/**
 * A single lost or found report.
 *
 * Fields beyond title/description/location/isLost are unused until later phases (photos,
 * reporter attribution, resolution, claims) but are modeled up front so the shape of the
 * data never needs to change shape as those phases land.
 *
 * [id] defaults to empty string because Firestore assigns the document id after the write;
 * the local Item is created first and then copied with the generated id.
 */
data class Item(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val isLost: Boolean = true,
    val location: String = "",
    val date: String = "",
    val time: String = "",
    val category: ItemCategory = ItemCategory.Other,
    val reward: String = "",
    val photoUrls: List<String> = emptyList(),
    val reporterName: String = "",
    val reporterUid: String = "",
    val isResolved: Boolean = false,
    /** Server-assigned creation time (epoch millis), used to sort Newest/Oldest first. */
    val createdAt: Long = 0L,
    /** Optional, Lost-only — a phone number for a finder to reach the reporter about this
     *  specific report. Separate from the reporter's account profile phone. */
    val contactPhone: String = "",
    /** Optional map-picker coordinates. Null means no pin was dropped — the item still has its
     *  free-text [location] either way, and simply won't appear on the map view. */
    val latitude: Double? = null,
    val longitude: Double? = null
)

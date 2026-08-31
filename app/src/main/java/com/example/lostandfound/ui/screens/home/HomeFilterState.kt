/**
 * Header: Defines the enum types backing Home's filter/sort controls.
 * StatusFilter drives the Lost/Found/All status chip; SortOrder drives the sort dropdown, each carrying its display label.
 * Consumed by HomeViewModel's filtering/sorting logic and HomeScreen's chip/dropdown UI.
 */

package com.example.lostandfound.ui.screens.home

/** Status chip options on Home. */
enum class StatusFilter { All, Lost, Found }

/** Sort dropdown options on Home. */
enum class SortOrder(val label: String) {
    NewestFirst("Newest first"),
    OldestFirst("Oldest first"),
    LocationAZ("Location A-Z"),
    NearestFirst("Nearest first")
}

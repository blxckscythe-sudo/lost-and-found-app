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

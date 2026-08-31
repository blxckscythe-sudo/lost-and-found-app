/**
 * Header: Defines the user-selectable appearance override enum — Light, Dark, or System.
 * System means "follow the OS dark-mode setting" rather than a fixed choice.
 * Persisted via ThemeModeRepository and read by MainActivity/LostAndFoundApp to pick LostandFoundTheme's darkTheme flag.
 */

package com.example.lostandfound.ui.theme

/** User-selectable appearance override; [System] follows the OS dark-mode setting. */
enum class ThemeMode { Light, Dark, System }

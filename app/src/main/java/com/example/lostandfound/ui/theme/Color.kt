/**
 * Header: Defines the raw color values backing the app's light/dark color schemes.
 * Covers the teal-to-blue brand palette, the monochrome true-black dark-mode palette, and fixed status colors for Lost/Found/Resolved badges.
 * Consumed by Theme.kt's LightColorScheme/DarkColorScheme and directly by ItemRow's StatusChip outside MaterialTheme.
 */

package com.example.lostandfound.ui.theme

// Raw color values backing [LostAndFoundShapes]/[LostandFoundTheme]'s light and dark color
// schemes, plus a few status colors (resolved/found) used directly outside MaterialTheme.

import androidx.compose.ui.graphics.Color

// Brand palette: teal -> blue, used for primary/secondary across the app.
val BrandPrimary = Color(0xFF2DD4BF) // teal-400
val BrandPrimaryContainer = Color(0xFFCCFBF1) // teal-100
val BrandOnPrimaryContainer = Color(0xFF115E59) // teal-800

val BrandSecondary = Color(0xFF0EA5E9) // sky-500
val BrandSecondaryContainer = Color(0xFFE0F2FE) // sky-100
val BrandOnSecondaryContainer = Color(0xFF075985) // sky-800

// Both brand colors are light/bright, so a dark ink (not white) is needed on top for
// readable contrast on filled primary/secondary surfaces (buttons, FAB, top app bar).
val BrandOnColor = Color(0xFF0F172A)

// Dark mode is intentionally monochrome (true black + grayscale), not a dark tint of the
// teal/blue brand — buttons/FAB/active states use only white/light-gray/dark-gray tones.
val BrandPrimaryDark = Color(0xFFE5E5E5) // light gray — filled buttons/FAB/top bar
val BrandOnColorDark = Color(0xFF000000) // black text/icons on the light-gray fills above
val BrandPrimaryContainerDark = Color(0xFF262626) // dark gray
val BrandOnPrimaryContainerDark = Color(0xFFE5E5E5) // light gray

val BrandSecondaryDark = Color(0xFF9CA3AF) // mid gray
val BrandSecondaryContainerDark = Color(0xFF171717) // near-black gray
val BrandOnSecondaryContainerDark = Color(0xFFD4D4D4) // light gray

val DarkBackground = Color(0xFF000000) // true black, per spec
val DarkSurface = Color(0xFF000000)
val DarkOnSurface = Color(0xFFE5E5E5) // light gray text, readable on true black

// Tertiary is intentionally left as the original Material baseline in light mode (not part of
// the brand palette) so ResolvedBadge keeps its own distinct look, unaffected by rebranding.
val Pink80 = Color(0xFFEFB8C8)
val Pink40 = Color(0xFF7D5260)

// Dark-mode-only: a desaturated tertiary for ResolvedBadge, since dark mode is monochrome but
// status badges should keep just enough color to stay distinguishable.
val TertiaryDarkMuted = Color(0xFF9B8F99) // muted gray-mauve

// Fixed, theme-independent status color for "Found" in light mode — must never shift when the
// brand primary/secondary change, so Lost/Found stay visually distinct and stable.
val StatusFoundGreen = Color(0xFF16A34A) // green-600

// Dark-mode-only desaturated variant of the above, for the same "subtle but distinguishable"
// reason as TertiaryDarkMuted.
val StatusFoundGreenDark = Color(0xFF6B9080) // muted sage green

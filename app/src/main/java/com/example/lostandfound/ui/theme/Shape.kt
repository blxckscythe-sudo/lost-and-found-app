/**
 * Header: Defines the app's Material3 Shapes token set.
 * Overrides only extraSmall — the token OutlinedTextField/TextField read for corner shape — to give every text field a softer, rounder look.
 * Passed into MaterialTheme by LostandFoundTheme; small/medium/large/extraLarge stay at Material3 defaults.
 */

package com.example.lostandfound.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Only `extraSmall` is overridden — that's the token `OutlinedTextField`/`TextField` read for
 *  their corner shape, so this alone gives every text field app-wide a softer, rounder look.
 *  `small`/`medium`/`large`/`extraLarge` (chips/cards/dialogs/FAB) stay at Material3 defaults
 *  so nothing else shifts shape as a side effect. */
val LostAndFoundShapes = Shapes(extraSmall = RoundedCornerShape(20.dp))

/**
 * Header: Shared row composable for rendering a lost/found item — thumbnail, title, location, distance, status chips.
 * Also defines the shared StatusChip and ResolvedBadge composables plus the Lost/Found/Resolved status icons reused elsewhere.
 * Used across Home, My Reports, and My Claims so every item list looks and behaves identically.
 */

package com.example.lostandfound.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.luminance
import coil.compose.AsyncImage
import com.example.lostandfound.model.Item
import com.example.lostandfound.ui.theme.StatusFoundGreen
import com.example.lostandfound.ui.theme.StatusFoundGreenDark
import kotlin.math.roundToInt

/** Shared status icons — small, simple, and distinct from one another so Lost/Found/Resolved
 *  never look confusable at a glance. Exposed (not private) so Home's filter chips can reuse
 *  the exact same icon choices rather than picking their own. */
val LostStatusIcon = Icons.Default.SearchOff
val FoundStatusIcon = Icons.Default.CheckCircle
val ResolvedStatusIcon = Icons.Default.TaskAlt

/**
 * A single row in the Home list. Kept as its own composable since Home, My Reports, and My
 * Claims (later phases) all render items the same way.
 */
@Composable
fun ItemRow(
    item: Item,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    distanceKm: Double? = null
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ItemThumbnail(photoUrl = item.photoUrls.firstOrNull())

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusChip(isLost = item.isLost)
                    if (item.isResolved) {
                        ResolvedBadge()
                    }
                }
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = item.location.ifBlank { "Unknown location" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                    if (distanceKm != null) {
                        Text(
                            text = " · ${formatDistance(distanceKm)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/** "1.2 km away" above 1 km, "450 m away" below it — matches how Google Maps-style distance
 *  labels round, and avoids "0.0 km away" for anything nearby. */
private fun formatDistance(distanceKm: Double): String = if (distanceKm < 1.0) {
    "${(distanceKm * 1000).roundToInt()} m away"
} else {
    "%.1f km away".format(distanceKm)
}

@Composable
private fun ItemThumbnail(photoUrl: String?, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.size(56.dp),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        if (photoUrl != null) {
            AsyncImage(
                model = photoUrl,
                contentDescription = null,
                modifier = Modifier.size(56.dp)
            )
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Image,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(top = 16.dp)
                        .size(24.dp)
                )
            }
        }
    }
}

/**
 * Small colored "LOST" / "FOUND" label used on rows, detail, and my-reports/claims. These
 * colors are fixed (not derived from the app's brand primary/secondary) so Lost/Found stay
 * visually distinct and stable even as the app's theme changes. FOUND's green is swapped for a
 * desaturated variant in dark mode (true-black/monochrome theme), determined by the actually
 * resolved scheme's surface luminance rather than isSystemInDarkTheme() — robust regardless of
 * whether dark mode was activated by the system setting or the manual override.
 */
@Composable
fun StatusChip(isLost: Boolean, modifier: Modifier = Modifier) {
    val isDarkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val (label, icon, color) = if (isLost) {
        Triple("LOST", LostStatusIcon, MaterialTheme.colorScheme.error)
    } else {
        Triple("FOUND", FoundStatusIcon, if (isDarkTheme) StatusFoundGreenDark else StatusFoundGreen)
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(4.dp),
        color = color.copy(alpha = 0.12f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

/** "RESOLVED" label shown on rows, detail, and My Reports once an item is closed out. */
@Composable
fun ResolvedBadge(modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.tertiary
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(4.dp),
        color = color.copy(alpha = 0.12f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Icon(imageVector = ResolvedStatusIcon, contentDescription = null, tint = color, modifier = Modifier.size(12.dp))
            Text(
                text = "RESOLVED",
                style = MaterialTheme.typography.labelSmall,
                color = color,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

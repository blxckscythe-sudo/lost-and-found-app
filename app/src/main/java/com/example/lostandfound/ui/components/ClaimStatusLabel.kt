/**
 * Header: Small text label composable that renders a claim's status in uppercase with a status-appropriate color.
 * Maps ClaimStatus.Pending/Approved/Declined to onSurfaceVariant/primary/error respectively.
 * Shown on claim rows in Item Detail's reporter view and in My Claims.
 */

package com.example.lostandfound.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.lostandfound.model.ClaimStatus

/** Small "PENDING" / "APPROVED" / "DECLINED" label shown on claim rows. */
@Composable
fun ClaimStatusLabel(status: ClaimStatus, modifier: Modifier = Modifier) {
    val color = when (status) {
        ClaimStatus.Pending -> MaterialTheme.colorScheme.onSurfaceVariant
        ClaimStatus.Approved -> MaterialTheme.colorScheme.primary
        ClaimStatus.Declined -> MaterialTheme.colorScheme.error
    }
    Text(
        text = status.name.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = color,
        modifier = modifier
    )
}

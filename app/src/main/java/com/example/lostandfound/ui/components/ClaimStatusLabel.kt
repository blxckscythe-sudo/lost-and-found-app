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

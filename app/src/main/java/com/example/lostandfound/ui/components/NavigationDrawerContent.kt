/**
 * Header: Composable for the app's side navigation drawer.
 * Shows the signed-in user's profile header plus nav items (Profile, Settings, My Reports, My Claims, Messages, Blocked Users, Help, Log Out), including an unread dot on Messages.
 * Opened from Home's hamburger icon; navigation callbacks are wired by HomeScreen into the NavGraph.
 */

package com.example.lostandfound.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.lostandfound.model.UserProfile

/** Side drawer opened from Home's hamburger icon. */
@Composable
fun NavigationDrawerContent(
    profile: UserProfile?,
    onProfileClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onMyReportsClick: () -> Unit,
    onMyClaimsClick: () -> Unit,
    onMessagesClick: () -> Unit,
    hasUnreadMessages: Boolean,
    onBlockedUsersClick: () -> Unit,
    onHelpClick: () -> Unit,
    onLogOutClick: () -> Unit
) {
    ModalDrawerSheet {
        Column(modifier = Modifier.padding(24.dp)) {
            if (profile?.photoUrl != null) {
                AsyncImage(
                    model = profile.photoUrl,
                    contentDescription = "Profile photo",
                    modifier = Modifier.size(56.dp).clip(CircleShape)
                )
            } else {
                Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = null,
                    modifier = Modifier.size(56.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = profile?.displayName?.ifBlank { "Lost & Found" } ?: "Lost & Found",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 12.dp)
            )
        }
        HorizontalDivider()

        NavigationDrawerItem(
            label = { Text("Profile") },
            icon = { Icon(Icons.Default.Person, contentDescription = null) },
            selected = false,
            onClick = onProfileClick,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
        )
        NavigationDrawerItem(
            label = { Text("Settings") },
            icon = { Icon(Icons.Default.Settings, contentDescription = null) },
            selected = false,
            onClick = onSettingsClick,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
        )
        NavigationDrawerItem(
            label = { Text("My Reports") },
            icon = { Icon(Icons.AutoMirrored.Filled.Assignment, contentDescription = null) },
            selected = false,
            onClick = onMyReportsClick,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
        )
        NavigationDrawerItem(
            label = { Text("My Claims") },
            icon = { Icon(Icons.AutoMirrored.Filled.FactCheck, contentDescription = null) },
            selected = false,
            onClick = onMyClaimsClick,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
        )
        NavigationDrawerItem(
            label = { Text("Messages") },
            icon = {
                Box {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null)
                    if (hasUnreadMessages) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .align(Alignment.TopEnd)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.error)
                        )
                    }
                }
            },
            selected = false,
            onClick = onMessagesClick,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
        )
        NavigationDrawerItem(
            label = { Text("Blocked Users") },
            icon = { Icon(Icons.Default.Block, contentDescription = null) },
            selected = false,
            onClick = onBlockedUsersClick,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
        )
        NavigationDrawerItem(
            label = { Text("Help & Support") },
            icon = { Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null) },
            selected = false,
            onClick = onHelpClick,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

        NavigationDrawerItem(
            label = { Text("Log Out") },
            icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
            selected = false,
            onClick = onLogOutClick,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp)
        )
    }
}

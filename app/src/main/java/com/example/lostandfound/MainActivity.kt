/**
 * Header: The app's single Activity, hosting all Compose navigation.
 * Resolves a tapped notification's deep link into a target item id on both cold start and while already running.
 * Also defines the LostAndFoundApp root composable, which applies theming and the offline banner above LostAndFoundNavGraph.
 */

package com.example.lostandfound

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lostandfound.data.NetworkStatusRepositoryProvider
import com.example.lostandfound.data.ThemeModeRepositoryProvider
import com.example.lostandfound.navigation.LostAndFoundNavGraph
import com.example.lostandfound.notifications.EXTRA_NOTIFICATION_ITEM_ID
import com.example.lostandfound.ui.components.OfflineBanner
import com.example.lostandfound.ui.theme.LostandFoundTheme
import com.example.lostandfound.ui.theme.ThemeMode

/** The app's single Activity — everything else is Compose navigation within it (see
 *  [com.example.lostandfound.navigation.LostAndFoundNavGraph]). Also resolves a tapped
 *  notification's deep link into the item id it should open, on both cold start and while
 *  already running. */
class MainActivity : ComponentActivity() {

    // Plain mutableStateOf (no `remember`) — this is an Activity field, not composition state;
    // Compose observes it as a snapshot State regardless. Seeded from the launch intent so a
    // cold start from a tapped notification deep-links immediately; onNewIntent (launchMode
    // "singleTop" in the manifest) updates it for a tap while already running.
    private var pendingDeepLinkItemId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingDeepLinkItemId = intent?.getStringExtra(EXTRA_NOTIFICATION_ITEM_ID)
        setContent {
            LostAndFoundApp(
                pendingDeepLinkItemId = pendingDeepLinkItemId,
                onDeepLinkConsumed = { pendingDeepLinkItemId = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingDeepLinkItemId = intent.getStringExtra(EXTRA_NOTIFICATION_ITEM_ID)
    }
}

/** App root: applies the theme, then stacks the offline banner above the nav graph. */
@Composable
private fun LostAndFoundApp(
    pendingDeepLinkItemId: String? = null,
    onDeepLinkConsumed: () -> Unit = {}
) {
    val themeMode by ThemeModeRepositoryProvider.repository.themeMode.collectAsStateWithLifecycle()
    val darkTheme = when (themeMode) {
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
        ThemeMode.System -> isSystemInDarkTheme()
    }

    LostandFoundTheme(darkTheme = darkTheme) {
        Surface(modifier = Modifier.fillMaxSize()) {
            val isOnline by NetworkStatusRepositoryProvider.repository.isOnline.collectAsStateWithLifecycle()

            Column(modifier = Modifier.fillMaxSize()) {
                AnimatedVisibility(visible = !isOnline) {
                    OfflineBanner()
                }
                Box(modifier = Modifier.weight(1f)) {
                    LostAndFoundNavGraph(
                        pendingDeepLinkItemId = pendingDeepLinkItemId,
                        onDeepLinkConsumed = onDeepLinkConsumed
                    )
                }
            }
        }
    }
}

package com.example.lostandfound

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
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lostandfound.data.NetworkStatusRepositoryProvider
import com.example.lostandfound.data.ThemeModeRepositoryProvider
import com.example.lostandfound.navigation.LostAndFoundNavGraph
import com.example.lostandfound.ui.components.OfflineBanner
import com.example.lostandfound.ui.theme.LostandFoundTheme
import com.example.lostandfound.ui.theme.ThemeMode

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LostAndFoundApp()
        }
    }
}

@Composable
private fun LostAndFoundApp() {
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
                    LostAndFoundNavGraph()
                }
            }
        }
    }
}

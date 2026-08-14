package com.example.lostandfound.data

import android.content.Context
import com.example.lostandfound.LostAndFoundApplication
import com.example.lostandfound.ui.theme.ThemeMode
import com.example.lostandfound.util.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

interface ThemeModeRepository {
    val themeMode: StateFlow<ThemeMode>
    fun setThemeMode(mode: ThemeMode)
}

class LocalThemeModeRepository(private val context: Context) : ThemeModeRepository {
    private val _themeMode = MutableStateFlow(ThemePreference.get(context))
    override val themeMode: StateFlow<ThemeMode> = _themeMode

    override fun setThemeMode(mode: ThemeMode) {
        ThemePreference.set(context, mode)
        _themeMode.value = mode
    }
}

object ThemeModeRepositoryProvider {
    val repository: ThemeModeRepository by lazy {
        LocalThemeModeRepository(LostAndFoundApplication.instance)
    }
}

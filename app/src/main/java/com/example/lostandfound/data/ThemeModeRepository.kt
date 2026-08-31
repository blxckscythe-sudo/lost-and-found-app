/**
 * Header: Exposes and persists the user's light/dark/system theme preference as a StateFlow<ThemeMode>.
 * Backed by SharedPreferences via ThemePreference, wrapping reads/writes behind a repository interface.
 * Read by MainActivity/LostAndFoundApp to pick the active Compose theme and by Settings to change it.
 */

package com.example.lostandfound.data

import android.content.Context
import com.example.lostandfound.LostAndFoundApplication
import com.example.lostandfound.ui.theme.ThemeMode
import com.example.lostandfound.util.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Abstraction over the user's chosen light/dark/system theme preference. */
interface ThemeModeRepository {
    val themeMode: StateFlow<ThemeMode>
    fun setThemeMode(mode: ThemeMode)
}

/** [ThemePreference]-backed (SharedPreferences) [ThemeModeRepository]. */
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

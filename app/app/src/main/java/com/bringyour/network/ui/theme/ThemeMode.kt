package com.bringyour.network.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * The app's appearance, as the user picks it in Settings: follow the system's
 * light or dark, or pin one of the two for the app whatever the system does.
 *
 * The choice feeds [rememberAppDarkTheme], which every theme host reads, so
 * the whole tree — activities, dialogs, previews with an explicit mode —
 * renders the palette the user asked for.
 */
enum class ThemeMode {
    /** the system's day/night setting decides, live */
    SYSTEM,
    /** always the light palette */
    LIGHT,
    /** always the dark palette the app always shipped */
    DARK,
}

/**
 * The chosen appearance, stored in its own SharedPreferences and published as
 * a flow, so a choice made in Settings re-renders the theme the moment it is
 * made. Loaded on first read, which happens in the theme itself, so no start
 * path needs to prime it.
 */
object ThemePreferences {

    private const val PREFS_NAME = "theme_mode_prefs"
    private const val KEY_THEME_MODE = "theme_mode"

    val themeMode = MutableStateFlow(ThemeMode.SYSTEM)

    private var loaded = false

    @Synchronized
    fun ensureLoaded(context: Context) {
        if (loaded) return
        val stored = context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_THEME_MODE, null)
        themeMode.value = stored
            ?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } }
            ?: ThemeMode.SYSTEM
        loaded = true
    }

    /** Pins [mode] and publishes it; the theme switches immediately. */
    fun set(context: Context, mode: ThemeMode) {
        ensureLoaded(context)
        context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_MODE, mode.name)
            .apply()
        themeMode.value = mode
    }
}

/**
 * The appearance the app runs with right now, as a state: the preferences are
 * read once (remember) and the flow is collected, so a choice made anywhere
 * recomposes whoever reads this.
 */
@Composable
fun currentThemeMode(): ThemeMode {
    val context = androidx.compose.ui.platform.LocalContext.current
    remember { ThemePreferences.ensureLoaded(context.applicationContext) }
    return ThemePreferences.themeMode.collectAsState().value
}

/**
 * Whether the dark or the light palette renders: the pinned choice, or the
 * system's own day/night when the choice follows the system. Read by the
 * theme and by the system-bar appearance, so the status bar's icon contrast
 * always matches the palette below it.
 */
@Composable
fun rememberAppDarkTheme(): Boolean = when (currentThemeMode()) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

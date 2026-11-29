package com.bringyour.network.ui.settings

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.core.view.WindowCompat
import com.bringyour.network.ui.theme.rememberAppDarkTheme

/**
 * Keeps the status bar's icon contrast right for the palette rendering below
 * it: dark icons over the light theme, light icons over the dark one.
 * Activities call this from their setContent; the effect re-runs when the
 * appearance changes, so a theme picked in Settings restyles the bar at once.
 */
@Composable
fun SystemBarsAppearanceEffect(activity: Activity) {
    val darkTheme = rememberAppDarkTheme()
    DisposableEffect(darkTheme) {
        val window = activity.window
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = !darkTheme
        // the transparent navigation bar needs its icons told too, or a light
        // theme draws pale marks on a pale bar
        controller.isAppearanceLightNavigationBars = !darkTheme
        onDispose { }
    }
}

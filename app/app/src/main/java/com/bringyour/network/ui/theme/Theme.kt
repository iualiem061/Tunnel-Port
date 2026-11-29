package com.bringyour.network.ui.theme

import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

private val DarkColorScheme = darkColorScheme(
    primary = BlueMedium,
    secondary = BlueLight,
    tertiary = Pink,
    background = Black,
    onBackground = OffWhite,
    onPrimary = OffWhite,
)

/**
 * The light half of the Material scheme: the same brand roles over the paper
 * ground, with the accent pair darkened a step so buttons and links keep
 * their contrast on white, and M3's own on-colors paired to match.
 */
private val LightColorScheme = lightColorScheme(
    primary = Blue500,
    secondary = Pink500,
    tertiary = Pink500,
    background = LightBackground,
    onBackground = LightInk,
    onPrimary = White,
    surface = White,
    onSurface = LightInk,
)

/**
 * The state layers every clickable draws in its content color. Hover and
 * keyboard focus are stronger than Material's 8% and 10%, which barely show
 * on the app's near-black surfaces, so a pointer over a control and the
 * keyboard's focus are always apparent (adaptive app quality, Hover_States
 * and Drawable_Focus). Neither shows for touch; a press keeps Material's.
 */
private val URRippleConfiguration = RippleConfiguration(
    rippleAlpha = RippleAlpha(
        pressedAlpha = 0.10f,
        focusedAlpha = 0.20f,
        draggedAlpha = 0.16f,
        hoveredAlpha = 0.12f,
    ),
)

/**
 * The app's theme: the dark palette the app always shipped, or the light one,
 * by the appearance the user picked in Settings — "follow the system" reads
 * the system's own day/night live, and a pinned choice renders the same
 * palette whatever the system does. Screens keep reading the semantic tokens
 * (AppTheme.bg, AppTheme.textPrimary, ...), so nothing below the theme knows
 * which palette answered.
 */
@Composable
fun URNetworkTheme(
    darkTheme: Boolean = rememberAppDarkTheme(),
    content: @Composable () -> Unit
) {
    val appColors = if (darkTheme) DarkAppColors else LightAppColors
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = if (darkTheme) DarkTypography else LightTypography,
    ) {
        CompositionLocalProvider(
            LocalAppColors provides appColors,
            LocalRippleConfiguration provides URRippleConfiguration,
            content = content,
        )
    }
}

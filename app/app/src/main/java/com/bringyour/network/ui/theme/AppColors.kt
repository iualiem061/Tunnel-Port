package com.bringyour.network.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * The app's semantic palette: one set of names for the colors the whole UI
 * draws with. The set mirrors the historic constants (Color.kt), and the app
 * resolves it to the dark or the light palette by the appearance the user
 * picked. Screens read the tokens through [AppTheme] (bg, bgElevated,
 * textPrimary, success, accent, ...).
 */
@Immutable
data class AppColors(
    val isDark: Boolean,
    /** the screens' background */
    val bg: Color,
    /** cards and rows on the background */
    val bgElevated: Color,
    /** tinted containers (the location row's fill, settings wells) */
    val bgTinted: Color,
    /** bottom sheets' and dialogs' surface */
    val sheet: Color,
    /** hairlines and card outlines */
    val border: Color,
    /** primary text on bg/bgElevated */
    val textPrimary: Color,
    /** secondary text */
    val textMuted: Color,
    /** tertiary text (notes, resolver urls) */
    val textFaint: Color,
    /** a good, working state: a connected dot, an excellent tier */
    val success: Color,
    /** a transient or weak state: connecting, an idle warning */
    val warning: Color,
    /** a failed or dangerous state */
    val danger: Color,
    /** the app's own accent: the pink of selections and live moments */
    val accent: Color,
    /** the quieter accent: links, the connect ring, secondary highlights */
    val accentAlt: Color,
)

val DarkAppColors = AppColors(
    isDark = true,
    bg = Black,
    bgElevated = OffBlack,
    bgTinted = MainTintedBackgroundBase,
    sheet = SheetBlack,
    border = MainBorderBase,
    textPrimary = MainTextBase,
    textMuted = TextMuted,
    textFaint = TextFaint,
    success = Green300,
    warning = Yellow300,
    danger = Red400,
    accent = Pink300,
    accentAlt = BlueMedium,
)

/**
 * The light palette: the same semantics over a paper-white ground. The brand
 * keeps its identity — the pink accent and the blue alt darken a step so they
 * hold their contrast on white, and the status colors take the deeper stops
 * of the very ramps the dark theme takes the light stops of, so a tier word
 * reads as loudly at noon as it did at midnight.
 */
val LightAppColors = AppColors(
    isDark = false,
    bg = LightBackground,
    bgElevated = White,
    bgTinted = LightTintedBackground,
    sheet = White,
    border = LightBorder,
    textPrimary = LightInk,
    textMuted = LightTextMuted,
    textFaint = LightTextFaint,
    success = Green600,
    warning = LightWarning,
    danger = Red600,
    accent = Pink500,
    accentAlt = Blue500,
)

val LocalAppColors = staticCompositionLocalOf { DarkAppColors }

/**
 * The semantic tokens of the running theme, as `MaterialTheme` exposes the M3
 * scheme: `AppTheme.bg`, `AppTheme.textPrimary`, `AppTheme.border`,
 * `AppTheme.success`, ... Reads the [LocalAppColors] the theme provides.
 */
object AppTheme {
    val isDark: Boolean
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.isDark

    val bg: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.bg

    val bgElevated: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.bgElevated

    val bgTinted: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.bgTinted

    val sheet: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.sheet

    val border: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.border

    val textPrimary: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.textPrimary

    val textMuted: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.textMuted

    val textFaint: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.textFaint

    val success: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.success

    val warning: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.warning

    val danger: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.danger

    val accent: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.accent

    val accentAlt: Color
        @Composable @ReadOnlyComposable get() = LocalAppColors.current.accentAlt
}

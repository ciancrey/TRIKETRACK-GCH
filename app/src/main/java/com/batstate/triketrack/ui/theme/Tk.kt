package com.batstate.triketrack.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/**
 * Theme-aware colors for the passenger and rider screens.
 * Each one returns the light color normally and a dark color when dark mode is on
 * (the same switch used on the login screens: LocalThemeController).
 *
 * Brand colors that work in both modes (Teal, Gold, Danger, white text on Teal buttons)
 * are used directly and are not in this object.
 */
object Tk {
    val isDark: Boolean
        @Composable @ReadOnlyComposable get() = LocalThemeController.current.isDark

    /** Full-screen background. */
    val bg: Color
        @Composable @ReadOnlyComposable get() = if (isDark) Ink900 else White

    /** Cards, sheets and dialogs. */
    val card: Color
        @Composable @ReadOnlyComposable get() = if (isDark) DarkSurface else White

    /** Chips, icon tiles, input backgrounds, secondary buttons. */
    val soft: Color
        @Composable @ReadOnlyComposable get() = if (isDark) Color(0xFF34383E) else Gray100

    /** Main text and icons. */
    val ink: Color
        @Composable @ReadOnlyComposable get() = if (isDark) White else Ink900

    /** Secondary text. */
    val sub: Color
        @Composable @ReadOnlyComposable get() = if (isDark) DarkSubText else Gray600

    /** Hints, captions, inactive icons. */
    val muted: Color
        @Composable @ReadOnlyComposable get() = if (isDark) Color(0xFF9A9FA6) else Gray500

    /** Thin borders and dividers. */
    val line: Color
        @Composable @ReadOnlyComposable get() = if (isDark) DarkLine else Gray200

    /** Stronger outlines (outlined buttons, inactive switch track). */
    val outline: Color
        @Composable @ReadOnlyComposable get() = if (isDark) Color(0xFF4A4F56) else Gray300

    /** Light teal background (selected chips, badges). */
    val tealSoft: Color
        @Composable @ReadOnlyComposable get() = if (isDark) TealNight else TealSoft

    /** Light gold background (rider badges, fare card). */
    val goldSoft: Color
        @Composable @ReadOnlyComposable get() = if (isDark) Color(0xFF3B3222) else GoldSoft

    /** Teal used for text on light/dark backgrounds. */
    val tealText: Color
        @Composable @ReadOnlyComposable get() = if (isDark) TealLight else TealDeep

    /** Gold used for text on light/dark backgrounds. */
    val goldText: Color
        @Composable @ReadOnlyComposable get() = if (isDark) Gold else GoldDeep
}

package com.batstate.triketrack.ui.theme

import android.content.Context
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Dark mode colors
val DarkSurface = Color(0xFF2A2D32)
val DarkLine = Color(0xFF3A3E44)
val DarkSubText = Color(0xFFB8BCC2)

private val LightScheme = lightColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    secondary = Gold,
    background = Gray100,
    surface = Color.White,
    onBackground = Ink800,
    onSurface = Ink800,
    error = Danger
)

private val DarkScheme = darkColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    secondary = Gold,
    background = Ink900,
    surface = Ink800,
    onBackground = Color.White,
    onSurface = Color.White,
    error = Danger
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

class ThemeController(val isDark: Boolean, val onChange: (Boolean) -> Unit) {
    fun toggle() = onChange(!isDark)
}

val LocalThemeController = compositionLocalOf { ThemeController(false) {} }

object ThemePrefs {
    private const val FILE = "theme_prefs"
    private const val KEY = "dark"

    fun load(context: Context, systemDark: Boolean): Boolean {
        val p = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        return if (p.contains(KEY)) p.getBoolean(KEY, systemDark) else systemDark
    }

    fun save(context: Context, dark: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY, dark).apply()
    }
}

@Composable
fun TrikeTrackTheme(darkTheme: Boolean = false, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
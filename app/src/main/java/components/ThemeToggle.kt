package com.batstate.triketrack.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.batstate.triketrack.ui.theme.DarkSurface
import com.batstate.triketrack.ui.theme.Gold
import com.batstate.triketrack.ui.theme.Gray100
import com.batstate.triketrack.ui.theme.Ink900
import com.batstate.triketrack.ui.theme.LocalThemeController

@Composable
fun ThemeToggle(modifier: Modifier = Modifier) {
    val theme = LocalThemeController.current
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (theme.isDark) DarkSurface else Gray100)
            .clickable { theme.toggle() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (theme.isDark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
            contentDescription = if (theme.isDark) "Switch to light mode" else "Switch to dark mode",
            tint = if (theme.isDark) Gold else Ink900,
            modifier = Modifier.size(22.dp)
        )
    }
}
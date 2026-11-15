package com.batstate.triketrack.ui.nav

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.batstate.triketrack.ui.theme.Gold
import com.batstate.triketrack.ui.theme.Ink

private fun Tab.icon(): ImageVector = when (this) {
    Tab.HOME -> Icons.Outlined.Home
    Tab.HISTORY -> Icons.Outlined.History
    Tab.PROFILE -> Icons.Outlined.Person
}

@Composable
fun FloatingNavBar(
    selected: Tab,
    networkLabel: String,
    onSelect: (Tab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .shadow(8.dp, RoundedCornerShape(50))
                .background(Ink, RoundedCornerShape(50))
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Tab.values().forEach { tab ->
                val active = tab == selected
                Row(
                    modifier = Modifier
                        .background(
                            if (active) Gold else Color.Transparent,
                            RoundedCornerShape(50)
                        )
                        .clickable { onSelect(tab) }
                        .padding(
                            horizontal = if (active) 18.dp else 14.dp,
                            vertical = 12.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = tab.icon(),
                        contentDescription = tab.label,
                        tint = if (active) Ink else Color(0xFFB0B8BC)
                    )
                    if (active) {
                        Text(tab.label, color = Ink, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .size(52.dp)
                .shadow(8.dp, CircleShape)
                .background(Ink, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(networkLabel, color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}
package com.batstate.triketrack.ui.passenger

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.batstate.triketrack.ui.components.ConnectionBubble
import com.batstate.triketrack.ui.components.NavIsland
import com.batstate.triketrack.ui.components.NavTab
import com.batstate.triketrack.ui.components.PlateTag
import com.batstate.triketrack.ui.theme.Gold
import com.batstate.triketrack.ui.theme.Gray100
import com.batstate.triketrack.ui.theme.Gray200
import com.batstate.triketrack.ui.theme.Gray300
import com.batstate.triketrack.ui.theme.Gray500
import com.batstate.triketrack.ui.theme.Gray600
import com.batstate.triketrack.ui.theme.Ink800
import com.batstate.triketrack.ui.theme.Ink900
import com.batstate.triketrack.ui.theme.Nunito
import com.batstate.triketrack.ui.theme.PaytoneOne
import com.batstate.triketrack.ui.theme.TealNight
import com.batstate.triketrack.ui.theme.TrikeIcons
import com.batstate.triketrack.ui.theme.White

private data class Trip(
    val initials: String,
    val name: String,
    val plate: String,
    val time: String
)

private data class TripGroup(val label: String, val trips: List<Trip>)

// Sample data muna. Firebase ang magiging source nito mamaya.
private val sampleGroups = listOf(
    TripGroup(
        "TODAY",
        listOf(Trip("BM", "Ben Mercado", "4821 KX", "7:42 AM"))
    ),
    TripGroup(
        "YESTERDAY",
        listOf(
            Trip("RC", "Rolando Castillo", "7310 MN", "5:18 PM"),
            Trip("JM", "Jun Maranan", "2296 BT", "7:35 AM")
        )
    ),
    TripGroup(
        "SAT, NOV 7",
        listOf(
            Trip("EA", "Efren Aguila", "5583 GH", "6:50 PM"),
            Trip("BM", "Ben Mercado", "4821 KX", "12:10 PM")
        )
    ),
    TripGroup(
        "THU, NOV 5",
        listOf(
            Trip("JM", "Jun Maranan", "2296 BT", "4:05 PM"),
            Trip("RC", "Rolando Castillo", "7310 MN", "7:20 AM")
        )
    )
)

@Composable
fun PassengerHistoryScreen(onNavigate: (NavTab) -> Unit = {}) {
    // Dark status bar icons sa light screen na ito
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = (view.context as Activity).window
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = true
        onDispose { controller.isAppearanceLightStatusBars = false }
    }

    var filter by remember { mutableStateOf("All") }
    val groups = if (filter == "This week") sampleGroups.take(3) else sampleGroups

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 150.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Ride history", color = Ink900, fontFamily = PaytoneOne, fontSize = 28.sp)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(Gray100, CircleShape)
                        .clickable { },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(TrikeIcons.Calendar, "Pick a date", tint = Ink900, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(Modifier.height(20.dp))

            // Summary card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TealNight, RoundedCornerShape(28.dp))
                    .padding(20.dp)
            ) {
                Text(
                    text = "THIS MONTH",
                    color = Gray300,
                    fontFamily = Nunito,
                    fontSize = 12.sp,
                    letterSpacing = 1.2.sp
                )
                Spacer(Modifier.height(4.dp))
                Text("12 rides", color = White, fontFamily = PaytoneOne, fontSize = 32.sp)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("₱195", "Total fares", Gold, Modifier.weight(1f))
                    StatTile("4", "Riders", White, Modifier.weight(1f))
                    StatTile("13", "Passengers", White, Modifier.weight(1f))
                }
            }

            Spacer(Modifier.height(24.dp))

            // Filters
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("All", "This week", "This month").forEach { label ->
                    FilterPill(label, selected = filter == label) { filter = label }
                }
            }

            // Trips
            groups.forEach { group ->
                Spacer(Modifier.height(24.dp))
                Text(
                    text = group.label,
                    color = Gray500,
                    fontFamily = Nunito,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.2.sp
                )
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    group.trips.forEach { trip -> TripRow(trip) }
                }
            }
        }

        // Nav island + connection bubble
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NavIsland(active = NavTab.History, onSelect = onNavigate)
            ConnectionBubble()
        }
    }
}

@Composable
private fun StatTile(
    value: String,
    label: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(value, color = valueColor, fontFamily = PaytoneOne, fontSize = 20.sp)
        Text(label, color = Gray300, fontFamily = Nunito, fontSize = 12.sp)
    }
}

@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) Ink900 else Gray100)
            .clickable { onClick() }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) White else Gray600,
            fontFamily = Nunito,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp
        )
    }
}

@Composable
private fun TripRow(trip: Trip) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .background(White, shape)
            .border(1.dp, Gray200, shape)
            .padding(start = 14.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(Ink800, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(trip.initials, color = Gold, fontFamily = PaytoneOne, fontSize = 14.sp)
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(trip.name, color = Ink900, fontFamily = PaytoneOne, fontSize = 15.sp)
            PlateTag(trip.plate)
        }
        Text(trip.time, color = Gray500, fontFamily = Nunito, fontSize = 13.sp)
    }
}
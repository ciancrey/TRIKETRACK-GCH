package com.batstate.triketrack.ui.passenger

import android.app.Activity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.batstate.triketrack.data.MyProfile
import com.batstate.triketrack.data.UserRepo
import com.batstate.triketrack.ui.components.ConnectionBubble
import com.batstate.triketrack.ui.components.GchMap
import com.batstate.triketrack.ui.components.MarkerType
import com.batstate.triketrack.ui.components.NavIsland
import com.batstate.triketrack.ui.components.NavTab
import com.batstate.triketrack.ui.components.PlateTag
import com.batstate.triketrack.ui.components.TrikeMarker
import com.batstate.triketrack.ui.components.WeatherStrip
import com.batstate.triketrack.ui.theme.Gold
import com.batstate.triketrack.ui.theme.GoldDeep
import com.batstate.triketrack.ui.theme.Gray100
import com.batstate.triketrack.ui.theme.Gray200
import com.batstate.triketrack.ui.theme.Gray500
import com.batstate.triketrack.ui.theme.Gray600
import com.batstate.triketrack.ui.theme.Ink800
import com.batstate.triketrack.ui.theme.Ink900
import com.batstate.triketrack.ui.theme.Nunito
import com.batstate.triketrack.ui.theme.PaytoneOne
import com.batstate.triketrack.ui.theme.Teal
import com.batstate.triketrack.ui.theme.TealDeep
import com.batstate.triketrack.ui.theme.TealSoft
import com.batstate.triketrack.ui.theme.TrikeIcons
import com.batstate.triketrack.ui.theme.White

@Composable
fun PassengerHomeScreen(
    onRequestRide: () -> Unit = {},
    onNavigate: (NavTab) -> Unit = {}
) {
    // Dark status bar icons sa light screen na ito
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = (view.context as Activity).window
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = true
        onDispose { controller.isAppearanceLightStatusBars = false }
    }

    // Totoong pangalan ng naka-login na passenger
    var me by remember { mutableStateOf<MyProfile?>(null) }
    LaunchedEffect(Unit) {
        me = try { UserRepo.me() } catch (e: Exception) { null }
    }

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
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 150.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            HomeHeader(
                name = me?.firstName ?: "",
                initials = me?.initials ?: ""
            )
            PickupCard(onRequestRide)
            LiveMapSection()
            NearestTricycles()
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Weather in GCH", color = Ink900, fontFamily = PaytoneOne, fontSize = 16.sp)
                    Text("Batangas City", color = Gray500, fontFamily = Nunito, fontSize = 12.sp)
                }
                WeatherStrip()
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
            NavIsland(active = NavTab.Home, onSelect = onNavigate)
            ConnectionBubble()
        }
    }
}

// ───────────── Header ─────────────

@Composable
private fun HomeHeader(name: String, initials: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(Teal, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(initials, color = White, fontFamily = PaytoneOne, fontSize = 15.sp)
            }
            Column {
                Text("Good morning,", color = Gray500, fontFamily = Nunito, fontSize = 12.sp)
                Text(name, color = Ink900, fontFamily = PaytoneOne, fontSize = 18.sp)
            }
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(Gray100, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(TrikeIcons.Bell, "Notifications", tint = Ink900, modifier = Modifier.size(20.dp))
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 10.dp, end = 9.dp)
                    .size(9.dp)
                    .background(Gold, CircleShape)
            )
        }
    }
}

// ───────────── Pickup card ─────────────

@Composable
private fun PickupCard(onRequestRide: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(10.dp, shape, spotColor = Ink900.copy(alpha = 0.25f))
            .background(White, shape)
            .border(1.dp, Gray200, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(TealSoft, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(TrikeIcons.Pin, null, tint = Teal, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f)) {
                Text("Pickup point", color = Gray500, fontFamily = Nunito, fontSize = 12.sp)
                Text("Narra St., near Dorm 3", color = Ink900, fontFamily = PaytoneOne, fontSize = 15.sp)
            }
            Icon(TrikeIcons.ChevronDown, null, tint = Gray500, modifier = Modifier.size(20.dp))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SpotChip("Narra St.", TrikeIcons.Home, selected = true)
            SpotChip("Dorm 3", TrikeIcons.Pin)
            SpotChip("Main Gate", TrikeIcons.Pin)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(Teal, RoundedCornerShape(28.dp))
                .clickable { onRequestRide() },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
        ) {
            Icon(TrikeIcons.Send, null, tint = White, modifier = Modifier.size(20.dp))
            Text("Request a ride", color = White, fontFamily = PaytoneOne, fontSize = 16.sp)
        }
    }
}

@Composable
private fun SpotChip(label: String, icon: ImageVector, selected: Boolean = false) {
    Row(
        modifier = Modifier
            .height(30.dp)
            .background(if (selected) TealSoft else Gray100, RoundedCornerShape(15.dp))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) TealDeep else Gray600,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            color = if (selected) TealDeep else Gray600,
            fontFamily = Nunito,
            fontSize = 12.sp
        )
    }
}

// ───────────── Live map ─────────────

@Composable
private fun LiveMapSection() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Tricycles near you", color = Ink900, fontFamily = PaytoneOne, fontSize = 16.sp)
            Box(
                modifier = Modifier
                    .height(30.dp)
                    .background(TealSoft, RoundedCornerShape(15.dp))
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Live", color = TealDeep, fontFamily = Nunito, fontSize = 12.sp)
            }
        }

        GchMap(Modifier.fillMaxWidth().height(400.dp)) {
            // Putol-putol na gold na linya papunta sa pinakamalapit na tricycle
            Canvas(Modifier.matchParentSizeCompat()) {
                drawLine(
                    color = Gold,
                    start = androidx.compose.ui.geometry.Offset(149.dp.toPx(), 123.dp.toPx()),
                    end = androidx.compose.ui.geometry.Offset(279.dp.toPx(), 117.dp.toPx()),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(6.dp.toPx(), 6.dp.toPx())
                    )
                )
            }

            TrikeMarker(MarkerType.Available, Modifier.offset(85.dp, 187.dp))
            TrikeMarker(MarkerType.Available, Modifier.offset(237.dp, 187.dp))
            TrikeMarker(MarkerType.Available, Modifier.offset(127.dp, 101.dp))
            TrikeMarker(MarkerType.Available, Modifier.offset(237.dp, 299.dp))
            TrikeMarker(MarkerType.Full, Modifier.offset(299.dp, 211.dp))
            TrikeMarker(MarkerType.You, Modifier.offset(257.dp, 95.dp))

            // "5 tricycles on duty"
            Row(
                modifier = Modifier
                    .offset(11.dp, 11.dp)
                    .shadow(6.dp, RoundedCornerShape(15.dp))
                    .background(White, RoundedCornerShape(15.dp))
                    .height(30.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(TrikeIcons.Trike, null, tint = Ink900, modifier = Modifier.size(14.dp))
                Text("5 tricycles on duty", color = Ink900, fontFamily = Nunito, fontSize = 12.sp)
            }

            // "Nearest · 2 min away"
            Row(
                modifier = Modifier
                    .offset(11.dp, 355.dp)
                    .background(Ink900, RoundedCornerShape(15.dp))
                    .height(30.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(TrikeIcons.Clock, null, tint = Gold, modifier = Modifier.size(14.dp))
                Text("Nearest · 2 min away", color = White, fontFamily = Nunito, fontSize = 12.sp)
            }

            // Locate button
            Box(
                modifier = Modifier
                    .offset(311.dp, 347.dp)
                    .size(40.dp)
                    .shadow(8.dp, CircleShape)
                    .background(White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(TrikeIcons.Locate, "Locate me", tint = Ink900, modifier = Modifier.size(20.dp))
            }
        }
    }
}

// Pantulong para sa Canvas sa loob ng BoxScope
private fun Modifier.matchParentSizeCompat(): Modifier = this.fillMaxSize()

// ───────────── Nearest tricycles ─────────────

@Composable
private fun NearestTricycles() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Nearest tricycles", color = Ink900, fontFamily = PaytoneOne, fontSize = 16.sp)
            Text(
                "See all",
                color = Teal,
                fontFamily = PaytoneOne,
                fontSize = 13.sp,
                modifier = Modifier.clickable { }
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            TricycleRow("BM", "Ben Mercado", "4821 KX", "2 min")
            TricycleRow("JM", "Jun Maranan", "2296 BT", "4 min")
            TricycleRow("RC", "Rolando Castillo", "7310 MN", "Full", full = true)
        }
    }
}

@Composable
private fun TricycleRow(
    initials: String,
    name: String,
    plate: String,
    eta: String,
    full: Boolean = false
) {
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
            Text(initials, color = Gold, fontFamily = PaytoneOne, fontSize = 14.sp)
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(name, color = Ink900, fontFamily = PaytoneOne, fontSize = 15.sp)
            PlateTag(plate)
        }
        Text(
            text = eta,
            color = if (full) GoldDeep else Teal,
            fontFamily = PaytoneOne,
            fontSize = 13.sp
        )
    }
}
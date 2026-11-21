package com.batstate.triketrack.ui.rider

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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.batstate.triketrack.ui.components.TrikeMarker
import com.batstate.triketrack.ui.components.WeatherStrip
import com.batstate.triketrack.ui.theme.Danger
import com.batstate.triketrack.ui.theme.Gold
import com.batstate.triketrack.ui.theme.GoldDeep
import com.batstate.triketrack.ui.theme.GoldSoft
import com.batstate.triketrack.ui.theme.Gray100
import com.batstate.triketrack.ui.theme.Gray200
import com.batstate.triketrack.ui.theme.Gray300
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
import kotlinx.coroutines.delay

private enum class RiderState { Off, Waiting, Request, Taken }

@Composable
fun RiderHomeScreen(
    onNavigate: (NavTab) -> Unit = {},
    onAccept: () -> Unit = {},
    onEarnings: () -> Unit = {}
) {
    // Dark status bar icons sa light screen na ito
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = (view.context as Activity).window
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = true
        onDispose { controller.isAppearanceLightStatusBars = false }
    }

    var state by rememberSaveable { mutableStateOf(RiderState.Off) }
    var secondsLeft by remember { mutableStateOf(15) }
    val onDuty = state != RiderState.Off

    // Totoong pangalan ng naka-login na rider
    var me by remember { mutableStateOf<MyProfile?>(null) }
    LaunchedEffect(Unit) {
        me = try { UserRepo.me() } catch (e: Exception) { null }
    }

    // Simulation ng pagdating ng request (papalitan ng totoong request sa susunod na stage)
    LaunchedEffect(state) {
        when (state) {
            RiderState.Waiting -> {
                delay(3000)
                secondsLeft = 15
                state = RiderState.Request
            }
            RiderState.Request -> {
                while (secondsLeft > 0) {
                    delay(1000)
                    secondsLeft -= 1
                }
                state = RiderState.Taken
            }
            RiderState.Taken -> {
                delay(8000)
                state = RiderState.Waiting
            }
            RiderState.Off -> {}
        }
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
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            RiderHeader(
                name = me?.firstName ?: "",
                initials = me?.initials ?: "",
                onEarnings = onEarnings
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DutyOption(
                    title = "On duty",
                    subtitle = if (onDuty) "Visible on the map" else "Tap to go live",
                    selected = onDuty,
                    isOn = true,
                    modifier = Modifier.weight(1f)
                ) { if (!onDuty) state = RiderState.Waiting }
                DutyOption(
                    title = "Off duty",
                    subtitle = if (onDuty) "Stop sharing" else "Hidden on map",
                    selected = !onDuty,
                    isOn = false,
                    modifier = Modifier.weight(1f)
                ) { state = RiderState.Off }
            }

            // Toast: request taken
            if (state == RiderState.Taken) TakenToast()

            // Info note
            DutyNote(onDuty)

            if (!onDuty) {
                // ───── OFF DUTY ─────
                SectionHeader("Your area") { Pill("Hidden", Gray100, Gray600) }
                HiddenMap()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Today", color = Ink900, fontFamily = PaytoneOne, fontSize = 16.sp)
                    Text(
                        "See earnings",
                        color = GoldDeep,
                        fontFamily = PaytoneOne,
                        fontSize = 13.sp,
                        modifier = Modifier.clickable { onEarnings() }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TodayTile("8", "Trips", Modifier.weight(1f))
                    TodayTile("12", "Passengers", Modifier.weight(1f))
                    TodayTile("3h 20m", "Online", Modifier.weight(1f))
                }
            } else {
                // ───── ON DUTY ─────
                val newCount = when (state) {
                    RiderState.Request -> 2
                    RiderState.Taken -> 1
                    else -> 0
                }
                SectionHeader("Pickup requests near you") {
                    Pill("$newCount new", GoldSoft, GoldDeep)
                }
                LiveRequestMap(state)

                when (state) {
                    RiderState.Request -> {
                        RequestCard(
                            secondsLeft = secondsLeft,
                            onDecline = { state = RiderState.Waiting },
                            onAccept = { state = RiderState.Waiting; onAccept() }
                        )
                        Text("Also waiting", color = Ink900, fontFamily = PaytoneOne, fontSize = 16.sp)
                        AlsoWaitingRow()
                    }
                    else -> WaitingCard()
                }
            }

            // Weather
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Weather in GCH", color = Ink900, fontFamily = PaytoneOne, fontSize = 16.sp)
                Text("Batangas City", color = Gray500, fontFamily = Nunito, fontSize = 12.sp)
            }
            WeatherStrip()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TealSoft, RoundedCornerShape(18.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(TrikeIcons.Bell, null, tint = TealDeep, modifier = Modifier.size(20.dp))
                Text(
                    "Rain is expected around 3 PM. More students may request rides.",
                    color = TealDeep,
                    fontFamily = Nunito,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    lineHeight = 18.85.sp,
                    modifier = Modifier.weight(1f)
                )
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
private fun RiderHeader(name: String, initials: String, onEarnings: () -> Unit) {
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
                    .background(Ink800, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(initials, color = Gold, fontFamily = PaytoneOne, fontSize = 15.sp)
            }
            Column {
                Text("Good morning,", color = Gray500, fontFamily = Nunito, fontSize = 12.sp)
                Text(name, color = Ink900, fontFamily = PaytoneOne, fontSize = 18.sp)
            }
        }
        Row(
            modifier = Modifier
                .height(44.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Gold)
                .clickable { onEarnings() }
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(TrikeIcons.Chart, null, tint = Ink900, modifier = Modifier.size(18.dp))
            Column {
                Text("Earnings", color = Ink900.copy(alpha = 0.7f), fontFamily = Nunito, fontSize = 10.sp)
                Text("₱180 today", color = Ink900, fontFamily = PaytoneOne, fontSize = 14.sp)
            }
        }
    }
}

// ───────────── Duty switch ─────────────

@Composable
private fun DutyOption(
    title: String,
    subtitle: String,
    selected: Boolean,
    isOn: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    val bg = when {
        selected && isOn -> Teal
        selected && !isOn -> Ink900
        else -> Gray100
    }
    Row(
        modifier = modifier
            .height(64.dp)
            .clip(shape)
            .background(bg)
            .then(if (selected) Modifier else Modifier.border(1.dp, Gray200, shape))
            .clickable { onClick() }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(if (selected) White.copy(alpha = 0.18f) else White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(12.dp)
                    .background(
                        when {
                            selected && isOn -> Gold
                            isOn -> Teal
                            else -> Gray500
                        },
                        CircleShape
                    )
            )
        }
        Column {
            Text(
                title,
                color = if (selected) White else Ink900,
                fontFamily = PaytoneOne,
                fontSize = 15.sp
            )
            Text(
                subtitle,
                color = if (selected) White.copy(alpha = 0.75f) else Gray500,
                fontFamily = Nunito,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun DutyNote(onDuty: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (onDuty) TealSoft else Gray100, RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (onDuty) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .background(Teal.copy(alpha = 0.2f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .size(10.dp)
                        .background(Teal, CircleShape)
                )
            }
        } else {
            Icon(TrikeIcons.Eye, null, tint = Gray600, modifier = Modifier.size(20.dp))
        }
        Text(
            text = if (onDuty) "You're live · sharing your location every 5 seconds"
            else "You're off duty. Passengers can't see you on the map.",
            color = if (onDuty) TealDeep else Gray600,
            fontFamily = Nunito,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            lineHeight = 18.85.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SectionHeader(title: String, trailing: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = Ink900, fontFamily = PaytoneOne, fontSize = 16.sp)
        trailing()
    }
}

@Composable
private fun Pill(text: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier
            .height(30.dp)
            .background(bg, RoundedCornerShape(15.dp))
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = fg, fontFamily = Nunito, fontSize = 12.sp)
    }
}

@Composable
private fun TodayTile(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(Gray100, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(value, color = Ink900, fontFamily = PaytoneOne, fontSize = 20.sp)
        Text(label, color = Gray500, fontFamily = Nunito, fontSize = 12.sp)
    }
}

// ───────────── Maps ─────────────

@Composable
private fun HiddenMap() {
    GchMap(
        Modifier
            .fillMaxWidth()
            .height(380.dp)
    ) { sx ->
        TrikeMarker(MarkerType.Available, Modifier.offset((108f * sx).dp - 22.dp, 209.dp - 22.dp))
        TrikeMarker(MarkerType.Available, Modifier.offset((330f * sx).dp - 22.dp, 231.dp - 22.dp))
        Box(
            Modifier
                .matchParentSize()
                .background(White.copy(alpha = 0.65f))
        )
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 40.dp)
                .shadow(12.dp, RoundedCornerShape(24.dp), spotColor = Ink900.copy(alpha = 0.25f))
                .background(White, RoundedCornerShape(24.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(Gray100, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(TrikeIcons.Trike, null, tint = Gray500, modifier = Modifier.size(26.dp))
            }
            Text("You're hidden", color = Ink900, fontFamily = PaytoneOne, fontSize = 17.sp)
            Text(
                "Tap On duty to appear on the map and get pickup requests.",
                color = Gray600,
                fontFamily = Nunito,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun LiveRequestMap(state: RiderState) {
    GchMap(
        Modifier
            .fillMaxWidth()
            .height(380.dp)
    ) { sx ->
        if (state == RiderState.Request) {
            Canvas(Modifier.matchParentSize()) {
                drawLine(
                    color = Gold,
                    start = Offset(150.dp.toPx() * sx, 120.dp.toPx()),
                    end = Offset(250.dp.toPx() * sx, 120.dp.toPx()),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(6.dp.toPx(), 6.dp.toPx())
                    )
                )
            }
        }

        TrikeMarker(MarkerType.Available, Modifier.offset((108f * sx).dp - 22.dp, 209.dp - 22.dp))
        TrikeMarker(MarkerType.Available, Modifier.offset((330f * sx).dp - 22.dp, 231.dp - 22.dp))

        // Ako (rider)
        Box(
            modifier = Modifier
                .offset((259f * sx).dp - 36.dp, 119.dp - 36.dp)
                .size(72.dp)
                .background(Gold.copy(alpha = 0.25f), CircleShape)
        )
        Box(
            modifier = Modifier
                .offset((259f * sx).dp - 22.dp, 119.dp - 22.dp)
                .size(44.dp)
                .shadow(6.dp, CircleShape)
                .background(White, CircleShape)
                .padding(3.dp)
                .background(Ink900, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(TrikeIcons.Trike, null, tint = Gold, modifier = Modifier.size(22.dp))
        }

        // Numbered pickup pins
        if (state == RiderState.Request) {
            NumberPin(2, Modifier.offset((150f * sx).dp - 16.dp, 98.dp - 16.dp))
        }
        if (state == RiderState.Request || state == RiderState.Taken) {
            NumberPin(1, Modifier.offset((259f * sx).dp - 16.dp, 295.dp - 16.dp))
        }
    }
}

@Composable
private fun NumberPin(number: Int, modifier: Modifier = Modifier) {
    val pinShape = RoundedCornerShape(
        topStartPercent = 50,
        topEndPercent = 50,
        bottomEndPercent = 50,
        bottomStartPercent = 0
    )
    Box(modifier.size(32.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .rotate(-45f)
                .background(Gold, pinShape)
        )
        Box(
            modifier = Modifier
                .size(18.dp)
                .background(Ink900, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("$number", color = White, fontFamily = PaytoneOne, fontSize = 11.sp)
        }
    }
}

// ───────────── Request cards ─────────────

@Composable
private fun RequestCard(secondsLeft: Int, onDecline: () -> Unit, onAccept: () -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    val timer = "0:${secondsLeft.toString().padStart(2, '0')}"
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(14.dp, shape, spotColor = Ink900.copy(alpha = 0.4f))
            .background(Ink900, shape)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "NEW PICKUP REQUEST",
                color = Gold,
                fontFamily = Nunito,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 1.2.sp
            )
            Row(
                modifier = Modifier
                    .height(28.dp)
                    .background(White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(TrikeIcons.Clock, null, tint = Gold, modifier = Modifier.size(14.dp))
                Text(timer, color = White, fontFamily = PaytoneOne, fontSize = 13.sp)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(TealSoft, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("AR", color = TealDeep, fontFamily = PaytoneOne, fontSize = 16.sp)
            }
            Column(Modifier.weight(1f)) {
                Text("Andrea Reyes", color = White, fontFamily = PaytoneOne, fontSize = 18.sp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(TrikeIcons.Pin, null, tint = Gold, modifier = Modifier.size(14.dp))
                    Text(
                        "Narra St., near Dorm 3",
                        color = Gray300,
                        fontFamily = Nunito,
                        fontSize = 13.sp
                    )
                }
            }
            Text("₱30", color = Gold, fontFamily = PaytoneOne, fontSize = 28.sp)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DarkChip("2 passengers", TrikeIcons.Users)
            DarkChip("Heavy load", TrikeIcons.Package)
        }
        DarkChip("350 m away", TrikeIcons.Navigation)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .border(1.5.dp, White.copy(alpha = 0.4f), RoundedCornerShape(28.dp))
                    .clickable { onDecline() },
                contentAlignment = Alignment.Center
            ) {
                Text("Decline", color = White, fontFamily = PaytoneOne, fontSize = 16.sp)
            }
            Row(
                modifier = Modifier
                    .weight(1.6f)
                    .height(56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Gold)
                    .clickable { onAccept() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                Icon(TrikeIcons.Check, null, tint = Ink900, modifier = Modifier.size(20.dp))
                Text("TAP TO ACCEPT", color = Ink900, fontFamily = PaytoneOne, fontSize = 16.sp)
            }
        }

        Text(
            text = "The first rider to accept gets this ride. It disappears for everyone else.",
            color = Gray300,
            fontFamily = Nunito,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun DarkChip(label: String, icon: ImageVector) {
    Row(
        modifier = Modifier
            .height(30.dp)
            .background(White.copy(alpha = 0.12f), RoundedCornerShape(15.dp))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, null, tint = Gold, modifier = Modifier.size(14.dp))
        Text(label, color = White, fontFamily = Nunito, fontSize = 12.sp)
    }
}

@Composable
private fun AlsoWaitingRow() {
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
                .background(TealSoft, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("PD", color = TealDeep, fontFamily = PaytoneOne, fontSize = 14.sp)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Paolo Dimaculangan", color = Ink900, fontFamily = PaytoneOne, fontSize = 15.sp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(TrikeIcons.Pin, null, tint = GoldDeep, modifier = Modifier.size(14.dp))
                Text(
                    "Molave St., near Dorm 1",
                    color = Gray600,
                    fontFamily = Nunito,
                    fontSize = 12.sp
                )
            }
        }
        Text("1 pax · ₱15", color = Gray600, fontFamily = Nunito, fontSize = 13.sp)
    }
}

@Composable
private fun TakenToast() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(10.dp, RoundedCornerShape(24.dp), spotColor = Ink900.copy(alpha = 0.3f))
            .background(Ink900, RoundedCornerShape(24.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(Danger.copy(alpha = 0.22f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(TrikeIcons.X, null, tint = Danger, modifier = Modifier.size(20.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Request taken", color = White, fontFamily = PaytoneOne, fontSize = 16.sp)
            Text(
                "Andrea Reyes's ride (Narra St.) was accepted by another rider.",
                color = Gray300,
                fontFamily = Nunito,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun WaitingCard() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Gray100, RoundedCornerShape(24.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(TealSoft, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(18.dp)
                    .background(Teal, CircleShape)
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Waiting for requests...", color = Ink900, fontFamily = PaytoneOne, fontSize = 16.sp)
            Text(
                "Stay on duty. You'll get an alert when a student nearby asks for a ride.",
                color = Gray600,
                fontFamily = Nunito,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
    }
}
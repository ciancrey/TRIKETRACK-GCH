package com.batstate.triketrack.ui.passenger

import android.app.Activity
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.batstate.triketrack.data.RideRepo
import com.batstate.triketrack.ui.theme.Danger
import com.batstate.triketrack.ui.theme.Gold
import com.batstate.triketrack.ui.theme.GoldDeep
import com.batstate.triketrack.ui.theme.Gray200
import com.batstate.triketrack.ui.theme.Gray300
import com.batstate.triketrack.ui.theme.Gray500
import com.batstate.triketrack.ui.theme.Gray600
import com.batstate.triketrack.ui.theme.Ink800
import com.batstate.triketrack.ui.theme.Ink900
import com.batstate.triketrack.ui.theme.Nunito
import com.batstate.triketrack.ui.theme.PaytoneOne
import com.batstate.triketrack.ui.theme.Teal
import com.batstate.triketrack.ui.theme.TealSoft
import com.batstate.triketrack.ui.theme.TrikeIcons
import com.batstate.triketrack.ui.theme.White
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun FindingRiderScreen(
    rideId: String,
    passengers: Int,
    heavyLoad: Boolean,
    total: Int,
    onCancel: () -> Unit = {},
    onFound: (rideId: String) -> Unit = {},
    onFailed: (reason: String) -> Unit = {}
) {
    // Dark status bar icons sa light screen na ito
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = (view.context as Activity).window
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = true
        onDispose { controller.isAppearanceLightStatusBars = false }
    }

    var seconds by remember { mutableStateOf(0) }
    var statusNote by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    // Timer UI
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            seconds += 1
        }
    }

    // Poll ride until accepted / terminal
    LaunchedEffect(rideId) {
        try {
            while (true) {
                val ride = RideRepo.getRide(rideId)
                when (ride.status) {
                    "requested" -> { /* keep waiting */ }
                    "accepted", "arrived", "picked_up" -> {
                        onFound(rideId)
                        return@LaunchedEffect
                    }
                    "cancelled", "no_rider", "no_show", "completed" -> {
                        onFailed(ride.status)
                        return@LaunchedEffect
                    }
                    else -> statusNote = "Status: ${ride.status}"
                }
                delay(2_000)
            }
        } catch (e: Exception) {
            statusNote = e.message?.take(80)
            delay(3_000)
        }
    }

    val timer = "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"

    val paxText = if (passengers == 1) "1 passenger" else "$passengers passengers"
    val summary = if (heavyLoad) "$paxText · Heavy load" else paxText

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(White)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Title
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 32.dp, end = 32.dp, top = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Finding a rider...",
                color = Ink900,
                fontFamily = PaytoneOne,
                fontSize = 28.sp,
                lineHeight = 35.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Your request was sent to riders on duty nearby. The first rider to accept will pick you up.",
                color = Gray600,
                fontFamily = Nunito,
                fontSize = 14.sp,
                lineHeight = 21.sp,
                textAlign = TextAlign.Center
            )
        }

        // Radar
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val side = if (maxWidth < maxHeight) maxWidth else maxHeight
            val k = side.value / 400f
            Radar(side = side, k = k, timer = timer)
        }

        // Bottom
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val cardShape = RoundedCornerShape(20.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(White, cardShape)
                    .border(1.dp, Gray200, cardShape)
                    .padding(horizontal = 14.dp, vertical = 14.dp),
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
                    Text(
                        "Narra St., near Dorm 3",
                        color = Ink900,
                        fontFamily = PaytoneOne,
                        fontSize = 15.sp
                    )
                    Text(summary, color = Gray500, fontFamily = Nunito, fontSize = 12.sp)
                }
                Text("₱$total", color = GoldDeep, fontFamily = PaytoneOne, fontSize = 18.sp)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .border(1.5.dp, Gray300, RoundedCornerShape(28.dp))
                    .clickable {
                        scope.launch {
                            try {
                                RideRepo.cancelRide(rideId)
                            } catch (_: Exception) {
                                // still leave the screen
                            }
                            onCancel()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Cancel request",
                    color = Danger,
                    fontFamily = PaytoneOne,
                    fontSize = 16.sp
                )
            }
        }
    }
}

@Composable
private fun Radar(side: androidx.compose.ui.unit.Dp, k: Float, timer: String) {
    val transition = rememberInfiniteTransition(label = "radar")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse"
    )

    Box(Modifier.size(side), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val c = center
            val u = size.width / 400f

            // Glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Gold.copy(alpha = 0.28f),
                        Gold.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = c,
                    radius = 200f * u
                ),
                radius = 200f * u,
                center = c
            )

            // Dashed rings
            val dash = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 7.dp.toPx()))
            drawCircle(Gold.copy(alpha = 0.45f), 124f * u, c, style = Stroke(1.dp.toPx(), pathEffect = dash))
            drawCircle(Gold.copy(alpha = 0.30f), 180f * u, c, style = Stroke(1.dp.toPx(), pathEffect = dash))

            // Pulse
            val r = (98f + (180f - 98f) * pulse) * u
            drawCircle(Gold.copy(alpha = 0.35f * (1f - pulse)), r, c, style = Stroke(2.dp.toPx()))

            // White disc with soft halo
            drawCircle(Gold.copy(alpha = 0.15f), 108f * u, c)
            drawCircle(Color.White, 98f * u, c)
        }

        // Gold timer circle
        Box(
            modifier = Modifier
                .size((148f * k).dp)
                .background(
                    Brush.linearGradient(listOf(Color(0xFFEECE80), Gold, GoldDeep)),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(timer, color = Ink900, fontFamily = PaytoneOne, fontSize = 40.sp)
                Text("searching", color = Ink800, fontFamily = Nunito, fontSize = 13.sp)
            }
        }

        // Riders around the radar
        RiderBubble("BM", "Kuya Ben", -152f, -95f, k)
        RiderBubble("JM", "Mang Jun", 141f, -110f, k)
        RiderBubble("EA", "Efren", -159f, 86f, k)
        RiderBubble("RC", "Rolly", 159f, 86f, k)
    }
}

@Composable
private fun RiderBubble(initials: String, name: String, dx: Float, dy: Float, k: Float) {
    Box(
        modifier = Modifier
            .offset((dx * k).dp, (dy * k).dp)
            .size(46.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .shadow(6.dp, CircleShape)
                .background(Ink800, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(initials, color = Gold, fontFamily = PaytoneOne, fontSize = 15.sp)
        }
        Text(
            text = name,
            color = Gray600,
            fontFamily = Nunito,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .requiredWidth(90.dp)
                .offset(y = 38.dp)
        )
    }
}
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
import com.batstate.triketrack.data.CampusPins
import com.batstate.triketrack.data.RideRepo
import com.batstate.triketrack.data.RideRow
import com.batstate.triketrack.ui.theme.Tk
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
    val view = LocalView.current
    val darkUi = Tk.isDark
    DisposableEffect(darkUi) {
        val window = (view.context as Activity).window
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !darkUi
        onDispose { controller.isAppearanceLightStatusBars = false }
    }

    var seconds by remember { mutableStateOf(0) }
    var statusNote by remember { mutableStateOf<String?>(null) }
    var currentRide by remember { mutableStateOf<RideRow?>(null) }
    var cancelling by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // Timer UI
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            seconds += 1
        }
    }

    // Trigger backend rebroadcast (at 15s) and no_rider expiry (at 30s) if no cron runs expire_requests()
    LaunchedEffect(rideId) {
        delay(16_000)
        runCatching { RideRepo.expireRequests() }
        delay(16_000)
        runCatching { RideRepo.expireRequests() }
    }

    // Supabase Realtime subscription with automatic reconnect
    LaunchedEffect(rideId) {
        while (true) {
            try {
                statusNote = null
                RideRepo.observeRide(rideId).collect { ride ->
                    currentRide = ride
                    when (ride.status) {
                        "requested" -> {
                            statusNote = if (ride.rebroadcastCount > 0) {
                                "Still searching nearby riders…"
                            } else null
                        }
                        "accepted", "arrived", "picked_up" -> {
                            onFound(rideId)
                            return@collect
                        }
                        "cancelled", "no_rider", "no_show", "completed" -> {
                            onFailed(ride.status)
                            return@collect
                        }
                    }
                }
                val latest = currentRide
                if (latest != null && latest.status != "requested") {
                    return@LaunchedEffect
                }
            } catch (e: Exception) {
                statusNote = if (RideRepo.isNetworkError(e)) "No internet. Reconnecting…" else "Reconnecting…"
                delay(2_500)
            }
        }
    }

    val timer = "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
    val displayTotal = currentRide?.total ?: total
    val pickupLabel = CampusPins.labelFor(currentRide?.pickupLat, currentRide?.pickupLng)

    val paxText = if (passengers == 1) "1 passenger" else "$passengers passengers"
    val summary = if (heavyLoad) "$paxText · Heavy load" else paxText

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Tk.bg)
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
                color = Tk.ink,
                fontFamily = PaytoneOne,
                fontSize = 28.sp,
                lineHeight = 35.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = statusNote
                    ?: "Your request was sent to riders on duty nearby. The first rider to accept will pick you up.",
                color = Tk.sub,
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
                    .background(Tk.card, cardShape)
                    .border(1.dp, Tk.line, cardShape)
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(Tk.tealSoft, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(TrikeIcons.Pin, null, tint = Teal, modifier = Modifier.size(20.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        pickupLabel,
                        color = Tk.ink,
                        fontFamily = PaytoneOne,
                        fontSize = 15.sp
                    )
                    Text(summary, color = Tk.muted, fontFamily = Nunito, fontSize = 12.sp)
                }
                Text("₱$displayTotal", color = Tk.goldText, fontFamily = PaytoneOne, fontSize = 18.sp)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .border(1.5.dp, Tk.outline, RoundedCornerShape(28.dp))
                    .clickable(enabled = !cancelling) {
                        scope.launch {
                            cancelling = true
                            runCatching { RideRepo.cancelRide(rideId) }
                            onCancel()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (cancelling) "Cancelling…" else "Cancel request",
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

            val dash = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 7.dp.toPx()))
            drawCircle(Gold.copy(alpha = 0.45f), 124f * u, c, style = Stroke(1.dp.toPx(), pathEffect = dash))
            drawCircle(Gold.copy(alpha = 0.30f), 180f * u, c, style = Stroke(1.dp.toPx(), pathEffect = dash))

            val r = (98f + (180f - 98f) * pulse) * u
            drawCircle(Gold.copy(alpha = 0.35f * (1f - pulse)), r, c, style = Stroke(2.dp.toPx()))

            drawCircle(Gold.copy(alpha = 0.15f), 108f * u, c)
            drawCircle(Color.White, 98f * u, c)
        }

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
                Text(timer, color = Tk.ink, fontFamily = PaytoneOne, fontSize = 40.sp)
                Text("searching", color = Ink800, fontFamily = Nunito, fontSize = 13.sp)
            }
        }
    }
}
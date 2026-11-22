package com.batstate.triketrack.ui.rider

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.batstate.triketrack.data.CampusPins
import com.batstate.triketrack.data.ParticipantProfile
import com.batstate.triketrack.data.RideRepo
import com.batstate.triketrack.data.RideRow
import com.batstate.triketrack.ui.theme.Danger
import com.batstate.triketrack.ui.theme.Gold
import com.batstate.triketrack.ui.theme.GoldDeep
import com.batstate.triketrack.ui.theme.Gray100
import com.batstate.triketrack.ui.theme.Gray200
import com.batstate.triketrack.ui.theme.Gray300
import com.batstate.triketrack.ui.theme.Gray600
import com.batstate.triketrack.ui.theme.Ink900
import com.batstate.triketrack.ui.theme.MapBlock
import com.batstate.triketrack.ui.theme.MapLand
import com.batstate.triketrack.ui.theme.MapPark
import com.batstate.triketrack.ui.theme.MapRoad
import com.batstate.triketrack.ui.theme.Nunito
import com.batstate.triketrack.ui.theme.PaytoneOne
import com.batstate.triketrack.ui.theme.Teal
import com.batstate.triketrack.ui.theme.TealDeep
import com.batstate.triketrack.ui.theme.TealLight
import com.batstate.triketrack.ui.theme.TealSoft
import com.batstate.triketrack.ui.theme.TrikeIcons
import com.batstate.triketrack.ui.theme.White
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PickingUpScreen(
    rideId: String,
    onFinished: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = (view.context as Activity).window
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = true
        onDispose { controller.isAppearanceLightStatusBars = false }
    }

    var ride by remember { mutableStateOf<RideRow?>(null) }
    var passenger by remember { mutableStateOf<ParticipantProfile?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(rideId) {
        if (rideId.isBlank()) return@LaunchedEffect
        while (true) {
            try {
                RideRepo.observeRide(rideId).collect { updated ->
                    ride = updated
                    val pid = updated.passengerId
                    if (pid != null && passenger == null) {
                        passenger = runCatching { RideRepo.getProfile(pid) }.getOrNull()
                    }
                    if (updated.status in listOf("completed", "cancelled", "no_show")) {
                        onFinished()
                        return@collect
                    }
                }
                if (ride?.status in listOf("completed", "cancelled", "no_show")) {
                    return@LaunchedEffect
                }
            } catch (_: Exception) {
                delay(2_500)
            }
        }
    }

    val status = ride?.status ?: "accepted"
    val passengerName = passenger?.fullName ?: "Passenger"
    val passengerFirst = passengerName.trim().split(" ").firstOrNull().orEmpty().ifBlank { "Passenger" }
    val passengerInitials = pickupInitialsOf(passengerName)
    val passengerPhone = passenger?.phone?.takeIf { it.isNotBlank() }
    val pickupLabel = CampusPins.labelFor(ride?.pickupLat, ride?.pickupLng)
    val paxCount = ride?.passengers ?: 1
    val heavyLoad = ride?.heavyLoad ?: false
    val total = ride?.total ?: (paxCount * 15)

    val paxText = if (paxCount == 1) "1 passenger" else "$paxCount passengers"
    val tripSummary = buildString {
        append(paxText)
        if (heavyLoad) append(" · Heavy load")
        append(" · Cash")
    }

    val (topTitle, sheetTitle, sheetSub, primaryLabel, primaryNextStatus) = when (status) {
        "arrived" -> listOf(
            "At pickup · $passengerFirst",
            "Waiting for $passengerFirst",
            "Tap below once the passenger is onboard",
            "I've picked them up",
            "picked_up"
        )
        "picked_up" -> listOf(
            "On trip · $passengerFirst",
            "Drop off at Main Gate",
            "Collect ₱$total cash upon arrival",
            "Complete trip",
            "completed"
        )
        else -> listOf(
            "Picking up $passengerFirst",
            "Head to $pickupLabel",
            "Tap arrived once you reach the passenger",
            "I've arrived",
            "arrived"
        )
    }

    val (secondaryLabel, secondaryNextStatus) = when (status) {
        "arrived" -> "Can't find the passenger?" to "no_show"
        "accepted" -> "Cancel trip" to "cancelled"
        else -> null to null
    }

    fun triggerTransition(targetStatus: String) {
        if (busy) return
        scope.launch {
            busy = true
            error = null
            runCatching { RideRepo.transition(rideId, targetStatus) }
                .onSuccess {
                    if (targetStatus in listOf("completed", "cancelled", "no_show")) {
                        onFinished()
                    }
                }
                .onFailure {
                    error = it.message?.lineSequence()?.firstOrNull()?.take(120) ?: "Could not update ride status."
                }
            busy = false
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MapLand)
    ) {
        val w = maxWidth
        val h = maxHeight

        // ───── Mapa ─────
        Canvas(Modifier.fillMaxSize()) {
            val sx = size.width / 412f
            val sy = size.height / 917f
            val u = sx

            var y = 6f
            while (y * u < size.height) {
                var x = 6f
                while (x * u < size.width) {
                    drawRoundRect(
                        MapBlock,
                        Offset(x * u, y * u),
                        Size(32f * u, 24f * u),
                        CornerRadius(4f * u)
                    )
                    x += 40f
                }
                y += 34f
            }

            drawRoundRect(
                MapPark,
                Offset(55f * sx, 241f * sy),
                Size(135f * sx, 188f * sy),
                CornerRadius(26f * u)
            )

            drawLine(MapRoad, Offset(-10f * sx, 205f * sy), Offset(422f * sx, 188f * sy), strokeWidth = 18f * u)
            drawLine(MapRoad, Offset(-10f * sx, 415f * sy), Offset(422f * sx, 345f * sy), strokeWidth = 22f * u)
            drawLine(MapRoad, Offset(213f * sx, -10f * sy), Offset(213f * sx, 927f * sy), strokeWidth = 14f * u)
            drawLine(MapRoad, Offset(389f * sx, 185f * sy), Offset(389f * sx, 927f * sy), strokeWidth = 14f * u)

            val route = Path().apply {
                moveTo(240f * sx, 192f * sy)
                lineTo(372f * sx, 192f * sy)
                quadraticBezierTo(388f * sx, 192f * sy, 388f * sx, 208f * sy)
                lineTo(388f * sx, 322f * sy)
            }
            drawPath(
                route,
                TealLight.copy(alpha = 0.45f),
                style = Stroke(14.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                route,
                Teal,
                style = Stroke(6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        Text(
            text = "Park",
            color = Gray600,
            fontFamily = PaytoneOne,
            fontSize = 11.sp,
            modifier = Modifier.offset(x = w * (108f / 412f), y = h * (326f / 917f))
        )

        // Rider pin
        Box(
            modifier = Modifier
                .offset(x = w * (388f / 412f) - 36.dp, y = h * (331f / 917f) - 36.dp)
                .size(72.dp)
                .background(Gold.copy(alpha = 0.25f), CircleShape)
        )
        MapPin(
            fill = Ink900, tint = Gold,
            modifier = Modifier.offset(x = w * (388f / 412f) - 22.dp, y = h * (331f / 917f) - 22.dp)
        )

        // Passenger pin
        Box(
            modifier = Modifier
                .offset(x = w * (238f / 412f) - 16.dp, y = h * (172f / 917f) - 16.dp)
                .size(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .shadow(
                        4.dp,
                        RoundedCornerShape(
                            topStartPercent = 50, topEndPercent = 50,
                            bottomEndPercent = 50, bottomStartPercent = 0
                        )
                    )
                    .rotate(-45f)
                    .background(
                        Gold,
                        RoundedCornerShape(
                            topStartPercent = 50, topEndPercent = 50,
                            bottomEndPercent = 50, bottomStartPercent = 0
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .background(Ink900, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("$paxCount", color = White, fontFamily = PaytoneOne, fontSize = 11.sp)
            }
        }

        // ───── Live island (top) ─────
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 8.dp, start = 24.dp, end = 24.dp)
                .fillMaxWidth()
                .shadow(12.dp, RoundedCornerShape(32.dp))
                .background(Ink900, RoundedCornerShape(32.dp))
                .padding(start = 8.dp, end = 20.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Teal, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(TrikeIcons.Users, null, tint = White, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(topTitle, color = White, fontFamily = PaytoneOne, fontSize = 15.sp)
                Text(
                    "$pickupLabel · $paxText",
                    color = Gray300,
                    fontFamily = Nunito,
                    fontSize = 12.sp
                )
            }
            Text("₱$total", color = TealLight, fontFamily = PaytoneOne, fontSize = 20.sp)
        }

        // ───── Bottom sheet ─────
        val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .shadow(16.dp, sheetShape, spotColor = Ink900.copy(alpha = 0.3f))
                .background(White, sheetShape)
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 24.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(width = 40.dp, height = 4.dp)
                    .background(Gray200, RoundedCornerShape(2.dp))
            )
            Spacer(Modifier.height(16.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(TealSoft, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(TrikeIcons.Navigation, null, tint = Teal, modifier = Modifier.size(24.dp))
                }
                Column {
                    Text(sheetTitle, color = Ink900, fontFamily = PaytoneOne, fontSize = 18.sp)
                    Text(sheetSub, color = Gray600, fontFamily = Nunito, fontSize = 14.sp)
                }
            }

            Spacer(Modifier.height(14.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Gray200)
            )
            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(TealSoft, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(passengerInitials, color = TealDeep, fontFamily = PaytoneOne, fontSize = 17.sp)
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(passengerName, color = Ink900, fontFamily = PaytoneOne, fontSize = 18.sp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(TrikeIcons.Pin, null, tint = GoldDeep, modifier = Modifier.size(14.dp))
                        Text(pickupLabel, color = Gray600, fontFamily = Nunito, fontSize = 13.sp)
                    }
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(Gray100, CircleShape)
                        .clickable(enabled = passengerPhone != null) {
                            passengerPhone?.let { phone ->
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("sms:$phone")))
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(TrikeIcons.Message, "Message", tint = Ink900, modifier = Modifier.size(20.dp))
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(Teal, CircleShape)
                        .clickable(enabled = passengerPhone != null) {
                            passengerPhone?.let { phone ->
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(TrikeIcons.Phone, "Call", tint = White, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Gray100, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(TrikeIcons.Users, null, tint = Gray600, modifier = Modifier.size(18.dp))
                Text(
                    text = tripSummary,
                    color = Gray600,
                    fontFamily = Nunito,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f)
                )
                Text("₱$total", color = GoldDeep, fontFamily = PaytoneOne, fontSize = 16.sp)
            }

            error?.let { msg ->
                Spacer(Modifier.height(10.dp))
                Text(
                    text = msg,
                    color = Danger,
                    fontFamily = Nunito,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(if (busy) Teal.copy(alpha = 0.6f) else Teal)
                    .clickable(enabled = !busy) { triggerTransition(primaryNextStatus) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
            ) {
                Icon(TrikeIcons.Check, null, tint = White, modifier = Modifier.size(20.dp))
                Text(
                    if (busy) "Updating…" else primaryLabel,
                    color = White,
                    fontFamily = PaytoneOne,
                    fontSize = 16.sp
                )
            }

            if (secondaryLabel != null && secondaryNextStatus != null) {
                Spacer(Modifier.height(14.dp))
                Text(
                    text = secondaryLabel,
                    color = Gray600,
                    fontFamily = PaytoneOne,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !busy) { triggerTransition(secondaryNextStatus) }
                )
            }
        }
    }
}

private fun pickupInitialsOf(name: String): String {
    val parts = name.trim().split(" ").filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> (parts.first().take(1) + parts.last().take(1)).uppercase()
    }
}

@Composable
private fun MapPin(fill: Color, tint: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(44.dp)
            .shadow(6.dp, CircleShape)
            .background(White, CircleShape)
            .padding(3.dp)
            .background(fill, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(TrikeIcons.Trike, null, tint = tint, modifier = Modifier.size(22.dp))
    }
}
package com.batstate.triketrack.ui.passenger

import android.app.Activity
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.RectangleShape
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
import com.batstate.triketrack.data.RiderInfo
import com.batstate.triketrack.ui.components.ConnectionBubble
import com.batstate.triketrack.ui.components.MapGeo
import com.batstate.triketrack.ui.components.NavIsland
import com.batstate.triketrack.ui.components.NavTab
import com.batstate.triketrack.ui.components.OsmGchMap
import com.batstate.triketrack.ui.components.OsmPin
import com.batstate.triketrack.ui.components.PlateTag
import com.batstate.triketrack.ui.theme.Tk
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
import com.batstate.triketrack.ui.theme.TrikeIcons
import com.batstate.triketrack.ui.theme.White
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun RiderOnTheWayScreen(
    rideId: String,
    passengers: Int = 2,
    heavyLoad: Boolean = true,
    total: Int = 30,
    onNavigate: (NavTab) -> Unit = {},
    onDone: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val darkUi = Tk.isDark
    DisposableEffect(darkUi) {
        val window = (view.context as Activity).window
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !darkUi
        onDispose { controller.isAppearanceLightStatusBars = false }
    }

    var ride by remember { mutableStateOf<RideRow?>(null) }
    var riderProfile by remember { mutableStateOf<ParticipantProfile?>(null) }
    var riderInfo by remember { mutableStateOf<RiderInfo?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }

    // Subscribe to live ride status updates via Realtime
    LaunchedEffect(rideId) {
        if (rideId.isBlank()) return@LaunchedEffect
        while (true) {
            try {
                RideRepo.observeRide(rideId).collect { updated ->
                    ride = updated
                    val rId = updated.riderId
                    if (rId != null && riderProfile == null) {
                        riderProfile = runCatching { RideRepo.getProfile(rId) }.getOrNull()
                        riderInfo = runCatching { RideRepo.getRiderInfo(rId) }.getOrNull()
                    }
                    if (updated.status in listOf("completed", "cancelled", "no_show")) {
                        delay(2_500)
                        onDone()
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

    // Refresh assigned rider's live GPS coordinates every 5 seconds
    val activeRiderId = ride?.riderId
    LaunchedEffect(activeRiderId) {
        if (activeRiderId == null) return@LaunchedEffect
        while (true) {
            runCatching { RideRepo.getRiderInfo(activeRiderId) }
                .onSuccess { riderInfo = it }
            delay(5_000)
        }
    }

    val status = ride?.status ?: "accepted"
    val riderName = riderProfile?.fullName ?: "Assigned rider"
    val riderInitials = onTheWayInitialsOf(riderName)
    val riderPlate = riderInfo?.plate?.takeIf { it.isNotBlank() } ?: "PENDING"
    val riderBodyNo = riderInfo?.bodyNo?.takeIf { it.isNotBlank() }
    val riderPhone = riderProfile?.phone?.takeIf { it.isNotBlank() }

    val pickupLat = ride?.pickupLat ?: CampusPins.Narra.lat
    val pickupLng = ride?.pickupLng ?: CampusPins.Narra.lng
    val riderLat = riderInfo?.lastLat
    val riderLng = riderInfo?.lastLng

    val liveDistanceM = if (riderLat != null && riderLng != null) {
        MapGeo.distanceMeters(riderLat, riderLng, pickupLat, pickupLng)
    } else null
    val liveEtaLabel = liveDistanceM?.let { "${MapGeo.etaMinutes(it)} min" } ?: "Live"
    val liveDistText = liveDistanceM?.let {
        "${MapGeo.formatDistance(it)} away · about ${MapGeo.etaMinutes(it)} min"
    }

    val displayPax = ride?.passengers ?: passengers
    val displayHeavy = ride?.heavyLoad ?: heavyLoad
    val displayTotal = ride?.total ?: total

    val (pillTitle, sheetTitle, sheetSubtitle) = when (status) {
        "arrived" -> Triple("Rider arrived", "Your rider is here", "Meet your rider at the pickup point")
        "picked_up" -> Triple("Trip in progress", "Heading to drop-off", "Enjoy your ride · Pay cash on arrival")
        "completed" -> Triple("Trip completed", "You’ve arrived!", "Thank you for riding with TrikeTrack")
        "cancelled", "no_show" -> Triple("Ride ended", "Ride $status", "Returning to home screen…")
        else -> Triple("Rider arriving", "Your rider is on the way", liveDistText ?: "Heading to your pickup point")
    }

    val paxText = if (displayPax == 1) "1 passenger" else "$displayPax passengers"
    val summary = buildString {
        append(paxText)
        if (displayHeavy) append(" · Heavy load")
        append(" · Pay cash")
    }

    val pins = buildList {
        add(
            OsmPin(
                lat = pickupLat,
                lng = pickupLng,
                title = "Pickup",
                badge = "YOU",
                fillColor = AndroidColor.parseColor("#0F766E"),
                textColor = AndroidColor.WHITE
            )
        )
        if (riderLat != null && riderLng != null) {
            add(
                OsmPin(
                    lat = riderLat,
                    lng = riderLng,
                    title = riderName,
                    badge = riderInitials,
                    fillColor = AndroidColor.parseColor("#111827"),
                    textColor = AndroidColor.parseColor("#F5C451")
                )
            )
        }
    }

    val route = if (riderLat != null && riderLng != null) {
        listOf(riderLat to riderLng, pickupLat to pickupLng)
    } else emptyList()

    Box(modifier = Modifier.fillMaxSize()) {
        // Real live OpenStreetMap
        OsmGchMap(
            centerLat = pickupLat,
            centerLng = pickupLng,
            zoom = 17.0,
            pins = pins,
            route = route,
            routeColor = AndroidColor.parseColor("#D4A017"),
            shape = RectangleShape,
            modifier = Modifier.fillMaxSize()
        )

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
                    .background(Gold, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(TrikeIcons.Trike, null, tint = Ink900, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(pillTitle, color = White, fontFamily = PaytoneOne, fontSize = 15.sp)
                Text(
                    "$riderName · $riderPlate",
                    color = Gray300,
                    fontFamily = Nunito,
                    fontSize = 12.sp
                )
            }
            Text(liveEtaLabel, color = Gold, fontFamily = PaytoneOne, fontSize = 18.sp)
        }

        // ───── Bottom sheet ─────
        val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .shadow(16.dp, sheetShape, spotColor = Ink900.copy(alpha = 0.3f))
                .background(Tk.card, sheetShape)
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 118.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(width = 40.dp, height = 4.dp)
                    .background(Tk.line, RoundedCornerShape(2.dp))
            )
            Spacer(Modifier.height(16.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(Tk.goldSoft, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(TrikeIcons.Trike, null, tint = Tk.goldText, modifier = Modifier.size(24.dp))
                }
                Column {
                    Text(sheetTitle, color = Tk.ink, fontFamily = PaytoneOne, fontSize = 18.sp)
                    Text(sheetSubtitle, color = Tk.sub, fontFamily = Nunito, fontSize = 14.sp)
                }
            }

            Spacer(Modifier.height(14.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Tk.line)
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
                        .background(Ink800, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(riderInitials, color = Gold, fontFamily = PaytoneOne, fontSize = 17.sp)
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(riderName, color = Tk.ink, fontFamily = PaytoneOne, fontSize = 18.sp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlateTag(riderPlate)
                        if (riderBodyNo != null) {
                            Text(
                                "Body no. $riderBodyNo",
                                color = Tk.muted,
                                fontFamily = Nunito,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(Tk.soft, CircleShape)
                        .clickable(enabled = riderPhone != null) {
                            riderPhone?.let { phone ->
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("sms:$phone")))
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(TrikeIcons.Message, "Message", tint = Tk.ink, modifier = Modifier.size(20.dp))
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(Teal, CircleShape)
                        .clickable(enabled = riderPhone != null) {
                            riderPhone?.let { phone ->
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
                    .background(Tk.soft, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(TrikeIcons.Users, null, tint = Tk.sub, modifier = Modifier.size(18.dp))
                Text(
                    text = summary,
                    color = Tk.sub,
                    fontFamily = Nunito,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f)
                )
                Text("₱$displayTotal", color = Tk.goldText, fontFamily = PaytoneOne, fontSize = 16.sp)
            }

            if (status in listOf("accepted", "arrived")) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Cancel ride",
                    color = Danger,
                    fontFamily = PaytoneOne,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            scope.launch {
                                actionError = null
                                runCatching { RideRepo.cancelRide(rideId) }
                                    .onSuccess { onDone() }
                                    .onFailure { actionError = RideRepo.cleanError(it) }
                            }
                        }
                )
            }

            actionError?.let { msg ->
                Spacer(Modifier.height(6.dp))
                Text(
                    text = msg,
                    color = Danger,
                    fontFamily = Nunito,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // ───── Nav island + connection bubble ─────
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

private fun onTheWayInitialsOf(name: String): String {
    val parts = name.trim().split(" ").filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> (parts.first().take(1) + parts.last().take(1)).uppercase()
    }
}
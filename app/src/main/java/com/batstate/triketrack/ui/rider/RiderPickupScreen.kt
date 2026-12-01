package com.batstate.triketrack.ui.rider

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.location.Location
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.batstate.triketrack.data.CampusPins
import com.batstate.triketrack.data.ParticipantProfile
import com.batstate.triketrack.data.RideRepo
import com.batstate.triketrack.data.RideRow
import com.batstate.triketrack.ui.components.MapGeo
import com.batstate.triketrack.ui.components.OsmGchMap
import com.batstate.triketrack.ui.components.OsmPin
import com.batstate.triketrack.ui.theme.Tk
import com.batstate.triketrack.ui.theme.Danger
import com.batstate.triketrack.ui.theme.GoldDeep
import com.batstate.triketrack.ui.theme.Gray100
import com.batstate.triketrack.ui.theme.Gray200
import com.batstate.triketrack.ui.theme.Gray300
import com.batstate.triketrack.ui.theme.Gray600
import com.batstate.triketrack.ui.theme.Ink900
import com.batstate.triketrack.ui.theme.Nunito
import com.batstate.triketrack.ui.theme.PaytoneOne
import com.batstate.triketrack.ui.theme.Teal
import com.batstate.triketrack.ui.theme.TealDeep
import com.batstate.triketrack.ui.theme.TealLight
import com.batstate.triketrack.ui.theme.TealSoft
import com.batstate.triketrack.ui.theme.TrikeIcons
import com.batstate.triketrack.ui.theme.White
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

private data class PickupUiCopy(
    val topTitle: String,
    val topSub: String,
    val sheetTitle: String,
    val sheetSub: String,
    val primaryLabel: String,
    val primaryNextStatus: String
)

@Composable
fun PickingUpScreen(
    rideId: String,
    onFinished: () -> Unit = {}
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
    var passenger by remember { mutableStateOf<ParticipantProfile?>(null) }
    var riderLat by remember { mutableStateOf<Double?>(null) }
    var riderLng by remember { mutableStateOf<Double?>(null) }
    var pickupLabel by remember { mutableStateOf("Locating pickup…") }
    var dropLabel by remember { mutableStateOf("Locating drop-off…") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    // Subscribe to live ride updates via Realtime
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

    // Keep sharing rider's live GPS every 5 seconds during the active trip
    LaunchedEffect(rideId) {
        while (true) {
            val loc = getPickupLocationOrNull(context)
            if (loc != null) {
                riderLat = loc.latitude
                riderLng = loc.longitude
                runCatching { RideRepo.updateRiderPosition(loc.latitude, loc.longitude) }
            }
            delay(5_000)
        }
    }

    // Reverse-geocode real pickup & drop-off streets in Batangas City
    val pLat = ride?.pickupLat
    val pLng = ride?.pickupLng
    LaunchedEffect(pLat, pLng) {
        if (pLat != null && pLng != null) {
            pickupLabel = MapGeo.reverseGeocode(context, pLat, pLng)
        }
    }

    val dLat = ride?.dropLat
    val dLng = ride?.dropLng
    LaunchedEffect(dLat, dLng) {
        if (dLat != null && dLng != null) {
            dropLabel = MapGeo.reverseGeocode(context, dLat, dLng)
        }
    }

    val status = ride?.status ?: "accepted"
    val passengerName = passenger?.fullName ?: "Passenger"
    val passengerFirst = passengerName.trim().split(" ").firstOrNull().orEmpty().ifBlank { "Passenger" }
    val passengerInitials = pickupInitialsOf(passengerName)
    val passengerPhone = passenger?.phone?.takeIf { it.isNotBlank() }
    val paxCount = ride?.passengers ?: 1
    val heavyLoad = ride?.heavyLoad ?: false
    val total = ride?.total ?: (paxCount * 15)

    val mapPickupLat = pLat ?: CampusPins.Narra.lat
    val mapPickupLng = pLng ?: CampusPins.Narra.lng
    val mapDropLat = dLat ?: CampusPins.MainGate.lat
    val mapDropLng = dLng ?: CampusPins.MainGate.lng

    val targetLat = if (status == "picked_up") mapDropLat else mapPickupLat
    val targetLng = if (status == "picked_up") mapDropLng else mapPickupLng
    val liveDistM = if (riderLat != null && riderLng != null) {
        MapGeo.distanceMeters(riderLat!!, riderLng!!, targetLat, targetLng)
    } else null
    val distEtaText = liveDistM?.let {
        "${MapGeo.formatDistance(it)} away · about ${MapGeo.etaMinutes(it)} min"
    }

    val paxText = if (paxCount == 1) "1 passenger" else "$paxCount passengers"
    val tripSummary = buildString {
        append(paxText)
        if (heavyLoad) append(" · Heavy load")
        append(" · Cash")
    }

    val copy = when (status) {
        "arrived" -> PickupUiCopy(
            topTitle = "At pickup · $passengerFirst",
            topSub = "$pickupLabel · $paxText",
            sheetTitle = "Waiting for $passengerFirst",
            sheetSub = "Tap below once the passenger is onboard",
            primaryLabel = "I've picked them up",
            primaryNextStatus = "picked_up"
        )
        "picked_up" -> PickupUiCopy(
            topTitle = "On trip · $passengerFirst",
            topSub = "To $dropLabel",
            sheetTitle = "Drop off: $dropLabel",
            sheetSub = distEtaText ?: "Collect ₱$total cash upon arrival",
            primaryLabel = "Complete trip",
            primaryNextStatus = "completed"
        )
        else -> PickupUiCopy(
            topTitle = "Picking up $passengerFirst",
            topSub = "$pickupLabel · $paxText",
            sheetTitle = "Head to $pickupLabel",
            sheetSub = distEtaText ?: "Tap arrived once you reach the passenger",
            primaryLabel = "I've arrived",
            primaryNextStatus = "arrived"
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
                    error = RideRepo.cleanError(it, "Could not update ride status.")
                }
            busy = false
        }
    }

    val pins = buildList {
        if (riderLat != null && riderLng != null) {
            add(
                OsmPin(
                    lat = riderLat!!,
                    lng = riderLng!!,
                    title = "You",
                    badge = "ME",
                    fillColor = AndroidColor.parseColor("#111827"),
                    textColor = AndroidColor.parseColor("#F5C451")
                )
            )
        }
        add(
            OsmPin(
                lat = mapPickupLat,
                lng = mapPickupLng,
                title = "Pickup: $pickupLabel",
                badge = "A",
                fillColor = AndroidColor.parseColor("#0F766E"),
                textColor = AndroidColor.WHITE
            )
        )
        add(
            OsmPin(
                lat = mapDropLat,
                lng = mapDropLng,
                title = "Drop-off: $dropLabel",
                badge = "B",
                fillColor = AndroidColor.parseColor("#D4A017"),
                textColor = AndroidColor.parseColor("#111827")
            )
        )
    }

    val route = buildList {
        if (riderLat != null && riderLng != null) {
            add(riderLat!! to riderLng!!)
        }
        if (status == "picked_up") {
            add(mapDropLat to mapDropLng)
        } else {
            add(mapPickupLat to mapPickupLng)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Real Batangas City OpenStreetMap
        OsmGchMap(
            centerLat = targetLat,
            centerLng = targetLng,
            zoom = 16.2,
            pins = pins,
            route = route,
            routeColor = AndroidColor.parseColor("#0F766E"),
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
                    .background(Teal, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(TrikeIcons.Users, null, tint = White, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(copy.topTitle, color = White, fontFamily = PaytoneOne, fontSize = 15.sp)
                Text(
                    copy.topSub,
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
                .background(Tk.card, sheetShape)
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 24.dp)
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
                        .background(Tk.tealSoft, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(TrikeIcons.Navigation, null, tint = Teal, modifier = Modifier.size(24.dp))
                }
                Column {
                    Text(copy.sheetTitle, color = Tk.ink, fontFamily = PaytoneOne, fontSize = 17.sp)
                    Text(copy.sheetSub, color = Tk.sub, fontFamily = Nunito, fontSize = 14.sp)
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
                        .background(Tk.tealSoft, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(passengerInitials, color = Tk.tealText, fontFamily = PaytoneOne, fontSize = 17.sp)
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(passengerName, color = Tk.ink, fontFamily = PaytoneOne, fontSize = 18.sp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(TrikeIcons.Pin, null, tint = Tk.goldText, modifier = Modifier.size(14.dp))
                        Text(
                            if (status == "picked_up") dropLabel else pickupLabel,
                            color = Tk.sub,
                            fontFamily = Nunito,
                            fontSize = 13.sp
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(Tk.soft, CircleShape)
                        .clickable(enabled = passengerPhone != null) {
                            passengerPhone?.let { phone ->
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
                    .background(Tk.soft, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(TrikeIcons.Users, null, tint = Tk.sub, modifier = Modifier.size(18.dp))
                Text(
                    text = tripSummary,
                    color = Tk.sub,
                    fontFamily = Nunito,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f)
                )
                Text("₱$total", color = Tk.goldText, fontFamily = PaytoneOne, fontSize = 16.sp)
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
                    .clickable(enabled = !busy) { triggerTransition(copy.primaryNextStatus) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
            ) {
                Icon(TrikeIcons.Check, null, tint = White, modifier = Modifier.size(20.dp))
                Text(
                    if (busy) "Updating…" else copy.primaryLabel,
                    color = White,
                    fontFamily = PaytoneOne,
                    fontSize = 16.sp
                )
            }

            if (secondaryLabel != null && secondaryNextStatus != null) {
                Spacer(Modifier.height(14.dp))
                Text(
                    text = secondaryLabel,
                    color = Tk.sub,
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

@SuppressLint("MissingPermission")
private suspend fun getPickupLocationOrNull(context: Context): Location? {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
    if (fine != PackageManager.PERMISSION_GRANTED && coarse != PackageManager.PERMISSION_GRANTED) return null
    val client = LocationServices.getFusedLocationProviderClient(context)
    return suspendCancellableCoroutine { cont ->
        client.lastLocation
            .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
            .addOnFailureListener { if (cont.isActive) cont.resume(null) }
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
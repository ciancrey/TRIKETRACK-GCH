package com.batstate.triketrack.ui.rider

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.location.Location
import android.media.RingtoneManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.batstate.triketrack.data.CampusPins
import com.batstate.triketrack.data.MyProfile
import com.batstate.triketrack.data.ParticipantProfile
import com.batstate.triketrack.data.RideRepo
import com.batstate.triketrack.data.RideRow
import com.batstate.triketrack.data.RiderEarningsSummary
import com.batstate.triketrack.data.SettingsRepo
import com.batstate.triketrack.data.UserRepo
import com.batstate.triketrack.data.UserSettings
import com.batstate.triketrack.data.supabase
import com.batstate.triketrack.ui.components.ConnectionBubble
import com.batstate.triketrack.ui.components.MapGeo
import com.batstate.triketrack.ui.components.NavIsland
import com.batstate.triketrack.ui.components.NavTab
import com.batstate.triketrack.ui.components.OsmGchMap
import com.batstate.triketrack.ui.components.OsmPin
import com.batstate.triketrack.ui.components.WeatherStrip
import com.batstate.triketrack.ui.theme.Tk
import com.batstate.triketrack.ui.theme.Danger
import com.batstate.triketrack.ui.theme.Gold
import com.batstate.triketrack.ui.components.NotificationBell
import com.batstate.triketrack.data.AppNotification
import com.batstate.triketrack.data.NotificationKind
import com.batstate.triketrack.data.NotificationRepo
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
import com.google.android.gms.location.LocationServices
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

@Composable
fun RiderHomeScreen(
    onNavigate: (NavTab) -> Unit = {},
    onAccept: (rideId: String) -> Unit = {},
    onEarnings: () -> Unit = {}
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

    var me by remember { mutableStateOf<MyProfile?>(null) }
    var settings by remember { mutableStateOf(UserSettings()) }
    var onDuty by remember { mutableStateOf(false) }
    var dutyLoading by remember { mutableStateOf(false) }
    var riderLat by remember { mutableStateOf(CampusPins.Narra.lat) }
    var riderLng by remember { mutableStateOf(CampusPins.Narra.lng) }
    var bannerMessage by remember { mutableStateOf<String?>(null) }
    var takenMessage by remember { mutableStateOf<String?>(null) }
    var acceptingId by remember { mutableStateOf<String?>(null) }
    var todaySummary by remember { mutableStateOf<RiderEarningsSummary?>(null) }
    var pendingRides by remember { mutableStateOf<List<RideRow>>(emptyList()) }
    val pendingRequestTracker = remember { PendingRequestTracker() }
    var notificationRefreshKey by remember { mutableStateOf(0) }
    val declinedIds = remember { mutableStateListOf<String>() }
    val passengerProfiles = remember { mutableStateMapOf<String, ParticipantProfile>() }
    val pickupLabels = remember { mutableStateMapOf<String, String>() }

    suspend fun activateDuty() {
        dutyLoading = true
        bannerMessage = null
        try {
            val loc = getLastLocationOrNull(context)
            val lat = loc?.latitude ?: riderLat
            val lng = loc?.longitude ?: riderLng
            riderLat = lat
            riderLng = lng
            RideRepo.goOnDuty(lat, lng)
            onDuty = true
        } catch (e: Exception) {
            bannerMessage = RideRepo.cleanError(e, "Could not go on duty.")
        } finally {
            dutyLoading = false
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        val allowed = granted[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                granted[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (allowed) {
            scope.launch { activateDuty() }
        } else {
            bannerMessage = "Location permission is required to go on duty and receive nearby pickups."
        }
    }

    // Load profile, settings, auto-resume active trip, restore duty state, and fetch today's earnings
    LaunchedEffect(Unit) {
        me = runCatching { UserRepo.me() }.getOrNull()
        settings = runCatching { SettingsRepo.getSettings() }.getOrElse { UserSettings() }
        val uid = supabase.auth.currentUserOrNull()?.id
        if (uid != null) {
            val activeRide = runCatching { RideRepo.getActiveRiderRide(uid) }.getOrNull()
            if (activeRide != null) {
                onAccept(activeRide.id)
                return@LaunchedEffect
            }
            val info = runCatching { RideRepo.getRiderInfo(uid) }.getOrNull()
            if (info != null) {
                onDuty = info.onDuty
                if (info.lastLat != null && info.lastLng != null) {
                    riderLat = info.lastLat
                    riderLng = info.lastLng
                }
            }
        }
        todaySummary = runCatching { RideRepo.getRiderEarningsSummary("today") }.getOrNull()
    }

    // Share live GPS every 5 seconds while on duty and location sharing is enabled
    LaunchedEffect(onDuty, settings.shareLiveLocation) {
        if (!onDuty || !settings.shareLiveLocation) return@LaunchedEffect
        while (onDuty && settings.shareLiveLocation) {
            if (hasLocationPermission(context)) {
                val loc = getLastLocationOrNull(context)
                if (loc != null) {
                    riderLat = loc.latitude
                    riderLng = loc.longitude
                    runCatching { RideRepo.updateRiderPosition(loc.latitude, loc.longitude) }
                }
            }
            delay(5_000)
        }
    }

    // Observe real nearby pending requests across Batangas City (3 km radius)
    LaunchedEffect(onDuty) {
        if (!onDuty) {
            pendingRides = emptyList()
            pendingRequestTracker.reset()
            return@LaunchedEffect
        }
        while (onDuty) {
            try {
                RideRepo.observePendingRequests(radiusMeters = 3000).collect { list ->
                    val newRequestIds = pendingRequestTracker.update(list.map { it.id })
                    val newlyVisible = list.filter { it.id in newRequestIds }
                    pendingRides = list
                    if (newlyVisible.isNotEmpty()) {
                        newlyVisible.forEach { req ->
                            NotificationRepo.addLocal(
                                context,
                                AppNotification(
                                    id = "req-${req.id}",
                                    title = "New pickup request",
                                    body = "${req.passengers} pax · ₱${req.total ?: (req.passengers * 15)} · near you",
                                    timeMillis = System.currentTimeMillis(),
                                    kind = NotificationKind.NewRequest
                                )
                            )
                        }
                        notificationRefreshKey += 1
                    }
                    if (shouldShowPendingRequestAlert(
                            newRequestCount = newlyVisible.size,
                            notificationsEnabled = true,
                            screenVisible = (context as? LifecycleOwner)?.lifecycle?.currentState
                                ?.isAtLeast(Lifecycle.State.STARTED) == true
                        )
                    ) {
                        bannerMessage = if (newlyVisible.size == 1) {
                            "New passenger request near you."
                        } else {
                            "${newlyVisible.size} new passenger requests near you."
                        }
                        if (settings.requestSoundAlerts) playRiderRequestAlert(context)
                    }
                    list.forEach { r ->
                        r.passengerId?.let { pid ->
                            if (!passengerProfiles.containsKey(pid)) {
                                runCatching { RideRepo.getProfile(pid) }
                                    .onSuccess { passengerProfiles[pid] = it }
                            }
                        }
                        if (!pickupLabels.containsKey(r.id) && r.pickupLat != null && r.pickupLng != null) {
                            pickupLabels[r.id] = MapGeo.reverseGeocode(context, r.pickupLat, r.pickupLng)
                        }
                    }
                }
            } catch (_: Exception) {
                delay(3_000)
            }
        }
    }

    val visibleRequests = pendingRides.filter { it.id !in declinedIds }
    val activeRequest = visibleRequests.firstOrNull()
    val otherRequests = visibleRequests.drop(1)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Tk.bg)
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
                todayGross = todaySummary?.gross ?: 0,
                onEarnings = onEarnings,
                notificationRefreshKey = notificationRefreshKey
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DutyOption(
                    title = "On duty",
                    subtitle = if (onDuty) "Visible on the map" else "Tap to go live",
                    selected = onDuty,
                    isOn = true,
                    modifier = Modifier.weight(1f)
                ) {
                    if (!onDuty && !dutyLoading) {
                        if (me != null && me?.verified == false) {
                            bannerMessage = "Your rider account is pending admin verification."
                        } else if (hasLocationPermission(context)) {
                            scope.launch { activateDuty() }
                        } else {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    }
                }
                DutyOption(
                    title = "Off duty",
                    subtitle = if (onDuty) "Stop sharing" else "Hidden on map",
                    selected = !onDuty,
                    isOn = false,
                    modifier = Modifier.weight(1f)
                ) {
                    if (onDuty && !dutyLoading) {
                        scope.launch {
                            dutyLoading = true
                            bannerMessage = null
                            runCatching { RideRepo.goOffDuty() }
                                .onSuccess {
                                    onDuty = false
                                }
                                .onFailure { bannerMessage = RideRepo.cleanError(it, "Could not go off duty.") }
                            dutyLoading = false
                        }
                    }
                }
            }

            bannerMessage?.let { msg ->
                Text(
                    text = msg,
                    color = Danger,
                    fontFamily = Nunito,
                    fontSize = 13.sp,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            takenMessage?.let { msg -> TakenToast(msg) }

            DutyNote(onDuty)

            if (!onDuty) {
                SectionHeader("Your area") { Pill("Hidden", Tk.soft, Tk.sub) }
                HiddenMap(riderLat, riderLng)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Today", color = Tk.ink, fontFamily = PaytoneOne, fontSize = 16.sp)
                    Text(
                        "See earnings",
                        color = Tk.goldText,
                        fontFamily = PaytoneOne,
                        fontSize = 13.sp,
                        modifier = Modifier.clickable { onEarnings() }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TodayTile("${todaySummary?.trips ?: 0}", "Trips", Modifier.weight(1f))
                    TodayTile("${todaySummary?.passengers ?: 0}", "Passengers", Modifier.weight(1f))
                    TodayTile(formatOnlineDuration(todaySummary?.onlineSeconds ?: 0), "Online", Modifier.weight(1f))
                }
            } else {
                SectionHeader("Pickup requests near you") {
                    Pill("${visibleRequests.size} new", Tk.goldSoft, Tk.goldText)
                }
                LiveRequestMap(
                    riderLat = riderLat,
                    riderLng = riderLng,
                    requests = visibleRequests
                )

                if (activeRequest != null) {
                    val passengerName = activeRequest.passengerId?.let { passengerProfiles[it]?.fullName }
                        ?: "Passenger"
                    val pickupStreet = pickupLabels[activeRequest.id]
                        ?: CampusPins.labelFor(activeRequest.pickupLat, activeRequest.pickupLng)
                    val distM = if (activeRequest.pickupLat != null && activeRequest.pickupLng != null) {
                        MapGeo.distanceMeters(riderLat, riderLng, activeRequest.pickupLat, activeRequest.pickupLng)
                    } else null

                    RequestCard(
                        ride = activeRequest,
                        passengerName = passengerName,
                        pickupStreet = pickupStreet,
                        distanceLabel = distM?.let { "${MapGeo.formatDistance(it)} away" },
                        busy = acceptingId == activeRequest.id,
                        onDecline = { declinedIds.add(activeRequest.id) },
                        onAccept = {
                            if (acceptingId != null) return@RequestCard
                            scope.launch {
                                acceptingId = activeRequest.id
                                takenMessage = null
                                runCatching { RideRepo.acceptRide(activeRequest.id) }
                                    .onSuccess { claimed ->
                                        onAccept(claimed.id)
                                    }
                                    .onFailure {
                                        takenMessage = "$passengerName’s ride was accepted by another rider or expired."
                                        declinedIds.add(activeRequest.id)
                                    }
                                acceptingId = null
                            }
                        }
                    )
                    if (otherRequests.isNotEmpty()) {
                        Text("Also waiting", color = Tk.ink, fontFamily = PaytoneOne, fontSize = 16.sp)
                        otherRequests.forEach { other ->
                            val otherName = other.passengerId?.let { passengerProfiles[it]?.fullName }
                                ?: "Passenger"
                            val otherStreet = pickupLabels[other.id]
                                ?: CampusPins.labelFor(other.pickupLat, other.pickupLng)
                            AlsoWaitingRow(ride = other, passengerName = otherName, pickupStreet = otherStreet)
                        }
                    }
                } else {
                    WaitingCard()
                }
            }

            // Weather
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Weather", color = Tk.ink, fontFamily = PaytoneOne, fontSize = 16.sp)
                Text("Batangas City", color = Tk.muted, fontFamily = Nunito, fontSize = 12.sp)
            }
            WeatherStrip()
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

private fun hasLocationPermission(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
    return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
}

@SuppressLint("MissingPermission")
private suspend fun getLastLocationOrNull(context: Context): Location? {
    if (!hasLocationPermission(context)) return null
    val client = LocationServices.getFusedLocationProviderClient(context)
    return suspendCancellableCoroutine { cont ->
        client.lastLocation
            .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
            .addOnFailureListener { if (cont.isActive) cont.resume(null) }
    }
}

private fun formatOnlineDuration(seconds: Int): String {
    val hours = seconds / 3600
    val mins = (seconds % 3600) / 60
    return if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
}

private fun playRiderRequestAlert(context: Context) {
    val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION) ?: return
    RingtoneManager.getRingtone(context, soundUri)?.play()
}

private fun riderInitialsOf(name: String): String {
    val parts = name.trim().split(" ").filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> (parts.first().take(1) + parts.last().take(1)).uppercase()
    }
}

// ───────────── Header ─────────────

@Composable
private fun RiderHeader(
    name: String,
    initials: String,
    todayGross: Int,
    onEarnings: () -> Unit,
    notificationRefreshKey: Int = 0
) {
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
                Text("Welcome back,", color = Tk.muted, fontFamily = Nunito, fontSize = 12.sp)
                Text(name, color = Tk.ink, fontFamily = PaytoneOne, fontSize = 18.sp)
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NotificationBell(
                role = "rider",
                accent = GoldDeep,
                accentSoft = Tk.goldSoft,
                refreshKey = notificationRefreshKey
            )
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
                    Text("₱$todayGross today", color = Ink900, fontFamily = PaytoneOne, fontSize = 14.sp)
                }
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
        else -> Tk.soft
    }
    Row(
        modifier = modifier
            .height(64.dp)
            .clip(shape)
            .background(bg)
            .then(if (selected) Modifier else Modifier.border(1.dp, Tk.line, shape))
            .clickable { onClick() }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(if (selected) White.copy(alpha = 0.18f) else Tk.card, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(12.dp)
                    .background(
                        when {
                            selected && isOn -> Gold
                            isOn -> Teal
                            else -> Tk.muted
                        },
                        CircleShape
                    )
            )
        }
        Column {
            Text(
                title,
                color = if (selected) White else Tk.ink,
                fontFamily = PaytoneOne,
                fontSize = 15.sp
            )
            Text(
                subtitle,
                color = if (selected) White.copy(alpha = 0.75f) else Tk.muted,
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
            .background(if (onDuty) Tk.tealSoft else Tk.soft, RoundedCornerShape(18.dp))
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
            Icon(TrikeIcons.Eye, null, tint = Tk.sub, modifier = Modifier.size(20.dp))
        }
        Text(
            text = if (onDuty) "You're live · sharing location every 5 seconds. Keep this screen open for request alerts."
            else "You're off duty. Passengers can't see you on the map.",
            color = if (onDuty) Tk.tealText else Tk.sub,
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
        Text(title, color = Tk.ink, fontFamily = PaytoneOne, fontSize = 16.sp)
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
            .background(Tk.soft, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(value, color = Tk.ink, fontFamily = PaytoneOne, fontSize = 20.sp)
        Text(label, color = Tk.muted, fontFamily = Nunito, fontSize = 12.sp)
    }
}

// ───────────── Real OpenStreetMap Maps ─────────────

@Composable
private fun HiddenMap(lat: Double, lng: Double) {
    OsmGchMap(
        centerLat = lat,
        centerLng = lng,
        zoom = 15.8,
        interactive = false,
        modifier = Modifier
            .fillMaxWidth()
            .height(340.dp)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(White.copy(alpha = 0.65f))
        )
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 40.dp)
                .shadow(12.dp, RoundedCornerShape(24.dp), spotColor = Ink900.copy(alpha = 0.25f))
                .background(Tk.card, RoundedCornerShape(24.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(Tk.soft, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(TrikeIcons.Trike, null, tint = Tk.muted, modifier = Modifier.size(26.dp))
            }
            Text("You're hidden", color = Tk.ink, fontFamily = PaytoneOne, fontSize = 17.sp)
            Text(
                "Tap On duty to appear on the map and get pickup requests across Batangas City.",
                color = Tk.sub,
                fontFamily = Nunito,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun LiveRequestMap(
    riderLat: Double,
    riderLng: Double,
    requests: List<RideRow>
) {
    val pins = buildList {
        add(
            OsmPin(
                lat = riderLat,
                lng = riderLng,
                title = "Your location",
                badge = "ME",
                fillColor = AndroidColor.parseColor("#111827"),
                textColor = AndroidColor.parseColor("#F5C451")
            )
        )
        requests.forEach { req ->
            if (req.pickupLat != null && req.pickupLng != null) {
                add(
                    OsmPin(
                        lat = req.pickupLat,
                        lng = req.pickupLng,
                        title = "${req.passengers} pax pickup",
                        badge = "${req.passengers}",
                        fillColor = AndroidColor.parseColor("#D4A017"),
                        textColor = AndroidColor.parseColor("#111827")
                    )
                )
            }
        }
    }

    val first = requests.firstOrNull()
    val route = if (first?.pickupLat != null && first.pickupLng != null) {
        listOf(riderLat to riderLng, first.pickupLat to first.pickupLng)
    } else emptyList()

    OsmGchMap(
        centerLat = riderLat,
        centerLng = riderLng,
        zoom = 15.8,
        pins = pins,
        route = route,
        routeColor = AndroidColor.parseColor("#D4A017"),
        modifier = Modifier
            .fillMaxWidth()
            .height(340.dp)
    )
}

// ───────────── Request cards ─────────────

@Composable
private fun RequestCard(
    ride: RideRow,
    passengerName: String,
    pickupStreet: String,
    distanceLabel: String?,
    busy: Boolean,
    onDecline: () -> Unit,
    onAccept: () -> Unit
) {
    val shape = RoundedCornerShape(28.dp)
    val paxLabel = if (ride.passengers == 1) "1 passenger" else "${ride.passengers} passengers"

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
                Text("Live", color = White, fontFamily = PaytoneOne, fontSize = 13.sp)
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
                    .background(Tk.tealSoft, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(riderInitialsOf(passengerName), color = Tk.tealText, fontFamily = PaytoneOne, fontSize = 16.sp)
            }
            Column(Modifier.weight(1f)) {
                Text(passengerName, color = White, fontFamily = PaytoneOne, fontSize = 18.sp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(TrikeIcons.Pin, null, tint = Gold, modifier = Modifier.size(14.dp))
                    Text(pickupStreet, color = Gray300, fontFamily = Nunito, fontSize = 13.sp)
                }
            }
            Text("₱${ride.total ?: (ride.passengers * 15)}", color = Gold, fontFamily = PaytoneOne, fontSize = 28.sp)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DarkChip(paxLabel, TrikeIcons.Users)
            if (ride.heavyLoad) {
                DarkChip("Heavy load", TrikeIcons.Package)
            }
        }
        if (distanceLabel != null) {
            DarkChip(distanceLabel, TrikeIcons.Navigation)
        }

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
                    .clickable(enabled = !busy) { onDecline() },
                contentAlignment = Alignment.Center
            ) {
                Text("Decline", color = White, fontFamily = PaytoneOne, fontSize = 16.sp)
            }
            Row(
                modifier = Modifier
                    .weight(1.6f)
                    .height(56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(if (busy) Gold.copy(alpha = 0.6f) else Gold)
                    .clickable(enabled = !busy) { onAccept() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                Icon(TrikeIcons.Check, null, tint = Ink900, modifier = Modifier.size(20.dp))
                Text(
                    if (busy) "ACCEPTING…" else "TAP TO ACCEPT",
                    color = Ink900,
                    fontFamily = PaytoneOne,
                    fontSize = 16.sp
                )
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
private fun AlsoWaitingRow(ride: RideRow, passengerName: String, pickupStreet: String) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .background(Tk.card, shape)
            .border(1.dp, Tk.line, shape)
            .padding(start = 14.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(Tk.tealSoft, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(riderInitialsOf(passengerName), color = Tk.tealText, fontFamily = PaytoneOne, fontSize = 14.sp)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(passengerName, color = Tk.ink, fontFamily = PaytoneOne, fontSize = 15.sp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(TrikeIcons.Pin, null, tint = Tk.goldText, modifier = Modifier.size(14.dp))
                Text(pickupStreet, color = Tk.sub, fontFamily = Nunito, fontSize = 12.sp)
            }
        }
        Text("${ride.passengers} pax · ₱${ride.total ?: (ride.passengers * 15)}", color = Tk.sub, fontFamily = Nunito, fontSize = 13.sp)
    }
}

@Composable
private fun TakenToast(message: String) {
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
            Text("Request unavailable", color = White, fontFamily = PaytoneOne, fontSize = 16.sp)
            Text(
                message,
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
            .background(Tk.soft, RoundedCornerShape(24.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(Tk.tealSoft, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(18.dp)
                    .background(Teal, CircleShape)
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Waiting for requests...", color = Tk.ink, fontFamily = PaytoneOne, fontSize = 16.sp)
            Text(
                "Stay on duty. You'll get an alert when a passenger nearby asks for a ride.",
                color = Tk.sub,
                fontFamily = Nunito,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
    }
}
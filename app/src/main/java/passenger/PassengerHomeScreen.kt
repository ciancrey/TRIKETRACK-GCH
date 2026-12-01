package com.batstate.triketrack.ui.passenger

import android.app.Activity
import android.graphics.Color as AndroidColor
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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.batstate.triketrack.data.CampusPins
import com.batstate.triketrack.data.MyProfile
import com.batstate.triketrack.data.ParticipantProfile
import com.batstate.triketrack.data.RideRepo
import com.batstate.triketrack.data.SavedSpot
import com.batstate.triketrack.data.SavedSpotRepo
import com.batstate.triketrack.data.SettingsRepo
import com.batstate.triketrack.data.UserRepo
import com.batstate.triketrack.data.supabase
import com.batstate.triketrack.ui.components.ConnectionBubble
import com.batstate.triketrack.ui.components.MapGeo
import com.batstate.triketrack.ui.components.NavIsland
import com.batstate.triketrack.ui.components.NavTab
import com.batstate.triketrack.ui.components.OsmGchMap
import com.batstate.triketrack.ui.components.OsmPin
import com.batstate.triketrack.ui.components.PlateTag
import com.batstate.triketrack.ui.components.WeatherStrip
import com.batstate.triketrack.ui.theme.Tk
import com.batstate.triketrack.ui.theme.Gold
import com.batstate.triketrack.ui.theme.Gray100
import com.batstate.triketrack.ui.theme.Gray200
import com.batstate.triketrack.ui.theme.Gray500
import com.batstate.triketrack.ui.theme.Gray600
import com.batstate.triketrack.ui.theme.Ink800
import com.batstate.triketrack.ui.theme.Ink900
import com.batstate.triketrack.ui.theme.Nunito
import com.batstate.triketrack.ui.theme.PaytoneOne
import com.batstate.triketrack.ui.components.NotificationBell
import com.batstate.triketrack.ui.components.ThemeToggle
import com.batstate.triketrack.ui.components.SavedSpotsDialog
import com.batstate.triketrack.ui.theme.Teal
import com.batstate.triketrack.ui.theme.TealDeep
import com.batstate.triketrack.ui.theme.TealSoft
import com.batstate.triketrack.ui.theme.TrikeIcons
import com.batstate.triketrack.ui.theme.White
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class PublicRiderCard(
    val id: String,
    val plate: String = "",
    @SerialName("body_no") val bodyNo: String? = null,
    @SerialName("last_lat") val lastLat: Double? = null,
    @SerialName("last_lng") val lastLng: Double? = null
)

private data class NearbyTrike(
    val id: String,
    val name: String,
    val initials: String,
    val plate: String,
    val lat: Double?,
    val lng: Double?,
    val distanceMeters: Int?,
    val etaLabel: String
)

@Composable
fun PassengerHomeScreen(
    onRequestRide: (SavedSpot) -> Unit = {},
    onNavigate: (NavTab) -> Unit = {}
) {
    val context = LocalContext.current
    val view = LocalView.current
    val darkUi = Tk.isDark
    DisposableEffect(darkUi) {
        val window = (view.context as Activity).window
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !darkUi
        onDispose { controller.isAppearanceLightStatusBars = false }
    }

    var me by remember { mutableStateOf<MyProfile?>(null) }
    var savedSpots by remember { mutableStateOf<List<SavedSpot>>(emptyList()) }
    var selectedSpot by remember { mutableStateOf<SavedSpot?>(null) }
    var loadingSavedSpots by remember { mutableStateOf(true) }
    var savedSpotsError by remember { mutableStateOf<String?>(null) }
    var recenterTick by remember { mutableStateOf(0) }
    var riderCards by remember { mutableStateOf<List<PublicRiderCard>>(emptyList()) }
    var showAllRiders by remember { mutableStateOf(false) }
    val riderProfiles = remember { mutableStateMapOf<String, ParticipantProfile>() }

    LaunchedEffect(Unit) {
        me = runCatching { UserRepo.me() }.getOrNull()
    }

    LaunchedEffect(Unit) {
        try {
            savedSpots = SavedSpotRepo.getSavedSpots()
            selectedSpot = savedSpots.firstOrNull { it.isDefault } ?: savedSpots.firstOrNull()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            savedSpotsError = RideRepo.cleanError(e, "Could not load saved pickup spots.")
        } finally {
            loadingSavedSpots = false
        }
    }

    // Poll public_rider_cards every 10 seconds for live verified on-duty tricycles
    LaunchedEffect(Unit) {
        while (true) {
            val cards = runCatching {
                supabase.from("public_rider_cards").select().decodeList<PublicRiderCard>()
            }.getOrDefault(emptyList())
            riderCards = cards
            cards.forEach { card ->
                if (!riderProfiles.containsKey(card.id)) {
                    runCatching { RideRepo.getProfile(card.id) }
                        .onSuccess { riderProfiles[card.id] = it }
                }
            }
            delay(10_000)
        }
    }

    val activePickupLat = selectedSpot?.lat ?: CampusPins.Narra.lat
    val activePickupLng = selectedSpot?.lng ?: CampusPins.Narra.lng
    val nearbyTrikes = riderCards.map { card ->
        val name = riderProfiles[card.id]?.fullName ?: "Trike Rider"
        val dist = if (card.lastLat != null && card.lastLng != null) {
            MapGeo.distanceMeters(activePickupLat, activePickupLng, card.lastLat, card.lastLng)
        } else null
        NearbyTrike(
            id = card.id,
            name = name,
            initials = homeInitialsOf(name),
            plate = card.plate.ifBlank { "GCH" },
            lat = card.lastLat,
            lng = card.lastLng,
            distanceMeters = dist,
            etaLabel = dist?.let { "${MapGeo.etaMinutes(it)} min" } ?: "On duty"
        )
    }.sortedBy { it.distanceMeters ?: Int.MAX_VALUE }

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
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            HomeHeader(
                name = me?.firstName ?: "",
                initials = me?.initials ?: ""
            )
            PickupCard(
                spot = selectedSpot,
                savedSpots = savedSpots,
                loading = loadingSavedSpots,
                error = savedSpotsError,
                onSpotSelect = {
                    selectedSpot = it
                    recenterTick += 1
                },
                onRequestRide = { selectedSpot?.let(onRequestRide) }
            )
            LiveMapSection(
                pickupLat = activePickupLat,
                pickupLng = activePickupLng,
                trikes = nearbyTrikes,
                recenterKey = recenterTick,
                onLocateClick = { recenterTick += 1 }
            )
            NearestTricycles(
                trikes = if (showAllRiders) nearbyTrikes else nearbyTrikes.take(3),
                totalCount = nearbyTrikes.size,
                showingAll = showAllRiders,
                onToggleAll = { showAllRiders = !showAllRiders }
            )
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Weather in GCH", color = Tk.ink, fontFamily = PaytoneOne, fontSize = 16.sp)
                    Text("Batangas City", color = Tk.muted, fontFamily = Nunito, fontSize = 12.sp)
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

private fun homeInitialsOf(name: String): String {
    val parts = name.trim().split(" ").filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> (parts.first().take(1) + parts.last().take(1)).uppercase()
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
                Text("Welcome back,", color = Tk.muted, fontFamily = Nunito, fontSize = 12.sp)
                Text(name, color = Tk.ink, fontFamily = PaytoneOne, fontSize = 18.sp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeToggle()
            NotificationBell(role = "passenger", accent = Teal, accentSoft = Tk.tealSoft)
        }
    }
}

// ───────────── Pickup card ─────────────

@Composable
private fun PickupCard(
    spot: SavedSpot?,
    savedSpots: List<SavedSpot>,
    loading: Boolean,
    error: String?,
    onSpotSelect: (SavedSpot) -> Unit,
    onRequestRide: () -> Unit
) {
    var showSpots by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(10.dp, shape, spotColor = Ink900.copy(alpha = 0.25f))
            .background(Tk.card, shape)
            .border(1.dp, Tk.line, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { showSpots = true },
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
                Text("Pickup point", color = Tk.muted, fontFamily = Nunito, fontSize = 12.sp)
                Text(
                    spot?.label ?: if (loading) "Loading saved spots…" else "No saved pickup spot",
                    color = Tk.ink,
                    fontFamily = PaytoneOne,
                    fontSize = 15.sp
                )
                spot?.addressNote?.takeIf { it.isNotBlank() }?.let {
                    Text(it, color = Tk.muted, fontFamily = Nunito, fontSize = 12.sp)
                }
            }
            Icon(TrikeIcons.ChevronDown, null, tint = Tk.muted, modifier = Modifier.size(20.dp))
        }

        if (savedSpots.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                savedSpots.forEach { savedSpot ->
                    SpotChip(
                        label = savedSpot.label,
                        icon = if (savedSpot.isDefault) TrikeIcons.Home else TrikeIcons.Pin,
                        selected = spot?.id == savedSpot.id
                    ) { onSpotSelect(savedSpot) }
                }
            }
        } else if (error != null) {
            Text(error, color = Tk.muted, fontFamily = Nunito, fontSize = 12.sp)
        } else if (!loading) {
            Text(
                "Add a pickup spot from your Profile to request a ride.",
                color = Tk.muted,
                fontFamily = Nunito,
                fontSize = 12.sp
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(if (spot != null) Teal else Tk.line)
                .clickable(enabled = spot != null) { onRequestRide() },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
        ) {
            Icon(TrikeIcons.Send, null, tint = White, modifier = Modifier.size(20.dp))
            Text("Request a ride", color = White, fontFamily = PaytoneOne, fontSize = 16.sp)
        }
    }

    // Popup: pick a saved spot -> it becomes the pickup and is pinned on the map
    if (showSpots) {
        SavedSpotsDialog(
            title = "Choose pickup spot",
            spots = savedSpots,
            onPick = {
                onSpotSelect(it)
                showSpots = false
            },
            onPinManually = {
                showSpots = false
                spot?.let { onRequestRide() }
            },
            onDismiss = { showSpots = false },
            manualLabel = if (spot != null) "Pin a different spot on the map" else "Close"
        )
    }
}

@Composable
private fun SpotChip(
    label: String,
    icon: ImageVector,
    selected: Boolean = false,
    onClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .height(30.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(if (selected) Tk.tealSoft else Tk.soft)
            .clickable { onClick() }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Tk.tealText else Tk.sub,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            color = if (selected) Tk.tealText else Tk.sub,
            fontFamily = Nunito,
            fontSize = 12.sp
        )
    }
}

// ───────────── Live map ─────────────

@Composable
private fun LiveMapSection(
    pickupLat: Double,
    pickupLng: Double,
    trikes: List<NearbyTrike>,
    recenterKey: Int,
    onLocateClick: () -> Unit
) {
    val pins = buildList {
        add(
            OsmPin(
                lat = pickupLat,
                lng = pickupLng,
                title = "Your pickup",
                badge = "YOU",
                fillColor = AndroidColor.parseColor("#0F766E"),
                textColor = AndroidColor.WHITE
            )
        )
        trikes.forEach { t ->
            if (t.lat != null && t.lng != null) {
                add(
                    OsmPin(
                        lat = t.lat,
                        lng = t.lng,
                        title = "${t.name} (${t.plate})",
                        badge = t.initials,
                        fillColor = AndroidColor.parseColor("#111827"),
                        textColor = AndroidColor.parseColor("#F5C451")
                    )
                )
            }
        }
    }

    val nearestWithCoords = trikes.firstOrNull { it.lat != null && it.lng != null }
    val route = if (nearestWithCoords?.lat != null && nearestWithCoords.lng != null) {
        listOf(pickupLat to pickupLng, nearestWithCoords.lat to nearestWithCoords.lng)
    } else emptyList()

    val countLabel = if (trikes.size == 1) "1 tricycle on duty" else "${trikes.size} tricycles on duty"
    val nearestLabel = nearestWithCoords?.distanceMeters?.let {
        "Nearest · ${MapGeo.etaMinutes(it)} min away"
    } ?: "No riders on duty"

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Tricycles near you", color = Tk.ink, fontFamily = PaytoneOne, fontSize = 16.sp)
            Box(
                modifier = Modifier
                    .height(30.dp)
                    .background(Tk.tealSoft, RoundedCornerShape(15.dp))
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Live", color = Tk.tealText, fontFamily = Nunito, fontSize = 12.sp)
            }
        }

        OsmGchMap(
            centerLat = pickupLat,
            centerLng = pickupLng,
            zoom = 16.8,
            pins = pins,
            route = route,
            routeColor = AndroidColor.parseColor("#D4A017"),
            recenterKey = recenterKey,
            modifier = Modifier
                .fillMaxWidth()
                .height(380.dp)
        ) {
            // Top-left live count badge
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .shadow(6.dp, RoundedCornerShape(15.dp))
                    .background(Tk.card, RoundedCornerShape(15.dp))
                    .height(30.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(TrikeIcons.Trike, null, tint = Tk.ink, modifier = Modifier.size(14.dp))
                Text(countLabel, color = Tk.ink, fontFamily = Nunito, fontSize = 12.sp)
            }

            // Bottom-left nearest ETA badge
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
                    .background(Ink900, RoundedCornerShape(15.dp))
                    .height(30.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(TrikeIcons.Clock, null, tint = Gold, modifier = Modifier.size(14.dp))
                Text(nearestLabel, color = White, fontFamily = Nunito, fontSize = 12.sp)
            }

            // Bottom-right recenter button
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .size(40.dp)
                    .shadow(8.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Tk.card)
                    .clickable { onLocateClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(TrikeIcons.Locate, "Recenter", tint = Tk.ink, modifier = Modifier.size(20.dp))
            }
        }
    }
}

// ───────────── Nearest tricycles ─────────────

@Composable
private fun NearestTricycles(
    trikes: List<NearbyTrike>,
    totalCount: Int,
    showingAll: Boolean,
    onToggleAll: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Nearest tricycles", color = Tk.ink, fontFamily = PaytoneOne, fontSize = 16.sp)
            if (totalCount > 3) {
                Text(
                    if (showingAll) "Show less" else "See all",
                    color = Teal,
                    fontFamily = PaytoneOne,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { onToggleAll() }
                )
            }
        }
        if (trikes.isEmpty()) {
            Text(
                "No verified tricycles are on duty right now.",
                color = Tk.muted,
                fontFamily = Nunito,
                fontSize = 14.sp
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                trikes.forEach { trike ->
                    TricycleRow(
                        initials = trike.initials,
                        name = trike.name,
                        plate = trike.plate,
                        eta = trike.etaLabel
                    )
                }
            }
        }
    }
}

@Composable
private fun TricycleRow(
    initials: String,
    name: String,
    plate: String,
    eta: String
) {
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
                .background(Ink800, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(initials, color = Gold, fontFamily = PaytoneOne, fontSize = 14.sp)
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(name, color = Tk.ink, fontFamily = PaytoneOne, fontSize = 15.sp)
            PlateTag(plate)
        }
        Text(
            text = eta,
            color = Teal,
            fontFamily = PaytoneOne,
            fontSize = 13.sp
        )
    }
}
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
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
import com.batstate.triketrack.data.SavedSpotRepo
import com.batstate.triketrack.data.SavedSpot
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.batstate.triketrack.data.CampusPins
import com.batstate.triketrack.data.FareQuote
import com.batstate.triketrack.data.RideRepo
import com.batstate.triketrack.ui.components.trikeFieldColors
import com.batstate.triketrack.ui.components.MapGeo
import com.batstate.triketrack.ui.components.OsmGchMap
import com.batstate.triketrack.ui.components.SavedSpotsDialog
import com.batstate.triketrack.ui.components.SlideSwitch
import com.batstate.triketrack.ui.components.OsmPin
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
import com.batstate.triketrack.ui.theme.Ink900
import com.batstate.triketrack.ui.theme.Nunito
import com.batstate.triketrack.ui.theme.PaytoneOne
import com.batstate.triketrack.ui.theme.Teal
import com.batstate.triketrack.ui.theme.TealDeep
import com.batstate.triketrack.ui.theme.TealSoft
import com.batstate.triketrack.ui.theme.TrikeIcons
import com.batstate.triketrack.ui.theme.White
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val MAX_PASSENGERS = 4
private enum class PinMode { Pickup, Dropoff }

@Composable
fun RequestRideScreen(
    initialPickupLat: Double,
    initialPickupLng: Double,
    initialPickupLabel: String,
    initialPickupNote: String?,
    onBack: () -> Unit = {},
    onRequested: (rideId: String, passengers: Int, heavyLoad: Boolean, total: Int) -> Unit =
        { _, _, _, _ -> }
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

    var pinMode by remember { mutableStateOf(PinMode.Pickup) }
    var pickupLat by remember { mutableStateOf(initialPickupLat) }
    var pickupLng by remember { mutableStateOf(initialPickupLng) }
    var dropLat by remember { mutableStateOf(CampusPins.MainGate.lat) }
    var dropLng by remember { mutableStateOf(CampusPins.MainGate.lng) }

    var pickupLabel by remember { mutableStateOf(initialPickupLabel) }
    var dropLabel by remember { mutableStateOf("Locating drop-off…") }
    var pickupAddress by remember { mutableStateOf(initialPickupNote.orEmpty()) }
    var dropoffAddress by remember { mutableStateOf("") }
    var searchingAddress by remember { mutableStateOf(false) }
    var addressError by remember { mutableStateOf<String?>(null) }
    var recenterTick by remember { mutableStateOf(0) }

    // Saved pickup spots from Profile, shown in a popup so users don't have to type addresses
    var savedSpots by remember { mutableStateOf<List<SavedSpot>>(emptyList()) }
    var showSavedSpots by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        savedSpots = runCatching { SavedSpotRepo.getSavedSpots() }.getOrDefault(emptyList())
    }

    fun useSavedSpot(spot: SavedSpot) {
        if (pinMode == PinMode.Pickup) {
            pickupLat = spot.lat
            pickupLng = spot.lng
            pickupLabel = spot.label
            pickupAddress = spot.addressNote?.takeIf { it.isNotBlank() } ?: spot.label
        } else {
            dropLat = spot.lat
            dropLng = spot.lng
            dropLabel = spot.label
            dropoffAddress = spot.addressNote?.takeIf { it.isNotBlank() } ?: spot.label
        }
        addressError = null
        recenterTick += 1
        showSavedSpots = false
    }

    var pax by remember { mutableStateOf(1) }
    var heavy by remember { mutableStateOf(false) }
    var quote by remember { mutableStateOf<FareQuote?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val searchAddress = {
        val target = pinMode
        val query = (if (target == PinMode.Pickup) pickupAddress else dropoffAddress).trim()
        val targetLabel = if (target == PinMode.Pickup) "pickup" else "drop-off"
        if (query.isBlank()) {
            addressError = "Enter a $targetLabel address or place."
        } else {
            scope.launch {
                searchingAddress = true
                addressError = null
                try {
                    val place = MapGeo.geocodeAddress(context, query)
                    if (place == null) {
                        addressError = "No matching $targetLabel location found in Batangas City."
                    } else {
                        if (target == PinMode.Pickup) {
                            pickupLat = place.lat
                            pickupLng = place.lng
                            pickupLabel = place.label
                        } else {
                            dropLat = place.lat
                            dropLng = place.lng
                            dropLabel = place.label
                        }
                        pinMode = target
                        recenterTick += 1
                    }
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    addressError = RideRepo.cleanError(e, "Address search failed. Try again.")
                } finally {
                    searchingAddress = false
                }
            }
        }
    }

    // Reverse-geocode pickup street name (debounced while dragging)
    LaunchedEffect(pickupLat, pickupLng) {
        delay(450)
        pickupLabel = MapGeo.reverseGeocode(context, pickupLat, pickupLng)
    }

    // Reverse-geocode drop-off street name (debounced while dragging)
    LaunchedEffect(dropLat, dropLng) {
        delay(450)
        dropLabel = MapGeo.reverseGeocode(context, dropLat, dropLng)
    }

    // Live backend distance-based fare quote via quote_fare() RPC
    LaunchedEffect(pickupLat, pickupLng, dropLat, dropLng, pax, heavy) {
        delay(300)
        quote = runCatching {
            RideRepo.quoteFare(
                pickupLat = pickupLat,
                pickupLng = pickupLng,
                dropLat = dropLat,
                dropLng = dropLng,
                passengers = pax,
                heavyLoad = heavy,
                tripType = "regular"
            )
        }.getOrNull()
    }

    val liveDistM = quote?.distanceMeters ?: MapGeo.distanceMeters(pickupLat, pickupLng, dropLat, dropLng)
    val baseFare = quote?.base ?: (pax * 15)
    val surcharge = quote?.surcharge ?: if (heavy) 9 else 0
    val total = quote?.total ?: (baseFare + surcharge)

    val activeCenterLat = if (pinMode == PinMode.Pickup) pickupLat else dropLat
    val activeCenterLng = if (pinMode == PinMode.Pickup) pickupLng else dropLng

    val pins = listOf(
        OsmPin(
            lat = pickupLat,
            lng = pickupLng,
            title = "Pickup",
            badge = "A",
            fillColor = AndroidColor.parseColor("#0F766E"),
            textColor = AndroidColor.WHITE
        ),
        OsmPin(
            lat = dropLat,
            lng = dropLng,
            title = "Drop-off",
            badge = "B",
            fillColor = AndroidColor.parseColor("#111827"),
            textColor = AndroidColor.parseColor("#F5C451")
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Tk.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .align(Alignment.CenterStart)
                        .background(Tk.soft, CircleShape)
                        .clickable { onBack() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(TrikeIcons.ChevronLeft, "Back", tint = Tk.ink, modifier = Modifier.size(22.dp))
                }
                Text(
                    text = "Request a ride",
                    color = Tk.ink,
                    fontFamily = PaytoneOne,
                    fontSize = 18.sp,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            // Mode toggle: pin Pickup vs pin Drop-off
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModeChip(
                    label = "Pin Pickup (A)",
                    selected = pinMode == PinMode.Pickup,
                    modifier = Modifier.weight(1f)
                ) {
                    pinMode = PinMode.Pickup
                    recenterTick += 1
                    if (savedSpots.isNotEmpty()) showSavedSpots = true
                }
                ModeChip(
                    label = "Pin Drop-off (B)",
                    selected = pinMode == PinMode.Dropoff,
                    modifier = Modifier.weight(1f)
                ) {
                    pinMode = PinMode.Dropoff
                    recenterTick += 1
                }
            }

            // Saved spots shortcut
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Tk.tealSoft)
                    .clickable { showSavedSpots = true }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(TrikeIcons.Pin, null, tint = Teal, modifier = Modifier.size(18.dp))
                Text(
                    text = if (pinMode == PinMode.Pickup) "Choose pickup from saved spots"
                    else "Choose drop-off from saved spots",
                    color = Tk.ink,
                    fontFamily = PaytoneOne,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "${savedSpots.size}",
                    color = Teal,
                    fontFamily = PaytoneOne,
                    fontSize = 13.sp
                )
                Icon(TrikeIcons.ChevronRight, null, tint = Teal, modifier = Modifier.size(16.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    colors = trikeFieldColors(),
                    value = if (pinMode == PinMode.Pickup) pickupAddress else dropoffAddress,
                    onValueChange = {
                        if (pinMode == PinMode.Pickup) {
                            pickupAddress = it
                        } else {
                            dropoffAddress = it
                        }
                        addressError = null
                    },
                    modifier = Modifier.weight(1f),
                    enabled = !searchingAddress,
                    singleLine = true,
                    label = {
                        Text(if (pinMode == PinMode.Pickup) "Pickup address (A)" else "Drop-off address (B)")
                    },
                    placeholder = { Text("Street or place name") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { searchAddress() })
                )
                Button(
                    onClick = { searchAddress() },
                    enabled = !searchingAddress
                ) {
                    Text(if (searchingAddress) "Searching…" else "Find")
                }
            }
            addressError?.let { message ->
                Text(message, color = Danger, fontFamily = Nunito, fontSize = 12.sp)
            }

            // Draggable OpenStreetMap for all of Batangas City
            OsmGchMap(
                centerLat = activeCenterLat,
                centerLng = activeCenterLng,
                zoom = 16.0,
                pins = pins,
                route = listOf(pickupLat to pickupLng, dropLat to dropLng),
                routeColor = AndroidColor.parseColor("#D4A017"),
                recenterKey = recenterTick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp),
                onCenterChanged = { lat, lng ->
                    if (pinMode == PinMode.Pickup) {
                        pickupLat = lat
                        pickupLng = lng
                    } else {
                        dropLat = lat
                        dropLng = lng
                    }
                }
            ) {
                // Center crosshair pin
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val pinShape = RoundedCornerShape(
                        topStartPercent = 50,
                        topEndPercent = 50,
                        bottomEndPercent = 50,
                        bottomStartPercent = 0
                    )
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .shadow(4.dp, pinShape)
                            .rotate(-45f)
                            .background(if (pinMode == PinMode.Pickup) Teal else Gold, pinShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .background(Ink900, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (pinMode == PinMode.Pickup) "A" else "B",
                            color = White,
                            fontFamily = PaytoneOne,
                            fontSize = 11.sp
                        )
                    }
                }

                // Drag hint pill
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 12.dp, bottom = 12.dp)
                        .shadow(4.dp, RoundedCornerShape(15.dp))
                        .background(Tk.card, RoundedCornerShape(15.dp))
                        .height(30.dp)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(TrikeIcons.Pin, null, tint = Tk.goldText, modifier = Modifier.size(14.dp))
                    Text(
                        if (pinMode == PinMode.Pickup) "Drag map or search for Pickup"
                        else "Drag map or search for Drop-off",
                        color = Tk.ink,
                        fontFamily = Nunito,
                        fontSize = 12.sp
                    )
                }
            }

            // Auto-detected Pickup & Drop-off street names
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Tk.card, RoundedCornerShape(24.dp))
                    .border(1.dp, Tk.line, RoundedCornerShape(24.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            pinMode = PinMode.Pickup
                            recenterTick += 1
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconTile(TrikeIcons.Pin, Tk.tealSoft, Teal)
                    Column(Modifier.weight(1f)) {
                        Text("Pickup (A)", color = Tk.muted, fontFamily = Nunito, fontSize = 12.sp)
                        Text(pickupLabel, color = Tk.ink, fontFamily = PaytoneOne, fontSize = 14.sp)
                    }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Tk.line)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            pinMode = PinMode.Dropoff
                            recenterTick += 1
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconTile(TrikeIcons.Navigation, Tk.goldSoft, Tk.goldText)
                    Column(Modifier.weight(1f)) {
                        Text("Drop-off (B)", color = Tk.muted, fontFamily = Nunito, fontSize = 12.sp)
                        Text(dropLabel, color = Tk.ink, fontFamily = PaytoneOne, fontSize = 14.sp)
                    }
                }
            }

            // Passengers + Heavy load
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Tk.card, RoundedCornerShape(24.dp))
                    .border(1.dp, Tk.line, RoundedCornerShape(24.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconTile(TrikeIcons.Users, Tk.goldSoft, Tk.goldText)
                    Column(Modifier.weight(1f)) {
                        Text("Passengers", color = Tk.ink, fontFamily = PaytoneOne, fontSize = 15.sp)
                        Text("Including you", color = Tk.muted, fontFamily = Nunito, fontSize = 12.sp)
                    }
                    Stepper(count = pax, onChange = { pax = it })
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(1.dp)
                        .background(Tk.line)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { heavy = !heavy }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconTile(TrikeIcons.Package, Tk.soft, Tk.ink)
                    Column(Modifier.weight(1f)) {
                        Text("Heavy load (+₱9)", color = Tk.ink, fontFamily = PaytoneOne, fontSize = 15.sp)
                        Text(
                            "Bags, groceries, or project materials",
                            color = Tk.muted,
                            fontFamily = Nunito,
                            fontSize = 12.sp
                        )
                    }
                    Toggle(on = heavy, onChange = { heavy = it })
                }
            }

            FareCard(
                distanceLabel = MapGeo.formatDistance(liveDistM),
                baseFare = baseFare,
                surcharge = surcharge,
                total = total
            )

            error?.let { msg ->
                Text(
                    text = msg,
                    color = Danger,
                    fontFamily = Nunito,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        // CTA
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(if (loading) Teal.copy(alpha = 0.6f) else Teal)
                    .clickable(enabled = !loading) {
                        scope.launch {
                            loading = true
                            error = null
                            try {
                                val ride = RideRepo.requestRide(
                                    pickupLat = pickupLat,
                                    pickupLng = pickupLng,
                                    dropLat = dropLat,
                                    dropLng = dropLng,
                                    passengers = pax,
                                    heavyLoad = heavy,
                                    tripType = "regular"
                                )
                                onRequested(
                                    ride.id,
                                    pax,
                                    heavy,
                                    ride.total ?: total
                                )
                            } catch (e: Exception) {
                                error = RideRepo.cleanError(e, "Could not request ride. Please try again.")
                            } finally {
                                loading = false
                            }
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
            ) {
                Icon(TrikeIcons.Send, null, tint = White, modifier = Modifier.size(20.dp))
                Text(
                    text = if (loading) "Requesting…" else "Request a ride · ₱$total",
                    color = White,
                    fontFamily = PaytoneOne,
                    fontSize = 16.sp
                )
            }
        }
    }

    if (showSavedSpots) {
        SavedSpotsDialog(
            title = if (pinMode == PinMode.Pickup) "Choose pickup spot" else "Choose drop-off spot",
            spots = savedSpots,
            onPick = { useSavedSpot(it) },
            onPinManually = { showSavedSpots = false },
            onDismiss = { showSavedSpots = false }
        )
    }
}

@Composable
private fun ModeChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(19.dp))
            .background(if (selected) Ink900 else Tk.soft)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) White else Tk.sub,
            fontFamily = PaytoneOne,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun FareCard(distanceLabel: String, baseFare: Int, surcharge: Int, total: Int) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Tk.goldSoft, RoundedCornerShape(24.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        FareRow("Trip distance", distanceLabel)
        FareRow("Distance fare (base + ₱5/km)", "₱$baseFare")
        if (surcharge > 0) {
            FareRow("Heavy load surcharge", "₱$surcharge")
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Gold.copy(alpha = 0.5f))
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Total", color = Tk.ink, fontFamily = PaytoneOne, fontSize = 16.sp)
            Text("₱$total", color = Tk.goldText, fontFamily = PaytoneOne, fontSize = 28.sp)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(TrikeIcons.Cash, null, tint = Tk.goldText, modifier = Modifier.size(16.dp))
            Text(
                "Pay the rider in cash when you arrive.",
                color = Tk.goldText,
                fontFamily = Nunito,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun FareRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Tk.sub, fontFamily = Nunito, fontSize = 14.sp)
        Text(value, color = Tk.ink, fontFamily = PaytoneOne, fontSize = 14.sp)
    }
}

@Composable
private fun IconTile(icon: ImageVector, bg: Color, tint: Color) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .background(bg, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun Stepper(count: Int, onChange: (Int) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .border(1.5.dp, Tk.outline, CircleShape)
                .clickable(enabled = count > 1) { onChange(count - 1) },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                TrikeIcons.Minus, "Less",
                tint = if (count > 1) Tk.ink else Tk.outline,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = "$count",
            color = Tk.ink,
            fontFamily = PaytoneOne,
            fontSize = 18.sp,
            modifier = Modifier.width(14.dp)
        )
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (count < MAX_PASSENGERS) Teal else Tk.outline)
                .clickable(enabled = count < MAX_PASSENGERS) { onChange(count + 1) },
            contentAlignment = Alignment.Center
        ) {
            Icon(TrikeIcons.Plus, "More", tint = White, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun Toggle(on: Boolean, onChange: (Boolean) -> Unit) {
    SlideSwitch(checked = on, onCheckedChange = onChange, tapToToggle = true)
}

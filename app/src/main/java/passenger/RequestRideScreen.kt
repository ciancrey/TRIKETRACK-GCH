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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.batstate.triketrack.data.CampusPins
import com.batstate.triketrack.data.RideRepo
import com.batstate.triketrack.ui.theme.Danger
import com.batstate.triketrack.ui.theme.Gold
import kotlinx.coroutines.launch
import com.batstate.triketrack.ui.theme.GoldDeep
import com.batstate.triketrack.ui.theme.GoldSoft
import com.batstate.triketrack.ui.theme.Gray100
import com.batstate.triketrack.ui.theme.Gray200
import com.batstate.triketrack.ui.theme.Gray300
import com.batstate.triketrack.ui.theme.Gray500
import com.batstate.triketrack.ui.theme.Gray600
import com.batstate.triketrack.ui.theme.Ink900
import com.batstate.triketrack.ui.theme.MapBlock
import com.batstate.triketrack.ui.theme.MapLabel
import com.batstate.triketrack.ui.theme.MapLand
import com.batstate.triketrack.ui.theme.MapPark
import com.batstate.triketrack.ui.theme.MapRoad
import com.batstate.triketrack.ui.theme.Nunito
import com.batstate.triketrack.ui.theme.PaytoneOne
import com.batstate.triketrack.ui.theme.Teal
import com.batstate.triketrack.ui.theme.TealDeep
import com.batstate.triketrack.ui.theme.TealSoft
import com.batstate.triketrack.ui.theme.TrikeIcons
import com.batstate.triketrack.ui.theme.White

private const val FARE_PER_PASSENGER = 15
private const val MAX_PASSENGERS = 4

@Composable
fun RequestRideScreen(
    onBack: () -> Unit = {},
    onRequested: (rideId: String, passengers: Int, heavyLoad: Boolean, total: Int) -> Unit =
        { _, _, _, _ -> }
) {
    // Dark status bar icons sa light screen na ito
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = (view.context as Activity).window
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = true
        onDispose { controller.isAppearanceLightStatusBars = false }
    }

    var pax by remember { mutableStateOf(2) }
    var heavy by remember { mutableStateOf(true) }
    var spot by remember { mutableStateOf("Narra St.") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val total = pax * FARE_PER_PASSENGER

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(White)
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
                        .background(Gray100, CircleShape)
                        .clickable { onBack() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(TrikeIcons.ChevronLeft, "Back", tint = Ink900, modifier = Modifier.size(22.dp))
                }
                Text(
                    text = "Request a ride",
                    color = Ink900,
                    fontFamily = PaytoneOne,
                    fontSize = 18.sp,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            PinMap(pax)

            PickupCard(spot = spot, onSpot = { spot = it })

            // Passengers + Heavy load
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(White, RoundedCornerShape(24.dp))
                    .border(1.dp, Gray200, RoundedCornerShape(24.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconTile(TrikeIcons.Users, GoldSoft, GoldDeep)
                    Column(Modifier.weight(1f)) {
                        Text("Passengers", color = Ink900, fontFamily = PaytoneOne, fontSize = 15.sp)
                        Text("Including you", color = Gray500, fontFamily = Nunito, fontSize = 12.sp)
                    }
                    Stepper(count = pax, onChange = { pax = it })
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(1.dp)
                        .background(Gray200)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconTile(TrikeIcons.Package, Gray100, Ink900)
                    Column(Modifier.weight(1f)) {
                        Text("Heavy load", color = Ink900, fontFamily = PaytoneOne, fontSize = 15.sp)
                        Text(
                            "Bags, laptops or project materials",
                            color = Gray500,
                            fontFamily = Nunito,
                            fontSize = 12.sp
                        )
                    }
                    Toggle(on = heavy, onChange = { heavy = it })
                }
            }

            FareCard(pax = pax, total = total)

            // SMS note
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TealSoft, RoundedCornerShape(18.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(TrikeIcons.Sms, null, tint = TealDeep, modifier = Modifier.size(20.dp))
                Text(
                    text = "No data? We send this request by SMS automatically.",
                    color = TealDeep,
                    fontFamily = Nunito,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    lineHeight = 18.85.sp,
                    modifier = Modifier.weight(1f)
                )
            }

            Box(Modifier.height(4.dp))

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
                                val pin = CampusPins.forLabel(spot)
                                // Dropoff: same campus for MVP (fixed GCH hops)
                                val ride = RideRepo.requestRide(
                                    pickupLat = pin.lat,
                                    pickupLng = pin.lng,
                                    dropLat = CampusPins.MainGate.lat,
                                    dropLng = CampusPins.MainGate.lng,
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
                                error = e.message?.take(120) ?: "Hindi ma-request ang ride. Subukan ulit."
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
}

// ───────────── Map with pin ─────────────

@Composable
private fun PinMap(pax: Int) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(170.dp)
            .clip(shape)
            .background(MapLand)
            .border(1.dp, Gray200, shape)
    ) {
        Canvas(Modifier.matchParentSize()) {
            val d = density
            var y = 6f
            while (y < 190f) {
                var x = 6f
                while (x < 460f) {
                    drawRoundRect(
                        MapBlock,
                        Offset(x * d, y * d),
                        Size(32f * d, 24f * d),
                        CornerRadius(4f * d)
                    )
                    x += 40f
                }
                y += 34f
            }
            drawRoundRect(
                MapPark,
                Offset(18f * d, 110f * d),
                Size(120f * d, 70f * d),
                CornerRadius(22f * d)
            )
            drawLine(
                MapRoad,
                Offset(-10f * d, 78f * d),
                Offset(size.width + 10f * d, 74f * d),
                strokeWidth = 16f * d
            )
            drawLine(
                MapRoad,
                Offset(size.width * 0.52f, -10f * d),
                Offset(size.width * 0.52f, size.height + 10f * d),
                strokeWidth = 14f * d
            )
        }

        Text(
            text = "Narra St.",
            color = MapLabel,
            fontFamily = Nunito,
            fontSize = 10.sp,
            letterSpacing = 0.4.sp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 232.dp, y = 62.dp)
        )

        // Pin
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = 55.dp)
                .size(40.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .shadow(4.dp, RoundedCornerShape(topStartPercent = 50, topEndPercent = 50, bottomEndPercent = 50, bottomStartPercent = 0))
                    .rotate(-45f)
                    .background(
                        Gold,
                        RoundedCornerShape(topStartPercent = 50, topEndPercent = 50, bottomEndPercent = 50, bottomStartPercent = 0)
                    )
            )
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .background(Ink900, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("$pax", color = White, fontFamily = PaytoneOne, fontSize = 11.sp)
            }
        }

        // Hint
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 12.dp, bottom = 12.dp)
                .shadow(4.dp, RoundedCornerShape(15.dp))
                .background(White, RoundedCornerShape(15.dp))
                .height(30.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(TrikeIcons.Pin, null, tint = GoldDeep, modifier = Modifier.size(14.dp))
            Text(
                "Drag the map to your exact spot",
                color = Ink900,
                fontFamily = Nunito,
                fontSize = 12.sp
            )
        }
    }
}

// ───────────── Pickup card ─────────────

@Composable
private fun PickupCard(spot: String, onSpot: (String) -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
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
            IconTile(TrikeIcons.Pin, TealSoft, Teal)
            Column(Modifier.weight(1f)) {
                Text("Pickup point", color = Gray500, fontFamily = Nunito, fontSize = 12.sp)
                Text(
                    text = if (spot == "Narra St.") "Narra St., near Dorm 3" else spot,
                    color = Ink900,
                    fontFamily = PaytoneOne,
                    fontSize = 15.sp
                )
            }
            Text(
                "Change",
                color = Teal,
                fontFamily = PaytoneOne,
                fontSize = 13.sp,
                modifier = Modifier.clickable { }
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RideSpotChip("Narra St.", TrikeIcons.Home, spot == "Narra St.") { onSpot("Narra St.") }
            RideSpotChip("Dorm 3", TrikeIcons.Pin, spot == "Dorm 3") { onSpot("Dorm 3") }
            RideSpotChip("Main Gate", TrikeIcons.Pin, spot == "Main Gate") { onSpot("Main Gate") }
        }
    }
}

@Composable
private fun RideSpotChip(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .height(30.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(if (selected) TealSoft else Gray100)
            .clickable { onClick() }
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

// ───────────── Fare card ─────────────

@Composable
private fun FareCard(pax: Int, total: Int) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(GoldSoft, RoundedCornerShape(24.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        FareRow("Fixed GCH fare", "₱$FARE_PER_PASSENGER / passenger")
        FareRow("Passengers", "× $pax")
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
            Text("Total", color = Ink900, fontFamily = PaytoneOne, fontSize = 16.sp)
            Text("₱$total", color = GoldDeep, fontFamily = PaytoneOne, fontSize = 28.sp)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(TrikeIcons.Cash, null, tint = GoldDeep, modifier = Modifier.size(16.dp))
            Text(
                "Pay the rider in cash when you arrive.",
                color = GoldDeep,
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
        Text(label, color = Gray600, fontFamily = Nunito, fontSize = 14.sp)
        Text(value, color = Ink900, fontFamily = PaytoneOne, fontSize = 14.sp)
    }
}

// ───────────── Small controls ─────────────

@Composable
private fun IconTile(icon: ImageVector, bg: androidx.compose.ui.graphics.Color, tint: androidx.compose.ui.graphics.Color) {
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
                .border(1.5.dp, Gray300, CircleShape)
                .clickable(enabled = count > 1) { onChange(count - 1) },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                TrikeIcons.Minus, "Less",
                tint = if (count > 1) Ink900 else Gray300,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = "$count",
            color = Ink900,
            fontFamily = PaytoneOne,
            fontSize = 18.sp,
            modifier = Modifier.width(14.dp)
        )
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (count < MAX_PASSENGERS) Teal else Gray300)
                .clickable(enabled = count < MAX_PASSENGERS) { onChange(count + 1) },
            contentAlignment = Alignment.Center
        ) {
            Icon(TrikeIcons.Plus, "More", tint = White, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun Toggle(on: Boolean, onChange: (Boolean) -> Unit) {
    Box(
        modifier = Modifier
            .size(width = 48.dp, height = 28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (on) Teal else Gray300)
            .clickable { onChange(!on) }
            .padding(3.dp),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(
            Modifier
                .size(22.dp)
                .background(White, CircleShape)
        )
    }
}
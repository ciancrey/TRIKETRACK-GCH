package com.batstate.triketrack.ui.passenger

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.batstate.triketrack.data.ParticipantProfile
import com.batstate.triketrack.data.RideRepo
import com.batstate.triketrack.data.RideRow
import com.batstate.triketrack.data.RiderInfo
import com.batstate.triketrack.data.supabase
import com.batstate.triketrack.ui.components.ConnectionBubble
import com.batstate.triketrack.ui.components.NavIsland
import com.batstate.triketrack.ui.components.NavTab
import com.batstate.triketrack.ui.components.PlateTag
import com.batstate.triketrack.ui.theme.Tk
import com.batstate.triketrack.ui.theme.Gold
import com.batstate.triketrack.ui.theme.Gray100
import com.batstate.triketrack.ui.theme.Gray200
import com.batstate.triketrack.ui.theme.Gray300
import com.batstate.triketrack.ui.theme.Gray500
import com.batstate.triketrack.ui.theme.Gray600
import com.batstate.triketrack.ui.theme.Ink800
import com.batstate.triketrack.ui.theme.Ink900
import com.batstate.triketrack.ui.theme.Nunito
import com.batstate.triketrack.ui.theme.PaytoneOne
import com.batstate.triketrack.ui.theme.TealNight
import com.batstate.triketrack.ui.theme.TrikeIcons
import com.batstate.triketrack.ui.theme.White
import io.github.jan.supabase.auth.auth
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private data class TripItem(
    val initials: String,
    val name: String,
    val plate: String,
    val time: String
)

private data class TripGroup(val label: String, val trips: List<TripItem>)

private val manilaZone: ZoneId = ZoneId.of("Asia/Manila")
private val timeFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
private val dayFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)

@Composable
fun PassengerHistoryScreen(onNavigate: (NavTab) -> Unit = {}) {
    val view = LocalView.current
    val darkUi = Tk.isDark
    DisposableEffect(darkUi) {
        val window = (view.context as Activity).window
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !darkUi
        onDispose { controller.isAppearanceLightStatusBars = false }
    }

    var filter by remember { mutableStateOf("All") }
    var loading by remember { mutableStateOf(true) }
    var rides by remember { mutableStateOf<List<RideRow>>(emptyList()) }
    val riderProfiles = remember { mutableStateMapOf<String, ParticipantProfile>() }
    val riderInfos = remember { mutableStateMapOf<String, RiderInfo>() }

    LaunchedEffect(Unit) {
        loading = true
        val uid = supabase.auth.currentUserOrNull()?.id
        if (uid != null) {
            val fetched = runCatching { RideRepo.getPassengerHistory(uid) }.getOrDefault(emptyList())
            rides = fetched.filter { it.status == "completed" }
            rides.mapNotNull { it.riderId }.distinct().forEach { rid ->
                runCatching { RideRepo.getProfile(rid) }.onSuccess { riderProfiles[rid] = it }
                runCatching { RideRepo.getRiderInfo(rid) }.onSuccess { riderInfos[rid] = it }
            }
        }
        loading = false
    }

    val today = LocalDate.now(manilaZone)
    val startOfWeek = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val startOfMonth = today.withDayOfMonth(1)

    val monthRides = rides.filter { rideDate(it) >= startOfMonth }
    val monthTotalFares = monthRides.sumOf { it.total ?: 0 }
    val monthUniqueRiders = monthRides.mapNotNull { it.riderId }.distinct().size
    val monthPassengers = monthRides.sumOf { it.passengers }

    val filteredRides = when (filter) {
        "This week" -> rides.filter { rideDate(it) >= startOfWeek }
        "This month" -> monthRides
        else -> rides
    }

    val groups = filteredRides
        .groupBy { rideDate(it) }
        .entries
        .sortedByDescending { it.key }
        .map { (date, list) ->
            val label = when (date) {
                today -> "TODAY"
                today.minusDays(1) -> "YESTERDAY"
                else -> date.format(dayFmt).uppercase(Locale.US)
            }
            TripGroup(
                label = label,
                trips = list.map { r ->
                    val name = r.riderId?.let { riderProfiles[it]?.fullName } ?: "Trike Rider"
                    val plate = r.riderId?.let { riderInfos[it]?.plate }?.takeIf { it.isNotBlank() } ?: "GCH"
                    TripItem(
                        initials = passengerHistoryInitials(name),
                        name = name,
                        plate = plate,
                        time = formatRideTime(r)
                    )
                }
            )
        }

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
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 150.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Ride history", color = Tk.ink, fontFamily = PaytoneOne, fontSize = 28.sp)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(Tk.soft, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(TrikeIcons.Calendar, "Calendar", tint = Tk.ink, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(Modifier.height(20.dp))

            // Summary card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TealNight, RoundedCornerShape(28.dp))
                    .padding(20.dp)
            ) {
                Text(
                    text = "THIS MONTH",
                    color = Gray300,
                    fontFamily = Nunito,
                    fontSize = 12.sp,
                    letterSpacing = 1.2.sp
                )
                Spacer(Modifier.height(4.dp))
                Text("${monthRides.size} rides", color = White, fontFamily = PaytoneOne, fontSize = 32.sp)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("₱%,d".format(monthTotalFares), "Total fares", Gold, Modifier.weight(1f))
                    StatTile("$monthUniqueRiders", "Riders", White, Modifier.weight(1f))
                    StatTile("$monthPassengers", "Passengers", White, Modifier.weight(1f))
                }
            }

            Spacer(Modifier.height(24.dp))

            // Filters
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("All", "This week", "This month").forEach { label ->
                    FilterPill(label, selected = filter == label) { filter = label }
                }
            }

            if (loading) {
                Spacer(Modifier.height(28.dp))
                Text("Loading your rides…", color = Tk.muted, fontFamily = Nunito, fontSize = 14.sp)
            } else if (groups.isEmpty()) {
                Spacer(Modifier.height(28.dp))
                Text(
                    "No completed rides yet for this filter.",
                    color = Tk.muted,
                    fontFamily = Nunito,
                    fontSize = 14.sp
                )
            } else {
                groups.forEach { group ->
                    Spacer(Modifier.height(24.dp))
                    Text(
                        text = group.label,
                        color = Tk.muted,
                        fontFamily = Nunito,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 1.2.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        group.trips.forEach { trip -> TripRow(trip) }
                    }
                }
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
            NavIsland(active = NavTab.History, onSelect = onNavigate)
            ConnectionBubble()
        }
    }
}

private fun rideDate(ride: RideRow): LocalDate {
    val raw = ride.completedAt ?: ride.requestedAt
    return runCatching {
        OffsetDateTime.parse(raw).atZoneSameInstant(manilaZone).toLocalDate()
    }.getOrElse {
        runCatching { LocalDate.parse(ride.dayKey) }.getOrElse { LocalDate.now(manilaZone) }
    }
}

private fun formatRideTime(ride: RideRow): String {
    val raw = ride.completedAt ?: ride.requestedAt ?: return ""
    return runCatching {
        OffsetDateTime.parse(raw).atZoneSameInstant(manilaZone).format(timeFmt)
    }.getOrDefault("")
}

private fun passengerHistoryInitials(name: String): String {
    val parts = name.trim().split(" ").filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> (parts.first().take(1) + parts.last().take(1)).uppercase()
    }
}

@Composable
private fun StatTile(
    value: String,
    label: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(value, color = valueColor, fontFamily = PaytoneOne, fontSize = 20.sp)
        Text(label, color = Gray300, fontFamily = Nunito, fontSize = 12.sp)
    }
}

@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) Ink900 else Tk.soft)
            .clickable { onClick() }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) White else Tk.sub,
            fontFamily = Nunito,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp
        )
    }
}

@Composable
private fun TripRow(trip: TripItem) {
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
            Text(trip.initials, color = Gold, fontFamily = PaytoneOne, fontSize = 14.sp)
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(trip.name, color = Tk.ink, fontFamily = PaytoneOne, fontSize = 15.sp)
            PlateTag(trip.plate)
        }
        Text(trip.time, color = Tk.muted, fontFamily = Nunito, fontSize = 13.sp)
    }
}
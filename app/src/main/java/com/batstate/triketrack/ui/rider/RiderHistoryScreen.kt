package com.batstate.triketrack.ui.rider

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
import com.batstate.triketrack.data.CampusPins
import com.batstate.triketrack.data.ParticipantProfile
import com.batstate.triketrack.data.RideRepo
import com.batstate.triketrack.data.RideRow
import com.batstate.triketrack.data.RiderEarningsSummary
import com.batstate.triketrack.data.supabase
import com.batstate.triketrack.ui.components.ConnectionBubble
import com.batstate.triketrack.ui.components.NavIsland
import com.batstate.triketrack.ui.components.NavTab
import com.batstate.triketrack.ui.theme.Tk
import com.batstate.triketrack.ui.theme.Gold
import com.batstate.triketrack.ui.theme.GoldDeep
import com.batstate.triketrack.ui.theme.Gray100
import com.batstate.triketrack.ui.theme.Gray200
import com.batstate.triketrack.ui.theme.Gray300
import com.batstate.triketrack.ui.theme.Gray500
import com.batstate.triketrack.ui.theme.Gray600
import com.batstate.triketrack.ui.theme.Ink900
import com.batstate.triketrack.ui.theme.Nunito
import com.batstate.triketrack.ui.theme.PaytoneOne
import com.batstate.triketrack.ui.theme.TealDeep
import com.batstate.triketrack.ui.theme.TealSoft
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

private data class RiderTrip(
    val initials: String,
    val name: String,
    val place: String,
    val time: String
)

private data class RiderTripGroup(val label: String, val trips: List<RiderTrip>)

private val riderManilaZone: ZoneId = ZoneId.of("Asia/Manila")
private val riderTimeFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
private val riderDayFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)

@Composable
fun RiderHistoryScreen(onNavigate: (NavTab) -> Unit = {}) {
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
    var weeklySummary by remember { mutableStateOf<RiderEarningsSummary?>(null) }
    val passengerProfiles = remember { mutableStateMapOf<String, ParticipantProfile>() }

    LaunchedEffect(Unit) {
        loading = true
        val uid = supabase.auth.currentUserOrNull()?.id
        if (uid != null) {
            val fetched = runCatching { RideRepo.getRiderHistory(uid) }.getOrDefault(emptyList())
            rides = fetched.filter { it.status == "completed" }
            weeklySummary = runCatching { RideRepo.getRiderEarningsSummary("weekly") }.getOrNull()
            rides.mapNotNull { it.passengerId }.distinct().forEach { pid ->
                runCatching { RideRepo.getProfile(pid) }.onSuccess { passengerProfiles[pid] = it }
            }
        }
        loading = false
    }

    val today = LocalDate.now(riderManilaZone)
    val startOfWeek = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    val filteredRides = when (filter) {
        "Today" -> rides.filter { riderTripDate(it) == today }
        "This week" -> rides.filter { riderTripDate(it) >= startOfWeek }
        else -> rides
    }

    val groups = filteredRides
        .groupBy { riderTripDate(it) }
        .entries
        .sortedByDescending { it.key }
        .map { (date, list) ->
            val label = when (date) {
                today -> "TODAY"
                today.minusDays(1) -> "YESTERDAY"
                else -> date.format(riderDayFmt).uppercase(Locale.US)
            }
            RiderTripGroup(
                label = label,
                trips = list.map { r ->
                    val name = r.passengerId?.let { passengerProfiles[it]?.fullName } ?: "Passenger"
                    RiderTrip(
                        initials = riderHistoryInitials(name),
                        name = name,
                        place = CampusPins.labelFor(r.pickupLat, r.pickupLng),
                        time = formatRiderTripTime(r)
                    )
                }
            )
        }

    val weekTrips = weeklySummary?.trips ?: 0
    val weekGross = weeklySummary?.gross ?: 0
    val weekPax = weeklySummary?.passengers ?: 0
    val weekOnlineHours = "${(weeklySummary?.onlineSeconds ?: 0) / 3600}h"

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
                Text("Trip history", color = Tk.ink, fontFamily = PaytoneOne, fontSize = 28.sp)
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
                    .background(Ink900, RoundedCornerShape(28.dp))
                    .padding(20.dp)
            ) {
                Text(
                    text = "THIS WEEK",
                    color = Gray300,
                    fontFamily = Nunito,
                    fontSize = 12.sp,
                    letterSpacing = 1.2.sp
                )
                Spacer(Modifier.height(4.dp))
                Text("$weekTrips trips", color = White, fontFamily = PaytoneOne, fontSize = 32.sp)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SummaryTile("₱%,d".format(weekGross), "Earned", Gold, Modifier.weight(1f))
                    SummaryTile("$weekPax", "Passengers", White, Modifier.weight(1f))
                    SummaryTile(weekOnlineHours, "Online", White, Modifier.weight(1f))
                }
            }

            Spacer(Modifier.height(24.dp))

            // Filters
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("All", "Today", "This week").forEach { label ->
                    Box(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (filter == label) Ink900 else Tk.soft)
                            .clickable { filter = label }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (filter == label) White else Tk.sub,
                            fontFamily = Nunito,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            if (loading) {
                Spacer(Modifier.height(28.dp))
                Text("Loading your trips…", color = Tk.muted, fontFamily = Nunito, fontSize = 14.sp)
            } else if (groups.isEmpty()) {
                Spacer(Modifier.height(28.dp))
                Text(
                    "No completed trips yet for this filter.",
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
                        group.trips.forEach { trip -> RiderTripRow(trip) }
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

private fun riderTripDate(ride: RideRow): LocalDate {
    val raw = ride.completedAt ?: ride.requestedAt
    return runCatching {
        OffsetDateTime.parse(raw).atZoneSameInstant(riderManilaZone).toLocalDate()
    }.getOrElse {
        runCatching { LocalDate.parse(ride.dayKey) }.getOrElse { LocalDate.now(riderManilaZone) }
    }
}

private fun formatRiderTripTime(ride: RideRow): String {
    val raw = ride.completedAt ?: ride.requestedAt ?: return ""
    return runCatching {
        OffsetDateTime.parse(raw).atZoneSameInstant(riderManilaZone).format(riderTimeFmt)
    }.getOrDefault("")
}

private fun riderHistoryInitials(name: String): String {
    val parts = name.trim().split(" ").filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> (parts.first().take(1) + parts.last().take(1)).uppercase()
    }
}

@Composable
private fun SummaryTile(value: String, label: String, valueColor: Color, modifier: Modifier = Modifier) {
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
private fun RiderTripRow(trip: RiderTrip) {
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
            Text(trip.initials, color = Tk.tealText, fontFamily = PaytoneOne, fontSize = 14.sp)
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(trip.name, color = Tk.ink, fontFamily = PaytoneOne, fontSize = 15.sp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(TrikeIcons.Pin, null, tint = Tk.goldText, modifier = Modifier.size(14.dp))
                Text(trip.place, color = Tk.sub, fontFamily = Nunito, fontSize = 13.sp)
            }
        }
        Text(trip.time, color = Tk.muted, fontFamily = Nunito, fontSize = 13.sp)
    }
}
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.batstate.triketrack.data.RideRepo
import com.batstate.triketrack.data.RiderEarningsSummary
import com.batstate.triketrack.ui.components.ConnectionBubble
import com.batstate.triketrack.ui.components.NavIsland
import com.batstate.triketrack.ui.components.NavTab
import com.batstate.triketrack.ui.theme.Tk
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
import com.batstate.triketrack.ui.theme.TealDeep
import com.batstate.triketrack.ui.theme.TrikeIcons
import com.batstate.triketrack.ui.theme.White
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class Bar(val label: String, val value: Int)
private data class BreakdownItem(val title: String, val sub: String, val amount: Int)

private val tabLabels = listOf("TODAY", "WEEKLY", "MONTHLY")
private val tabPeriods = listOf("today", "weekly", "monthly")
private val earningsZone: ZoneId = ZoneId.of("Asia/Manila")
private val earningsTimeFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
private val earningsShortDateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)
private val earningsFullDateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)
private val earningsMonthFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)
private val earningsDayRowFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)

private fun peso(n: Int) = "₱" + "%,d".format(n)

@Composable
fun EarningsScreen(
    onBack: () -> Unit = {},
    onNavigate: (NavTab) -> Unit = {}
) {
    val view = LocalView.current
    val darkUi = Tk.isDark
    DisposableEffect(darkUi) {
        val window = (view.context as Activity).window
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !darkUi
        onDispose { controller.isAppearanceLightStatusBars = false }
    }

    var tab by remember { mutableStateOf(0) }
    var refDate by remember { mutableStateOf(LocalDate.now(earningsZone)) }
    var loading by remember { mutableStateOf(true) }
    var summary by remember { mutableStateOf(RiderEarningsSummary()) }

    val period = tabPeriods[tab]

    LaunchedEffect(tab, refDate) {
        loading = true
        summary = runCatching {
            RideRepo.getRiderEarningsSummary(period = period, referenceDate = refDate.toString())
        }.getOrElse { RiderEarningsSummary(period = period) }
        loading = false
    }

    val dateLabel = formatPeriodRange(period, summary.startDate, summary.endDate, refDate)
    val bars = buildBars(period, summary)
    val highlightIndex = bars.indices.maxByOrNull { bars[it].value } ?: 0
    val breakdownTitle = when (period) {
        "today" -> "Trip breakdown"
        "weekly" -> "Daily breakdown"
        else -> "Daily breakdown"
    }
    val items = buildBreakdownItems(period, summary)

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
            // Top bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                CircleButton(
                    icon = TrikeIcons.ChevronLeft,
                    description = "Back",
                    modifier = Modifier.align(Alignment.CenterStart),
                    onClick = onBack
                )
                Text(
                    "Earnings",
                    color = Tk.ink,
                    fontFamily = PaytoneOne,
                    fontSize = 18.sp,
                    modifier = Modifier.align(Alignment.Center)
                )
                CircleButton(
                    icon = TrikeIcons.Calendar,
                    description = "Jump to today",
                    modifier = Modifier.align(Alignment.CenterEnd),
                    onClick = { refDate = LocalDate.now(earningsZone) }
                )
            }

            // Tabs
            Row(Modifier.fillMaxWidth()) {
                tabLabels.forEachIndexed { index, label ->
                    val selected = tab == index
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                tab = index
                                refDate = LocalDate.now(earningsZone)
                            },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = label,
                            color = if (selected) Tk.goldText else Tk.muted,
                            fontFamily = PaytoneOne,
                            fontSize = 12.sp,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(if (selected) Gold else Tk.line)
                        )
                    }
                }
            }

            // Date navigator
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SmallCircle(TrikeIcons.ChevronLeft, "Previous") {
                    refDate = when (period) {
                        "today" -> refDate.minusDays(1)
                        "weekly" -> refDate.minusWeeks(1)
                        else -> refDate.minusMonths(1)
                    }
                }
                Text(dateLabel, color = Tk.sub, fontFamily = Nunito, fontSize = 15.sp)
                SmallCircle(TrikeIcons.ChevronRight, "Next") {
                    val today = LocalDate.now(earningsZone)
                    val candidate = when (period) {
                        "today" -> refDate.plusDays(1)
                        "weekly" -> refDate.plusWeeks(1)
                        else -> refDate.plusMonths(1)
                    }
                    if (!candidate.isAfter(today)) refDate = candidate
                }
            }

            // Big amount
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = Gold)) { append("₱") }
                        withStyle(SpanStyle(color = Tk.ink)) { append("%,d".format(summary.net)) }
                    },
                    fontFamily = PaytoneOne,
                    fontSize = 52.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    if (loading) "Loading earnings…" else "Net earnings · ${summary.passengers} passengers",
                    color = Tk.muted,
                    fontFamily = Nunito,
                    fontSize = 14.sp
                )
            }

            // Chart
            val chartShape = RoundedCornerShape(24.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Tk.card, chartShape)
                    .border(1.dp, Tk.line, chartShape)
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                BarChart(bars, highlightIndex)
            }

            // Stats
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatBox("${summary.trips}", "Trips", Modifier.weight(1f))
                StatBox(formatEarningsOnline(summary.onlineSeconds), "Online", Modifier.weight(1f))
                StatBox(peso(summary.avgPerTrip), "Per trip", Modifier.weight(1f))
            }

            // Fare breakdown
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Tk.soft, RoundedCornerShape(24.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FareLine("Base fares (${summary.passengers} passengers)", peso(summary.fares))
                FareLine("Heavy-load surcharge (${summary.heavyTrips} trips)", peso(summary.surcharges))
                FareLine("Platform fee", "-${peso(summary.platformFees)}")
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Tk.outline)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Net earnings", color = Tk.goldText, fontFamily = PaytoneOne, fontSize = 16.sp)
                    Text(peso(summary.net), color = Tk.goldText, fontFamily = PaytoneOne, fontSize = 18.sp)
                }
            }

            // Breakdown list
            Text(breakdownTitle, color = Tk.ink, fontFamily = PaytoneOne, fontSize = 16.sp)
            if (items.isEmpty()) {
                Text(
                    "No completed trips in this period.",
                    color = Tk.muted,
                    fontFamily = Nunito,
                    fontSize = 14.sp
                )
            } else {
                val listShape = RoundedCornerShape(24.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Tk.card, listShape)
                        .border(1.dp, Tk.line, listShape)
                ) {
                    items.forEachIndexed { index, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(Tk.goldSoft, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (tab == 0) TrikeIcons.Clock else TrikeIcons.Calendar,
                                    contentDescription = null,
                                    tint = Tk.goldText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(item.title, color = Tk.ink, fontFamily = PaytoneOne, fontSize = 15.sp)
                                Text(item.sub, color = Tk.muted, fontFamily = Nunito, fontSize = 13.sp)
                            }
                            Text(peso(item.amount), color = Tk.ink, fontFamily = PaytoneOne, fontSize = 16.sp)
                        }
                        if (index < items.lastIndex) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp)
                                    .height(1.dp)
                                    .background(Tk.line)
                            )
                        }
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
            NavIsland(active = NavTab.Home, onSelect = onNavigate)
            ConnectionBubble()
        }
    }
}

private fun formatPeriodRange(period: String, startStr: String, endStr: String, fallback: LocalDate): String {
    val start = runCatching { LocalDate.parse(startStr) }.getOrElse { fallback }
    val end = runCatching { LocalDate.parse(endStr) }.getOrElse { fallback }
    return when (period) {
        "today" -> {
            val prefix = if (start == LocalDate.now(earningsZone)) "Today · " else ""
            prefix + start.format(earningsFullDateFmt)
        }
        "weekly" -> "${start.format(earningsShortDateFmt)} – ${end.format(earningsFullDateFmt)}"
        else -> start.format(earningsMonthFmt)
    }
}

private fun formatEarningsOnline(seconds: Int): String {
    val hours = seconds / 3600
    val mins = (seconds % 3600) / 60
    return if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
}

private fun buildBars(period: String, summary: RiderEarningsSummary): List<Bar> {
    return when (period) {
        "today" -> {
            val buckets = linkedMapOf("6A" to 0, "9A" to 0, "12P" to 0, "3P" to 0, "6P" to 0, "9P" to 0)
            summary.items.forEach { item ->
                val hour = runCatching {
                    OffsetDateTime.parse(item.completedAt).atZoneSameInstant(earningsZone).hour
                }.getOrDefault(12)
                val key = when {
                    hour < 9 -> "6A"
                    hour < 12 -> "9A"
                    hour < 15 -> "12P"
                    hour < 18 -> "3P"
                    hour < 21 -> "6P"
                    else -> "9P"
                }
                buckets[key] = (buckets[key] ?: 0) + (item.net ?: item.total ?: 0)
            }
            buckets.map { Bar(it.key, it.value) }
        }
        "weekly" -> {
            val start = runCatching { LocalDate.parse(summary.startDate) }
                .getOrElse { LocalDate.now(earningsZone) }
            val byDay = summary.items.associateBy { it.day }
            val labels = listOf("M", "T", "W", "T", "F", "S", "S")
            (0..6).map { offset ->
                val dayKey = start.plusDays(offset.toLong()).toString()
                val amount = byDay[dayKey]?.net ?: byDay[dayKey]?.gross ?: 0
                Bar(labels[offset], amount)
            }
        }
        else -> {
            val weeks = IntArray(4)
            summary.items.forEach { item ->
                val dayOfMonth = runCatching { LocalDate.parse(item.day).dayOfMonth }.getOrDefault(1)
                val wIdx = ((dayOfMonth - 1) / 7).coerceIn(0, 3)
                weeks[wIdx] += (item.net ?: item.gross ?: 0)
            }
            listOf(Bar("W1", weeks[0]), Bar("W2", weeks[1]), Bar("W3", weeks[2]), Bar("W4", weeks[3]))
        }
    }
}

private fun buildBreakdownItems(period: String, summary: RiderEarningsSummary): List<BreakdownItem> {
    return summary.items.map { item ->
        if (period == "today") {
            val time = runCatching {
                OffsetDateTime.parse(item.completedAt).atZoneSameInstant(earningsZone).format(earningsTimeFmt)
            }.getOrDefault("Trip")
            val paxText = if (item.passengers == 1) "1 passenger" else "${item.passengers} passengers"
            val sub = if (item.heavyLoad == true) "$paxText · Heavy load" else paxText
            BreakdownItem(time, sub, item.net ?: item.total ?: 0)
        } else {
            val dayLabel = runCatching {
                LocalDate.parse(item.day).format(earningsDayRowFmt)
            }.getOrDefault(item.day.orEmpty())
            val tripsText = "${item.trips ?: 0} trips · ${item.passengers} passengers"
            BreakdownItem(dayLabel, tripsText, item.net ?: item.gross ?: 0)
        }
    }
}

@Composable
private fun BarChart(bars: List<Bar>, highlight: Int) {
    val max = bars.maxOfOrNull { it.value }?.coerceAtLeast(1) ?: 1
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        bars.forEachIndexed { index, bar ->
            val isTop = index == highlight && bar.value > 0
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                if (isTop) {
                    Text(
                        text = peso(bar.value),
                        color = White,
                        fontFamily = PaytoneOne,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .background(Ink900, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((140f * bar.value / max).coerceAtLeast(4f).dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isTop) Gold else TealDeep)
                )
                Spacer(Modifier.height(10.dp))
                Text(bar.label, color = Tk.muted, fontFamily = Nunito, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun CircleButton(
    icon: ImageVector,
    description: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Box(
        modifier = modifier
            .size(44.dp)
            .background(Tk.soft, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, description, tint = Tk.ink, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun SmallCircle(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .background(Tk.soft, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, description, tint = Tk.ink, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun StatBox(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(Tk.soft, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(value, color = Tk.ink, fontFamily = PaytoneOne, fontSize = 20.sp)
        Text(label, color = Tk.muted, fontFamily = Nunito, fontSize = 12.sp)
    }
}

@Composable
private fun FareLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Tk.sub, fontFamily = Nunito, fontSize = 14.sp)
        Text(value, color = Tk.ink, fontFamily = PaytoneOne, fontSize = 14.sp)
    }
}
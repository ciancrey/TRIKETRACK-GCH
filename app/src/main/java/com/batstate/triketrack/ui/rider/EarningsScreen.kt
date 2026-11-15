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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.batstate.triketrack.ui.components.ConnectionBubble
import com.batstate.triketrack.ui.components.NavIsland
import com.batstate.triketrack.ui.components.NavTab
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

private data class Bar(val label: String, val value: Int)
private data class BreakdownItem(val title: String, val sub: String, val amount: Int)
private data class EarningsData(
    val dateLabel: String,
    val total: Int,
    val passengers: Int,
    val bars: List<Bar>,
    val highlight: Int,
    val trips: String,
    val online: String,
    val avg: String,
    val avgLabel: String,
    val heavyTrips: Int,
    val breakdownTitle: String,
    val items: List<BreakdownItem>
)

private fun peso(n: Int) = "₱" + "%,d".format(n)

// Sample data muna. Firebase ang magiging source nito mamaya.
private val todayData = EarningsData(
    dateLabel = "Today · Nov 14, 2026",
    total = 180, passengers = 12,
    bars = listOf(
        Bar("6A", 75), Bar("8A", 15), Bar("10A", 30),
        Bar("12P", 15), Bar("2P", 15), Bar("4P", 30)
    ),
    highlight = 0,
    trips = "8", online = "3h 20m", avg = "₱23", avgLabel = "Per trip",
    heavyTrips = 2,
    breakdownTitle = "Trip breakdown",
    items = listOf(
        BreakdownItem("6:40 AM", "2 passengers", 30),
        BreakdownItem("7:15 AM", "1 passenger", 15),
        BreakdownItem("7:42 AM", "2 passengers", 30),
        BreakdownItem("9:10 AM", "1 passenger", 15),
        BreakdownItem("11:25 AM", "2 passengers", 30),
        BreakdownItem("12:50 PM", "1 passenger", 15),
        BreakdownItem("2:05 PM", "1 passenger", 15),
        BreakdownItem("4:30 PM", "2 passengers", 30)
    )
)

private val weeklyData = EarningsData(
    dateLabel = "Nov 2 – Nov 8, 2026",
    total = 1245, passengers = 83,
    bars = listOf(
        Bar("M", 210), Bar("T", 165), Bar("W", 240), Bar("T", 135),
        Bar("F", 270), Bar("S", 150), Bar("S", 75)
    ),
    highlight = 4,
    trips = "52", online = "31h 20m", avg = "₱178", avgLabel = "Daily avg",
    heavyTrips = 9,
    breakdownTitle = "Daily breakdown",
    items = listOf(
        BreakdownItem("Sun, Nov 8", "5 passengers", 75),
        BreakdownItem("Sat, Nov 7", "10 passengers", 150),
        BreakdownItem("Fri, Nov 6", "18 passengers", 270),
        BreakdownItem("Thu, Nov 5", "9 passengers", 135),
        BreakdownItem("Wed, Nov 4", "16 passengers", 240),
        BreakdownItem("Tue, Nov 3", "11 passengers", 165),
        BreakdownItem("Mon, Nov 2", "14 passengers", 210)
    )
)

private val monthlyData = EarningsData(
    dateLabel = "November 2026",
    total = 2205, passengers = 147,
    bars = listOf(Bar("W1", 1245), Bar("W2", 960), Bar("W3", 0), Bar("W4", 0)),
    highlight = 0,
    trips = "92", online = "55h 30m", avg = "₱158", avgLabel = "Daily avg",
    heavyTrips = 16,
    breakdownTitle = "Weekly breakdown",
    items = listOf(
        BreakdownItem("Nov 9 – Nov 14", "64 passengers", 960),
        BreakdownItem("Nov 2 – Nov 8", "83 passengers", 1245)
    )
)

private val earningsSets = listOf(todayData, weeklyData, monthlyData)
private val tabLabels = listOf("TODAY", "WEEKLY", "MONTHLY")

@Composable
fun EarningsScreen(
    onBack: () -> Unit = {},
    onNavigate: (NavTab) -> Unit = {}
) {
    // Dark status bar icons sa light screen na ito
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = (view.context as Activity).window
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = true
        onDispose { controller.isAppearanceLightStatusBars = false }
    }

    var tab by remember { mutableStateOf(1) }
    val data = earningsSets[tab]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(White)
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
                    color = Ink900,
                    fontFamily = PaytoneOne,
                    fontSize = 18.sp,
                    modifier = Modifier.align(Alignment.Center)
                )
                CircleButton(
                    icon = TrikeIcons.Calendar,
                    description = "Pick a date",
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }

            // Tabs
            Row(Modifier.fillMaxWidth()) {
                tabLabels.forEachIndexed { index, label ->
                    val selected = tab == index
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { tab = index },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = label,
                            color = if (selected) GoldDeep else Gray500,
                            fontFamily = PaytoneOne,
                            fontSize = 12.sp,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(if (selected) Gold else Gray200)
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
                SmallCircle(TrikeIcons.ChevronLeft, "Previous")
                Text(data.dateLabel, color = Gray600, fontFamily = Nunito, fontSize = 15.sp)
                SmallCircle(TrikeIcons.ChevronRight, "Next")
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
                        withStyle(SpanStyle(color = Ink900)) { append("%,d".format(data.total)) }
                    },
                    fontFamily = PaytoneOne,
                    fontSize = 52.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    "Total earnings · ${data.passengers} passengers",
                    color = Gray500,
                    fontFamily = Nunito,
                    fontSize = 14.sp
                )
            }

            // Chart
            val chartShape = RoundedCornerShape(24.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(White, chartShape)
                    .border(1.dp, Gray200, chartShape)
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                BarChart(data.bars, data.highlight)
            }

            // Stats
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatBox(data.trips, "Trips", Modifier.weight(1f))
                StatBox(data.online, "Online", Modifier.weight(1f))
                StatBox(data.avg, data.avgLabel, Modifier.weight(1f))
            }

            // Fare breakdown
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Gray100, RoundedCornerShape(24.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FareLine("Fares (₱15 × ${data.passengers} passengers)", peso(data.total))
                FareLine("Heavy-load trips", "${data.heavyTrips}")
                FareLine("Platform fee", "₱0")
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Gray300)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Total earnings", color = GoldDeep, fontFamily = PaytoneOne, fontSize = 16.sp)
                    Text(peso(data.total), color = GoldDeep, fontFamily = PaytoneOne, fontSize = 18.sp)
                }
            }

            // Breakdown list
            Text(data.breakdownTitle, color = Ink900, fontFamily = PaytoneOne, fontSize = 16.sp)
            val listShape = RoundedCornerShape(24.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(White, listShape)
                    .border(1.dp, Gray200, listShape)
            ) {
                data.items.forEachIndexed { index, item ->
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
                                .background(GoldSoft, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (tab == 0) TrikeIcons.Clock else TrikeIcons.Calendar,
                                contentDescription = null,
                                tint = GoldDeep,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text(item.title, color = Ink900, fontFamily = PaytoneOne, fontSize = 15.sp)
                            Text(item.sub, color = Gray500, fontFamily = Nunito, fontSize = 13.sp)
                        }
                        Text(peso(item.amount), color = Ink900, fontFamily = PaytoneOne, fontSize = 16.sp)
                    }
                    if (index < data.items.lastIndex) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                                .height(1.dp)
                                .background(Gray200)
                        )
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

@Composable
private fun BarChart(bars: List<Bar>, highlight: Int) {
    val max = bars.maxOf { it.value }.coerceAtLeast(1)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        bars.forEachIndexed { index, bar ->
            val isTop = index == highlight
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
                        .height((140f * bar.value / max).dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isTop) Gold else TealDeep)
                )
                Spacer(Modifier.height(10.dp))
                Text(bar.label, color = Gray500, fontFamily = Nunito, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun CircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Box(
        modifier = modifier
            .size(44.dp)
            .background(Gray100, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, description, tint = Ink900, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun SmallCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .background(Gray100, CircleShape)
            .clickable { },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, description, tint = Ink900, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun StatBox(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(Gray100, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(value, color = Ink900, fontFamily = PaytoneOne, fontSize = 20.sp)
        Text(label, color = Gray500, fontFamily = Nunito, fontSize = 12.sp)
    }
}

@Composable
private fun FareLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Gray600, fontFamily = Nunito, fontSize = 14.sp)
        Text(value, color = Ink900, fontFamily = PaytoneOne, fontSize = 14.sp)
    }
}
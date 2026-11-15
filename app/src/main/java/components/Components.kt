package com.batstate.triketrack.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.batstate.triketrack.ui.theme.Gold
import com.batstate.triketrack.ui.theme.Gray300
import com.batstate.triketrack.ui.theme.Gray500
import com.batstate.triketrack.ui.theme.Ink900
import com.batstate.triketrack.ui.theme.Nunito
import com.batstate.triketrack.ui.theme.PaytoneOne
import com.batstate.triketrack.ui.theme.Teal
import com.batstate.triketrack.ui.theme.TealLight
import com.batstate.triketrack.ui.theme.TealNight
import com.batstate.triketrack.ui.theme.TrikeIcons
import com.batstate.triketrack.ui.theme.White
import kotlin.math.cos
import kotlin.math.sin

// ───────────── Nav island ─────────────

enum class NavTab(val label: String) { Home("Home"), History("History"), Profile("Profile") }

@Composable
fun NavIsland(active: NavTab, onSelect: (NavTab) -> Unit = {}) {
    val shape = RoundedCornerShape(36.dp)
    Row(
        modifier = Modifier
            .shadow(12.dp, shape)
            .background(Ink900, shape)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        NavTab.values().forEach { tab ->
            val selected = tab == active
            val icon = when (tab) {
                NavTab.Home -> TrikeIcons.Home
                NavTab.History -> TrikeIcons.History
                NavTab.Profile -> TrikeIcons.User
            }
            Row(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (selected) Gold else Color.Transparent)
                    .clickable { onSelect(tab) }
                    .then(
                        if (selected) Modifier.padding(start = 18.dp, end = 20.dp)
                        else Modifier.width(48.dp)
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = tab.label,
                    tint = if (selected) Ink900 else Gray300,
                    modifier = Modifier.size(22.dp)
                )
                if (selected) {
                    Text(
                        text = tab.label,
                        color = Ink900,
                        fontFamily = PaytoneOne,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
fun ConnectionBubble(label: String = "4G", onClick: () -> Unit = {}) {
    Box(
        modifier = Modifier
            .size(64.dp)
            .shadow(12.dp, CircleShape)
            .background(Ink900, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(46.dp)) {
            val stroke = 3.dp.toPx()
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(stroke / 2, stroke / 2)
            drawArc(Color.White.copy(alpha = 0.15f), 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            drawArc(TealLight, -90f, 270f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Text(label, color = White, fontFamily = PaytoneOne, fontSize = 13.sp)
    }
}

// ───────────── Plate tag ─────────────

@Composable
fun PlateTag(text: String) {
    val shape = RoundedCornerShape(6.dp)
    Row(
        modifier = Modifier
            .background(White, shape)
            .border(1.5.dp, Ink900, shape)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            Modifier
                .size(width = 3.dp, height = 12.dp)
                .background(Teal, RoundedCornerShape(1.5.dp))
        )
        Text(
            text = text,
            color = Ink900,
            fontFamily = PaytoneOne,
            fontSize = 12.sp,
            letterSpacing = 0.96.sp
        )
    }
}

// ───────────── Weather ─────────────

enum class Weather { Sun, PartlyCloudy, Rain, Storm }

private data class HourForecast(
    val label: String,
    val weather: Weather,
    val chance: String?,
    val temp: String
)

@Composable
fun WeatherStrip(modifier: Modifier = Modifier) {
    val hours = listOf(
        HourForecast("Now", Weather.PartlyCloudy, null, "31°"),
        HourForecast("1 PM", Weather.Sun, "10%", "32°"),
        HourForecast("2 PM", Weather.PartlyCloudy, "20%", "32°"),
        HourForecast("3 PM", Weather.Rain, "60%", "29°"),
        HourForecast("4 PM", Weather.Storm, "70%", "28°")
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(TealNight, RoundedCornerShape(28.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Hourly forecast", color = White, fontFamily = PaytoneOne, fontSize = 13.sp)
                Text("Today", color = Gray500, fontFamily = Nunito, fontSize = 11.sp)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(TrikeIcons.Pin, null, tint = TealLight, modifier = Modifier.size(12.dp))
                Text("Alangilan", color = TealLight, fontFamily = Nunito, fontSize = 11.sp)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            hours.forEachIndexed { index, h ->
                val now = index == 0
                val pillShape = RoundedCornerShape(30.dp)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(104.dp)
                        .clip(pillShape)
                        .background(if (now) Teal else Color.White.copy(alpha = 0.07f))
                        .then(
                            if (now) Modifier
                            else Modifier.border(1.dp, Color.White.copy(alpha = 0.1f), pillShape)
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                ) {
                    Text(
                        text = h.label,
                        color = if (now) White else White.copy(alpha = 0.7f),
                        fontFamily = Nunito,
                        fontSize = 11.sp
                    )
                    WeatherGlyph(h.weather)
                    if (h.chance != null) {
                        Text(h.chance, color = TealLight, fontFamily = Nunito, fontSize = 10.sp)
                    }
                    Text(h.temp, color = White, fontFamily = PaytoneOne, fontSize = 15.sp)
                }
            }
        }
    }
}

@Composable
fun WeatherGlyph(type: Weather, modifier: Modifier = Modifier.size(28.dp)) {
    Canvas(modifier) {
        val s = size.minDimension
        when (type) {
            Weather.Sun -> drawSun(Offset(s * 0.5f, s * 0.5f), s * 0.2f)
            Weather.PartlyCloudy -> {
                drawSun(Offset(s * 0.36f, s * 0.36f), s * 0.15f)
                drawCloud(Offset(s * 0.56f, s * 0.62f), s * 0.78f, Color.White)
            }
            Weather.Rain -> {
                drawCloud(Offset(s * 0.5f, s * 0.38f), s * 0.8f, Color.White)
                for (i in 0..2) {
                    val x = s * (0.32f + 0.18f * i)
                    drawLine(
                        TealLight,
                        Offset(x, s * 0.7f),
                        Offset(x - s * 0.05f, s * 0.9f),
                        strokeWidth = s * 0.07f,
                        cap = StrokeCap.Round
                    )
                }
            }
            Weather.Storm -> {
                drawCloud(Offset(s * 0.5f, s * 0.36f), s * 0.8f, Color(0xFFB7C3C5))
                val bolt = Path().apply {
                    moveTo(s * 0.54f, s * 0.58f)
                    lineTo(s * 0.40f, s * 0.80f)
                    lineTo(s * 0.51f, s * 0.80f)
                    lineTo(s * 0.45f, s * 0.97f)
                    lineTo(s * 0.64f, s * 0.72f)
                    lineTo(s * 0.53f, s * 0.72f)
                    close()
                }
                drawPath(bolt, Gold)
            }
        }
    }
}

private fun DrawScope.drawSun(center: Offset, r: Float) {
    drawCircle(Gold, r, center)
    for (i in 0 until 8) {
        val a = Math.toRadians(i * 45.0)
        val dx = cos(a).toFloat()
        val dy = sin(a).toFloat()
        drawLine(
            Gold,
            center + Offset(dx * r * 1.4f, dy * r * 1.4f),
            center + Offset(dx * r * 1.85f, dy * r * 1.85f),
            strokeWidth = r * 0.3f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawCloud(center: Offset, w: Float, color: Color) {
    val r = w * 0.24f
    drawCircle(color, r, Offset(center.x - w * 0.22f, center.y + r * 0.2f))
    drawCircle(color, r * 1.25f, Offset(center.x, center.y - r * 0.2f))
    drawCircle(color, r * 0.9f, Offset(center.x + w * 0.24f, center.y + r * 0.3f))
    drawRoundRect(
        color,
        Offset(center.x - w * 0.46f, center.y + r * 0.1f),
        Size(w * 0.92f, r * 1.1f),
        CornerRadius(r * 0.55f)
    )
}
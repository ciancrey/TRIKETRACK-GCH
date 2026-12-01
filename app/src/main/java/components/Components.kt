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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.batstate.triketrack.data.supabase
import com.batstate.triketrack.ui.theme.Tk
import com.batstate.triketrack.ui.theme.Danger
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
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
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

/**
 * Round connection indicator next to the nav bar.
 * Shows WiFi / 4G / 5G / Data / Off, with a ring that fills and changes color with signal
 * strength (teal = good, gold = fair, red = weak or offline). Tap for details.
 */
@Composable
fun ConnectionBubble(label: String? = null, onClick: (() -> Unit)? = null) {
    var permissionVersion by rememberPermissionVersion()
    val status by rememberNetStatus(permissionVersion)
    var showDetails by remember { mutableStateOf(false) }
    val text = label ?: status.label
    val ringColor = status.color()
    val sweep = if (status.type == NetType.None) 0f else (status.level.coerceIn(1, 4) / 4f) * 360f

    Box(
        modifier = Modifier
            .size(64.dp)
            .shadow(12.dp, CircleShape)
            .background(Ink900, CircleShape)
            .clickable { if (onClick != null) onClick() else showDetails = true },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(46.dp)) {
            val stroke = 3.dp.toPx()
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(stroke / 2, stroke / 2)
            drawArc(Color.White.copy(alpha = 0.15f), 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            if (sweep > 0f) {
                drawArc(ringColor, -90f, sweep, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
        Text(
            text,
            color = if (status.type == NetType.None) Danger else White,
            fontFamily = PaytoneOne,
            fontSize = if (text.length > 3) 11.sp else 13.sp
        )
    }

    if (showDetails) {
        ConnectionDetailsDialog(
            status = status,
            onDismiss = { showDetails = false },
            onPermissionGranted = { permissionVersion += 1 }
        )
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

// ───────────── Weather (reads public.weather_cache) ─────────────

enum class Weather { Sun, PartlyCloudy, Rain, Storm }

private data class HourForecast(
    val label: String,
    val weather: Weather,
    val chance: String?,
    val temp: String
)

@Serializable
private data class WeatherCacheRow(
    val id: String,
    val payload: JsonObject,
    @SerialName("fetched_at") val fetchedAt: String? = null
)

@Composable
fun WeatherStrip(modifier: Modifier = Modifier) {
    var hours by remember { mutableStateOf<List<HourForecast>>(emptyList()) }
    var locationLabel by remember { mutableStateOf("Batangas City") }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        loading = true
        val row = runCatching {
            supabase.from("weather_cache").select {
                filter { eq("id", "batangas") }
            }.decodeSingleOrNull<WeatherCacheRow>()
        }.getOrNull()

        if (row != null) {
            locationLabel = row.payload["location"]?.jsonPrimitive?.contentOrNull
                ?.takeIf { it.isNotBlank() } ?: "Batangas City"
            hours = parseWeatherPayload(row.payload)
        }
        loading = false
    }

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
                Text("Today", color = Tk.muted, fontFamily = Nunito, fontSize = 11.sp)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(TrikeIcons.Pin, null, tint = TealLight, modifier = Modifier.size(12.dp))
                Text(locationLabel, color = TealLight, fontFamily = Nunito, fontSize = 11.sp)
            }
        }

        if (loading) {
            Text(
                text = "Loading forecast…",
                color = White.copy(alpha = 0.7f),
                fontFamily = Nunito,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp)
            )
        } else if (hours.isEmpty()) {
            Text(
                text = "Forecast unavailable right now.",
                color = White.copy(alpha = 0.7f),
                fontFamily = Nunito,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp)
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                hours.take(5).forEachIndexed { index, h ->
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
}

private fun parseWeatherPayload(payload: JsonObject): List<HourForecast> {
    // Format A: Custom {"hours": [{"label":"Now","temp":31,"rain":20,"condition":"partly_cloudy"}]}
    val customHours = payload["hours"] as? JsonArray
    if (customHours != null && customHours.isNotEmpty()) {
        return customHours.take(5).mapIndexed { idx, el ->
            val obj = el.jsonObject
            val label = obj["label"]?.jsonPrimitive?.contentOrNull ?: if (idx == 0) "Now" else "+${idx}h"
            val tempVal = obj["temp"]?.jsonPrimitive?.doubleOrNull?.roundToInt()
            val rainVal = obj["rain"]?.jsonPrimitive?.intOrNull
            val cond = obj["condition"]?.jsonPrimitive?.contentOrNull?.lowercase().orEmpty()
            val weather = when {
                cond.contains("storm") || cond.contains("thunder") -> Weather.Storm
                cond.contains("rain") || cond.contains("shower") -> Weather.Rain
                cond.contains("sun") || cond.contains("clear") -> Weather.Sun
                else -> Weather.PartlyCloudy
            }
            HourForecast(
                label = label,
                weather = weather,
                chance = if (idx == 0 || rainVal == null) null else "$rainVal%",
                temp = tempVal?.let { "$it°" } ?: "--"
            )
        }
    }

    // Format B: Open-Meteo {"hourly": {"time": [...], "temperature_2m": [...], "precipitation_probability": [...], "weather_code": [...]}}
    val hourly = payload["hourly"] as? JsonObject ?: return emptyList()
    val times = hourly["time"]?.jsonArray ?: return emptyList()
    val temps = hourly["temperature_2m"]?.jsonArray ?: return emptyList()
    val probs = hourly["precipitation_probability"]?.jsonArray
    val codes = hourly["weather_code"]?.jsonArray

    val nowLocal = LocalDateTime.now(ZoneId.of("Asia/Manila"))
    val labelFmt = DateTimeFormatter.ofPattern("h a", Locale.US)

    val startIdx = times.indexOfFirst { el ->
        val dt = runCatching { LocalDateTime.parse(el.jsonPrimitive.content) }.getOrNull()
        dt != null && !dt.isBefore(nowLocal.withMinute(0).withSecond(0).withNano(0))
    }.let { if (it < 0) 0 else it }

    val result = mutableListOf<HourForecast>()
    for (offset in 0 until 5) {
        val i = startIdx + offset
        if (i >= times.size || i >= temps.size) break
        val dt = runCatching { LocalDateTime.parse(times[i].jsonPrimitive.content) }.getOrNull()
        val label = if (offset == 0) "Now" else dt?.format(labelFmt) ?: "+${offset}h"
        val temp = temps[i].jsonPrimitive.doubleOrNull?.roundToInt()?.let { "$it°" } ?: "--"
        val rain = probs?.getOrNull(i)?.jsonPrimitive?.intOrNull
        val wmo = codes?.getOrNull(i)?.jsonPrimitive?.intOrNull ?: 2
        val weather = when (wmo) {
            0 -> Weather.Sun
            in 1..3 -> Weather.PartlyCloudy
            in 95..99 -> Weather.Storm
            else -> Weather.Rain
        }
        result += HourForecast(
            label = label,
            weather = weather,
            chance = if (offset == 0 || rain == null) null else "$rain%",
            temp = temp
        )
    }
    return result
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
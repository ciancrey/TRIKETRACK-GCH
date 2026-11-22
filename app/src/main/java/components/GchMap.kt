package com.batstate.triketrack.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.location.Location
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.batstate.triketrack.ui.theme.Gold
import com.batstate.triketrack.ui.theme.Gray200
import com.batstate.triketrack.ui.theme.Gray600
import com.batstate.triketrack.ui.theme.Ink900
import com.batstate.triketrack.ui.theme.MapBlock
import com.batstate.triketrack.ui.theme.MapLand
import com.batstate.triketrack.ui.theme.MapPark
import com.batstate.triketrack.ui.theme.MapRoad
import com.batstate.triketrack.ui.theme.Nunito
import com.batstate.triketrack.ui.theme.PaytoneOne
import com.batstate.triketrack.ui.theme.Teal
import com.batstate.triketrack.ui.theme.TealDeep
import com.batstate.triketrack.ui.theme.TrikeIcons
import com.batstate.triketrack.ui.theme.White
import com.batstate.triketrack.ui.theme.MapLabel as MapLabelColor
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import kotlin.math.ceil
import kotlin.math.roundToInt

enum class MarkerType { Available, Full, You }

data class OsmPin(
    val lat: Double,
    val lng: Double,
    val title: String,
    val badge: String = "",
    val fillColor: Int = AndroidColor.parseColor("#0F766E"),
    val textColor: Int = AndroidColor.WHITE
)

object MapGeo {
    fun distanceMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Int {
        val results = FloatArray(1)
        Location.distanceBetween(lat1, lng1, lat2, lng2, results)
        return results[0].roundToInt().coerceAtLeast(0)
    }

    fun formatDistance(meters: Int): String =
        if (meters >= 1000) String.format("%.1f km", meters / 1000.0) else "$meters m"

    fun etaMinutes(meters: Int): Int {
        // ~18 km/h average campus tricycle speed (~300 m/min)
        return ceil(meters / 300.0).toInt().coerceAtLeast(1)
    }
}

/**
 * Real OpenStreetMap (osmdroid) map component — free, no API key required.
 */
@Composable
fun OsmGchMap(
    centerLat: Double = 13.7568,
    centerLng: Double = 121.0555,
    zoom: Double = 17.0,
    pins: List<OsmPin> = emptyList(),
    route: List<Pair<Double, Double>> = emptyList(),
    routeColor: Int = AndroidColor.parseColor("#D4A017"),
    interactive: Boolean = true,
    recenterKey: Any? = null,
    shape: Shape = RoundedCornerShape(24.dp),
    modifier: Modifier = Modifier,
    onCenterChanged: ((lat: Double, lng: Double) -> Unit)? = null,
    overlayContent: @Composable BoxScope.() -> Unit = {}
) {
    val context = LocalContext.current

    remember {
        Configuration.getInstance().userAgentValue = context.packageName
        true
    }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(interactive)
            controller.setZoom(zoom)
            controller.setCenter(GeoPoint(centerLat, centerLng))
        }
    }

    DisposableEffect(mapView) {
        mapView.onResume()
        onDispose {
            mapView.onPause()
            mapView.onDetach()
        }
    }

    // Recenter when recenterKey changes (e.g., user tapped a preset campus chip)
    remember(recenterKey) {
        mapView.controller.animateTo(GeoPoint(centerLat, centerLng))
        true
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(MapLand)
            .border(1.dp, Gray200, shape)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = {
                if (onCenterChanged != null) {
                    mapView.addMapListener(object : MapListener {
                        override fun onScroll(event: ScrollEvent?): Boolean {
                            val c = mapView.mapCenter
                            onCenterChanged(c.latitude, c.longitude)
                            return false
                        }

                        override fun onZoom(event: ZoomEvent?): Boolean {
                            val c = mapView.mapCenter
                            onCenterChanged(c.latitude, c.longitude)
                            return false
                        }
                    })
                }
                mapView
            },
            update = { view ->
                view.setMultiTouchControls(interactive)
                view.overlays.clear()

                if (route.size >= 2) {
                    val line = Polyline().apply {
                        setPoints(route.map { (lat, lng) -> GeoPoint(lat, lng) })
                        outlinePaint.color = routeColor
                        outlinePaint.strokeWidth = 10f
                    }
                    view.overlays.add(line)
                }

                pins.forEach { pin ->
                    val marker = Marker(view).apply {
                        position = GeoPoint(pin.lat, pin.lng)
                        title = pin.title
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = createPinDrawable(context, pin.badge, pin.fillColor, pin.textColor)
                    }
                    view.overlays.add(marker)
                }

                view.invalidate()
            }
        )

        overlayContent()
    }
}

private fun createPinDrawable(
    context: Context,
    badge: String,
    fillColor: Int,
    textColor: Int
): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (38 * density).roundToInt()
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val radius = sizePx / 2f - 2f * density

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        style = Paint.Style.FILL
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, radius, borderPaint)
    canvas.drawCircle(cx, cy, radius - 3f * density, fillPaint)

    if (badge.isNotBlank()) {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = 13f * density
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        val textY = cy - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(badge, cx, textY, textPaint)
    }

    return BitmapDrawable(context.resources, bitmap)
}

/**
 * Legacy stylized GCH canvas map (kept for backwards compatibility across screens not yet switched to OsmGchMap).
 */
@Composable
fun GchMap(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(sx: Float) -> Unit = {}
) {
    val shape = RoundedCornerShape(24.dp)
    BoxWithConstraints(
        modifier = modifier
            .clip(shape)
            .background(MapLand)
            .border(1.dp, Gray200, shape)
    ) {
        val sx = maxWidth.value / 364f

        Canvas(Modifier.matchParentSize()) {
            val d = density
            var y = 6f
            while (y < 410f) {
                var x = 6f
                while (x < 440f) {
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
            drawLine(MapRoad, Offset(-10f * d, 124f * d), Offset(440f * d, 106f * d), strokeWidth = 18f * d)
            drawLine(MapRoad, Offset(-10f * d, 330f * d), Offset(440f * d, 236f * d), strokeWidth = 22f * d)
            drawLine(MapRoad, Offset(107f * sx * d, -10f * d), Offset(107f * sx * d, 420f * d), strokeWidth = 14f * d)
            drawLine(MapRoad, Offset(250f * sx * d, -10f * d), Offset(250f * sx * d, 420f * d), strokeWidth = 14f * d)
            drawRoundRect(
                MapPark,
                Offset(134f * sx * d, 140f * d),
                Size(110f * sx * d, 120f * d),
                CornerRadius(22f * d)
            )
            drawCircle(MapPark.copy(alpha = 0.7f), 8f * d, Offset(189f * sx * d, 200f * d))
        }

        MapText("Narra St.", 300f * sx, 112f, -3f)
        MapText("Main Ave.", 150f * sx, 262f, -12f, bold = true)
        MapText("Park", 176f * sx, 166f, 0f, bold = true)
        MapText("Ave St.", 238f * sx, 24f, 90f)

        content(this, sx)
    }
}

@Composable
private fun MapText(text: String, x: Float, y: Float, rotation: Float, bold: Boolean = false) {
    Text(
        text = text,
        color = if (bold) Gray600 else MapLabelColor,
        fontFamily = if (bold) PaytoneOne else Nunito,
        fontSize = if (bold) 11.sp else 10.sp,
        letterSpacing = 0.4.sp,
        modifier = Modifier
            .offset(x.dp, y.dp)
            .rotate(rotation)
    )
}

@Composable
fun TrikeMarker(type: MarkerType, modifier: Modifier = Modifier) {
    Box(modifier.size(44.dp), contentAlignment = Alignment.Center) {
        if (type == MarkerType.You) {
            Box(Modifier.size(44.dp).background(Teal.copy(alpha = 0.2f), CircleShape))
            Box(
                Modifier
                    .size(22.dp)
                    .shadow(4.dp, CircleShape)
                    .background(White, CircleShape)
                    .padding(3.dp)
                    .background(TealDeep, CircleShape)
            )
        } else {
            val full = type == MarkerType.Full
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .shadow(6.dp, CircleShape)
                    .background(White, CircleShape)
                    .padding(3.dp)
                    .background(if (full) Gold else Teal, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = TrikeIcons.Trike,
                    contentDescription = null,
                    tint = if (full) Ink900 else White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
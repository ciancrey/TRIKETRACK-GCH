package com.batstate.triketrack.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.location.Geocoder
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.util.Locale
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

data class GeocodedPlace(val lat: Double, val lng: Double, val label: String)

object MapGeo {
    // Batangas City service area bounds matching public.geofence ('batangas_city_v1')
    val BatangasCityBounds: BoundingBox = BoundingBox(
        13.8600, // north
        121.1700, // east
        13.6800, // south
        121.0000 // west
    )

    fun distanceMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Int {
        val results = FloatArray(1)
        Location.distanceBetween(lat1, lng1, lat2, lng2, results)
        return results[0].roundToInt().coerceAtLeast(0)
    }

    fun formatDistance(meters: Int): String =
        if (meters >= 1000) String.format(Locale.US, "%.1f km", meters / 1000.0) else "$meters m"

    fun etaMinutes(meters: Int): Int {
        return ceil(meters / 300.0).toInt().coerceAtLeast(1)
    }

    @Suppress("DEPRECATION")
    suspend fun geocodeAddress(context: Context, query: String): GeocodedPlace? =
        withContext(Dispatchers.IO) {
            val bounds = BatangasCityBounds
            val address = Geocoder(context, Locale.getDefault())
                .getFromLocationName(
                    query.trim(),
                    5,
                    bounds.latSouth,
                    bounds.lonWest,
                    bounds.latNorth,
                    bounds.lonEast
                )
                ?.firstOrNull { result ->
                    result.latitude in bounds.latSouth..bounds.latNorth &&
                            result.longitude in bounds.lonWest..bounds.lonEast
                }
                ?: return@withContext null

            GeocodedPlace(
                lat = address.latitude,
                lng = address.longitude,
                label = address.getAddressLine(0)?.takeIf { it.isNotBlank() }
                    ?: address.featureName?.takeIf { it.isNotBlank() }
                    ?: query.trim()
            )
        }

    /**
     * Auto-detects the street / barangay label for any coordinate in Batangas City using Android Geocoder.
     */
    @Suppress("DEPRECATION")
    suspend fun reverseGeocode(context: Context, lat: Double, lng: Double): String =
        withContext(Dispatchers.IO) {
            runCatching {
                val geocoder = Geocoder(context, Locale.getDefault())
                val addr = geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()
                if (addr != null) {
                    val street = addr.thoroughfare ?: addr.featureName
                    val barangay = addr.subLocality ?: addr.locality
                    listOfNotNull(street, barangay)
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .distinct()
                        .joinToString(", ")
                        .takeIf { it.isNotBlank() }
                } else null
            }.getOrNull() ?: String.format(Locale.US, "%.4f, %.4f", lat, lng)
        }
}

/**
 * Real OpenStreetMap (osmdroid) map component scoped to Batangas City — free, no API key required.
 */
@Composable
fun OsmGchMap(
    centerLat: Double = 13.7850,
    centerLng: Double = 121.0746,
    zoom: Double = 16.5,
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
            minZoomLevel = 12.5
            maxZoomLevel = 19.5
            setScrollableAreaLimitDouble(MapGeo.BatangasCityBounds)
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

    remember(recenterKey) {
        mapView.controller.animateTo(GeoPoint(centerLat, centerLng))
        true
    }

    // Follow real roads: ask the routing service for the path between the stops.
    // Until it answers (or if it fails), show the previous road line, or a straight line.
    val routeKey = RoadRoute.keyFor(route)
    var roadLine by remember { mutableStateOf<List<Pair<Double, Double>>?>(null) }
    LaunchedEffect(routeKey) {
        roadLine = if (route.size < 2) null else RoadRoute.fetch(route)
    }
    val drawnRoute = if (route.size < 2) emptyList() else roadLine ?: route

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

                if (drawnRoute.size >= 2) {
                    val line = Polyline().apply {
                        setPoints(drawnRoute.map { (lat, lng) -> GeoPoint(lat, lng) })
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
 * Legacy stylized GCH canvas map (kept for backwards compatibility).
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
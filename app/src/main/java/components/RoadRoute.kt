package com.batstate.triketrack.ui.components

import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * Turns a list of stops (lat, lng) into a line that follows real roads, using the free
 * OSRM routing service with OpenStreetMap data (no API key).
 *
 * Returns null when routing fails (no internet, server busy), so the caller can fall back
 * to a straight line.
 *
 * Note: router.project-osrm.org is a public demo server meant for light use. For production,
 * host your own OSRM server or use a paid routing API and change [BASE_URL].
 */
object RoadRoute {
    private const val BASE_URL = "https://router.project-osrm.org/route/v1/driving/"
    private const val TIMEOUT_MS = 8_000

    private val json = Json { ignoreUnknownKeys = true }
    private val cache = LruCache<String, List<Pair<Double, Double>>>(40)

    /** Cache key: stops rounded to ~11 m so tiny GPS jitter reuses the last route. */
    fun keyFor(stops: List<Pair<Double, Double>>): String =
        stops.joinToString(";") { (lat, lng) ->
            String.format(Locale.US, "%.4f,%.4f", lat, lng)
        }

    suspend fun fetch(stops: List<Pair<Double, Double>>): List<Pair<Double, Double>>? {
        if (stops.size < 2) return null
        val key = keyFor(stops)
        cache.get(key)?.let { return it }

        return withContext(Dispatchers.IO) {
            runCatching {
                // OSRM expects lng,lat pairs separated by ';'
                val coords = stops.joinToString(";") { (lat, lng) ->
                    String.format(Locale.US, "%.6f,%.6f", lng, lat)
                }
                val url = URL("$BASE_URL$coords?overview=full&geometries=geojson")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = TIMEOUT_MS
                    readTimeout = TIMEOUT_MS
                    setRequestProperty("User-Agent", "TrikeTrack-Android")
                }
                try {
                    if (conn.responseCode != HttpURLConnection.HTTP_OK) return@runCatching null
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val root = json.parseToJsonElement(body).jsonObject
                    if (root["code"]?.jsonPrimitive?.content != "Ok") return@runCatching null
                    val coordinates = root["routes"]?.jsonArray?.firstOrNull()
                        ?.jsonObject?.get("geometry")
                        ?.jsonObject?.get("coordinates")
                        ?.jsonArray
                        ?: return@runCatching null
                    val line = coordinates.map { point ->
                        val pair = point.jsonArray
                        pair[1].jsonPrimitive.double to pair[0].jsonPrimitive.double // lat, lng
                    }
                    line.takeIf { it.size >= 2 }?.also { cache.put(key, it) }
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
        }
    }
}

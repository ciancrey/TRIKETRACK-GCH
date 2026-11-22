package com.batstate.triketrack.data

import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Campus pin defaults (GCH / BatState area). Replace with live GPS later.
 * Approx: Pablo Borbon campus vicinity.
 */
object CampusPins {
    data class Pin(val label: String, val lat: Double, val lng: Double)

    val Narra = Pin("Narra St.", 13.7568, 121.0555)
    val Dorm3 = Pin("Dorm 3", 13.7572, 121.0562)
    val MainGate = Pin("Main Gate", 13.7549, 121.0583)

    fun forLabel(label: String): Pin = when {
        label.contains("Dorm", ignoreCase = true) -> Dorm3
        label.contains("Gate", ignoreCase = true) -> MainGate
        else -> Narra
    }
}

@Serializable
data class RideRow(
    val id: String,
    @SerialName("passenger_id") val passengerId: String? = null,
    @SerialName("rider_id") val riderId: String? = null,
    val passengers: Int = 1,
    @SerialName("trip_type") val tripType: String? = null,
    @SerialName("heavy_load") val heavyLoad: Boolean = false,
    val status: String = "requested",
    @SerialName("fare_base") val fareBase: Int? = null,
    val surcharge: Int? = null,
    @SerialName("platform_fee") val platformFee: Int? = null,
    val total: Int? = null,
    @SerialName("pickup_lat") val pickupLat: Double? = null,
    @SerialName("pickup_lng") val pickupLng: Double? = null,
    @SerialName("drop_lat") val dropLat: Double? = null,
    @SerialName("drop_lng") val dropLng: Double? = null,
    @SerialName("requested_at") val requestedAt: String? = null,
    @SerialName("accepted_at") val acceptedAt: String? = null,
    @SerialName("expires_at") val expiresAt: String? = null
)

object RideRepo {

    suspend fun requestRide(
        pickupLat: Double,
        pickupLng: Double,
        dropLat: Double,
        dropLng: Double,
        passengers: Int,
        heavyLoad: Boolean,
        tripType: String = "regular"
    ): RideRow {
        val result = supabase.postgrest.rpc(
            "request_ride",
            buildJsonObject {
                put("p_pickup_lng", pickupLng)
                put("p_pickup_lat", pickupLat)
                put("p_drop_lng", dropLng)
                put("p_drop_lat", dropLat)
                put("p_passengers", passengers)
                put("p_trip", tripType)
                put("p_heavy", heavyLoad)
            }
        )

        return try {
            result.decodeAs<RideRow>()
        } catch (_: Exception) {
            try {
                result.decodeList<RideRow>().first()
            } catch (_: Exception) {
                val id = result.data.trim().removeSurrounding("\"").removeSurrounding("'")
                getRide(id)
            }
        }
    }

    suspend fun getRide(rideId: String): RideRow {
        return supabase.from("rides").select {
            filter { eq("id", rideId) }
        }.decodeSingle<RideRow>()
    }

    suspend fun waitUntilNotRequested(
        rideId: String,
        timeoutMs: Long = 120_000L,
        pollEveryMs: Long = 2_000L
    ): RideRow {
        val deadline = System.currentTimeMillis() + timeoutMs
        var latest = getRide(rideId)
        while (
            latest.status == "requested" &&
            System.currentTimeMillis() < deadline
        ) {
            kotlinx.coroutines.delay(pollEveryMs)
            latest = getRide(rideId)
        }
        return latest
    }

    suspend fun cancelRide(rideId: String) {
        supabase.postgrest.rpc(
            "transition_ride",
            buildJsonObject {
                put("p_ride", rideId)
                put("p_to", "cancelled")
            }
        )
    }

    suspend fun acceptRide(rideId: String): RideRow {
        val result = supabase.postgrest.rpc(
            "accept_ride",
            buildJsonObject { put("p_ride", rideId) }
        )
        return try {
            result.decodeAs<RideRow>()
        } catch (_: Exception) {
            getRide(rideId)
        }
    }

    suspend fun transition(rideId: String, to: String) {
        supabase.postgrest.rpc(
            "transition_ride",
            buildJsonObject {
                put("p_ride", rideId)
                put("p_to", to)
            }
        )
    }

    suspend fun updateRiderPosition(lat: Double, lng: Double) {
        supabase.postgrest.rpc(
            "update_rider_position",
            buildJsonObject {
                put("p_lat", lat)
                put("p_lng", lng)
            }
        )
    }
}
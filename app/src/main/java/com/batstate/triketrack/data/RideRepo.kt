package com.batstate.triketrack.data

import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.UUID

/**
 * Default Batangas City / GCH Alangilan anchor pins.
 */
object CampusPins {
    data class Pin(val label: String, val lat: Double, val lng: Double)

    val Narra = Pin("GCH Alangilan", 13.7850, 121.0746)
    val Dorm3 = Pin("BatStateU Alangilan", 13.7842, 121.0742)
    val MainGate = Pin("SM City Batangas", 13.7563, 121.0695)

    fun forLabel(label: String): Pin = when {
        label.contains("Dorm", ignoreCase = true) || label.contains("BatState", ignoreCase = true) -> Dorm3
        label.contains("Gate", ignoreCase = true) || label.contains("SM", ignoreCase = true) -> MainGate
        else -> Narra
    }

    fun labelFor(lat: Double?, lng: Double?): String {
        if (lat == null || lng == null) return "Batangas City"
        return String.format("%.4f, %.4f", lat, lng)
    }
}

@Serializable
data class FareQuote(
    @SerialName("distance_meters") val distanceMeters: Int = 0,
    val base: Int = 15,
    val surcharge: Int = 0,
    @SerialName("platform_fee") val platformFee: Int = 2,
    val total: Int = 15,
    @SerialName("inside_service_area") val insideServiceArea: Boolean = true
)

@Serializable
data class RideRow(
    val id: String,
    @SerialName("passenger_id") val passengerId: String? = null,
    @SerialName("rider_id") val riderId: String? = null,
    val passengers: Int = 1,
    @SerialName("trip_type") val tripType: String? = null,
    @SerialName("heavy_load") val heavyLoad: Boolean = false,
    val status: String = "requested",
    @SerialName("distance_meters") val distanceMeters: Int = 0,
    @SerialName("fare_base") val fareBase: Int? = null,
    val surcharge: Int? = null,
    @SerialName("platform_fee") val platformFee: Int? = null,
    val total: Int? = null,
    @SerialName("pickup_lat") val pickupLat: Double? = null,
    @SerialName("pickup_lng") val pickupLng: Double? = null,
    @SerialName("drop_lat") val dropLat: Double? = null,
    @SerialName("drop_lng") val dropLng: Double? = null,
    @SerialName("rebroadcast_count") val rebroadcastCount: Int = 0,
    @SerialName("day_key") val dayKey: String? = null,
    @SerialName("requested_at") val requestedAt: String? = null,
    @SerialName("accepted_at") val acceptedAt: String? = null,
    @SerialName("arrived_at") val arrivedAt: String? = null,
    @SerialName("picked_up_at") val pickedUpAt: String? = null,
    @SerialName("completed_at") val completedAt: String? = null,
    @SerialName("expires_at") val expiresAt: String? = null
)

@Serializable
data class ParticipantProfile(
    val id: String,
    @SerialName("full_name") val fullName: String,
    val phone: String? = null,
    val role: String? = null
)

@Serializable
data class RiderInfo(
    val id: String,
    val plate: String = "",
    @SerialName("body_no") val bodyNo: String? = null,
    @SerialName("photo_path") val photoPath: String? = null,
    val verified: Boolean = false,
    @SerialName("on_duty") val onDuty: Boolean = false,
    @SerialName("last_lat") val lastLat: Double? = null,
    @SerialName("last_lng") val lastLng: Double? = null,
    @SerialName("last_position_at") val lastPositionAt: String? = null
)

@Serializable
data class EarningsBreakdownItem(
    @SerialName("ride_id") val rideId: String? = null,
    @SerialName("completed_at") val completedAt: String? = null,
    val day: String? = null,
    val trips: Int? = null,
    val passengers: Int = 0,
    @SerialName("heavy_load") val heavyLoad: Boolean? = null,
    @SerialName("heavy_trips") val heavyTrips: Int? = null,
    val total: Int? = null,
    val gross: Int? = null,
    val net: Int? = null
)

@Serializable
data class RiderEarningsSummary(
    val period: String = "today",
    @SerialName("start_date") val startDate: String = "",
    @SerialName("end_date") val endDate: String = "",
    val trips: Int = 0,
    val passengers: Int = 0,
    @SerialName("heavy_trips") val heavyTrips: Int = 0,
    val fares: Int = 0,
    val surcharges: Int = 0,
    @SerialName("platform_fees") val platformFees: Int = 0,
    val gross: Int = 0,
    val net: Int = 0,
    @SerialName("online_seconds") val onlineSeconds: Int = 0,
    @SerialName("avg_per_trip") val avgPerTrip: Int = 0,
    val items: List<EarningsBreakdownItem> = emptyList()
)

object RideRepo {

    const val NO_INTERNET_MESSAGE =
        "No internet connection. Check your Wi-Fi or mobile data and try again."

    /** True when the error is caused by no internet, a dropped connection or a timeout. */
    fun isNetworkError(e: Throwable): Boolean {
        var cur: Throwable? = e
        var depth = 0
        while (cur != null && depth < 8) {
            if (cur is java.net.UnknownHostException ||
                cur is java.net.ConnectException ||
                cur is java.net.SocketTimeoutException ||
                cur is java.net.NoRouteToHostException ||
                cur is java.net.SocketException ||
                cur is javax.net.ssl.SSLException ||
                cur::class.java.simpleName.contains("HttpRequestException") ||
                cur::class.java.simpleName.contains("Timeout")
            ) return true
            val msg = cur.message.orEmpty().lowercase()
            if ("unable to resolve host" in msg || "failed to connect" in msg ||
                "network is unreachable" in msg || "no address associated" in msg ||
                "connection reset" in msg || "connection refused" in msg || "timed out" in msg
            ) return true
            cur = cur.cause
            depth++
        }
        return false
    }

    /**
     * Turns any error into a short, friendly message for the screen.
     * Raw HTTP details (URLs, headers, stack info) are never shown to users.
     */
    fun cleanError(e: Throwable, fallback: String = "Something went wrong. Please try again."): String {
        if (e is kotlinx.coroutines.CancellationException) return fallback
        if (isNetworkError(e)) return NO_INTERNET_MESSAGE

        val raw = e.message.orEmpty()
        val lower = raw.lowercase()
        val status = (e as? io.github.jan.supabase.exceptions.RestException)?.statusCode
        when {
            "invalid login credentials" in lower || "invalid_credentials" in lower ->
                return "Wrong email/mobile number or password."
            "email not confirmed" in lower ->
                return "Please confirm your email first. Check your inbox."
            "user already registered" in lower || "already been registered" in lower ->
                return "An account with this email or mobile number already exists."
            "jwt expired" in lower || "invalid jwt" in lower || "refresh token" in lower ||
                "session not found" in lower || "not signed in" in lower || "hindi naka-login" in lower ->
                return "Your session expired. Please log in again."
            "rate limit" in lower || "too many requests" in lower || status == 429 ->
                return "Too many attempts. Please wait a minute and try again."
            "permission denied" in lower || "row-level security" in lower || "42501" in lower ->
                return "You don't have permission to do that."
            "duplicate key" in lower || "23505" in lower ->
                return "That already exists."
            (status != null && status >= 500) ||
                "internal server error" in lower || "bad gateway" in lower || "service unavailable" in lower ->
                return "TrikeTrack's server is busy right now. Please try again in a moment."
        }

        val firstLine = raw
            .lineSequence()
            .map { it.trim() }
            .firstOrNull {
                it.isNotEmpty() &&
                    !it.startsWith("URL:") &&
                    !it.startsWith("Headers:") &&
                    !it.startsWith("HTTP request to") &&
                    !it.contains("http://") &&
                    !it.contains("https://")
            }
        return firstLine?.take(140) ?: fallback
    }

    suspend fun quoteFare(
        pickupLat: Double,
        pickupLng: Double,
        dropLat: Double,
        dropLng: Double,
        passengers: Int,
        heavyLoad: Boolean,
        tripType: String = "regular"
    ): FareQuote {
        return supabase.postgrest.rpc(
            "quote_fare",
            buildJsonObject {
                put("p_pickup_lng", pickupLng)
                put("p_pickup_lat", pickupLat)
                put("p_drop_lng", dropLng)
                put("p_drop_lat", dropLat)
                put("p_passengers", passengers)
                put("p_trip", tripType)
                put("p_heavy", heavyLoad)
            }
        ).decodeAs<FareQuote>()
    }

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

        val id = result.data.trim().removeSurrounding("\"").removeSurrounding("'")
        return getRide(id)
    }

    suspend fun getRide(rideId: String): RideRow {
        return supabase.from("rides").select {
            filter { eq("id", rideId) }
        }.decodeSingle<RideRow>()
    }

    suspend fun getActiveRiderRide(riderId: String): RideRow? {
        return supabase.from("rides").select {
            filter {
                eq("rider_id", riderId)
                isIn("status", listOf("accepted", "arrived", "picked_up"))
            }
            order("requested_at", Order.DESCENDING)
        }.decodeList<RideRow>().firstOrNull()
    }

    fun observeRide(rideId: String): Flow<RideRow> = flow {
        val channel = supabase.realtime.channel("ride-$rideId-${UUID.randomUUID()}")
        try {
            val updates = channel.postgresChangeFlow<PostgresAction.Update>(schema = "public") {
                table = "rides"
                filter("id", FilterOperator.EQ, rideId)
            }
            channel.subscribe()
            emit(getRide(rideId))
            updates.collect {
                emit(getRide(rideId))
            }
        } finally {
            withContext(NonCancellable) {
                runCatching { supabase.realtime.removeChannel(channel) }
            }
        }
    }

    fun observePendingRequests(radiusMeters: Int = 3000): Flow<List<RideRow>> = flow {
        val channel = supabase.realtime.channel("pending-rides-${UUID.randomUUID()}")
        try {
            val changes = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = "rides"
            }
            channel.subscribe()
            emit(pendingRequestsNearMe(radiusMeters))
            changes.collect {
                emit(pendingRequestsNearMe(radiusMeters))
            }
        } finally {
            withContext(NonCancellable) {
                runCatching { supabase.realtime.removeChannel(channel) }
            }
        }
    }

    suspend fun pendingRequestsNearMe(radiusMeters: Int = 3000): List<RideRow> {
        return supabase.postgrest.rpc(
            "pending_requests_near_me",
            buildJsonObject { put("p_radius_m", radiusMeters) }
        ).decodeList<RideRow>()
    }

    suspend fun acceptRide(rideId: String): RideRow {
        val claimed = supabase.postgrest.rpc(
            "accept_ride",
            buildJsonObject { put("p_ride", rideId) }
        ).decodeAs<Boolean>()

        if (!claimed) {
            error("Request was already taken by another rider or expired.")
        }
        return getRide(rideId)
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

    suspend fun cancelRide(rideId: String) = transition(rideId, "cancelled")

    suspend fun expireRequests() {
        supabase.postgrest.rpc("expire_requests")
    }

    suspend fun goOnDuty(lat: Double, lng: Double) {
        supabase.postgrest.rpc(
            "go_on_duty",
            buildJsonObject {
                put("p_lat", lat)
                put("p_lng", lng)
            }
        )
    }

    suspend fun goOffDuty() {
        supabase.postgrest.rpc("go_off_duty")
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

    suspend fun getProfile(userId: String): ParticipantProfile {
        return supabase.from("profiles").select {
            filter { eq("id", userId) }
        }.decodeSingle<ParticipantProfile>()
    }

    suspend fun getRiderInfo(riderId: String): RiderInfo {
        return supabase.from("riders").select {
            filter { eq("id", riderId) }
        }.decodeSingle<RiderInfo>()
    }

    suspend fun getPassengerHistory(passengerId: String): List<RideRow> {
        return supabase.from("rides").select {
            filter { eq("passenger_id", passengerId) }
            order("requested_at", Order.DESCENDING)
        }.decodeList<RideRow>()
    }

    suspend fun getRiderHistory(riderId: String): List<RideRow> {
        return supabase.from("rides").select {
            filter { eq("rider_id", riderId) }
            order("requested_at", Order.DESCENDING)
        }.decodeList<RideRow>()
    }

    suspend fun getRiderEarningsSummary(
        period: String = "today",
        referenceDate: String? = null
    ): RiderEarningsSummary {
        return supabase.postgrest.rpc(
            "get_rider_earnings_summary",
            buildJsonObject {
                put("p_period", period)
                if (referenceDate != null) {
                    put("p_reference_date", referenceDate)
                } else {
                    put("p_reference_date", JsonNull)
                }
            }
        ).decodeAs<RiderEarningsSummary>()
    }
}
package com.batstate.triketrack.data

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.rpc
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
data class UserSettings(
    @SerialName("user_id") val userId: String = "",
    @SerialName("use_sms_offline") val useSmsOffline: Boolean = true,
    @SerialName("ble_nearby_alert") val bleNearbyAlert: Boolean = false,
    @SerialName("notifications_enabled") val notificationsEnabled: Boolean = true,
    @SerialName("share_live_location") val shareLiveLocation: Boolean = true,
    @SerialName("ble_beacon_enabled") val bleBeaconEnabled: Boolean = true,
    @SerialName("request_sound_alerts") val requestSoundAlerts: Boolean = true
)

@Serializable
data class SavedSpot(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    val label: String,
    @SerialName("address_note") val addressNote: String? = null,
    val lat: Double,
    val lng: Double,
    @SerialName("is_default") val isDefault: Boolean = false
)

@Serializable
data class BeaconLease(
    @SerialName("beacon_token") val beaconToken: String,
    @SerialName("expires_at") val expiresAt: String
)

@Serializable
data class NearbyBeaconRider(
    val plate: String = "",
    @SerialName("body_no") val bodyNo: String? = null,
    val available: Boolean = true
)

object SettingsRepo {

    suspend fun getSettings(): UserSettings {
        val uid = supabase.auth.currentUserOrNull()?.id ?: return UserSettings()
        return runCatching {
            supabase.from("user_settings").select {
                filter { eq("user_id", uid) }
            }.decodeSingle<UserSettings>()
        }.getOrElse {
            UserSettings(userId = uid)
        }
    }

    suspend fun saveSettings(settings: UserSettings): UserSettings {
        val uid = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")
        val payload = settings.copy(userId = uid)
        supabase.from("user_settings").upsert(payload)
        return payload
    }

    suspend fun getSavedSpots(): List<SavedSpot> {
        val uid = supabase.auth.currentUserOrNull()?.id ?: return emptyList()
        return supabase.from("saved_spots").select {
            filter { eq("user_id", uid) }
            order("created_at", Order.DESCENDING)
        }.decodeList<SavedSpot>()
    }

    suspend fun addSavedSpot(
        label: String,
        addressNote: String? = null,
        lat: Double,
        lng: Double,
        isDefault: Boolean = false
    ) {
        val uid = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")
        supabase.from("saved_spots").insert(
            buildJsonObject {
                put("user_id", uid)
                put("label", label.trim())
                if (!addressNote.isNullOrBlank()) put("address_note", addressNote.trim())
                put("lat", lat)
                put("lng", lng)
                put("is_default", isDefault)
            }
        )
    }

    suspend fun deleteSavedSpot(spotId: String) {
        supabase.from("saved_spots").delete {
            filter { eq("id", spotId) }
        }
    }

    suspend fun rotateRiderBeacon(ttlMinutes: Int = 30): BeaconLease {
        return supabase.postgrest.rpc(
            "rotate_rider_beacon",
            buildJsonObject { put("p_ttl_minutes", ttlMinutes) }
        ).decodeAs<BeaconLease>()
    }

    suspend fun clearRiderBeacon() {
        supabase.postgrest.rpc("clear_rider_beacon")
    }

    suspend fun lookupRiderByBeacon(tokenHex: String): NearbyBeaconRider? {
        val raw = supabase.postgrest.rpc(
            "lookup_rider_by_beacon",
            buildJsonObject { put("p_beacon_token", tokenHex) }
        )
        if (raw.data.trim() == "null" || raw.data.isBlank()) return null
        return runCatching { raw.decodeAs<NearbyBeaconRider>() }.getOrNull()
    }
}
package com.batstate.triketrack.data

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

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
}

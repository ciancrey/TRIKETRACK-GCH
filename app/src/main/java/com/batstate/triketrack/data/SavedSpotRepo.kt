package com.batstate.triketrack.data

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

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

object SavedSpotRepo {

    suspend fun getSavedSpots(): List<SavedSpot> {
        val uid = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")
        return supabase.from("saved_spots").select {
            filter { eq("user_id", uid) }
            order("created_at", Order.DESCENDING)
        }.decodeList<SavedSpot>()
            .sortedByDescending { it.isDefault }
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

    suspend fun updateSavedSpot(
        spotId: String,
        label: String,
        addressNote: String?,
        lat: Double,
        lng: Double
    ) {
        val uid = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")
        supabase.from("saved_spots").update(
            buildJsonObject {
                put("label", label.trim())
                if (addressNote.isNullOrBlank()) {
                    put("address_note", JsonNull)
                } else {
                    put("address_note", addressNote.trim())
                }
                put("lat", lat)
                put("lng", lng)
            }
        ) {
            filter {
                eq("id", spotId)
                eq("user_id", uid)
            }
        }
    }

    suspend fun setDefaultSavedSpot(spotId: String) {
        supabase.postgrest.rpc(
            "set_default_saved_spot",
            buildJsonObject { put("p_spot_id", spotId) }
        )
    }

    suspend fun deleteSavedSpot(spotId: String) {
        val uid = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")
        supabase.from("saved_spots").delete {
            filter {
                eq("id", spotId)
                eq("user_id", uid)
            }
        }
    }
}

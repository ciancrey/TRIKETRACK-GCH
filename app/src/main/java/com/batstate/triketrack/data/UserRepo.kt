package com.batstate.triketrack.data

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
private data class ProfileData(
    @SerialName("full_name") val fullName: String,
    val phone: String? = null,
    val role: String,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null
)

@Serializable
private data class RiderData(
    val plate: String? = null,
    @SerialName("body_no") val bodyNo: String? = null,
    val verified: Boolean = false
)

data class MyProfile(
    val fullName: String,
    val phone: String,
    val role: String,
    val plate: String,
    val bodyNo: String,
    val verified: Boolean,
    val since: String,
    val email: String = "",
    val avatarUrl: String? = null
) {
    val firstName: String
        get() = fullName.trim().split(" ").firstOrNull().orEmpty()

    val initials: String
        get() {
            val parts = fullName.trim().split(" ").filter { it.isNotBlank() }
            return when {
                parts.isEmpty() -> "?"
                parts.size == 1 -> parts[0].take(2).uppercase()
                else -> (parts.first().take(1) + parts.last().take(1)).uppercase()
            }
        }
}

object UserRepo {
    suspend fun me(): MyProfile {
        val user = supabase.auth.currentUserOrNull() ?: error("Hindi naka-login")
        val uid = user.id

        val p = supabase.from("profiles").select {
            filter { eq("id", uid) }
        }.decodeSingle<ProfileData>()

        var plate = ""
        var bodyNo = ""
        var verified = false
        if (p.role == "rider") {
            val r = supabase.from("riders").select {
                filter { eq("id", uid) }
            }.decodeSingle<RiderData>()
            plate = r.plate.orEmpty()
            bodyNo = r.bodyNo.orEmpty()
            verified = r.verified
        }

        return MyProfile(
            fullName = p.fullName,
            phone = p.phone.orEmpty(),
            role = p.role,
            plate = plate,
            bodyNo = bodyNo,
            verified = verified,
            since = p.createdAt?.take(7).orEmpty(),
            email = user.email.orEmpty(),
            avatarUrl = p.avatarUrl
        )
    }

    /**
     * Updates only full_name and phone (enforced by column-level GRANT on public.profiles).
     */
    suspend fun updateProfile(fullName: String, phone: String): MyProfile {
        val uid = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")
        val cleanName = fullName.trim()
        if (cleanName.isBlank()) error("Full name cannot be empty.")

        supabase.from("profiles").update({
            set("full_name", cleanName)
            set("phone", phone.trim().ifBlank { null })
        }) {
            filter { eq("id", uid) }
        }
        return me()
    }

    /**
     * Uploads a profile photo (JPEG bytes) to the "avatars" bucket and saves its URL.
     * Returns the refreshed profile.
     */
    suspend fun uploadAvatar(jpegBytes: ByteArray): MyProfile {
        val uid = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")
        val path = "$uid/avatar.jpg"
        val bucket = supabase.storage.from("avatars")
        bucket.upload(path, jpegBytes) { upsert = true }
        // Add a version so phones don't keep showing the old cached photo
        val url = bucket.publicUrl(path) + "?v=" + System.currentTimeMillis()
        supabase.from("profiles").update({ set("avatar_url", url) }) {
            filter { eq("id", uid) }
        }
        return me()
    }

    /** Removes the profile photo and goes back to initials. */
    suspend fun removeAvatar(): MyProfile {
        val uid = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")
        runCatching { supabase.storage.from("avatars").delete("$uid/avatar.jpg") }
        supabase.from("profiles").update({ set<String?>("avatar_url", null) }) {
            filter { eq("id", uid) }
        }
        return me()
    }

    /**
     * Updates a rider's plate number while account verification is still pending.
     */
    suspend fun updatePendingPlate(plate: String): MyProfile {
        val cleanPlate = plate.trim().uppercase()
        if (cleanPlate.isBlank()) error("Plate number cannot be empty.")

        supabase.postgrest.rpc(
            "rider_submit_details",
            buildJsonObject {
                put("p_plate", cleanPlate)
                put("p_photo", JsonNull)
            }
        )
        return me()
    }
}
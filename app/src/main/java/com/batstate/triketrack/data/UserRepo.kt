package com.batstate.triketrack.data

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class ProfileData(
    @SerialName("full_name") val fullName: String,
    val phone: String? = null,
    val role: String,
    @SerialName("created_at") val createdAt: String? = null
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
    val email: String = ""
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
            email = user.email.orEmpty()
        )
    }
}
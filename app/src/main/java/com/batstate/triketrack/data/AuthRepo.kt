package com.batstate.triketrack.data

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
data class ProfileRow(
    val id: String,
    val role: String,
    @SerialName("full_name") val fullName: String
)

object AuthRepo {

    // Passenger: email mismo. Rider: mobile number ang ginagawang email (walang SMS provider pa).
    private fun toEmail(role: String, identifier: String): String {
        val text = identifier.trim()
        if (role != "rider" || text.contains("@")) return text.lowercase()
        var digits = text.filter { it.isDigit() }
        if (digits.startsWith("0")) digits = "63" + digits.drop(1)
        return "$digits@rider.triketrack.app"
    }

    suspend fun signUp(
        role: String, name: String, identifier: String,
        mobile: String, password: String, plate: String
    ) {
        supabase.auth.signUpWith(Email) {
            email = toEmail(role, identifier)
            this.password = password
            data = buildJsonObject {
                put("full_name", name.trim())
                put("role", role)
            }
        }
        val uid = supabase.auth.currentUserOrNull()?.id
            ?: error("Walang session. I-off ang 'Confirm email' sa Supabase.")

        supabase.from("profiles").update({ set("phone", mobile.trim()) }) {
            filter { eq("id", uid) }
        }
        if (role == "rider") {
            supabase.postgrest.rpc("rider_submit_details", buildJsonObject {
                put("p_plate", plate.trim())
                put("p_photo", JsonNull)
            })
        }
    }

    suspend fun signIn(role: String, identifier: String, password: String) {
        supabase.auth.signInWith(Email) {
            email = toEmail(role, identifier)
            this.password = password
        }
        val uid = supabase.auth.currentUserOrNull()?.id ?: error("Login failed")
        val profile = supabase.from("profiles").select {
            filter { eq("id", uid) }
        }.decodeSingle<ProfileRow>()

        if (profile.role != role) {
            supabase.auth.signOut()
            error("Ang account na ito ay ${profile.role}, hindi $role.")
        }
    }

    suspend fun signOut() = supabase.auth.signOut()
}
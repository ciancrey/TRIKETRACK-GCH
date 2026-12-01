package com.batstate.triketrack.data

import io.github.jan.supabase.auth.OtpType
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
    fun toEmail(role: String, identifier: String): String {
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

    /**
     * Waits for the saved Supabase session to load from storage, then returns the signed-in
     * user's role ("passenger" / "rider"), or null when nobody is signed in.
     */
    suspend fun restoreSessionRole(): String? {
        supabase.auth.awaitInitialization()
        val uid = supabase.auth.currentUserOrNull()?.id ?: return null
        return runCatching {
            supabase.from("profiles").select {
                filter { eq("id", uid) }
            }.decodeSingle<ProfileRow>().role
        }.getOrNull()
    }

    /** True when the address is the placeholder email made from a rider's mobile number. */
    fun isPlaceholderRiderEmail(email: String): Boolean =
        email.trim().lowercase().endsWith("@rider.triketrack.app")

    /**
     * Step 1 of password reset: Supabase emails a 6-digit recovery code.
     * The Supabase "Reset Password" email template must include {{ .Token }}.
     */
    suspend fun sendPasswordResetCode(email: String) {
        val clean = email.trim().lowercase()
        if (!clean.contains("@") || isPlaceholderRiderEmail(clean)) {
            error("Enter the email address you used to sign up.")
        }
        supabase.auth.resetPasswordForEmail(clean)
    }

    /** Step 2 of password reset: verify the emailed code, set the new password, then sign out. */
    suspend fun resetPasswordWithCode(email: String, code: String, newPassword: String) {
        if (newPassword.length < 6) error("Password must be at least 6 characters.")
        supabase.auth.verifyEmailOtp(
            type = OtpType.Email.RECOVERY,
            email = email.trim().lowercase(),
            token = code.trim()
        )
        supabase.auth.updateUser { password = newPassword }
        supabase.auth.signOut()
    }
}
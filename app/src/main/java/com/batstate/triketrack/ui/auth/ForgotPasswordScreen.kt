package com.batstate.triketrack.ui.auth

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.batstate.triketrack.data.AuthRepo
import com.batstate.triketrack.data.RideRepo
import com.batstate.triketrack.ui.theme.Tk
import com.batstate.triketrack.ui.theme.Danger
import com.batstate.triketrack.ui.theme.Gold
import com.batstate.triketrack.ui.theme.GoldDeep
import com.batstate.triketrack.ui.theme.GoldSoft
import com.batstate.triketrack.ui.theme.Gray100
import com.batstate.triketrack.ui.theme.Gray500
import com.batstate.triketrack.ui.theme.Gray600
import com.batstate.triketrack.ui.theme.Ink900
import com.batstate.triketrack.ui.theme.Nunito
import com.batstate.triketrack.ui.theme.PaytoneOne
import com.batstate.triketrack.ui.theme.Teal
import com.batstate.triketrack.ui.theme.TealSoft
import com.batstate.triketrack.ui.theme.TrikeIcons
import com.batstate.triketrack.ui.theme.White
import kotlinx.coroutines.launch

private enum class ResetStep { Email, Code, Done }

/**
 * Password reset in two steps:
 * 1. Enter the account email -> Supabase emails a 6-digit recovery code.
 * 2. Enter the code + a new password.
 *
 * Rider accounts made with a mobile number have no real inbox, so they are told to contact support.
 */
@Composable
fun ForgotPasswordScreen(
    role: String,
    onBack: () -> Unit,
    onDone: () -> Unit,
    onOpenHelp: () -> Unit = {}
) {
    val isRider = role == "rider"
    val accent = if (isRider) Gold else Teal
    val accentText = if (isRider) GoldDeep else Teal
    val accentSoft = if (isRider) GoldSoft else TealSoft
    val buttonText = if (isRider) Ink900 else White

    var step by remember { mutableStateOf(ResetStep.Email) }
    var email by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val view = LocalView.current
    val darkUi = Tk.isDark
    DisposableEffect(darkUi) {
        val window = (view.context as Activity).window
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !darkUi
        onDispose { controller.isAppearanceLightStatusBars = false }
    }

    fun sendCode() {
        if (loading) return
        error = null
        info = null
        loading = true
        scope.launch {
            runCatching { AuthRepo.sendPasswordResetCode(email) }
                .onSuccess {
                    step = ResetStep.Code
                    info = "We sent a 6-digit code to ${email.trim()}. Check your inbox and spam folder."
                }
                .onFailure { error = RideRepo.cleanError(it, "Could not send the reset code.") }
            loading = false
        }
    }

    fun resetPassword() {
        if (loading) return
        error = null
        when {
            code.trim().length < 6 -> error = "Enter the 6-digit code from your email."
            newPassword.length < 6 -> error = "Password must be at least 6 characters."
            newPassword != confirmPassword -> error = "Passwords do not match."
            else -> {
                loading = true
                scope.launch {
                    runCatching { AuthRepo.resetPasswordWithCode(email, code, newPassword) }
                        .onSuccess {
                            step = ResetStep.Done
                            info = null
                        }
                        .onFailure {
                            error = RideRepo.cleanError(it, "Invalid or expired code. Request a new one.")
                        }
                    loading = false
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Tk.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 32.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(Tk.soft, CircleShape)
                .clickable { if (step == ResetStep.Code) step = ResetStep.Email else onBack() },
            contentAlignment = Alignment.Center
        ) {
            Icon(TrikeIcons.ChevronLeft, "Back", tint = Tk.ink, modifier = Modifier.size(22.dp))
        }

        Spacer(Modifier.height(24.dp))

        Text(
            text = when (step) {
                ResetStep.Email -> "Forgot password?"
                ResetStep.Code -> "Set a new password"
                ResetStep.Done -> "Password updated"
            },
            color = Tk.ink,
            fontFamily = PaytoneOne,
            fontSize = 28.sp,
            lineHeight = 35.sp
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = when (step) {
                ResetStep.Email -> "Enter the email address of your account and we'll send you a reset code."
                ResetStep.Code -> "Enter the code we emailed you, then choose a new password."
                ResetStep.Done -> "You can now log in with your new password."
            },
            color = Tk.sub,
            fontFamily = Nunito,
            fontSize = 14.sp,
            lineHeight = 21.sp
        )

        if (isRider && step == ResetStep.Email) {
            Spacer(Modifier.height(16.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(accentSoft, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Signed up with a mobile number?", color = Tk.ink, fontFamily = PaytoneOne, fontSize = 14.sp)
                Text(
                    "SMS reset isn't available yet. Contact the TrikeTrack admin to reset your rider password.",
                    color = Tk.sub,
                    fontFamily = Nunito,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
                Text(
                    "Open Help & FAQ",
                    color = accentText,
                    fontFamily = PaytoneOne,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { onOpenHelp() }
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        when (step) {
            ResetStep.Email -> {
                ResetField(
                    label = "Email address",
                    value = email,
                    onValueChange = { email = it },
                    placeholder = "name@gmail.com",
                    leading = TrikeIcons.Mail,
                    accent = accent,
                    keyboardType = KeyboardType.Email
                )
            }
            ResetStep.Code -> {
                ResetField(
                    label = "6-digit code",
                    value = code,
                    onValueChange = { input -> code = input.filter { it.isDigit() }.take(6) },
                    placeholder = "123456",
                    leading = TrikeIcons.Lock,
                    accent = accent,
                    keyboardType = KeyboardType.NumberPassword
                )
                Spacer(Modifier.height(16.dp))
                ResetField(
                    label = "New password",
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    placeholder = "At least 6 characters",
                    leading = TrikeIcons.Lock,
                    accent = accent,
                    keyboardType = KeyboardType.Password,
                    isPassword = true
                )
                Spacer(Modifier.height(16.dp))
                ResetField(
                    label = "Confirm new password",
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    placeholder = "Type it again",
                    leading = TrikeIcons.Lock,
                    accent = accent,
                    keyboardType = KeyboardType.Password,
                    isPassword = true
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Didn't get it? Send a new code",
                    color = accentText,
                    fontFamily = PaytoneOne,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable(enabled = !loading) { sendCode() }
                )
            }
            ResetStep.Done -> Unit
        }

        info?.let {
            Spacer(Modifier.height(16.dp))
            Text(it, color = Tk.sub, fontFamily = Nunito, fontSize = 13.sp, lineHeight = 19.sp)
        }
        error?.let {
            Spacer(Modifier.height(16.dp))
            Text(it, color = Danger, fontFamily = Nunito, fontSize = 13.sp)
        }

        Spacer(Modifier.height(24.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(accent)
                .clickable(enabled = !loading) {
                    when (step) {
                        ResetStep.Email -> sendCode()
                        ResetStep.Code -> resetPassword()
                        ResetStep.Done -> onDone()
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = when {
                    loading -> "Please wait..."
                    step == ResetStep.Email -> "Send reset code"
                    step == ResetStep.Code -> "Update password"
                    else -> "Back to log in"
                },
                color = buttonText,
                fontFamily = PaytoneOne,
                fontSize = 16.sp
            )
        }
    }
}

@Composable
private fun ResetField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leading: ImageVector,
    accent: Color,
    keyboardType: KeyboardType,
    isPassword: Boolean = false
) {
    var focused by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            color = Tk.sub,
            fontFamily = Nunito,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(if (focused) Tk.card else Tk.soft, RoundedCornerShape(16.dp))
                .then(
                    if (focused) Modifier.border(1.5.dp, accent, RoundedCornerShape(16.dp))
                    else Modifier
                )
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = leading,
                contentDescription = null,
                tint = if (focused) accent else Tk.muted,
                modifier = Modifier.size(20.dp)
            )
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(fontFamily = Nunito, fontSize = 14.sp, color = Tk.ink),
                cursorBrush = SolidColor(accent),
                visualTransformation = if (isPassword && !visible) PasswordVisualTransformation()
                else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { focused = it.isFocused },
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) {
                            Text(placeholder, color = Tk.muted, fontFamily = Nunito, fontSize = 14.sp)
                        }
                        inner()
                    }
                }
            )
            if (isPassword) {
                Icon(
                    imageVector = TrikeIcons.Eye,
                    contentDescription = "Show password",
                    tint = if (visible) accent else Tk.ink,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable { visible = !visible }
                )
            }
        }
    }
}

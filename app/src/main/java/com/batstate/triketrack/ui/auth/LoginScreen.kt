package com.batstate.triketrack.ui.auth

import android.app.Activity
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.batstate.triketrack.data.AuthRepo
import com.batstate.triketrack.data.SessionPrefs
import com.batstate.triketrack.ui.theme.Danger
import com.batstate.triketrack.ui.theme.Gold
import com.batstate.triketrack.ui.theme.GoldDeep
import com.batstate.triketrack.ui.theme.GoldSoft
import com.batstate.triketrack.ui.theme.Gray100
import com.batstate.triketrack.ui.theme.Gray200
import com.batstate.triketrack.ui.theme.Gray300
import com.batstate.triketrack.ui.theme.Gray500
import com.batstate.triketrack.ui.theme.Gray600
import com.batstate.triketrack.ui.theme.Ink900
import com.batstate.triketrack.ui.theme.Nunito
import com.batstate.triketrack.ui.theme.PaytoneOne
import com.batstate.triketrack.ui.theme.Teal
import com.batstate.triketrack.ui.theme.TealDeep
import com.batstate.triketrack.ui.theme.TealSoft
import com.batstate.triketrack.ui.theme.TrikeIcons
import com.batstate.triketrack.ui.theme.White
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    role: String,
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onSignUp: () -> Unit,
    onForgotPassword: () -> Unit = {}
) {
    val context = LocalContext.current
    val isRider = role == "rider"
    val accent = if (isRider) Gold else Teal
    val accentText = if (isRider) GoldDeep else Teal
    val accentSoft = if (isRider) GoldSoft else TealSoft
    val accentDeep = if (isRider) GoldDeep else TealDeep

    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var rememberMe by remember { mutableStateOf(true) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    // Dark status bar icons on this light screen
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = (view.context as Activity).window
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = true
        onDispose { controller.isAppearanceLightStatusBars = false }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(White)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 32.dp)
    ) {
        // Top bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(Gray100, CircleShape)
                    .clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(TrikeIcons.ChevronLeft, "Back", tint = Ink900, modifier = Modifier.size(22.dp))
            }
            Image(imageVector = TrikeIcons.LogoMarkOnLight, contentDescription = null)
        }

        Spacer(Modifier.height(24.dp))

        // Role chip
        Row(
            modifier = Modifier
                .height(30.dp)
                .background(accentSoft, RoundedCornerShape(15.dp))
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (isRider) TrikeIcons.Trike else TrikeIcons.Users,
                contentDescription = null,
                tint = accentDeep,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (isRider) "Rider" else "Passenger",
                color = accentDeep,
                fontFamily = Nunito,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp
            )
        }

        Spacer(Modifier.height(12.dp))

        Text(
            text = if (isRider) "Ready to drive?" else "Welcome back!",
            color = Ink900,
            fontFamily = PaytoneOne,
            fontSize = 28.sp,
            lineHeight = 35.sp
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (isRider) "Log in to go on duty and receive pickup requests."
            else "Log in to see tricycles moving near you.",
            color = Gray600,
            fontFamily = Nunito,
            fontSize = 14.sp,
            lineHeight = 21.sp
        )

        Spacer(Modifier.height(28.dp))

        AuthField(
            label = if (isRider) "Mobile number" else "Email address",
            value = identifier,
            onValueChange = { identifier = it },
            placeholder = if (isRider) "+63 917 482 1093" else "name@gmail.com",
            leading = if (isRider) TrikeIcons.Smartphone else TrikeIcons.Mail,
            accent = accent,
            iconAccent = accentText,
            keyboardType = if (isRider) KeyboardType.Phone else KeyboardType.Email
        )
        Spacer(Modifier.height(16.dp))
        AuthField(
            label = "Password",
            value = password,
            onValueChange = { password = it },
            placeholder = "Enter your password",
            leading = TrikeIcons.Lock,
            accent = accent,
            iconAccent = accentText,
            keyboardType = KeyboardType.Password,
            isPassword = true
        )

        Spacer(Modifier.height(16.dp))

        // Remember me + Forgot password
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.clickable { rememberMe = !rememberMe },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (rememberMe) accent else Color.Transparent)
                        .then(
                            if (rememberMe) Modifier
                            else Modifier.border(1.5.dp, Gray300, RoundedCornerShape(6.dp))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (rememberMe) {
                        Icon(
                            TrikeIcons.Check, null,
                            tint = if (isRider) Ink900 else White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = "Remember me",
                    color = Gray600,
                    fontFamily = Nunito,
                    fontSize = 13.sp
                )
            }
            Text(
                text = "Forgot password?",
                color = accentText,
                fontFamily = PaytoneOne,
                fontSize = 13.sp,
                modifier = Modifier.clickable { onForgotPassword() }
            )
        }

        Spacer(Modifier.height(24.dp))

        if (error != null) {
            Text(error!!, color = Danger, fontFamily = Nunito, fontSize = 13.sp)
            Spacer(Modifier.height(10.dp))
        }

        // Primary button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(accent)
                .clickable(enabled = !loading) {
                    if (identifier.isBlank() || password.isBlank()) {
                        error = "Ilagay ang email/mobile number at password."
                    } else {
                        error = null
                        loading = true
                        scope.launch {
                            try {
                                AuthRepo.signIn(role, identifier, password)
                                SessionPrefs.setKeepSignedIn(context, rememberMe)
                                onLogin()
                            } catch (e: Exception) {
                                error = e.message ?: "Login failed"
                            }
                            loading = false
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (loading) "Please wait..." else "Log in",
                color = if (isRider) Ink900 else White,
                fontFamily = PaytoneOne,
                fontSize = 16.sp
            )
        }

        Spacer(Modifier.height(20.dp))

        // Divider
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(Gray200)
            )
            Text("or", color = Gray500, fontFamily = Nunito, fontSize = 12.sp)
            Box(
                Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(Gray200)
            )
        }

        Spacer(Modifier.height(20.dp))

        // Outline button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(28.dp))
                .border(1.5.dp, Gray300, RoundedCornerShape(28.dp))
                .clickable { }
                .padding(horizontal = 28.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
        ) {
            Icon(
                imageVector = if (isRider) TrikeIcons.Sms else TrikeIcons.Smartphone,
                contentDescription = null,
                tint = Ink900,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = if (isRider) "Send me a login code by SMS" else "Use my mobile number",
                color = Ink900,
                fontFamily = PaytoneOne,
                fontSize = 16.sp
            )
        }

        Spacer(Modifier.weight(1f))

        // Info note
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(accentSoft, RoundedCornerShape(18.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (isRider) TrikeIcons.Shield else TrikeIcons.Sms,
                contentDescription = null,
                tint = accentDeep,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = if (isRider) "Your location is shared only while you are on duty."
                else "Weak signal? Your pickup request is sent by SMS automatically.",
                color = accentDeep,
                fontFamily = Nunito,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                lineHeight = 18.85.sp,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(20.dp))

        Text(
            text = buildAnnotatedString {
                append(if (isRider) "New rider? " else "New to TrikeTrack? ")
                withStyle(SpanStyle(fontFamily = PaytoneOne, color = accentText)) {
                    append(if (isRider) "Create an account" else "Sign up")
                }
            },
            color = Gray600,
            fontFamily = Nunito,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onSignUp() }
        )
    }
}

@Composable
private fun AuthField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leading: ImageVector,
    accent: Color,
    iconAccent: Color,
    keyboardType: KeyboardType,
    isPassword: Boolean = false
) {
    var focused by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            color = Gray600,
            fontFamily = Nunito,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 17.4.sp
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(if (focused) White else Gray100, RoundedCornerShape(16.dp))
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
                tint = if (focused) iconAccent else Gray500,
                modifier = Modifier.size(20.dp)
            )
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(fontFamily = Nunito, fontSize = 14.sp, color = Ink900),
                cursorBrush = SolidColor(iconAccent),
                visualTransformation = if (isPassword && !visible) PasswordVisualTransformation()
                else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { focused = it.isFocused },
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                color = Gray500,
                                fontFamily = Nunito,
                                fontSize = 14.sp
                            )
                        }
                        inner()
                    }
                }
            )
            if (isPassword) {
                Icon(
                    imageVector = TrikeIcons.Eye,
                    contentDescription = "Show password",
                    tint = if (visible) iconAccent else Ink900,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable { visible = !visible }
                )
            }
        }
    }
}
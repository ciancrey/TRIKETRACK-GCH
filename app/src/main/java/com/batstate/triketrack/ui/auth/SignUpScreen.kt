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
import com.batstate.triketrack.data.RideRepo
import com.batstate.triketrack.data.AuthRepo
import com.batstate.triketrack.data.SessionPrefs
import com.batstate.triketrack.ui.theme.Danger
import com.batstate.triketrack.ui.theme.Gold
import com.batstate.triketrack.ui.theme.GoldDeep
import com.batstate.triketrack.ui.theme.GoldSoft
import com.batstate.triketrack.ui.theme.Gray100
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
fun SignUpScreen(
    role: String,
    onBack: () -> Unit,
    onCreate: () -> Unit,
    onLogin: () -> Unit,
    onOpenTerms: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {}
) {
    val context = LocalContext.current
    val isRider = role == "rider"
    val accent = if (isRider) Gold else Teal
    val accentText = if (isRider) GoldDeep else Teal
    val accentSoft = if (isRider) GoldSoft else TealSoft
    val accentDeep = if (isRider) GoldDeep else TealDeep

    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var home by remember { mutableStateOf("") }
    var plate by remember { mutableStateOf("") }
    var bodyNo by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var agree by remember { mutableStateOf(isRider) }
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
            .padding(horizontal = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(top = 8.dp)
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

            Spacer(Modifier.height(16.dp))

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
                text = if (isRider) "Become a GCH rider" else "Create your account",
                color = Ink900,
                fontFamily = PaytoneOne,
                fontSize = 28.sp,
                lineHeight = 35.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (isRider)
                    "Passengers see your name and plate number when you accept their ride."
                else "For anyone living in Golden Country Homes.",
                color = Gray600,
                fontFamily = Nunito,
                fontSize = 14.sp,
                lineHeight = 21.sp
            )

            Spacer(Modifier.height(20.dp))

            // Form
            SignUpField(
                label = "Full name",
                value = name,
                onValueChange = { name = it },
                placeholder = if (isRider) "Ben Mercado" else "Andrea Reyes",
                leading = TrikeIcons.User,
                accent = accent,
                iconAccent = accentText,
                keyboardType = KeyboardType.Text
            )
            Spacer(Modifier.height(12.dp))

            if (!isRider) {
                SignUpField(
                    label = "Email address",
                    value = email,
                    onValueChange = { email = it },
                    placeholder = "name@gmail.com",
                    leading = TrikeIcons.Mail,
                    accent = accent,
                    iconAccent = accentText,
                    keyboardType = KeyboardType.Email
                )
                Spacer(Modifier.height(12.dp))
            }

            SignUpField(
                label = if (isRider) "Mobile number" else "Mobile number (used for SMS when offline)",
                value = mobile,
                onValueChange = { mobile = it },
                placeholder = if (isRider) "+63 917 482 1093" else "+63 905 318 7742",
                leading = TrikeIcons.Smartphone,
                accent = accent,
                iconAccent = accentText,
                keyboardType = KeyboardType.Phone
            )
            Spacer(Modifier.height(12.dp))

            if (isRider) {
                SignUpField(
                    label = "Plate number",
                    value = plate,
                    onValueChange = { plate = it },
                    placeholder = "4821 KX",
                    leading = TrikeIcons.Plate,
                    accent = accent,
                    iconAccent = accentText,
                    keyboardType = KeyboardType.Text
                )
                Spacer(Modifier.height(12.dp))
                SignUpField(
                    label = "Tricycle body number",
                    value = bodyNo,
                    onValueChange = { bodyNo = it },
                    placeholder = "GCH-07",
                    leading = TrikeIcons.Trike,
                    accent = accent,
                    iconAccent = accentText,
                    keyboardType = KeyboardType.Text
                )
                Spacer(Modifier.height(12.dp))
            } else {
                SignUpField(
                    label = "Home street or dorm",
                    value = home,
                    onValueChange = { home = it },
                    placeholder = "Narra St. · Dorm 3",
                    leading = TrikeIcons.Pin,
                    accent = accent,
                    iconAccent = accentText,
                    keyboardType = KeyboardType.Text,
                    trailing = TrikeIcons.ChevronDown
                )
                Spacer(Modifier.height(12.dp))
            }

            SignUpField(
                label = "Password",
                value = password,
                onValueChange = { password = it },
                placeholder = "Create a password",
                leading = TrikeIcons.Lock,
                accent = accent,
                iconAccent = accentText,
                keyboardType = KeyboardType.Password,
                isPassword = true
            )

            Spacer(Modifier.height(16.dp))

            // Agreement
            Row(
                modifier = Modifier.clickable { agree = !agree },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (agree) accent else Color.Transparent)
                        .then(
                            if (agree) Modifier
                            else Modifier.border(1.5.dp, Gray300, RoundedCornerShape(6.dp))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (agree) {
                        Icon(
                            TrikeIcons.Check, null,
                            tint = if (isRider) Ink900 else White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = if (isRider) "Share my location while on duty"
                    else "I agree to the Terms & Conditions and Privacy & Security",
                    color = Gray600,
                    fontFamily = Nunito,
                    fontSize = 13.sp
                )
            }

            Spacer(Modifier.height(10.dp))

            // Links to the legal pages
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Read:", color = Gray500, fontFamily = Nunito, fontSize = 12.sp)
                Text(
                    text = "Terms & Conditions",
                    color = accentText,
                    fontFamily = PaytoneOne,
                    fontSize = 12.sp,
                    modifier = Modifier.clickable { onOpenTerms() }
                )
                Text("·", color = Gray500, fontFamily = Nunito, fontSize = 12.sp)
                Text(
                    text = "Privacy & Security",
                    color = accentText,
                    fontFamily = PaytoneOne,
                    fontSize = 12.sp,
                    modifier = Modifier.clickable { onOpenPrivacy() }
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
                        val missing = name.isBlank() || password.length < 6 ||
                                (if (isRider) mobile.isBlank() || plate.isBlank() else email.isBlank())
                        if (missing) {
                            error = "Punan lahat ng field. Ang password ay at least 6 characters."
                        } else if (!isRider && !agree) {
                            error = "Please agree to the Terms & Conditions and Privacy & Security."
                        } else {
                            error = null
                            loading = true
                            scope.launch {
                                try {
                                    AuthRepo.signUp(
                                        role = role, name = name,
                                        identifier = if (isRider) mobile else email,
                                        mobile = mobile, password = password, plate = plate
                                    )
                                    SessionPrefs.setKeepSignedIn(context, true)
                                    onCreate()
                                } catch (e: Exception) {
                                    error = RideRepo.cleanError(e, "Sign up failed. Please try again.")
                                }
                                loading = false
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (loading) "Please wait..."
                    else if (isRider) "Create rider account" else "Create account",
                    color = if (isRider) Ink900 else White,
                    fontFamily = PaytoneOne,
                    fontSize = 16.sp
                )
            }

            Spacer(Modifier.height(24.dp))
        }

        // Footer
        Text(
            text = buildAnnotatedString {
                append(if (isRider) "Already a rider? " else "Already have an account? ")
                withStyle(SpanStyle(fontFamily = PaytoneOne, color = accentText)) {
                    append("Log in")
                }
            },
            color = Gray600,
            fontFamily = Nunito,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onLogin() }
                .padding(top = 8.dp, bottom = 32.dp)
        )
    }
}

@Composable
private fun SignUpField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leading: ImageVector,
    accent: Color,
    iconAccent: Color,
    keyboardType: KeyboardType,
    isPassword: Boolean = false,
    trailing: ImageVector? = null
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
            } else if (trailing != null) {
                Icon(
                    imageVector = trailing,
                    contentDescription = null,
                    tint = Gray500,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
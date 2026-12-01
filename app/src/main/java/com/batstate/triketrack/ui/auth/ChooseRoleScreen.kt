package com.batstate.triketrack.ui.auth

import android.app.Activity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.batstate.triketrack.ui.components.SlideToConfirm
import com.batstate.triketrack.ui.components.ThemeToggle
import com.batstate.triketrack.ui.theme.DarkLine
import com.batstate.triketrack.ui.theme.DarkSubText
import com.batstate.triketrack.ui.theme.DarkSurface
import com.batstate.triketrack.ui.theme.Gold
import com.batstate.triketrack.ui.theme.GoldDeep
import com.batstate.triketrack.ui.theme.Gray300
import com.batstate.triketrack.ui.theme.Gray500
import com.batstate.triketrack.ui.theme.Gray600
import com.batstate.triketrack.ui.theme.Ink900
import com.batstate.triketrack.ui.theme.LocalThemeController
import com.batstate.triketrack.ui.theme.Nunito
import com.batstate.triketrack.ui.theme.PaytoneOne
import com.batstate.triketrack.ui.theme.Teal
import com.batstate.triketrack.ui.theme.TealDeep
import com.batstate.triketrack.ui.theme.TealNight
import com.batstate.triketrack.ui.theme.TealSoft
import com.batstate.triketrack.ui.theme.White

@Composable
fun ChooseRoleScreen(onContinue: (String) -> Unit) {
    var role by remember { mutableStateOf("passenger") }
    val isPassenger = role == "passenger"
    val dark = LocalThemeController.current.isDark

    val bg = if (dark) Ink900 else White
    val ink = if (dark) White else Ink900
    val sub = if (dark) DarkSubText else Gray600
    val eyebrow = if (dark) DarkSubText else Gray500
    val circleBg = if (dark) DarkSurface else White
    val glow = if (dark) TealNight else TealSoft
    val smallIcon = if (dark) DarkSubText else Gray600
    val dotOff = if (dark) DarkLine else Gray300
    val accentText = if (dark) Gold else GoldDeep
    val bigIcon = if (dark) Gold else Teal

    val view = LocalView.current
    DisposableEffect(dark) {
        val window = (view.context as Activity).window
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !dark
        onDispose { controller.isAppearanceLightStatusBars = false }
    }

    val dot1 by animateDpAsState(if (isPassenger) 22.dp else 6.dp, tween(300), label = "dot1")
    val dot2 by animateDpAsState(if (isPassenger) 6.dp else 22.dp, tween(300), label = "dot2")

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
    ) {
        val w = maxWidth
        val h = maxHeight

        Canvas(Modifier.fillMaxSize()) {
            val u = size.width / 412f
            val sy = size.height / 917f
            val center = Offset(206f * u, 470f * sy)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glow, glow.copy(alpha = 0f)),
                    center = center,
                    radius = 260f * u
                ),
                radius = 260f * u,
                center = center
            )
            drawCircle(color = bg, radius = 120f * u, center = center)
            drawOval(
                color = bg,
                topLeft = Offset(-284f * u, 618f * sy),
                size = Size(980f * u, 640f * sy)
            )
        }

        ThemeToggle(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 8.dp, end = 20.dp)
        )

        Column(
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 28.dp, top = 48.dp)
        ) {
            Text(
                text = "PARA PO! NO MORE LONG WAITS",
                color = eyebrow,
                fontFamily = Nunito,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                letterSpacing = 0.88.sp
            )
            Spacer(Modifier.height(9.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = ink)) { append("How will you ride\n") }
                    withStyle(SpanStyle(color = Teal)) { append("today?") }
                },
                fontFamily = PaytoneOne,
                fontSize = 30.sp,
                lineHeight = 36.6.sp
            )
        }

        AnimatedContent(
            targetState = isPassenger,
            transitionSpec = {
                (fadeIn(tween(300)) + scaleIn(tween(300), initialScale = 0.8f)) togetherWith
                        (fadeOut(tween(200)) + scaleOut(tween(200), targetScale = 0.8f))
            },
            modifier = Modifier.offset(
                x = if (isPassenger) w * (330f / 412f) else w * (6f / 412f),
                y = h * (432f / 917f)
            ),
            label = "otherOption"
        ) { passengerSelected ->
            if (passengerSelected) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .shadow(
                            8.dp, CircleShape,
                            ambientColor = Ink900.copy(alpha = 0.12f),
                            spotColor = Ink900.copy(alpha = 0.12f)
                        )
                        .background(circleBg, CircleShape)
                        .clickable { role = "rider" },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.TwoWheeler, null, tint = smallIcon, modifier = Modifier.size(34.dp))
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .shadow(
                            8.dp, CircleShape,
                            ambientColor = Ink900.copy(alpha = 0.12f),
                            spotColor = Ink900.copy(alpha = 0.12f)
                        )
                        .background(circleBg, CircleShape)
                        .clickable { role = "passenger" },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.People, null, tint = smallIcon, modifier = Modifier.size(34.dp))
                }
            }
        }

        Box(
            modifier = Modifier
                .offset(x = w * (120f / 412f), y = h * (384f / 917f))
                .size(172.dp)
                .shadow(
                    20.dp, CircleShape,
                    ambientColor = Ink900.copy(alpha = 0.28f),
                    spotColor = Ink900.copy(alpha = 0.28f)
                )
                .background(circleBg, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Crossfade(targetState = isPassenger, animationSpec = tween(300), label = "bigIcon") { p ->
                Icon(
                    imageVector = if (p) Icons.Outlined.People else Icons.Outlined.TwoWheeler,
                    contentDescription = null,
                    tint = bigIcon,
                    modifier = Modifier.size(64.dp)
                )
            }
        }
        Box(
            modifier = Modifier
                .offset(x = w * (250f / 412f), y = h * (388f / 917f))
                .size(28.dp)
                .background(Gold, CircleShape)
                .border(3.dp, bg, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Check, null, tint = Ink900, modifier = Modifier.size(14.dp))
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 28.dp)
                .navigationBarsPadding()
                .padding(bottom = 29.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Crossfade(targetState = isPassenger, animationSpec = tween(250), label = "roleText") { p ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (p) "Passenger" else "Rider",
                        color = ink,
                        fontFamily = PaytoneOne,
                        fontSize = 24.sp,
                        lineHeight = 31.2.sp
                    )
                    Spacer(Modifier.height(7.dp))
                    Text(
                        text = if (p)
                            "Find a tricycle near your street or dorm and request a pickup in seconds."
                        else
                            "Go on duty, share your live location and accept pickup requests from passengers.",
                        color = sub,
                        fontFamily = Nunito,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 300.dp)
                    )
                }
            }
            Spacer(Modifier.height(28.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    Modifier
                        .width(dot1)
                        .height(6.dp)
                        .background(if (isPassenger) Teal else dotOff, RoundedCornerShape(3.dp))
                )
                Box(
                    Modifier
                        .width(dot2)
                        .height(6.dp)
                        .background(if (isPassenger) dotOff else Teal, RoundedCornerShape(3.dp))
                )
            }
            Spacer(Modifier.height(24.dp))

            SlideToConfirm(
                text = if (isPassenger) "Continue as Passenger" else "Continue as Rider",
                onConfirmed = { onContinue(role) },
                modifier = Modifier.fillMaxWidth(),
                trackColor = Teal,
                knobColor = TealDeep,
                iconTint = White,
                textColor = White
            )
            Spacer(Modifier.height(18.dp))

            Text(
                text = if (isPassenger) "I drive a tricycle  →" else "I need a ride  →",
                color = accentText,
                fontFamily = PaytoneOne,
                fontSize = 14.sp,
                modifier = Modifier.clickable { role = if (isPassenger) "rider" else "passenger" }
            )
        }
    }
}
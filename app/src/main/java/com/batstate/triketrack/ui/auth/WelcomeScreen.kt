package com.batstate.triketrack.ui.auth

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.batstate.triketrack.ui.theme.Gold
import com.batstate.triketrack.ui.theme.Ink900
import com.batstate.triketrack.ui.theme.Nunito
import com.batstate.triketrack.ui.theme.PaytoneOne
import com.batstate.triketrack.ui.theme.Teal
import com.batstate.triketrack.ui.theme.TealNight
import com.batstate.triketrack.ui.theme.White

@Composable
fun WelcomeScreen(onGetStarted: () -> Unit, onHaveAccount: () -> Unit) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(TealNight)
    ) {
        val w = maxWidth
        val h = maxHeight

        // Map texture + route
        Canvas(Modifier.fillMaxSize()) {
            val u = size.width / 412f
            val sy = size.height / 917f

            rotate(degrees = 16f, pivot = Offset(size.width * 0.5f, size.height * 0.45f)) {
                val bw = 96f * u
                val bh = 72f * u
                val gap = 20f * u
                for (i in -4..8) {
                    for (j in -6..16) {
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.05f),
                            topLeft = Offset(i * (bw + gap) - 60f * u, j * (bh + gap) - 40f * u),
                            size = Size(bw, bh),
                            cornerRadius = CornerRadius(10f * u, 10f * u)
                        )
                    }
                }
            }

            val route = Path().apply {
                moveTo(70f * u, 520f * sy)
                cubicTo(140f * u, 455f * sy, 215f * u, 430f * sy, 265f * u, 370f * sy)
                cubicTo(315f * u, 310f * sy, 340f * u, 250f * sy, 352f * u, 176f * sy)
            }
            drawPath(
                path = route,
                color = Gold.copy(alpha = 0.25f),
                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
            )
            drawPath(
                path = route,
                color = Gold,
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // "You" marker
        Box(
            modifier = Modifier
                .offset(x = w * (48f / 412f), y = h * (498f / 917f))
                .size(44.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(TealNight, CircleShape)
                    .border(3.dp, White.copy(alpha = 0.7f), CircleShape)
            )
        }

        // Available tricycle
        TrikeMarker(
            fill = Teal,
            ring = White,
            icon = White,
            modifier = Modifier
                .offset(x = w * (96f / 412f), y = h * (250f / 917f))
                .alpha(0.85f)
        )

        // Full tricycle
        TrikeMarker(
            fill = Gold.copy(alpha = 0.45f),
            ring = White.copy(alpha = 0.6f),
            icon = Ink900,
            modifier = Modifier
                .offset(x = w * (250f / 412f), y = h * (520f / 917f))
                .alpha(0.85f)
        )

        // Rider (me) with halo
        Box(
            modifier = Modifier
                .offset(x = w * (316f / 412f), y = h * (140f / 917f))
                .size(72.dp)
                .background(Gold.copy(alpha = 0.22f), CircleShape)
        )
        TrikeMarker(
            fill = Ink900,
            ring = White,
            icon = Gold,
            modifier = Modifier.offset(x = w * (330f / 412f), y = h * (154f / 917f))
        )

        // Fade overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to TealNight.copy(alpha = 0f),
                            0.5f to TealNight.copy(alpha = 0.2f),
                            0.68f to TealNight.copy(alpha = 0.94f),
                            1f to TealNight
                        )
                    )
                )
        )

        // Bottom content
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 28.dp)
                .navigationBarsPadding()
                .padding(bottom = 21.dp)
        ) {
            Row(
                modifier = Modifier
                    .height(30.dp)
                    .background(White.copy(alpha = 0.12f), RoundedCornerShape(15.dp))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = Gold,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Live in Golden Country Homes",
                    color = White,
                    fontFamily = Nunito,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp
                )
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = White)) { append("Welcome to\n") }
                    withStyle(SpanStyle(color = Gold)) { append("TrikeTrack!") }
                },
                fontFamily = PaytoneOne,
                fontSize = 40.sp,
                lineHeight = 44.8.sp
            )

            Spacer(Modifier.height(16.dp))

            Text(
                text = "See tricycles moving around GCH in real time and request a pickup right from your street. No more long waits.",
                color = White,
                fontFamily = Nunito,
                fontSize = 14.sp,
                lineHeight = 21.7.sp,
                modifier = Modifier.widthIn(max = 340.dp)
            )

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "I have an account",
                    color = White,
                    fontFamily = Nunito,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    modifier = Modifier.clickable { onHaveAccount() }
                )
                Row(
                    modifier = Modifier
                        .height(60.dp)
                        .clip(RoundedCornerShape(30.dp))
                        .background(Gold)
                        .clickable { onGetStarted() }
                        .padding(start = 6.dp, end = 28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(Ink900, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = Gold,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = "Get started",
                        color = Ink900,
                        fontFamily = PaytoneOne,
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun TrikeMarker(fill: Color, ring: Color, icon: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(44.dp)
            .background(fill, CircleShape)
            .border(2.dp, ring, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.TwoWheeler,
            contentDescription = null,
            tint = icon,
            modifier = Modifier.size(22.dp)
        )
    }
}
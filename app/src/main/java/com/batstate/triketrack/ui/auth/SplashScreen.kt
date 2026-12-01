package com.batstate.triketrack.ui.auth

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.batstate.triketrack.R
import com.batstate.triketrack.data.AuthRepo
import com.batstate.triketrack.data.SessionPrefs
import com.batstate.triketrack.ui.theme.Gold
import com.batstate.triketrack.ui.theme.Gray500
import com.batstate.triketrack.ui.theme.Ink800
import com.batstate.triketrack.ui.theme.Nunito
import com.batstate.triketrack.ui.theme.PaytoneOne
import com.batstate.triketrack.ui.theme.White
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: (signedInRole: String?) -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        val started = System.currentTimeMillis()
        // Restore a saved login so the app opens straight to the user's home screen.
        val role = runCatching {
            val savedRole = AuthRepo.restoreSessionRole()
            if (savedRole != null && !SessionPrefs.keepSignedIn(context)) {
                // User unticked "Remember me" last time: end the old session.
                runCatching { AuthRepo.signOut() }
                null
            } else {
                savedRole
            }
        }.getOrNull()
        val elapsed = System.currentTimeMillis() - started
        if (elapsed < 1500) delay(1500 - elapsed)
        onFinished(role)
    }

    val transition = rememberInfiniteTransition(label = "spinner")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "angle"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink800),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(297f))

        // Logo lockup
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.logo_mark_on_dark),
                contentDescription = null,
                modifier = Modifier.size(width = 154.dp, height = 110.dp)
            )
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = White)) { append("Trike") }
                    withStyle(SpanStyle(color = Gold)) { append("Track") }
                },
                fontFamily = PaytoneOne,
                fontSize = 34.sp,
                letterSpacing = (-0.34).sp
            )
            Text(
                text = "GOLDEN COUNTRY HOMES",
                color = Gray500,
                fontFamily = Nunito,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                letterSpacing = 2.64.sp
            )
        }

        Spacer(Modifier.weight(287f))

        Image(
            painter = painterResource(R.drawable.spinner),
            contentDescription = null,
            modifier = Modifier
                .size(44.dp)
                .rotate(angle)
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = "Finding tricycles near you…",
            color = Gray500,
            fontFamily = Nunito,
            fontSize = 12.sp
        )
        Spacer(
            Modifier
                .navigationBarsPadding()
                .height(53.dp)
        )
    }
}
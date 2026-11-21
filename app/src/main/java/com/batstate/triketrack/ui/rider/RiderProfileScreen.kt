package com.batstate.triketrack.ui.rider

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.batstate.triketrack.data.AuthRepo
import com.batstate.triketrack.data.MyProfile
import com.batstate.triketrack.data.UserRepo
import com.batstate.triketrack.ui.components.ConnectionBubble
import com.batstate.triketrack.ui.components.NavIsland
import com.batstate.triketrack.ui.components.NavTab
import com.batstate.triketrack.ui.components.PlateTag
import com.batstate.triketrack.ui.theme.Danger
import com.batstate.triketrack.ui.theme.Gold
import com.batstate.triketrack.ui.theme.GoldDeep
import com.batstate.triketrack.ui.theme.GoldSoft
import com.batstate.triketrack.ui.theme.Gray100
import com.batstate.triketrack.ui.theme.Gray200
import com.batstate.triketrack.ui.theme.Gray300
import com.batstate.triketrack.ui.theme.Gray500
import com.batstate.triketrack.ui.theme.Ink900
import com.batstate.triketrack.ui.theme.Nunito
import com.batstate.triketrack.ui.theme.PaytoneOne
import com.batstate.triketrack.ui.theme.Teal
import com.batstate.triketrack.ui.theme.TrikeIcons
import com.batstate.triketrack.ui.theme.White
import kotlinx.coroutines.launch

private fun monthLabel(since: String): String {
    // since = "2026-11"
    val parts = since.split("-")
    if (parts.size < 2) return "-"
    val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    val m = parts[1].toIntOrNull() ?: return "-"
    return "${months.getOrElse(m - 1) { "" }} ${parts[0]}"
}

@Composable
fun RiderProfileScreen(
    onNavigate: (NavTab) -> Unit = {},
    onEarnings: () -> Unit = {},
    onLogout: () -> Unit = {}
) {
    // Dark status bar icons sa light screen na ito
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = (view.context as Activity).window
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = true
        onDispose { controller.isAppearanceLightStatusBars = false }
    }

    var shareLocation by remember { mutableStateOf(true) }
    var beacon by remember { mutableStateOf(false) }
    var soundAlerts by remember { mutableStateOf(true) }

    var me by remember { mutableStateOf<MyProfile?>(null) }
    LaunchedEffect(Unit) {
        me = try { UserRepo.me() } catch (e: Exception) { null }
    }
    val scope = rememberCoroutineScope()

    val fullName = me?.fullName ?: ""
    val phone = me?.phone ?: ""
    val plate = me?.plate ?: ""
    val bodyNo = me?.bodyNo?.ifBlank { "Pending" } ?: "-"
    val verified = me?.verified ?: false

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 150.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Profile", color = Ink900, fontFamily = PaytoneOne, fontSize = 28.sp)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(Gray100, CircleShape)
                        .clickable { },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(TrikeIcons.Edit, "Edit profile", tint = Ink900, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(Modifier.height(20.dp))

            // Profile card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Ink900, RoundedCornerShape(28.dp))
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(GoldSoft, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(me?.initials ?: "", color = GoldDeep, fontFamily = PaytoneOne, fontSize = 22.sp)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(fullName, color = White, fontFamily = PaytoneOne, fontSize = 20.sp)
                        Text(
                            phone,
                            color = Gray300,
                            fontFamily = Nunito,
                            fontSize = 13.sp
                        )
                        Row(
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .height(30.dp)
                                .background(GoldSoft, RoundedCornerShape(15.dp))
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(TrikeIcons.Trike, null, tint = GoldDeep, modifier = Modifier.size(14.dp))
                            Text(
                                if (verified) "Verified rider" else "Pending verification",
                                color = GoldDeep,
                                fontFamily = Nunito,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProfileTile("0", "Trips", Gold, Modifier.weight(1f))
                    ProfileTile(bodyNo, "Body no.", White, Modifier.weight(1f))
                    ProfileTile(monthLabel(me?.since ?: ""), "Rider since", White, Modifier.weight(1f))
                }
            }

            Spacer(Modifier.height(20.dp))

            // My tricycle
            val cardShape = RoundedCornerShape(24.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(White, cardShape)
                    .border(1.dp, Gray200, cardShape)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("My tricycle", color = Ink900, fontFamily = PaytoneOne, fontSize = 16.sp)
                    Text(
                        "Edit",
                        color = GoldDeep,
                        fontFamily = PaytoneOne,
                        fontSize = 13.sp,
                        modifier = Modifier.clickable { }
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .background(GoldSoft, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(TrikeIcons.Trike, null, tint = GoldDeep, modifier = Modifier.size(28.dp))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        PlateTag(plate.ifBlank { "-" })
                        Text(
                            if (verified) "Body no. $bodyNo · shown to passengers"
                            else "Waiting for admin verification",
                            color = Gray500,
                            fontFamily = Nunito,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // ACCOUNT
            RiderSectionLabel("ACCOUNT")
            RiderMenuCard {
                RiderNavRow(TrikeIcons.User, "Personal info")
                RiderNavRow(TrikeIcons.Smartphone, "Mobile number", value = phone)
                RiderNavRow(
                    TrikeIcons.Peso, "Earnings",
                    onClick = onEarnings
                )
            }

            // WHILE ON DUTY
            RiderSectionLabel("WHILE ON DUTY")
            RiderMenuCard {
                RiderToggleRow(TrikeIcons.Navigation, "Share live location", shareLocation) { shareLocation = it }
                RiderToggleRow(TrikeIcons.Bluetooth, "Nearby alert beacon (Bluetooth)", beacon) { beacon = it }
                RiderToggleRow(TrikeIcons.Bell, "Request sound alerts", soundAlerts) { soundAlerts = it }
            }

            // SUPPORT
            RiderSectionLabel("SUPPORT")
            RiderMenuCard {
                RiderNavRow(TrikeIcons.Help, "Help & FAQ")
                RiderNavRow(TrikeIcons.Shield, "Privacy & safety")
            }

            Spacer(Modifier.height(24.dp))

            // Log out
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .border(1.5.dp, Gray300, RoundedCornerShape(28.dp))
                    .clickable {
                        scope.launch {
                            try { AuthRepo.signOut() } catch (e: Exception) { }
                            onLogout()
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
            ) {
                Icon(TrikeIcons.Logout, null, tint = Danger, modifier = Modifier.size(20.dp))
                Text("Log out", color = Danger, fontFamily = PaytoneOne, fontSize = 16.sp)
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "TrikeTrack GCH · prototype v1.0",
                color = Gray500,
                fontFamily = Nunito,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Nav island + connection bubble
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NavIsland(active = NavTab.Profile, onSelect = onNavigate)
            ConnectionBubble()
        }
    }
}

@Composable
private fun ProfileTile(value: String, label: String, valueColor: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Text(value, color = valueColor, fontFamily = PaytoneOne, fontSize = 18.sp)
        Text(label, color = Gray300, fontFamily = Nunito, fontSize = 12.sp)
    }
}

@Composable
private fun RiderSectionLabel(text: String) {
    Spacer(Modifier.height(24.dp))
    Text(
        text = text,
        color = Gray500,
        fontFamily = Nunito,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        letterSpacing = 1.2.sp
    )
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun RiderMenuCard(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(White, shape)
            .border(1.dp, Gray200, shape)
            .padding(vertical = 4.dp)
    ) {
        content()
    }
}

@Composable
private fun RiderRowIcon(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .background(Gray100, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = Ink900, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun RiderNavRow(
    icon: ImageVector,
    label: String,
    value: String? = null,
    onClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        RiderRowIcon(icon)
        Text(
            text = label,
            color = Ink900,
            fontFamily = Nunito,
            fontSize = 15.sp,
            modifier = Modifier.weight(1f)
        )
        if (value != null) {
            Text(value, color = Gray500, fontFamily = Nunito, fontSize = 14.sp)
        }
        Icon(TrikeIcons.ChevronRight, null, tint = Gray500, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun RiderToggleRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        RiderRowIcon(icon)
        Text(
            text = label,
            color = Ink900,
            fontFamily = Nunito,
            fontSize = 15.sp,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .size(width = 48.dp, height = 28.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (checked) Teal else Gray300)
                .padding(3.dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Box(
                Modifier
                    .size(22.dp)
                    .background(White, CircleShape)
            )
        }
    }
}
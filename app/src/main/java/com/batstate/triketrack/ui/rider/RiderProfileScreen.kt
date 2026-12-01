package com.batstate.triketrack.ui.rider

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.batstate.triketrack.data.AuthRepo
import com.batstate.triketrack.data.MyProfile
import com.batstate.triketrack.data.RideRepo
import com.batstate.triketrack.data.SettingsRepo
import com.batstate.triketrack.data.UserRepo
import com.batstate.triketrack.data.UserSettings
import com.batstate.triketrack.data.supabase
import com.batstate.triketrack.ui.components.DarkModeRow
import com.batstate.triketrack.ui.components.trikeFieldColors
import com.batstate.triketrack.ui.components.ConnectionBubble
import com.batstate.triketrack.ui.components.NavIsland
import com.batstate.triketrack.ui.components.EditableAvatar
import com.batstate.triketrack.ui.components.NavTab
import com.batstate.triketrack.ui.components.SlideSwitch
import com.batstate.triketrack.ui.components.PlateTag
import com.batstate.triketrack.ui.theme.Tk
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
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch

private fun monthLabel(since: String): String {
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
    onLogout: () -> Unit = {},
    onOpenHelp: () -> Unit = {},
    onOpenPrivacySafety: () -> Unit = {},
    onOpenTerms: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val darkUi = Tk.isDark
    DisposableEffect(darkUi) {
        val window = (view.context as Activity).window
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !darkUi
        onDispose { controller.isAppearanceLightStatusBars = false }
    }

    var me by remember { mutableStateOf<MyProfile?>(null) }
    var tripCount by remember { mutableStateOf(0) }
    var settings by remember { mutableStateOf(UserSettings()) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    // Dialog states
    var showEditProfile by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf("") }
    var editPhone by remember { mutableStateOf("") }
    var savingProfile by remember { mutableStateOf(false) }

    var showEditPlate by remember { mutableStateOf(false) }
    var editPlate by remember { mutableStateOf("") }
    var savingPlate by remember { mutableStateOf(false) }

    fun openEditProfile() {
        editName = me?.fullName.orEmpty()
        editPhone = me?.phone.orEmpty()
        showEditProfile = true
    }

    fun persistSettings(updated: UserSettings) {
        settings = updated
        scope.launch {
            runCatching { SettingsRepo.saveSettings(updated) }
                .onFailure { statusMessage = RideRepo.cleanError(it, "Could not save setting.") }
        }
    }

    LaunchedEffect(Unit) {
        me = runCatching { UserRepo.me() }.getOrNull()
        val uid = supabase.auth.currentUserOrNull()?.id
        if (uid != null) {
            tripCount = runCatching {
                RideRepo.getRiderHistory(uid).count { it.status == "completed" }
            }.getOrDefault(0)
        }
        settings = runCatching { SettingsRepo.getSettings() }.getOrElse { UserSettings() }
    }

    val fullName = me?.fullName ?: ""
    val phone = me?.phone ?: ""
    val plate = me?.plate ?: ""
    val bodyNo = me?.bodyNo?.ifBlank { "Pending" } ?: "-"
    val verified = me?.verified ?: false

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Tk.bg)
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
                Text("Profile", color = Tk.ink, fontFamily = PaytoneOne, fontSize = 28.sp)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Tk.soft)
                        .clickable { openEditProfile() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(TrikeIcons.Edit, "Edit profile", tint = Tk.ink, modifier = Modifier.size(20.dp))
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
                    EditableAvatar(
                        avatarUrl = me?.avatarUrl,
                        initials = me?.initials ?: "",
                        background = GoldSoft,
                        initialsColor = GoldDeep,
                        badgeColor = Gold,
                        badgeIconTint = Ink900,
                        onUpload = { bytes ->
                            runCatching { UserRepo.uploadAvatar(bytes) }
                                .fold(
                                    onSuccess = { me = it; statusMessage = null; null },
                                    onFailure = { RideRepo.cleanError(it, "Couldn't upload the photo.") }
                                )
                        },
                        onRemove = {
                            runCatching { UserRepo.removeAvatar() }
                                .fold(
                                    onSuccess = { me = it; null },
                                    onFailure = { RideRepo.cleanError(it, "Couldn't remove the photo.") }
                                )
                        },
                        onError = { statusMessage = it }
                    )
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
                                .background(Tk.goldSoft, RoundedCornerShape(15.dp))
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(TrikeIcons.Trike, null, tint = Tk.goldText, modifier = Modifier.size(14.dp))
                            Text(
                                if (verified) "Verified rider" else "Pending verification",
                                color = Tk.goldText,
                                fontFamily = Nunito,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProfileTile("$tripCount", "Trips", Gold, Modifier.weight(1f))
                    ProfileTile(bodyNo, "Body no.", White, Modifier.weight(1f))
                    ProfileTile(monthLabel(me?.since ?: ""), "Rider since", White, Modifier.weight(1f))
                }
            }

            statusMessage?.let { msg ->
                Spacer(Modifier.height(12.dp))
                Text(
                    text = msg,
                    color = Danger,
                    fontFamily = Nunito,
                    fontSize = 13.sp,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(20.dp))

            // My tricycle
            val cardShape = RoundedCornerShape(24.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Tk.card, cardShape)
                    .border(1.dp, Tk.line, cardShape)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("My tricycle", color = Tk.ink, fontFamily = PaytoneOne, fontSize = 16.sp)
                    Text(
                        "Edit",
                        color = Tk.goldText,
                        fontFamily = PaytoneOne,
                        fontSize = 13.sp,
                        modifier = Modifier.clickable {
                            editPlate = plate
                            showEditPlate = true
                        }
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .background(Tk.goldSoft, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(TrikeIcons.Trike, null, tint = Tk.goldText, modifier = Modifier.size(28.dp))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        PlateTag(plate.ifBlank { "-" })
                        Text(
                            if (verified) "Body no. $bodyNo · shown to passengers"
                            else "Waiting for admin verification",
                            color = Tk.muted,
                            fontFamily = Nunito,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // ACCOUNT
            RiderSectionLabel("ACCOUNT")
            RiderMenuCard {
                RiderNavRow(
                    icon = TrikeIcons.User,
                    label = "Personal info",
                    value = fullName.takeIf { it.isNotBlank() },
                    onClick = { openEditProfile() }
                )
                RiderNavRow(
                    icon = TrikeIcons.Smartphone,
                    label = "Mobile number",
                    value = phone.ifBlank { "Not set" },
                    onClick = { openEditProfile() }
                )
                RiderNavRow(
                    icon = TrikeIcons.Peso,
                    label = "Earnings",
                    onClick = onEarnings
                )
            }

            // WHILE ON DUTY
            RiderSectionLabel("WHILE ON DUTY")
            RiderMenuCard {
                RiderToggleRow(TrikeIcons.Navigation, "Share live location", settings.shareLiveLocation) { enabled ->
                    persistSettings(settings.copy(shareLiveLocation = enabled))
                }
                RiderToggleRow(TrikeIcons.Bell, "Request sound alerts", settings.requestSoundAlerts) { enabled ->
                    persistSettings(settings.copy(requestSoundAlerts = enabled))
                }
            }

            // APPEARANCE
            RiderSectionLabel("APPEARANCE")
            RiderMenuCard {
                DarkModeRow(accent = GoldDeep)
            }

            // SUPPORT
            RiderSectionLabel("SUPPORT")
            RiderMenuCard {
                RiderNavRow(TrikeIcons.Help, "Help & FAQ", onClick = onOpenHelp)
                RiderNavRow(TrikeIcons.Shield, "Privacy & safety", onClick = onOpenPrivacySafety)
                RiderNavRow(TrikeIcons.Edit, "Terms & Conditions", onClick = onOpenTerms)
                RiderNavRow(TrikeIcons.Lock, "Privacy & Security", onClick = onOpenPrivacyPolicy)
            }

            Spacer(Modifier.height(24.dp))

            // Log out
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .border(1.5.dp, Tk.outline, RoundedCornerShape(28.dp))
                    .clickable {
                        scope.launch {
                            runCatching { AuthRepo.signOut() }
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
                text = "TrikeTrack Batangas · v1.0",
                color = Tk.muted,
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

    // ───── Edit Profile Dialog ─────
    if (showEditProfile) {
        AlertDialog(
            containerColor = Tk.card,
            titleContentColor = Tk.ink,
            textContentColor = Tk.ink,
            onDismissRequest = { if (!savingProfile) showEditProfile = false },
            title = { Text("Edit profile", fontFamily = PaytoneOne, color = Tk.ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        colors = trikeFieldColors(GoldDeep),
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Full name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        colors = trikeFieldColors(GoldDeep),
                        value = editPhone,
                        onValueChange = { editPhone = it },
                        label = { Text("Mobile number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !savingProfile && editName.isNotBlank(),
                    onClick = {
                        scope.launch {
                            savingProfile = true
                            statusMessage = null
                            runCatching { UserRepo.updateProfile(editName, editPhone) }
                                .onSuccess { updated ->
                                    me = updated
                                    showEditProfile = false
                                }
                                .onFailure { statusMessage = RideRepo.cleanError(it, "Could not update profile.") }
                            savingProfile = false
                        }
                    }
                ) {
                    Text(if (savingProfile) "Saving…" else "Save", color = Teal, fontFamily = PaytoneOne)
                }
            },
            dismissButton = {
                TextButton(enabled = !savingProfile, onClick = { showEditProfile = false }) {
                    Text("Cancel", color = Tk.muted)
                }
            }
        )
    }

    // ───── Edit Tricycle Plate Dialog ─────
    if (showEditPlate) {
        AlertDialog(
            containerColor = Tk.card,
            titleContentColor = Tk.ink,
            textContentColor = Tk.ink,
            onDismissRequest = { if (!savingPlate) showEditPlate = false },
            title = { Text("My tricycle", fontFamily = PaytoneOne, color = Tk.ink) },
            text = {
                if (verified) {
                    Text(
                        "Your tricycle plate ($plate) and body number ($bodyNo) are verified by an admin and cannot be edited here.",
                        color = Tk.muted,
                        fontFamily = Nunito,
                        fontSize = 14.sp
                    )
                } else {
                    OutlinedTextField(
                        colors = trikeFieldColors(GoldDeep),
                        value = editPlate,
                        onValueChange = { editPlate = it },
                        label = { Text("Plate number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                if (!verified) {
                    TextButton(
                        enabled = !savingPlate && editPlate.isNotBlank(),
                        onClick = {
                            scope.launch {
                                savingPlate = true
                                statusMessage = null
                                runCatching { UserRepo.updatePendingPlate(editPlate) }
                                    .onSuccess { updated ->
                                        me = updated
                                        showEditPlate = false
                                    }
                                    .onFailure { statusMessage = RideRepo.cleanError(it, "Could not update plate.") }
                                savingPlate = false
                            }
                        }
                    ) {
                        Text(if (savingPlate) "Saving…" else "Save", color = Teal, fontFamily = PaytoneOne)
                    }
                }
            },
            dismissButton = {
                TextButton(enabled = !savingPlate, onClick = { showEditPlate = false }) {
                    Text(if (verified) "Close" else "Cancel", color = Tk.muted)
                }
            }
        )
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
        color = Tk.muted,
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
            .background(Tk.card, shape)
            .border(1.dp, Tk.line, shape)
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
            .background(Tk.soft, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = Tk.ink, modifier = Modifier.size(20.dp))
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
            color = Tk.ink,
            fontFamily = Nunito,
            fontSize = 15.sp,
            modifier = Modifier.weight(1f)
        )
        if (value != null) {
            Text(value, color = Tk.muted, fontFamily = Nunito, fontSize = 14.sp)
        }
        Icon(TrikeIcons.ChevronRight, null, tint = Tk.muted, modifier = Modifier.size(18.dp))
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
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        RiderRowIcon(icon)
        Text(
            text = label,
            color = Tk.ink,
            fontFamily = Nunito,
            fontSize = 15.sp,
            modifier = Modifier.weight(1f)
        )
        SlideSwitch(checked = checked, onCheckedChange = onChange)
    }
}
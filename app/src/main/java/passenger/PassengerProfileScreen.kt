package com.batstate.triketrack.ui.passenger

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
import com.batstate.triketrack.ble.TrikeBlePermissions
import com.batstate.triketrack.ble.TrikeBleScanner
import com.batstate.triketrack.data.AuthRepo
import com.batstate.triketrack.data.CampusPins
import com.batstate.triketrack.data.MyProfile
import com.batstate.triketrack.data.RideRepo
import com.batstate.triketrack.data.SavedSpot
import com.batstate.triketrack.data.SettingsRepo
import com.batstate.triketrack.data.UserRepo
import com.batstate.triketrack.data.UserSettings
import com.batstate.triketrack.data.supabase
import com.batstate.triketrack.ui.components.ConnectionBubble
import com.batstate.triketrack.ui.components.NavIsland
import com.batstate.triketrack.ui.components.NavTab
import com.batstate.triketrack.ui.theme.Danger
import com.batstate.triketrack.ui.theme.Gold
import com.batstate.triketrack.ui.theme.Gray100
import com.batstate.triketrack.ui.theme.Gray200
import com.batstate.triketrack.ui.theme.Gray300
import com.batstate.triketrack.ui.theme.Gray500
import com.batstate.triketrack.ui.theme.Ink900
import com.batstate.triketrack.ui.theme.Nunito
import com.batstate.triketrack.ui.theme.PaytoneOne
import com.batstate.triketrack.ui.theme.Teal
import com.batstate.triketrack.ui.theme.TealDeep
import com.batstate.triketrack.ui.theme.TealNight
import com.batstate.triketrack.ui.theme.TealSoft
import com.batstate.triketrack.ui.theme.TrikeIcons
import com.batstate.triketrack.ui.theme.White
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch

private fun passengerMonthLabel(since: String): String {
    val parts = since.split("-")
    if (parts.size < 2) return "-"
    val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    val m = parts[1].toIntOrNull() ?: return "-"
    return "${months.getOrElse(m - 1) { "" }} ${parts[0]}"
}

@Composable
fun PassengerProfileScreen(
    onNavigate: (NavTab) -> Unit = {},
    onLogout: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = (view.context as Activity).window
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = true
        onDispose { controller.isAppearanceLightStatusBars = false }
    }

    var me by remember { mutableStateOf<MyProfile?>(null) }
    var rideCount by remember { mutableStateOf(0) }
    var savedSpots by remember { mutableStateOf<List<SavedSpot>>(emptyList()) }
    var settings by remember { mutableStateOf(UserSettings()) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    // Dialog states
    var showEditProfile by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf("") }
    var editPhone by remember { mutableStateOf("") }
    var savingProfile by remember { mutableStateOf(false) }

    var showSavedSpots by remember { mutableStateOf(false) }
    var newSpotLabel by remember { mutableStateOf("") }
    var newSpotNote by remember { mutableStateOf("") }
    var savingSpot by remember { mutableStateOf(false) }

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

    fun startNearbyScanner() {
        statusMessage = null
        val started = TrikeBleScanner.start(
            context = context,
            onBeaconDetected = { tokenHex, _ ->
                scope.launch {
                    val info = runCatching { SettingsRepo.lookupRiderByBeacon(tokenHex) }.getOrNull()
                    if (info != null && info.available) {
                        TrikeBleScanner.notifyNearbyTricycle(context, info.plate, info.bodyNo)
                    } else if (info == null) {
                        TrikeBleScanner.notifyNearbyTricycle(context, null, null)
                    }
                }
            },
            onError = { err -> statusMessage = err }
        )
        if (started) {
            persistSettings(settings.copy(bleNearbyAlert = true))
        }
    }

    val blePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results.values.all { it }
        if (granted) {
            startNearbyScanner()
        } else {
            statusMessage = "Bluetooth permission is required for nearby tricycle alerts."
            persistSettings(settings.copy(bleNearbyAlert = false))
        }
    }

    LaunchedEffect(Unit) {
        me = runCatching { UserRepo.me() }.getOrNull()
        val uid = supabase.auth.currentUserOrNull()?.id
        if (uid != null) {
            rideCount = runCatching {
                RideRepo.getPassengerHistory(uid).count { it.status == "completed" }
            }.getOrDefault(0)
        }
        savedSpots = runCatching { SettingsRepo.getSavedSpots() }.getOrDefault(emptyList())
        settings = runCatching { SettingsRepo.getSettings() }.getOrElse { UserSettings() }

        if (settings.bleNearbyAlert &&
            TrikeBlePermissions.hasPermissions(context, TrikeBlePermissions.requiredScanPermissions())
        ) {
            startNearbyScanner()
        }
    }

    val defaultSpotLabel = savedSpots.firstOrNull { it.isDefault }?.label
        ?: savedSpots.firstOrNull()?.label
        ?: "None yet"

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
                        .clip(CircleShape)
                        .background(Gray100)
                        .clickable { openEditProfile() },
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
                    .background(TealNight, RoundedCornerShape(28.dp))
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(Teal, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(me?.initials ?: "", color = White, fontFamily = PaytoneOne, fontSize = 22.sp)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(me?.fullName ?: "", color = White, fontFamily = PaytoneOne, fontSize = 20.sp)
                        Text(
                            me?.email ?: "",
                            color = Gray300,
                            fontFamily = Nunito,
                            fontSize = 13.sp
                        )
                        Row(
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .height(30.dp)
                                .background(TealSoft, RoundedCornerShape(15.dp))
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(TrikeIcons.Users, null, tint = TealDeep, modifier = Modifier.size(14.dp))
                            Text(
                                "Passenger",
                                color = TealDeep,
                                fontFamily = Nunito,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProfileStat("$rideCount", "Rides", Gold, Modifier.weight(1f))
                    ProfileStat("${savedSpots.size}", "Saved spots", White, Modifier.weight(1f))
                    ProfileStat(passengerMonthLabel(me?.since ?: ""), "Member since", White, Modifier.weight(1f))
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

            // ACCOUNT
            SectionLabel("ACCOUNT")
            MenuCard {
                NavRow(
                    icon = TrikeIcons.User,
                    label = "Personal info",
                    value = me?.fullName?.takeIf { it.isNotBlank() },
                    onClick = { openEditProfile() }
                )
                NavRow(
                    icon = TrikeIcons.Pin,
                    label = "Saved pickup spots",
                    value = defaultSpotLabel,
                    onClick = { showSavedSpots = true }
                )
                NavRow(
                    icon = TrikeIcons.Smartphone,
                    label = "Mobile number",
                    value = me?.phone?.ifBlank { "Not set" },
                    onClick = { openEditProfile() }
                )
            }

            // CONNECTION & ALERTS
            SectionLabel("CONNECTION & ALERTS")
            MenuCard {
                ToggleRow(TrikeIcons.Sms, "Use SMS when offline", settings.useSmsOffline) { enabled ->
                    persistSettings(settings.copy(useSmsOffline = enabled))
                }
                ToggleRow(TrikeIcons.Bluetooth, "Tricycle nearby alert", settings.bleNearbyAlert) { enabled ->
                    if (enabled) {
                        val perms = TrikeBlePermissions.requiredScanPermissions()
                        if (TrikeBlePermissions.hasPermissions(context, perms)) {
                            startNearbyScanner()
                        } else {
                            blePermissionLauncher.launch(perms)
                        }
                    } else {
                        TrikeBleScanner.stop()
                        statusMessage = null
                        persistSettings(settings.copy(bleNearbyAlert = false))
                    }
                }
                ToggleRow(TrikeIcons.Bell, "Notifications", settings.notificationsEnabled) { enabled ->
                    persistSettings(settings.copy(notificationsEnabled = enabled))
                }
            }

            // SUPPORT
            SectionLabel("SUPPORT")
            MenuCard {
                NavRow(TrikeIcons.Help, "Help & FAQ")
                NavRow(TrikeIcons.Shield, "Privacy & safety")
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
                            TrikeBleScanner.stop()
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

    // ───── Edit Profile Dialog ─────
    if (showEditProfile) {
        AlertDialog(
            onDismissRequest = { if (!savingProfile) showEditProfile = false },
            title = { Text("Edit profile", fontFamily = PaytoneOne, color = Ink900) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Full name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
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
                    Text("Cancel", color = Gray500)
                }
            }
        )
    }

    // ───── Saved Pickup Spots Dialog ─────
    if (showSavedSpots) {
        AlertDialog(
            onDismissRequest = { if (!savingSpot) showSavedSpots = false },
            title = { Text("Saved pickup spots", fontFamily = PaytoneOne, color = Ink900) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (savedSpots.isEmpty()) {
                        Text("No saved spots yet. Add one below.", color = Gray500, fontFamily = Nunito, fontSize = 13.sp)
                    } else {
                        savedSpots.forEach { spot ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Gray100, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(spot.label, color = Ink900, fontFamily = PaytoneOne, fontSize = 14.sp)
                                    if (!spot.addressNote.isNullOrBlank()) {
                                        Text(spot.addressNote, color = Gray500, fontFamily = Nunito, fontSize = 12.sp)
                                    }
                                }
                                Text(
                                    "Remove",
                                    color = Danger,
                                    fontFamily = Nunito,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.clickable {
                                        scope.launch {
                                            runCatching { SettingsRepo.deleteSavedSpot(spot.id) }
                                            savedSpots = runCatching { SettingsRepo.getSavedSpots() }.getOrDefault(emptyList())
                                        }
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = newSpotLabel,
                        onValueChange = { newSpotLabel = it },
                        label = { Text("New spot name (e.g. Home, Dorm)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newSpotNote,
                        onValueChange = { newSpotNote = it },
                        label = { Text("Street / landmark (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !savingSpot && newSpotLabel.isNotBlank(),
                    onClick = {
                        scope.launch {
                            savingSpot = true
                            statusMessage = null
                            runCatching {
                                SettingsRepo.addSavedSpot(
                                    label = newSpotLabel,
                                    addressNote = newSpotNote.ifBlank { null },
                                    lat = CampusPins.Narra.lat,
                                    lng = CampusPins.Narra.lng,
                                    isDefault = savedSpots.isEmpty()
                                )
                            }.onSuccess {
                                newSpotLabel = ""
                                newSpotNote = ""
                                savedSpots = runCatching { SettingsRepo.getSavedSpots() }.getOrDefault(emptyList())
                            }.onFailure {
                                statusMessage = RideRepo.cleanError(it, "Could not add saved spot.")
                            }
                            savingSpot = false
                        }
                    }
                ) {
                    Text(if (savingSpot) "Adding…" else "Add spot", color = Teal, fontFamily = PaytoneOne)
                }
            },
            dismissButton = {
                TextButton(enabled = !savingSpot, onClick = { showSavedSpots = false }) {
                    Text("Done", color = Gray500)
                }
            }
        )
    }
}

@Composable
private fun ProfileStat(value: String, label: String, valueColor: Color, modifier: Modifier = Modifier) {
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
private fun SectionLabel(text: String) {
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
private fun MenuCard(content: @Composable () -> Unit) {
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
private fun RowIcon(icon: ImageVector) {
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
private fun NavRow(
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
        RowIcon(icon)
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
private fun ToggleRow(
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
        RowIcon(icon)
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
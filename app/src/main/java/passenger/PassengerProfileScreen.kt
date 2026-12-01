package com.batstate.triketrack.ui.passenger

import android.Manifest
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
import androidx.compose.foundation.layout.heightIn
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
import com.batstate.triketrack.data.CampusPins
import com.batstate.triketrack.data.MyProfile
import com.batstate.triketrack.data.RideRepo
import com.batstate.triketrack.data.SavedSpot
import com.batstate.triketrack.data.SavedSpotRepo
import com.batstate.triketrack.data.SettingsRepo
import com.batstate.triketrack.data.UserRepo
import com.batstate.triketrack.data.UserSettings
import com.batstate.triketrack.data.supabase
import com.batstate.triketrack.ui.components.DarkModeRow
import com.batstate.triketrack.ui.components.trikeFieldColors
import com.batstate.triketrack.ui.components.MapGeo
import com.batstate.triketrack.ui.components.OsmGchMap
import com.batstate.triketrack.ui.components.OsmPin
import com.batstate.triketrack.ui.components.ConnectionBubble
import com.batstate.triketrack.ui.components.NavIsland
import com.batstate.triketrack.ui.components.EditableAvatar
import com.batstate.triketrack.ui.components.NavTab
import com.batstate.triketrack.ui.theme.Tk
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
import kotlinx.coroutines.CancellationException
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
    var rideCount by remember { mutableStateOf(0) }
    var savedSpots by remember { mutableStateOf<List<SavedSpot>>(emptyList()) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    // Dialog states
    var showEditProfile by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf("") }
    var editPhone by remember { mutableStateOf("") }
    var savingProfile by remember { mutableStateOf(false) }

    var showSavedSpots by remember { mutableStateOf(false) }
    var newSpotLabel by remember { mutableStateOf("") }
    var newSpotNote by remember { mutableStateOf("") }
    var newSpotSearch by remember { mutableStateOf("") }
    var editingSpotId by remember { mutableStateOf<String?>(null) }
    var selectedSpotLat by remember { mutableStateOf<Double?>(null) }
    var selectedSpotLng by remember { mutableStateOf<Double?>(null) }
    var searchingSpotLocation by remember { mutableStateOf(false) }
    var spotLocationError by remember { mutableStateOf<String?>(null) }
    var spotMapRecenterTick by remember { mutableStateOf(0) }
    var savingSpot by remember { mutableStateOf(false) }

    fun openEditProfile() {
        editName = me?.fullName.orEmpty()
        editPhone = me?.phone.orEmpty()
        showEditProfile = true
    }

    fun resetSpotEditor() {
        editingSpotId = null
        newSpotLabel = ""
        newSpotNote = ""
        newSpotSearch = ""
        selectedSpotLat = null
        selectedSpotLng = null
        spotLocationError = null
    }

    fun searchSpotLocation() {
        val query = newSpotSearch.trim()
        if (query.isBlank()) {
            spotLocationError = "Enter an address or place to search."
            return
        }
        scope.launch {
            searchingSpotLocation = true
            spotLocationError = null
            try {
                val place = MapGeo.geocodeAddress(context, query)
                if (place == null) {
                    spotLocationError = "No matching location found in Batangas City."
                } else {
                    selectedSpotLat = place.lat
                    selectedSpotLng = place.lng
                    if (newSpotNote.isBlank()) newSpotNote = place.label
                    spotMapRecenterTick += 1
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                spotLocationError = RideRepo.cleanError(e, "Location search failed. Try again.")
            } finally {
                searchingSpotLocation = false
            }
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
        savedSpots = runCatching { SavedSpotRepo.getSavedSpots() }.getOrDefault(emptyList())
    }

    val defaultSpotLabel = savedSpots.firstOrNull { it.isDefault }?.label
        ?: savedSpots.firstOrNull()?.label
        ?: "None yet"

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
                    .background(TealNight, RoundedCornerShape(28.dp))
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    EditableAvatar(
                        avatarUrl = me?.avatarUrl,
                        initials = me?.initials ?: "",
                        background = Teal,
                        initialsColor = White,
                        badgeColor = TealSoft,
                        badgeIconTint = Teal,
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
                                .background(Tk.tealSoft, RoundedCornerShape(15.dp))
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(TrikeIcons.Users, null, tint = Tk.tealText, modifier = Modifier.size(14.dp))
                            Text(
                                "Passenger",
                                color = Tk.tealText,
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
                    onClick = {
                        resetSpotEditor()
                        showSavedSpots = true
                    }
                )
                NavRow(
                    icon = TrikeIcons.Smartphone,
                    label = "Mobile number",
                    value = me?.phone?.ifBlank { "Not set" },
                    onClick = { openEditProfile() }
                )
            }

            // APPEARANCE
            SectionLabel("APPEARANCE")
            MenuCard {
                DarkModeRow(accent = Teal)
            }

            // SUPPORT
            SectionLabel("SUPPORT")
            MenuCard {
                NavRow(TrikeIcons.Help, "Help & FAQ", onClick = onOpenHelp)
                NavRow(TrikeIcons.Shield, "Privacy & safety", onClick = onOpenPrivacySafety)
                NavRow(TrikeIcons.Edit, "Terms & Conditions", onClick = onOpenTerms)
                NavRow(TrikeIcons.Lock, "Privacy & Security", onClick = onOpenPrivacyPolicy)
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
                        colors = trikeFieldColors(),
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Full name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        colors = trikeFieldColors(),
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

    // ───── Saved Pickup Spots Dialog ─────
    if (showSavedSpots) {
        AlertDialog(
            containerColor = Tk.card,
            titleContentColor = Tk.ink,
            textContentColor = Tk.ink,
            onDismissRequest = { if (!savingSpot) showSavedSpots = false },
            title = { Text("Saved pickup spots", fontFamily = PaytoneOne, color = Tk.ink) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 500.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (savedSpots.isEmpty()) {
                        Text("No saved spots yet. Add one below.", color = Tk.muted, fontFamily = Nunito, fontSize = 13.sp)
                    } else {
                        savedSpots.forEach { spot ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Tk.soft, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(spot.label, color = Tk.ink, fontFamily = PaytoneOne, fontSize = 14.sp)
                                    if (spot.isDefault) {
                                        Text("Default pickup", color = Teal, fontFamily = Nunito, fontSize = 11.sp)
                                    }
                                    if (!spot.addressNote.isNullOrBlank()) {
                                        Text(spot.addressNote, color = Tk.muted, fontFamily = Nunito, fontSize = 12.sp)
                                    }
                                    Text(
                                        String.format("%.5f, %.5f", spot.lat, spot.lng),
                                        color = Tk.muted,
                                        fontFamily = Nunito,
                                        fontSize = 11.sp
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    if (!spot.isDefault) {
                                        TextButton(
                                            enabled = !savingSpot,
                                            onClick = {
                                                scope.launch {
                                                    savingSpot = true
                                                    spotLocationError = null
                                                    try {
                                                        SavedSpotRepo.setDefaultSavedSpot(spot.id)
                                                        savedSpots = SavedSpotRepo.getSavedSpots()
                                                    } catch (e: Exception) {
                                                        if (e is CancellationException) throw e
                                                        spotLocationError = RideRepo.cleanError(
                                                            e,
                                                            "Could not change the default pickup."
                                                        )
                                                    } finally {
                                                        savingSpot = false
                                                    }
                                                }
                                            }
                                        ) {
                                            Text("Make default", color = Teal, fontSize = 11.sp)
                                        }
                                    }
                                    TextButton(
                                        enabled = !savingSpot,
                                        onClick = {
                                            editingSpotId = spot.id
                                            newSpotLabel = spot.label
                                            newSpotNote = spot.addressNote.orEmpty()
                                            newSpotSearch = spot.addressNote.orEmpty()
                                            selectedSpotLat = spot.lat
                                            selectedSpotLng = spot.lng
                                            spotLocationError = null
                                            spotMapRecenterTick += 1
                                        }
                                    ) {
                                        Text("Edit", color = Teal, fontSize = 11.sp)
                                    }
                                    TextButton(
                                        enabled = !savingSpot,
                                        onClick = {
                                            scope.launch {
                                                savingSpot = true
                                                spotLocationError = null
                                                try {
                                                    val nextDefault = if (spot.isDefault) {
                                                        savedSpots.firstOrNull { it.id != spot.id }
                                                    } else null
                                                    if (nextDefault != null) {
                                                        SavedSpotRepo.setDefaultSavedSpot(nextDefault.id)
                                                    }
                                                    SavedSpotRepo.deleteSavedSpot(spot.id)
                                                    savedSpots = SavedSpotRepo.getSavedSpots()
                                                    if (editingSpotId == spot.id) resetSpotEditor()
                                                } catch (e: Exception) {
                                                    if (e is CancellationException) throw e
                                                    spotLocationError = RideRepo.cleanError(
                                                        e,
                                                        "Could not remove saved spot."
                                                    )
                                                } finally {
                                                    savingSpot = false
                                                }
                                            }
                                        }
                                    ) {
                                        Text("Remove", color = Danger, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        colors = trikeFieldColors(),
                        value = newSpotLabel,
                        onValueChange = { newSpotLabel = it },
                        label = { Text(if (editingSpotId == null) "New spot name (e.g. Home, Dorm)" else "Spot name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            colors = trikeFieldColors(),
                            value = newSpotSearch,
                            onValueChange = {
                                newSpotSearch = it
                                spotLocationError = null
                            },
                            label = { Text("Search pickup location") },
                            singleLine = true,
                            enabled = !searchingSpotLocation,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            enabled = !searchingSpotLocation,
                            onClick = { searchSpotLocation() }
                        ) {
                            Text(if (searchingSpotLocation) "Searching…" else "Find", color = Teal)
                        }
                    }
                    OutlinedTextField(
                        colors = trikeFieldColors(),
                        value = newSpotNote,
                        onValueChange = { newSpotNote = it },
                        label = { Text("Street / landmark (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "Search for an address or drag the map to set the pin.",
                        color = Tk.muted,
                        fontFamily = Nunito,
                        fontSize = 12.sp
                    )
                    val previewLat = selectedSpotLat ?: CampusPins.Narra.lat
                    val previewLng = selectedSpotLng ?: CampusPins.Narra.lng
                    OsmGchMap(
                        centerLat = previewLat,
                        centerLng = previewLng,
                        zoom = 16.0,
                        pins = if (selectedSpotLat != null && selectedSpotLng != null) {
                            listOf(
                                OsmPin(
                                    lat = previewLat,
                                    lng = previewLng,
                                    title = "Saved pickup",
                                    badge = "A"
                                )
                            )
                        } else emptyList(),
                        recenterKey = spotMapRecenterTick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        onCenterChanged = { lat, lng ->
                            selectedSpotLat = lat
                            selectedSpotLng = lng
                            spotLocationError = null
                        }
                    )
                    if (selectedSpotLat == null || selectedSpotLng == null) {
                        Text(
                            "Choose a location before saving.",
                            color = Danger,
                            fontFamily = Nunito,
                            fontSize = 12.sp
                        )
                    }
                    spotLocationError?.let {
                        Text(it, color = Danger, fontFamily = Nunito, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !savingSpot &&
                        !searchingSpotLocation &&
                        newSpotLabel.isNotBlank() &&
                        selectedSpotLat != null &&
                        selectedSpotLng != null,
                    onClick = {
                        scope.launch {
                            savingSpot = true
                            spotLocationError = null
                            try {
                                val lat = checkNotNull(selectedSpotLat)
                                val lng = checkNotNull(selectedSpotLng)
                                val spotId = editingSpotId
                                if (spotId == null) {
                                    SavedSpotRepo.addSavedSpot(
                                        label = newSpotLabel,
                                        addressNote = newSpotNote.ifBlank { null },
                                        lat = lat,
                                        lng = lng,
                                        isDefault = savedSpots.none { it.isDefault }
                                    )
                                } else {
                                    SavedSpotRepo.updateSavedSpot(
                                        spotId = spotId,
                                        label = newSpotLabel,
                                        addressNote = newSpotNote.ifBlank { null },
                                        lat = lat,
                                        lng = lng
                                    )
                                }
                                savedSpots = SavedSpotRepo.getSavedSpots()
                                resetSpotEditor()
                            } catch (e: Exception) {
                                if (e is CancellationException) throw e
                                spotLocationError = RideRepo.cleanError(
                                    e,
                                    "Could not save pickup spot."
                                )
                            } finally {
                                savingSpot = false
                            }
                        }
                    }
                ) {
                    Text(
                        when {
                            savingSpot -> "Saving…"
                            editingSpotId != null -> "Save changes"
                            else -> "Add spot"
                        },
                        color = Teal,
                        fontFamily = PaytoneOne
                    )
                }
            },
            dismissButton = {
                TextButton(enabled = !savingSpot, onClick = { showSavedSpots = false }) {
                    Text("Done", color = Tk.muted)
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
        color = Tk.muted,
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
            .background(Tk.card, shape)
            .border(1.dp, Tk.line, shape)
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
            .background(Tk.soft, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = Tk.ink, modifier = Modifier.size(20.dp))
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

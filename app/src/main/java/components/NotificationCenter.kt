package com.batstate.triketrack.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.batstate.triketrack.data.AppNotification
import com.batstate.triketrack.data.NotificationKind
import com.batstate.triketrack.data.NotificationRepo
import com.batstate.triketrack.ui.theme.Tk
import com.batstate.triketrack.ui.theme.Danger
import com.batstate.triketrack.ui.theme.Gray100
import com.batstate.triketrack.ui.theme.Gray200
import com.batstate.triketrack.ui.theme.Gray500
import com.batstate.triketrack.ui.theme.Gray600
import com.batstate.triketrack.ui.theme.Ink900
import com.batstate.triketrack.ui.theme.Nunito
import com.batstate.triketrack.ui.theme.PaytoneOne
import com.batstate.triketrack.ui.theme.TrikeIcons
import com.batstate.triketrack.ui.theme.White
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Bell button for the home screen header.
 * - Shows a red dot when there are notifications the user hasn't seen yet.
 * - Tapping opens a half-screen, scrollable notification list.
 * - Refreshes every 20 seconds and also shows phone notifications for new items.
 *
 * [refreshKey] can be changed by the screen to force an immediate refresh
 * (for example when a rider gets a new pickup request).
 */
@Composable
fun NotificationBell(
    role: String,
    accent: Color,
    accentSoft: Color,
    modifier: Modifier = Modifier,
    refreshKey: Any? = null
) {
    val context = LocalContext.current
    var items by remember { mutableStateOf<List<AppNotification>>(emptyList()) }
    var lastSeen by remember { mutableLongStateOf(Long.MAX_VALUE) }
    var open by remember { mutableStateOf(false) }

    // Notifications are always on: ask Android for permission once (Android 13+)
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(role, refreshKey) {
        while (true) {
            val loaded = NotificationRepo.load(context, role)
            items = loaded
            lastSeen = NotificationRepo.lastSeen(context)
            NotificationRepo.postNew(context, loaded)
            delay(20_000)
        }
    }

    val hasUnread = items.any { it.timeMillis > lastSeen }

    Box(
        modifier = modifier
            .size(44.dp)
            .background(Tk.soft, CircleShape)
            .clickable { open = true },
        contentAlignment = Alignment.Center
    ) {
        Icon(TrikeIcons.Bell, "Notifications", tint = Tk.ink, modifier = Modifier.size(20.dp))
        if (hasUnread) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 9.dp, end = 10.dp)
                    .size(10.dp)
                    .background(Danger, CircleShape)
                    .border(1.5.dp, Tk.soft, CircleShape)
            )
        }
    }

    if (open) {
        NotificationSheet(
            items = items,
            lastSeen = lastSeen,
            accent = accent,
            accentSoft = accentSoft,
            onDismiss = {
                open = false
                NotificationRepo.markAllSeen(context)
                lastSeen = NotificationRepo.lastSeen(context)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotificationSheet(
    items: List<AppNotification>,
    lastSeen: Long,
    accent: Color,
    accentSoft: Color,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val unreadCount = items.count { it.timeMillis > lastSeen }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Tk.card,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.5f)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Notifications",
                    color = Tk.ink,
                    fontFamily = PaytoneOne,
                    fontSize = 20.sp,
                    modifier = Modifier.weight(1f)
                )
                if (unreadCount > 0) {
                    Text(
                        "$unreadCount new",
                        color = accent,
                        fontFamily = PaytoneOne,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .background(accentSoft, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            if (items.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        Modifier
                            .size(56.dp)
                            .background(Tk.soft, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(TrikeIcons.Bell, null, tint = Tk.muted, modifier = Modifier.size(24.dp))
                    }
                    Text("No notifications yet", color = Tk.ink, fontFamily = PaytoneOne, fontSize = 15.sp)
                    Text(
                        "Updates about your rides will show up here.",
                        color = Tk.muted,
                        fontFamily = Nunito,
                        fontSize = 13.sp
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(items, key = { it.id }) { item ->
                        NotificationRow(
                            item = item,
                            unread = item.timeMillis > lastSeen,
                            accent = accent,
                            accentSoft = accentSoft
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationRow(
    item: AppNotification,
    unread: Boolean,
    accent: Color,
    accentSoft: Color
) {
    val (icon, tint) = kindStyle(item.kind, accent)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (unread) accentSoft else Tk.card, RoundedCornerShape(18.dp))
            .border(1.dp, if (unread) Color.Transparent else Tk.line, RoundedCornerShape(18.dp))
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier
                .size(40.dp)
                .background(Tk.card, CircleShape)
                .border(1.dp, Tk.line, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    item.title,
                    color = Tk.ink,
                    fontFamily = PaytoneOne,
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(relativeTime(item.timeMillis), color = Tk.muted, fontFamily = Nunito, fontSize = 11.sp)
            }
            Text(item.body, color = Tk.sub, fontFamily = Nunito, fontSize = 13.sp, lineHeight = 18.sp)
        }
        if (unread) {
            Box(
                Modifier
                    .padding(top = 4.dp)
                    .size(8.dp)
                    .background(accent, CircleShape)
            )
        }
    }
}

private fun kindStyle(kind: NotificationKind, accent: Color): Pair<ImageVector, Color> = when (kind) {
    NotificationKind.RideUpdate -> TrikeIcons.Trike to accent
    NotificationKind.Completed -> TrikeIcons.Check to accent
    NotificationKind.Cancelled -> TrikeIcons.Clock to Danger
    NotificationKind.NewRequest -> TrikeIcons.Pin to accent
    NotificationKind.Info -> TrikeIcons.Bell to Gray600
}

private fun relativeTime(timeMillis: Long): String {
    val diff = System.currentTimeMillis() - timeMillis
    val minute = 60_000L
    val hour = 60 * minute
    val day = 24 * hour
    return when {
        diff < minute -> "Just now"
        diff < hour -> "${diff / minute}m ago"
        diff < day -> "${diff / hour}h ago"
        diff < 2 * day -> "Yesterday"
        diff < 7 * day -> "${diff / day}d ago"
        else -> SimpleDateFormat("MMM d", Locale.US).format(Date(timeMillis))
    }
}

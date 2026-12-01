package com.batstate.triketrack.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.batstate.triketrack.data.SavedSpot
import com.batstate.triketrack.ui.theme.Tk
import com.batstate.triketrack.ui.theme.Gray100
import com.batstate.triketrack.ui.theme.Gray500
import com.batstate.triketrack.ui.theme.Gray600
import com.batstate.triketrack.ui.theme.Ink900
import com.batstate.triketrack.ui.theme.Nunito
import com.batstate.triketrack.ui.theme.PaytoneOne
import com.batstate.triketrack.ui.theme.Teal
import com.batstate.triketrack.ui.theme.TealSoft
import com.batstate.triketrack.ui.theme.TrikeIcons
import com.batstate.triketrack.ui.theme.White

/**
 * Popup listing the user's saved pickup spots (from Profile).
 * Tapping a spot calls [onPick] so the screen can pin it on the map automatically.
 */
@Composable
fun SavedSpotsDialog(
    title: String,
    spots: List<SavedSpot>,
    onPick: (SavedSpot) -> Unit,
    onPinManually: () -> Unit,
    onDismiss: () -> Unit,
    manualLabel: String = "Pin on the map instead"
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .background(Tk.card, RoundedCornerShape(24.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, color = Tk.ink, fontFamily = PaytoneOne, fontSize = 18.sp)
            Text(
                "Tap a saved spot and we'll pin it on the map for you.",
                color = Tk.muted,
                fontFamily = Nunito,
                fontSize = 13.sp
            )
            if (spots.isEmpty()) {
                Text(
                    "No saved spots yet. Add your dorm or home in Profile → Saved pickup spots.",
                    color = Tk.sub,
                    fontFamily = Nunito,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Tk.soft, RoundedCornerShape(16.dp))
                        .padding(14.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(spots, key = { it.id.ifBlank { it.label } }) { spot ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Tk.soft)
                                .clickable { onPick(spot) }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .background(Tk.tealSoft, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(TrikeIcons.Pin, null, tint = Teal, modifier = Modifier.size(18.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(spot.label, color = Tk.ink, fontFamily = PaytoneOne, fontSize = 14.sp)
                                    if (spot.isDefault) {
                                        Text(
                                            "Default",
                                            color = Teal,
                                            fontFamily = PaytoneOne,
                                            fontSize = 10.sp,
                                            modifier = Modifier
                                                .padding(start = 8.dp)
                                                .background(Tk.tealSoft, RoundedCornerShape(8.dp))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                spot.addressNote?.takeIf { it.isNotBlank() }?.let {
                                    Text(it, color = Tk.muted, fontFamily = Nunito, fontSize = 12.sp, maxLines = 2)
                                }
                            }
                            Icon(TrikeIcons.ChevronRight, null, tint = Tk.muted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Ink900)
                    .clickable { onPinManually() },
                contentAlignment = Alignment.Center
            ) {
                Text(manualLabel, color = White, fontFamily = PaytoneOne, fontSize = 14.sp)
            }
        }
    }
}

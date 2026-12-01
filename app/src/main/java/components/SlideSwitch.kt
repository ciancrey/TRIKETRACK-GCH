package com.batstate.triketrack.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.batstate.triketrack.ui.theme.Gray300
import com.batstate.triketrack.ui.theme.Teal
import com.batstate.triketrack.ui.theme.Tk
import com.batstate.triketrack.ui.theme.White
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * On/off switch changed by sliding the thumb. With [tapToToggle] = true a tap also flips it.
 * The thumb follows the finger and settles on the nearest side when released;
 * a quick flick also counts.
 */
@Composable
fun SlideSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    activeColor: Color = Teal,
    inactiveColor: Color = Tk.outline,
    tapToToggle: Boolean = false
) {
    val trackWidth = 52.dp
    val trackHeight = 30.dp
    val thumbSize = 24.dp
    val padding = 3.dp

    val maxOffsetPx = with(LocalDensity.current) { (trackWidth - thumbSize - padding * 2).toPx() }
    val offset = remember { Animatable(if (checked) maxOffsetPx else 0f) }
    val scope = rememberCoroutineScope()
    val latestChecked by rememberUpdatedState(checked)
    val latestOnChange by rememberUpdatedState(onCheckedChange)

    // Follow outside changes (for example a setting that failed to save and was reverted)
    LaunchedEffect(checked, maxOffsetPx) {
        offset.animateTo(if (checked) maxOffsetPx else 0f, tween(180))
    }

    val progress = if (maxOffsetPx > 0f) (offset.value / maxOffsetPx).coerceIn(0f, 1f) else 0f
    val trackColor by animateColorAsState(
        targetValue = if (progress >= 0.5f) activeColor else inactiveColor,
        label = "slideSwitchTrack"
    )

    val dragState = rememberDraggableState { delta ->
        scope.launch { offset.snapTo((offset.value + delta).coerceIn(0f, maxOffsetPx)) }
    }

    Box(
        modifier = modifier
            .size(width = trackWidth, height = trackHeight)
            .clip(RoundedCornerShape(trackHeight / 2))
            .background(if (enabled) trackColor else trackColor.copy(alpha = 0.5f))
            .then(
                if (tapToToggle) Modifier.clickable(enabled = enabled) { latestOnChange(!latestChecked) }
                else Modifier
            )
            .semantics {
                role = Role.Switch
                stateDescription = if (checked) "On, slide left to turn off" else "Off, slide right to turn on"
            }
            .draggable(
                state = dragState,
                orientation = Orientation.Horizontal,
                enabled = enabled,
                onDragStopped = { velocity ->
                    val flick = when {
                        velocity > 600f -> true
                        velocity < -600f -> false
                        else -> null
                    }
                    val newChecked = flick ?: (offset.value >= maxOffsetPx / 2f)
                    offset.animateTo(if (newChecked) maxOffsetPx else 0f, tween(160))
                    if (newChecked != latestChecked) latestOnChange(newChecked)
                }
            )
            .padding(padding),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            Modifier
                .offset { IntOffset(offset.value.roundToInt(), 0) }
                .size(thumbSize)
                .shadow(2.dp, CircleShape)
                .background(White, CircleShape)
        )
    }
}

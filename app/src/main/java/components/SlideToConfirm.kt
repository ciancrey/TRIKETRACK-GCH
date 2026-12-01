package com.batstate.triketrack.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.batstate.triketrack.ui.theme.PaytoneOne
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * "Slide to continue" button: the user drags the round arrow knob to the right end of the
 * track. Tapping does nothing. Releasing before the end springs the knob back.
 */
@Composable
fun SlideToConfirm(
    text: String,
    onConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
    trackColor: Color,
    knobColor: Color,
    iconTint: Color,
    textColor: Color,
    enabled: Boolean = true,
    height: Dp = 60.dp,
    knobSize: Dp = 48.dp,
    edgePadding: Dp = 6.dp
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val latestOnConfirmed by rememberUpdatedState(onConfirmed)
    val offset = remember { Animatable(0f) }

    BoxWithConstraints(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(trackColor)
            .semantics { contentDescription = "Slide right to $text" }
    ) {
        val knobPx = with(density) { knobSize.toPx() }
        val padPx = with(density) { edgePadding.toPx() }
        val maxPx = (constraints.maxWidth - knobPx - padPx * 2).coerceAtLeast(1f)
        val progress = (offset.value / maxPx).coerceIn(0f, 1f)

        val dragState = rememberDraggableState { delta ->
            scope.launch { offset.snapTo((offset.value + delta).coerceIn(0f, maxPx)) }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .draggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    enabled = enabled,
                    onDragStopped = { velocity ->
                        val reachedEnd = offset.value >= maxPx * 0.85f ||
                                (velocity > 1500f && offset.value >= maxPx * 0.5f)
                        if (reachedEnd) {
                            offset.animateTo(maxPx, tween(120))
                            latestOnConfirmed()
                            delay(400)
                            offset.snapTo(0f)
                        } else {
                            offset.animateTo(0f, tween(220))
                        }
                    }
                )
        ) {
            // Label fades out as the knob slides over it
            Text(
                text = text,
                color = textColor,
                fontFamily = PaytoneOne,
                fontSize = 16.sp,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = edgePadding + knobSize + 16.dp, end = 20.dp)
                    .alpha(1f - progress)
            )

            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = edgePadding)
                    .offset { IntOffset(offset.value.roundToInt(), 0) }
                    .size(knobSize)
                    .background(knobColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

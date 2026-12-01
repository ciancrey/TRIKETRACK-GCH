package com.batstate.triketrack.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.batstate.triketrack.ui.theme.Nunito
import com.batstate.triketrack.ui.theme.Teal
import com.batstate.triketrack.ui.theme.TealDeep
import com.batstate.triketrack.ui.theme.White
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun SlideToConfirm(
    text: String,
    onConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
    trackColor: Color = Teal,
    knobColor: Color = TealDeep,
    iconTint: Color = White,
    textColor: Color = White
) {
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    var confirmed by remember { mutableStateOf(false) }
    val latestOnConfirmed by rememberUpdatedState(onConfirmed)

    BoxWithConstraints(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(trackColor)
    ) {
        val knob = 48.dp
        val maxPx = with(LocalDensity.current) { (maxWidth - knob - 8.dp).toPx() }

        val dragState = rememberDraggableState { delta ->
            if (!confirmed) {
                val newValue = (offset.value + delta).coerceIn(0f, maxPx)
                scope.launch { offset.snapTo(newValue) }

                // Pagdating sa dulo, lipat agad (hindi na hinihintay bitawan)
                if (newValue >= maxPx * 0.97f) {
                    confirmed = true
                    latestOnConfirmed()
                    scope.launch {
                        offset.snapTo(maxPx)
                        delay(600)
                        offset.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                        confirmed = false
                    }
                }
            }
        }

        Text(
            text = text,
            color = textColor,
            fontFamily = Nunito,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(start = 40.dp, end = 12.dp)
                .graphicsLayer {
                    val p = if (maxPx > 0f) offset.value / maxPx else 0f
                    alpha = (1f - p * 1.3f).coerceIn(0f, 1f)
                }
        )

        Box(
            modifier = Modifier
                .padding(4.dp)
                .offset { IntOffset(offset.value.roundToInt(), 0) }
                .size(knob)
                .clip(CircleShape)
                .background(knobColor)
                .draggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    onDragStopped = {
                        if (confirmed) return@draggable
                        if (offset.value >= maxPx * 0.7f) {
                            // Tawag agad, saka na lang ang animation
                            confirmed = true
                            latestOnConfirmed()
                            offset.animateTo(maxPx, tween(100))
                            delay(600)
                            offset.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                            confirmed = false
                        } else {
                            offset.animateTo(
                                0f,
                                spring(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                        }
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

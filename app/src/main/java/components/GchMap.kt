package com.batstate.triketrack.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.batstate.triketrack.ui.theme.Gold
import com.batstate.triketrack.ui.theme.Gray200
import com.batstate.triketrack.ui.theme.Gray600
import com.batstate.triketrack.ui.theme.Ink900
import com.batstate.triketrack.ui.theme.MapBlock
import com.batstate.triketrack.ui.theme.MapLand
import com.batstate.triketrack.ui.theme.MapPark
import com.batstate.triketrack.ui.theme.MapRoad
import com.batstate.triketrack.ui.theme.Nunito
import com.batstate.triketrack.ui.theme.PaytoneOne
import com.batstate.triketrack.ui.theme.Teal
import com.batstate.triketrack.ui.theme.TealDeep
import com.batstate.triketrack.ui.theme.TrikeIcons
import com.batstate.triketrack.ui.theme.White
import com.batstate.triketrack.ui.theme.MapLabel as MapLabelColor

enum class MarkerType { Available, Full, You }

/**
 * Mapa ng GCH. Ang disenyo ay 364dp ang lapad. Ang `sx` ay scale sa lapad
 * (1f = 364dp), kaya gamitin ito sa x ng mga marker: offset((x * sx).dp, y.dp)
 */
@Composable
fun GchMap(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(sx: Float) -> Unit = {}
) {
    val shape = RoundedCornerShape(24.dp)
    BoxWithConstraints(
        modifier = modifier
            .clip(shape)
            .background(MapLand)
            .border(1.dp, Gray200, shape)
    ) {
        val sx = maxWidth.value / 364f

        Canvas(Modifier.matchParentSize()) {
            val d = density

            // Mga bloke ng bahay
            var y = 6f
            while (y < 410f) {
                var x = 6f
                while (x < 440f) {
                    drawRoundRect(
                        MapBlock,
                        Offset(x * d, y * d),
                        Size(32f * d, 24f * d),
                        CornerRadius(4f * d)
                    )
                    x += 40f
                }
                y += 34f
            }

            // Mga kalsada
            drawLine(MapRoad, Offset(-10f * d, 124f * d), Offset(440f * d, 106f * d), strokeWidth = 18f * d)
            drawLine(MapRoad, Offset(-10f * d, 330f * d), Offset(440f * d, 236f * d), strokeWidth = 22f * d)
            drawLine(MapRoad, Offset(107f * sx * d, -10f * d), Offset(107f * sx * d, 420f * d), strokeWidth = 14f * d)
            drawLine(MapRoad, Offset(250f * sx * d, -10f * d), Offset(250f * sx * d, 420f * d), strokeWidth = 14f * d)

            // Park
            drawRoundRect(
                MapPark,
                Offset(134f * sx * d, 140f * d),
                Size(110f * sx * d, 120f * d),
                CornerRadius(22f * d)
            )
            drawCircle(MapPark.copy(alpha = 0.7f), 8f * d, Offset(189f * sx * d, 200f * d))
        }

        MapText("Narra St.", 300f * sx, 112f, -3f)
        MapText("Main Ave.", 150f * sx, 262f, -12f, bold = true)
        MapText("Park", 176f * sx, 166f, 0f, bold = true)
        MapText("Ave St.", 238f * sx, 24f, 90f)

        content(this, sx)
    }
}

@Composable
private fun MapText(text: String, x: Float, y: Float, rotation: Float, bold: Boolean = false) {
    Text(
        text = text,
        color = if (bold) Gray600 else MapLabelColor,
        fontFamily = if (bold) PaytoneOne else Nunito,
        fontSize = if (bold) 11.sp else 10.sp,
        letterSpacing = 0.4.sp,
        modifier = Modifier
            .offset(x.dp, y.dp)
            .rotate(rotation)
    )
}

@Composable
fun TrikeMarker(type: MarkerType, modifier: Modifier = Modifier) {
    Box(modifier.size(44.dp), contentAlignment = Alignment.Center) {
        if (type == MarkerType.You) {
            Box(Modifier.size(44.dp).background(Teal.copy(alpha = 0.2f), CircleShape))
            Box(
                Modifier
                    .size(22.dp)
                    .shadow(4.dp, CircleShape)
                    .background(White, CircleShape)
                    .padding(3.dp)
                    .background(TealDeep, CircleShape)
            )
        } else {
            val full = type == MarkerType.Full
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .shadow(6.dp, CircleShape)
                    .background(White, CircleShape)
                    .padding(3.dp)
                    .background(if (full) Gold else Teal, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = TrikeIcons.Trike,
                    contentDescription = null,
                    tint = if (full) Ink900 else White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
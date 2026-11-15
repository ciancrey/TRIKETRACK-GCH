package com.batstate.triketrack.ui.rider

import android.app.Activity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.batstate.triketrack.ui.theme.Gold
import com.batstate.triketrack.ui.theme.GoldDeep
import com.batstate.triketrack.ui.theme.Gray100
import com.batstate.triketrack.ui.theme.Gray200
import com.batstate.triketrack.ui.theme.Gray300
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
import com.batstate.triketrack.ui.theme.TealLight
import com.batstate.triketrack.ui.theme.TealSoft
import com.batstate.triketrack.ui.theme.TrikeIcons
import com.batstate.triketrack.ui.theme.White

@Composable
fun PickingUpScreen(
    onPickedUp: () -> Unit = {},
    onCantFind: () -> Unit = {}
) {
    // Dark status bar icons, light ang mapa
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = (view.context as Activity).window
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = true
        onDispose { controller.isAppearanceLightStatusBars = false }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MapLand)
    ) {
        val w = maxWidth
        val h = maxHeight

        // ───── Mapa ─────
        Canvas(Modifier.fillMaxSize()) {
            val sx = size.width / 412f
            val sy = size.height / 917f
            val u = sx

            var y = 6f
            while (y * u < size.height) {
                var x = 6f
                while (x * u < size.width) {
                    drawRoundRect(
                        MapBlock,
                        Offset(x * u, y * u),
                        Size(32f * u, 24f * u),
                        CornerRadius(4f * u)
                    )
                    x += 40f
                }
                y += 34f
            }

            drawRoundRect(
                MapPark,
                Offset(55f * sx, 241f * sy),
                Size(135f * sx, 188f * sy),
                CornerRadius(26f * u)
            )

            drawLine(MapRoad, Offset(-10f * sx, 205f * sy), Offset(422f * sx, 188f * sy), strokeWidth = 18f * u)
            drawLine(MapRoad, Offset(-10f * sx, 415f * sy), Offset(422f * sx, 345f * sy), strokeWidth = 22f * u)
            drawLine(MapRoad, Offset(213f * sx, -10f * sy), Offset(213f * sx, 927f * sy), strokeWidth = 14f * u)
            drawLine(MapRoad, Offset(389f * sx, 185f * sy), Offset(389f * sx, 927f * sy), strokeWidth = 14f * u)

            // Teal route: mula sa pasahero papunta sa rider
            val route = Path().apply {
                moveTo(240f * sx, 192f * sy)
                lineTo(372f * sx, 192f * sy)
                quadraticBezierTo(388f * sx, 192f * sy, 388f * sx, 208f * sy)
                lineTo(388f * sx, 322f * sy)
            }
            drawPath(
                route,
                TealLight.copy(alpha = 0.45f),
                style = Stroke(14.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                route,
                Teal,
                style = Stroke(6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        Text(
            text = "Park",
            color = Gray600,
            fontFamily = PaytoneOne,
            fontSize = 11.sp,
            modifier = Modifier.offset(x = w * (108f / 412f), y = h * (326f / 917f))
        )

        // Ibang tricycle
        MapPin(
            fill = Teal, tint = White,
            modifier = Modifier.offset(x = w * (30f / 412f) - 22.dp, y = h * (283f / 917f) - 22.dp)
        )

        // Ako (rider)
        Box(
            modifier = Modifier
                .offset(x = w * (388f / 412f) - 36.dp, y = h * (331f / 917f) - 36.dp)
                .size(72.dp)
                .background(Gold.copy(alpha = 0.25f), CircleShape)
        )
        MapPin(
            fill = Ink900, tint = Gold,
            modifier = Modifier.offset(x = w * (388f / 412f) - 22.dp, y = h * (331f / 917f) - 22.dp)
        )

        // Pin ng pasahero (may bilang)
        Box(
            modifier = Modifier
                .offset(x = w * (238f / 412f) - 16.dp, y = h * (172f / 917f) - 16.dp)
                .size(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .shadow(
                        4.dp,
                        RoundedCornerShape(
                            topStartPercent = 50, topEndPercent = 50,
                            bottomEndPercent = 50, bottomStartPercent = 0
                        )
                    )
                    .rotate(-45f)
                    .background(
                        Gold,
                        RoundedCornerShape(
                            topStartPercent = 50, topEndPercent = 50,
                            bottomEndPercent = 50, bottomStartPercent = 0
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .background(Ink900, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("2", color = White, fontFamily = PaytoneOne, fontSize = 11.sp)
            }
        }

        // ───── Live island (taas) ─────
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 8.dp, start = 24.dp, end = 24.dp)
                .fillMaxWidth()
                .shadow(12.dp, RoundedCornerShape(32.dp))
                .background(Ink900, RoundedCornerShape(32.dp))
                .padding(start = 8.dp, end = 20.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Teal, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(TrikeIcons.Users, null, tint = White, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f)) {
                Text("Picking up Andrea", color = White, fontFamily = PaytoneOne, fontSize = 15.sp)
                Text(
                    "Narra St. · 2 passengers",
                    color = Gray300,
                    fontFamily = Nunito,
                    fontSize = 12.sp
                )
            }
            Text("350 m", color = TealLight, fontFamily = PaytoneOne, fontSize = 20.sp)
        }

        // ───── Bottom sheet ─────
        val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .shadow(16.dp, sheetShape, spotColor = Ink900.copy(alpha = 0.3f))
                .background(White, sheetShape)
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 24.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(width = 40.dp, height = 4.dp)
                    .background(Gray200, RoundedCornerShape(2.dp))
            )
            Spacer(Modifier.height(16.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(TealSoft, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(TrikeIcons.Navigation, null, tint = Teal, modifier = Modifier.size(24.dp))
                }
                Column {
                    Text("Pick up Andrea", color = Ink900, fontFamily = PaytoneOne, fontSize = 18.sp)
                    Text(
                        "350 m away · about 2 minutes",
                        color = Gray600,
                        fontFamily = Nunito,
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Gray200)
            )
            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(TealSoft, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("AR", color = TealDeep, fontFamily = PaytoneOne, fontSize = 17.sp)
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Andrea Reyes", color = Ink900, fontFamily = PaytoneOne, fontSize = 18.sp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(TrikeIcons.Pin, null, tint = GoldDeep, modifier = Modifier.size(14.dp))
                        Text(
                            "Narra St., near Dorm 3",
                            color = Gray600,
                            fontFamily = Nunito,
                            fontSize = 13.sp
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(Gray100, CircleShape)
                        .clickable { },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(TrikeIcons.Message, "Message", tint = Ink900, modifier = Modifier.size(20.dp))
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(Teal, CircleShape)
                        .clickable { },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(TrikeIcons.Phone, "Call", tint = White, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Gray100, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(TrikeIcons.Users, null, tint = Gray600, modifier = Modifier.size(18.dp))
                Text(
                    text = "2 passengers · Heavy load · Cash",
                    color = Gray600,
                    fontFamily = Nunito,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f)
                )
                Text("₱30", color = GoldDeep, fontFamily = PaytoneOne, fontSize = 16.sp)
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Teal)
                    .clickable { onPickedUp() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
            ) {
                Icon(TrikeIcons.Check, null, tint = White, modifier = Modifier.size(20.dp))
                Text("I've picked them up", color = White, fontFamily = PaytoneOne, fontSize = 16.sp)
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = "Can't find the passenger?",
                color = Gray600,
                fontFamily = PaytoneOne,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onCantFind() }
            )
        }
    }
}

@Composable
private fun MapPin(fill: Color, tint: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(44.dp)
            .shadow(6.dp, CircleShape)
            .background(White, CircleShape)
            .padding(3.dp)
            .background(fill, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(TrikeIcons.Trike, null, tint = tint, modifier = Modifier.size(22.dp))
    }
}
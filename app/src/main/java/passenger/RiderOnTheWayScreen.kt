package com.batstate.triketrack.ui.passenger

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
import com.batstate.triketrack.ui.components.ConnectionBubble
import com.batstate.triketrack.ui.components.NavIsland
import com.batstate.triketrack.ui.components.NavTab
import com.batstate.triketrack.ui.components.PlateTag
import com.batstate.triketrack.ui.theme.Gold
import com.batstate.triketrack.ui.theme.GoldDeep
import com.batstate.triketrack.ui.theme.GoldSoft
import com.batstate.triketrack.ui.theme.Gray100
import com.batstate.triketrack.ui.theme.Gray200
import com.batstate.triketrack.ui.theme.Gray300
import com.batstate.triketrack.ui.theme.Gray500
import com.batstate.triketrack.ui.theme.Gray600
import com.batstate.triketrack.ui.theme.Ink800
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

@Composable
fun RiderOnTheWayScreen(
    passengers: Int = 2,
    heavyLoad: Boolean = true,
    total: Int = 30,
    onNavigate: (NavTab) -> Unit = {}
) {
    // Dark status bar icons, light ang mapa
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = (view.context as Activity).window
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = true
        onDispose { controller.isAppearanceLightStatusBars = false }
    }

    val paxText = if (passengers == 1) "1 passenger" else "$passengers passengers"
    val summary = buildString {
        append(paxText)
        if (heavyLoad) append(" · Heavy load")
        append(" · Pay cash")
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

            // Gold route papunta sa "You"
            val route = Path().apply {
                moveTo(238f * sx, 198f * sy)
                lineTo(372f * sx, 184f * sy)
                quadraticBezierTo(389f * sx, 182f * sy, 389f * sx, 200f * sy)
                lineTo(389f * sx, 322f * sy)
            }
            drawPath(
                route,
                Gold.copy(alpha = 0.3f),
                style = Stroke(14.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                route,
                Gold,
                style = Stroke(8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        Text(
            text = "Park",
            color = Gray600,
            fontFamily = PaytoneOne,
            fontSize = 11.sp,
            modifier = Modifier.offset(x = w * (108f / 412f), y = h * (326f / 917f))
        )

        // Ibang tricycles
        MapPin(
            fill = Teal, tint = White,
            modifier = Modifier.offset(x = w * (30f / 412f) - 22.dp, y = h * (283f / 917f) - 22.dp)
        )
        MapPin(
            fill = Gold, tint = Ink900,
            modifier = Modifier.offset(x = w * (114f / 412f) - 22.dp, y = h * (402f / 917f) - 22.dp)
        )

        // Rider na paparating
        Box(
            modifier = Modifier
                .offset(x = w * (389f / 412f) - 36.dp, y = h * (332f / 917f) - 36.dp)
                .size(72.dp)
                .background(Gold.copy(alpha = 0.25f), CircleShape)
        )
        MapPin(
            fill = Ink900, tint = Gold,
            modifier = Modifier.offset(x = w * (389f / 412f) - 22.dp, y = h * (332f / 917f) - 22.dp)
        )

        // "You are here"
        Box(
            modifier = Modifier
                .offset(x = w * (238f / 412f) - 28.dp, y = h * (198f / 917f) - 28.dp)
                .size(56.dp)
                .background(Teal.copy(alpha = 0.18f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(22.dp)
                    .border(3.dp, White, CircleShape)
                    .background(TealDeep, CircleShape)
            )
        }
        Box(
            modifier = Modifier
                .offset(x = w * (238f / 412f) - 45.dp, y = h * (141f / 917f))
                .width(90.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "You are here",
                color = White,
                fontFamily = Nunito,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                modifier = Modifier
                    .background(Ink900, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        // ───── Live island (taas) ─────
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 8.dp, start = 40.dp, end = 40.dp)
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
                    .background(Gold, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(TrikeIcons.Trike, null, tint = Ink900, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f)) {
                Text("Rider arriving", color = White, fontFamily = PaytoneOne, fontSize = 15.sp)
                Text(
                    "Ben Mercado · 4821 KX",
                    color = Gray300,
                    fontFamily = Nunito,
                    fontSize = 12.sp
                )
            }
            Text("3 min", color = Gold, fontFamily = PaytoneOne, fontSize = 20.sp)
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
                .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 118.dp)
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
                        .background(GoldSoft, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(TrikeIcons.Trike, null, tint = GoldDeep, modifier = Modifier.size(24.dp))
                }
                Column {
                    Text(
                        "Your rider is on the way",
                        color = Ink900,
                        fontFamily = PaytoneOne,
                        fontSize = 18.sp
                    )
                    Text(
                        "Arriving in about 3 minutes",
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
                        .background(Ink800, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("BM", color = Gold, fontFamily = PaytoneOne, fontSize = 17.sp)
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Ben Mercado", color = Ink900, fontFamily = PaytoneOne, fontSize = 18.sp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlateTag("4821 KX")
                        Text(
                            "Body no. GCH-07",
                            color = Gray500,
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
                    text = summary,
                    color = Gray600,
                    fontFamily = Nunito,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f)
                )
                Text("₱$total", color = GoldDeep, fontFamily = PaytoneOne, fontSize = 16.sp)
            }
        }

        // ───── Nav island + connection bubble ─────
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NavIsland(active = NavTab.Home, onSelect = onNavigate)
            ConnectionBubble()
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
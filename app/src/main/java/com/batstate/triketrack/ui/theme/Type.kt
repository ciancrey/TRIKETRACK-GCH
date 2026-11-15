package com.batstate.triketrack.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.batstate.triketrack.R

val PaytoneOne = FontFamily(
    Font(R.font.paytone_one_regular, FontWeight.Normal)
)

val Nunito = FontFamily(
    Font(R.font.nunito_regular, FontWeight.Normal),
    Font(R.font.nunito_medium, FontWeight.Medium),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold)
)

val Typography = Typography(
    headlineMedium = TextStyle(fontFamily = PaytoneOne, fontSize = 28.sp),
    titleLarge = TextStyle(fontFamily = PaytoneOne, fontSize = 22.sp),
    titleMedium = TextStyle(fontFamily = PaytoneOne, fontSize = 17.sp),
    bodyLarge = TextStyle(fontFamily = Nunito, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = Nunito, fontSize = 14.sp),
    bodySmall = TextStyle(fontFamily = Nunito, fontSize = 12.sp),
    labelMedium = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Medium, fontSize = 12.sp)
)
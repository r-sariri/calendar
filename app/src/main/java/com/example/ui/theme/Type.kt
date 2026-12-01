package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val VazirmatnFontFamily = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_semibold, FontWeight.SemiBold),
    Font(R.font.vazirmatn_bold, FontWeight.Bold)
)

val EstedadFontFamily = FontFamily(
    Font(R.font.estedad_medium, FontWeight.Normal),
    Font(R.font.estedad_medium, FontWeight.Medium),
    Font(R.font.estedad_semibold, FontWeight.SemiBold),
    Font(R.font.estedad_bold, FontWeight.Bold)
)

fun buildMahnegarTypography(scale: Float = 1.0f): Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = EstedadFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (34f * scale).sp,
        lineHeight = (44f * scale).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = EstedadFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (23f * scale).sp,
        lineHeight = (33f * scale).sp
    ),
    titleLarge = TextStyle(
        fontFamily = EstedadFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (20f * scale).sp,
        lineHeight = (29f * scale).sp
    ),
    titleMedium = TextStyle(
        fontFamily = EstedadFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (17f * scale).sp,
        lineHeight = (26f * scale).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (16f * scale).sp,
        lineHeight = (25.6f * scale).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (15f * scale).sp,
        lineHeight = (24f * scale).sp
    ),
    labelLarge = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (15f * scale).sp,
        lineHeight = (22f * scale).sp
    ),
    labelMedium = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (14f * scale).sp,
        lineHeight = (20f * scale).sp
    ),
    labelSmall = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (13.5f * scale).sp,
        lineHeight = (19.5f * scale).sp
    )
)

val BanooTypography = buildMahnegarTypography(1.0f)

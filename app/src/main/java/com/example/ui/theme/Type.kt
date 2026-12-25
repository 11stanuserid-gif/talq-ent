package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

// System SansSerif supports true 400/500/600/700 weights (bundled inter.ttf is static Regular-only)
val InterFontFamily = FontFamily.SansSerif

val SourceCodeProFontFamily = FontFamily(
    Font(R.font.source_code_pro, FontWeight.Normal),
    Font(R.font.source_code_pro, FontWeight.Medium)
)

fun talqentTypography(scaleFactor: Float = 1.0f): Typography = Typography(
    displaySmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (30f * scaleFactor).sp,
        lineHeight = (36f * scaleFactor).sp,
        letterSpacing = (-0.6).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (28f * scaleFactor).sp,
        lineHeight = (34f * scaleFactor).sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (21f * scaleFactor).sp,
        lineHeight = (27f * scaleFactor).sp,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (18f * scaleFactor).sp,
        lineHeight = (24f * scaleFactor).sp,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (17f * scaleFactor).sp,
        lineHeight = (23f * scaleFactor).sp,
        letterSpacing = (-0.1).sp
    ),
    titleMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (16f * scaleFactor).sp,
        lineHeight = (22f * scaleFactor).sp,
        letterSpacing = (-0.1).sp
    ),
    titleSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (14f * scaleFactor).sp,
        lineHeight = (20f * scaleFactor).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (16f * scaleFactor).sp,
        lineHeight = (22f * scaleFactor).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (15f * scaleFactor).sp,
        lineHeight = (21f * scaleFactor).sp
    ),
    bodySmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (13f * scaleFactor).sp,
        lineHeight = (18f * scaleFactor).sp
    ),
    labelLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (14f * scaleFactor).sp,
        lineHeight = (18f * scaleFactor).sp
    ),
    labelMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (12f * scaleFactor).sp,
        lineHeight = (16f * scaleFactor).sp,
        letterSpacing = 0.1.sp
    ),
    labelSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (11f * scaleFactor).sp,
        lineHeight = (14f * scaleFactor).sp,
        letterSpacing = 0.2.sp
    )
)

val MonoLabelStyle = TextStyle(
    fontFamily = SourceCodeProFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 16.sp
)

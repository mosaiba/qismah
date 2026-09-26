package com.example.qismah.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.qismah.R

/**
 * خط IBM Plex Sans Arabic — يدعم العربية بالكامل.
 * ملاحظة مهمة: letterSpacing = صفر دائماً، لأن تباعد الحروف يكسر
 * اتصال الحروف العربية ويشوّه النص.
 */
val PlexAr = FontFamily(
    Font(R.font.plex_ar_regular, FontWeight.Normal),
    Font(R.font.plex_ar_medium, FontWeight.Medium),
    Font(R.font.plex_ar_semibold, FontWeight.SemiBold),
    Font(R.font.plex_ar_bold, FontWeight.Bold)
)

private fun arabicStyle(
    weight: FontWeight,
    size: Int,
    line: Int
) = TextStyle(
    fontFamily = PlexAr,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = 0.sp
)

val Typography = Typography(
    displayLarge = arabicStyle(FontWeight.Bold, 40, 48),
    displayMedium = arabicStyle(FontWeight.Bold, 34, 42),
    headlineLarge = arabicStyle(FontWeight.Bold, 26, 34),
    headlineMedium = arabicStyle(FontWeight.SemiBold, 22, 30),
    headlineSmall = arabicStyle(FontWeight.SemiBold, 19, 26),
    titleLarge = arabicStyle(FontWeight.Bold, 18, 26),
    titleMedium = arabicStyle(FontWeight.SemiBold, 16, 24),
    titleSmall = arabicStyle(FontWeight.Medium, 14, 20),
    bodyLarge = arabicStyle(FontWeight.Normal, 16, 26),
    bodyMedium = arabicStyle(FontWeight.Normal, 14, 22),
    bodySmall = arabicStyle(FontWeight.Normal, 12, 18),
    labelLarge = arabicStyle(FontWeight.Medium, 14, 20),
    labelMedium = arabicStyle(FontWeight.Medium, 12, 18),
    labelSmall = arabicStyle(FontWeight.Medium, 11, 16)
)

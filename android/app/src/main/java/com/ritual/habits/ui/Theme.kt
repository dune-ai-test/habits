/* =========================================================
   Ritual — palette & type
   ========================================================= */
package com.ritual.habits.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/* ---------------- Palette ---------------- */

val Paper = Color(0xFFF2F2F7)
val PaperWarm = Color(0xFFF7F4F0)
val Ink = Color(0xFF1C1C1E)
val Muted = Color(0xFF8E8E93)
val Rule = Color(0xFFE5E5EA)
val RuleStrong = Color(0xFFC7C7CC)
val Accent = Color(0xFFC7451F)
val AccentSoft = Color(0xFFF3DED6)
val AccentDeep = Color(0xFF9E3416)
val Danger = Color(0xFFE0342A)
val Card = Color(0xFFFFFFFF)
val Fill = Color(0x14767680)
val FillStrong = Color(0x26767680)
val Sep = Color(0x223C3C43)
val GlassWhite = Color(0xF2FFFFFF)
val Heat0 = Color(0xFFEDEDF1)
val Heat1 = Color(0xFFF6D8CC)
val Heat2 = Color(0xFFEDA98F)
val Heat3 = Color(0xFFDC6A44)
val Heat4 = Color(0xFFC7451F)

val PaperGradient = Brush.verticalGradient(
    listOf(Color(0xFFF8F6F3), Color(0xFFF2F2F7))
)

/* ---------------- Type ---------------- */

private val Sans = FontFamily.SansSerif

val RitualTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 23.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 24.sp
    ),
    titleSmall = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.1).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodySmall = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.7.sp
    )
)

@Composable
fun RitualTheme(content: @Composable () -> Unit) {
    // The ritual is paper-light by design, even when the system is dark.
    val colors = lightColorScheme(
        primary = Accent,
        onPrimary = Color.White,
        primaryContainer = AccentSoft,
        onPrimaryContainer = AccentDeep,
        secondary = Ink,
        onSecondary = Color.White,
        background = Paper,
        onBackground = Ink,
        surface = Card,
        onSurface = Ink,
        surfaceVariant = Paper,
        onSurfaceVariant = Muted,
        outline = RuleStrong,
        outlineVariant = Rule,
        error = Danger,
        onError = Color.White,
        scrim = Color.Black
    )
    MaterialTheme(
        colorScheme = colors,
        typography = RitualTypography,
        content = content
    )
}

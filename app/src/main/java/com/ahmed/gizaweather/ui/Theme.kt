package com.ahmed.gizaweather.ui

import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp

/** Dark sky palette: deep night blue + sky-blue accent. */
data class Palette(
    val background: Color,
    val card: Color,
    val cardBorder: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val accentSoft: Color,
    val warn: Color,
)

val DarkPalette = Palette(
    background = Color(0xFF0B1220),
    card = Color(0xFF16213A),
    cardBorder = Color(0xFF24365A),
    text = Color(0xFFF2F6FC),
    muted = Color(0xFF9DB2CE),
    accent = Color(0xFF5EB8F0),
    accentSoft = Color(0xFF1D3A5C),
    warn = Color(0xFFFFB020),
)

val LocalPalette = staticCompositionLocalOf { DarkPalette }

private val ColorScheme = darkColorScheme(
    primary = DarkPalette.accent,
    onPrimary = Color(0xFF06222F),
    background = DarkPalette.background,
    surface = DarkPalette.card,
    onBackground = DarkPalette.text,
    onSurface = DarkPalette.text,
)

private val AppTypography = Typography(
    displayLarge = TextStyle(fontSize = 76.sp, fontWeight = FontWeight.Bold),
    headlineMedium = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    labelMedium = TextStyle(fontSize = 13.sp),
)

@Composable
fun GizaWeatherTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalPalette provides DarkPalette) {
        MaterialTheme(
            colorScheme = ColorScheme,
            typography = AppTypography,
            content = content,
        )
    }
}

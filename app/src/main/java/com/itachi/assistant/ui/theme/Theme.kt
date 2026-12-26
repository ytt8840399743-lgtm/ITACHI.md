package com.itachi.assistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object ItachiColors {
    val Background = Color(0xFF07070B)
    val Graphite = Color(0xFF0D0D14)
    val Surface = Color(0xFF12121A)
    val SurfaceVariant = Color(0xFF191924)
    val CardElevated = Color(0xFF1F1F2E)
    val Crimson = Color(0xFFD92638)
    val CrimsonDark = Color(0xFF8C1420)
    val CrimsonGlow = Color(0xFFFF4D5A)
    val PurpleAccent = Color(0xFF8B5CF6)
    val PurpleSoft = Color(0xFFA78BFA)
    val TextPrimary = Color(0xFFF4F4F8)
    val TextSecondary = Color(0xFFA3A3B8)
    val TextMuted = Color(0xFF6E6E85)
    val Success = Color(0xFF34D399)
    val Warning = Color(0xFFFBBF24)
    val Error = Color(0xFFFF5C6C)
    val Offline = Color(0xFF64748B)
    val Outline = Color(0xFF282838)
}

private val DarkScheme = darkColorScheme(
    primary = ItachiColors.Crimson,
    secondary = ItachiColors.PurpleAccent,
    tertiary = ItachiColors.CrimsonGlow,
    background = ItachiColors.Background,
    surface = ItachiColors.Surface,
    surfaceVariant = ItachiColors.SurfaceVariant,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = ItachiColors.TextPrimary,
    onSurface = ItachiColors.TextPrimary,
    onSurfaceVariant = ItachiColors.TextSecondary,
    error = ItachiColors.Error,
    outline = ItachiColors.Outline
)

private val ItachiTypography = Typography(
    titleLarge = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp,
        color = ItachiColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.4.sp,
        color = ItachiColors.TextPrimary
    ),
    titleSmall = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.5.sp,
        color = ItachiColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = ItachiColors.TextPrimary
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 17.sp,
        color = ItachiColors.TextSecondary
    ),
    labelLarge = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.3.sp
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun ItachiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkScheme,
        typography = ItachiTypography,
        content = content
    )
}

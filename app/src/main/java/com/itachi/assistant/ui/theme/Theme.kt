package com.itachi.assistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object ItachiColors {
    val Background = Color(0xFF09090D)
    val Surface = Color(0xFF13131A)
    val SurfaceVariant = Color(0xFF1C1C26)
    val Crimson = Color(0xFFD92638)
    val CrimsonGlow = Color(0xFFFF4D5A)
    val TextPrimary = Color(0xFFF2F2F7)
    val TextSecondary = Color(0xFFA0A0B2)
    val Success = Color(0xFF34D399)
    val Warning = Color(0xFFFBBF24)
    val Outline = Color(0xFF2B2B3A)
}

private val DarkScheme = darkColorScheme(
    primary = ItachiColors.Crimson,
    secondary = ItachiColors.CrimsonGlow,
    background = ItachiColors.Background,
    surface = ItachiColors.Surface,
    surfaceVariant = ItachiColors.SurfaceVariant,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = ItachiColors.TextPrimary,
    onSurface = ItachiColors.TextPrimary,
    onSurfaceVariant = ItachiColors.TextSecondary,
    outline = ItachiColors.Outline
)

@Composable
fun ItachiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkScheme,
        content = content
    )
}

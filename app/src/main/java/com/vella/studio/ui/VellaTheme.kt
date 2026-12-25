package com.vella.studio.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object VellaColors {
    val Bg = Color(0xFF0A0D12)
    val Surface = Color(0xFF131922)
    val SurfaceAlt = Color(0xFF1A222E)
    val Border = Color(0x26FFFFFF)
    val Emerald = Color(0xFF34D399)
    val EmeraldSoft = Color(0x2434D399)
    val Gold = Color(0xFFFBBF24)
    val TextPrimary = Color(0xFFF3F6F9)
    val TextMuted = Color(0xFF94A3B8)
    val Danger = Color(0xFFF87171)
}

private val VellaDarkScheme = darkColorScheme(
    primary = VellaColors.Emerald,
    onPrimary = Color(0xFF04140D),
    background = VellaColors.Bg,
    surface = VellaColors.Surface,
    onBackground = VellaColors.TextPrimary,
    onSurface = VellaColors.TextPrimary
)

@Composable
fun VellaStudioTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = VellaDarkScheme, content = content)
}

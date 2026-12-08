package com.challenge20h.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ObsidianBg = Color(0xFF0D1117)
val SurfaceCard = Color(0xFF161B22)
val SurfaceElevated = Color(0xFF21262D)
val ElectricCyan = Color(0xFF00E5FF)
val AmberGold = Color(0xFFFFB300)
val EmeraldDone = Color(0xFF00E676)
val TextPrimary = Color(0xFFF0F6FC)
val TextSecondary = Color(0xFF8B949E)

private val DarkColors = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color(0xFF001F24),
    secondary = AmberGold,
    tertiary = EmeraldDone,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary
)

@Composable
fun Timer20hTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        content = content
    )
}

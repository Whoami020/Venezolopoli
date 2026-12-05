package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

private val LightColors = lightColorScheme(
    primary = EmeraldFelt,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD0F0E0),
    onPrimaryContainer = EmeraldFeltDark,
    secondary = PrestigeGold,
    onSecondary = InkCharcoal,
    secondaryContainer = PrestigeGoldLight,
    onSecondaryContainer = Color(0xFF3E2D00),
    tertiary = CrimsonAccent,
    onTertiary = Color.White,
    background = BoardIvory,
    onBackground = InkCharcoal,
    surface = BoardIvory,
    onSurface = InkCharcoal,
    surfaceVariant = BoardCream,
    onSurfaceVariant = MutedSage,
    outline = Color(0xFFC8BEAA)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4CC393),
    onPrimary = EmeraldFeltDark,
    primaryContainer = EmeraldFelt,
    onPrimaryContainer = Color(0xFFD0F0E0),
    secondary = PrestigeGold,
    onSecondary = InkCharcoal,
    secondaryContainer = Color(0xFF5A4300),
    onSecondaryContainer = PrestigeGoldLight,
    tertiary = Color(0xFFEF6B6B),
    onTertiary = Color(0xFF410002),
    background = Color(0xFF0E1813),
    onBackground = Color(0xFFECF3EE),
    surface = Color(0xFF14221B),
    onSurface = Color(0xFFECF3EE),
    surfaceVariant = Color(0xFF1D3027),
    onSurfaceVariant = Color(0xFFA7BCB0),
    outline = Color(0xFF364F43)
)

val MonopolioShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun MonopolioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = MonopolioTypography,
        shapes = MonopolioShapes,
        content = content
    )
}

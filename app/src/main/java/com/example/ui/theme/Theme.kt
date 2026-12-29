package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val GanaDarkColorScheme = darkColorScheme(
    primary = Neon,
    onPrimary = Color(0xFF031019),
    primaryContainer = Color(0xFF0E3446),
    onPrimaryContainer = NeonSoft,
    secondary = Gold,
    onSecondary = Color(0xFF1F1403),
    secondaryContainer = Color(0xFF332610),
    onSecondaryContainer = GoldSoft,
    tertiary = Rose,
    onTertiary = Color(0xFF1D0416),
    background = Ink,
    onBackground = TextPrimary,
    surface = Ink800,
    onSurface = TextPrimary,
    surfaceVariant = Ink700,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle,
    outlineVariant = BorderStrong,
    error = Danger,
    onError = Color.White,
)

val GanaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun GanaManiaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GanaDarkColorScheme,
        typography = GanaTypography,
        shapes = GanaShapes,
        content = content,
    )
}

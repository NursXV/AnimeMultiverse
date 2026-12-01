package com.example.animemultiverse.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Тёмная неоновая схема. Светлая тема и dynamic color намеренно отключены:
 * игра должна выглядеть одинаково на всех устройствах.
 */
private val NeonDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = NeonVoid,
    primaryContainer = NeonSurfaceElevated,
    onPrimaryContainer = NeonCyan,
    secondary = NeonMagenta,
    onSecondary = NeonVoid,
    secondaryContainer = NeonSurfaceElevated,
    onSecondaryContainer = NeonMagenta,
    tertiary = NeonViolet,
    onTertiary = Color.Black,
    background = NeonVoid,
    onBackground = TextPrimary,
    surface = NeonSurface,
    onSurface = TextPrimary,
    surfaceVariant = NeonSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = NeonOutline,
    error = DangerRed,
    onError = Color.White,
)

private val NeonShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AnimeMultiverseTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NeonDarkColorScheme,
        typography = Typography,
        shapes = NeonShapes,
        content = content,
    )
}
package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = IgBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF0A2E4D),
    onPrimaryContainer = Color(0xFFD0EAFF),
    secondary = IgMagenta,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF3A1629),
    onSecondaryContainer = Color(0xFFFFD8E9),
    tertiary = IgOrange,
    onTertiary = Color.White,
    background = IgDarkBackground,
    onBackground = IgDarkInk,
    surface = IgDarkSurface,
    onSurface = IgDarkInk,
    surfaceVariant = IgDarkSurfaceVariant,
    onSurfaceVariant = IgDarkMuted,
    outline = IgDarkOutline,
    outlineVariant = Color(0xFF222222)
)

private val LightColorScheme = lightColorScheme(
    primary = IgBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF004B7C),
    secondary = IgMagenta,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFCE7F3),
    onSecondaryContainer = Color(0xFF831843),
    tertiary = IgOrange,
    onTertiary = Color.White,
    background = IgLightBackground,
    onBackground = IgLightInk,
    surface = IgLightSurface,
    onSurface = IgLightInk,
    surfaceVariant = IgLightSurfaceVariant,
    onSurfaceVariant = IgLightMuted,
    outline = IgLightOutline,
    outlineVariant = Color(0xFFEFEFEF)
)

val NabdShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun NabdTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = NabdShapes,
        content = content
    )
}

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

private val DeerDarkColorScheme = darkColorScheme(
    primary = DeerCyan,
    onPrimary = DeerOnAccent,
    primaryContainer = DeerSurfaceElevated,
    onPrimaryContainer = DeerCyan,
    secondary = DeerViolet,
    onSecondary = DeerTextPrimary,
    secondaryContainer = DeerVioletDeep,
    onSecondaryContainer = DeerTextPrimary,
    tertiary = DeerRose,
    onTertiary = DeerTextPrimary,
    background = DeerObsidian,
    onBackground = DeerTextPrimary,
    surface = DeerSurface,
    onSurface = DeerTextPrimary,
    surfaceVariant = DeerSurfaceElevated,
    onSurfaceVariant = DeerTextSecondary,
    outline = DeerBorder,
    outlineVariant = DeerBorder.copy(alpha = 0.6f),
    error = DeerError,
    onError = DeerTextPrimary
)

private val DeerLightColorScheme = lightColorScheme(
    primary = Color(0xFF007A8C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6F7FA),
    onPrimaryContainer = Color(0xFF004F5C),
    secondary = Color(0xFF6D28D9),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF4C1D95),
    tertiary = Color(0xFFE11D74),
    onTertiary = Color.White,
    background = Color(0xFFF3F6FB),
    onBackground = Color(0xFF0B1220),
    surface = Color.White,
    onSurface = Color(0xFF0B1220),
    surfaceVariant = Color(0xFFE8EEF7),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFD92D4C),
    onError = Color.White
)

val DeerShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun DeerTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (useDark) DeerDarkColorScheme else DeerLightColorScheme,
        typography = Typography,
        shapes = DeerShapes,
        content = content
    )
}

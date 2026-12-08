package com.shizuku.aioperator.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF007AFF),      // Electric Blue
    onPrimary = Color(0xFF0D0D0D),    // Graphite
    primaryContainer = Color(0xFF0052A3),
    onPrimaryContainer = Color(0xFFE6F2FF),
    secondary = Color(0xFF4DD0E1),    // Cyan
    onSecondary = Color(0xFF0D0D0D),
    secondaryContainer = Color(0xFF00838F),
    onSecondaryContainer = Color(0xFFF0FAFC),
    tertiary = Color(0xFF4DD0E1),
    onTertiary = Color(0xFF0D0D0D),
    tertiaryContainer = Color(0xFF00ACC1),
    onTertiaryContainer = Color(0xFFF7FCFD),
    error = Color(0xFFCF6679),
    onError = Color(0xFF0D0D0D),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFCEEEE),
    background = Color(0xFF0D0D0D),   // Graphite 900
    onBackground = Color(0xFFE0E0E0), // Graphite 50
    surface = Color(0xFF1A1A1A),      // Graphite 800
    onSurface = Color(0xFFE0E0E0),
    surfaceVariant = Color(0xFF262626), // Graphite 700
    onSurfaceVariant = Color(0xFF8C8C8C), // Graphite 200
    outline = Color(0xFF525252),      // Graphite 400
    outlineVariant = Color(0xFF404040), // Graphite 500
    shadow = Color(0xFF0D0D0D),
    scrim = Color(0xFF0D0D0D),
    inverseSurface = Color(0xFFE0E0E0),
    inverseOnSurface = Color(0xFF0D0D0D),
    inversePrimary = Color(0xFF0052A3)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0066CC),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCCE5FF),
    onPrimaryContainer = Color(0xFF002B5C),
    secondary = Color(0xFF00838F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0F7FA),
    onSecondaryContainer = Color(0xFF006064),
    tertiary = Color(0xFF00ACC1),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFB2EBF2),
    onTertiaryContainer = Color(0xFF006064),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF5F5F5),
    onBackground = Color(0xFF1A1A1A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1A1A),
    surfaceVariant = Color(0xFFE0E0E0),
    onSurfaceVariant = Color(0xFF404040),
    outline = Color(0xFF8C8C8C),
    outlineVariant = Color(0xFFB3B3B3),
    shadow = Color(0xFF000000),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFF262626),
    inverseOnSurface = Color(0xFFE0E0E0),
    inversePrimary = Color(0xFF66B2FF)
)

@Composable
fun Theme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = Shapes,
        content = content
    )
}

// Expose colorScheme for easy access
val colorScheme: androidx.compose.material3.ColorScheme
    @Composable
    get() = MaterialTheme.colorScheme

val typography: androidx.compose.material3.Typography
    @Composable
    get() = MaterialTheme.typography

val shapes: androidx.compose.material3.Shapes
    @Composable
    get() = MaterialTheme.shapes

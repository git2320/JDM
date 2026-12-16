package com.git2320.JDM.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF4D6D),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF4C1626),
    onPrimaryContainer = Color(0xFFFFD9E0),
    secondary = Color(0xFFFFB020),
    onSecondary = Color(0xFF1F1400),
    secondaryContainer = Color(0xFF46320A),
    onSecondaryContainer = Color(0xFFFFE2B0),
    tertiary = Color(0xFF4FD1C5),
    onTertiary = Color(0xFF003733),
    tertiaryContainer = Color(0xFF0F3D3A),
    onTertiaryContainer = Color(0xFFB8F5EF),
    background = Color(0xFF0B0D12),
    onBackground = Color(0xFFF2F4F8),
    surface = Color(0xFF121722),
    onSurface = Color(0xFFF2F4F8),
    surfaceVariant = Color(0xFF1C2433),
    onSurfaceVariant = Color(0xFFA8B3C7),
    surfaceContainer = Color(0xFF161C29),
    surfaceContainerHigh = Color(0xFF1B2332),
    surfaceContainerHighest = Color(0xFF202A3C),
    outline = Color(0xFF35425A),
    outlineVariant = Color(0xFF263145),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF2A0606),
    errorContainer = Color(0xFF4A1515),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFFD81E45),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDADF),
    onPrimaryContainer = Color(0xFF3E0010),
    secondary = Color(0xFFB45309),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFE2C2),
    onSecondaryContainer = Color(0xFF3B1A00),
    tertiary = Color(0xFF0F766E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFB8F5EF),
    onTertiaryContainer = Color(0xFF00201D),
    background = Color(0xFFF6F7FB),
    onBackground = Color(0xFF111827),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFECEFF6),
    onSurfaceVariant = Color(0xFF4B5563),
    surfaceContainer = Color(0xFFF1F3F9),
    surfaceContainerHigh = Color(0xFFE9ECF4),
    surfaceContainerHighest = Color(0xFFE1E5EF),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFB91C1C),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

@Composable
fun JdmTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography(),
        content = content
    )
}

package com.git2320.JDM.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFFF26A0F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFE3D1),
    onPrimaryContainer = Color(0xFF5A2200),
    secondary = Color(0xFFFB8C3C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFE8D9),
    onSecondaryContainer = Color(0xFF3E1A00),
    tertiary = Color(0xFF16B6C8),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD4F4F8),
    onTertiaryContainer = Color(0xFF00363C),
    background = Color(0xFFF2F3F7),
    onBackground = Color(0xFF1D2129),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1D2129),
    surfaceVariant = Color(0xFFF1F2F6),
    onSurfaceVariant = Color(0xFF6B7280),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF7F8FA),
    surfaceContainerHighest = Color(0xFFEEF0F4),
    outline = Color(0xFFE2E5EC),
    outlineVariant = Color(0xFFECEEF3),
    error = Color(0xFFD93025),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFCE8E6),
    onErrorContainer = Color(0xFF7A1A12)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF8A3D),
    onPrimary = Color(0xFF2B1200),
    primaryContainer = Color(0xFF4A260F),
    onPrimaryContainer = Color(0xFFFFDBC6),
    secondary = Color(0xFFFFA867),
    onSecondary = Color(0xFF2B1200),
    secondaryContainer = Color(0xFF3E2410),
    onSecondaryContainer = Color(0xFFFFE2CC),
    tertiary = Color(0xFF4FD1DF),
    onTertiary = Color(0xFF00363C),
    tertiaryContainer = Color(0xFF0F3D3A),
    onTertiaryContainer = Color(0xFFB8F5EF),
    background = Color(0xFF121418),
    onBackground = Color(0xFFF1F2F5),
    surface = Color(0xFF1C1F24),
    onSurface = Color(0xFFF1F2F5),
    surfaceVariant = Color(0xFF272B33),
    onSurfaceVariant = Color(0xFFA7AEB8),
    surfaceContainer = Color(0xFF1C1F24),
    surfaceContainerHigh = Color(0xFF22262D),
    surfaceContainerHighest = Color(0xFF2A2F38),
    outline = Color(0xFF3A414D),
    outlineVariant = Color(0xFF2C323B),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF2A0606),
    errorContainer = Color(0xFF4A1515),
    onErrorContainer = Color(0xFFFFDAD6)
)

@Composable
fun JdmTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography(),
        content = content
    )
}

package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.data.preferences.AppThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = TerminalCyan,
    onPrimary = Color(0xFF00363D),
    primaryContainer = Color(0xFF004F58),
    onPrimaryContainer = Color(0xFF80F2FF),
    secondary = TerminalGreen,
    onSecondary = Color(0xFF003822),
    secondaryContainer = Color(0xFF005234),
    onSecondaryContainer = Color(0xFF6CF8B2),
    tertiary = TerminalAmber,
    onTertiary = Color(0xFF452B00),
    background = SlateDark950,
    onBackground = Color(0xFFE6EDF3),
    surface = SlateDark900,
    onSurface = Color(0xFFE6EDF3),
    surfaceVariant = SlateDark800,
    onSurfaceVariant = Color(0xFFC9D1D9),
    outline = SlateDark600,
    outlineVariant = SlateDark700,
    error = TerminalRed,
    onError = Color(0xFF690005)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF006877),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFA1EFFF),
    onPrimaryContainer = Color(0xFF001F25),
    secondary = Color(0xFF006C47),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF8CF5C2),
    onSecondaryContainer = Color(0xFF002113),
    tertiary = Color(0xFF825500),
    onTertiary = Color.White,
    background = Color(0xFFF6F8FA),
    onBackground = Color(0xFF1F2328),
    surface = Color.White,
    onSurface = Color(0xFF1F2328),
    surfaceVariant = Color(0xFFEAEEF2),
    onSurfaceVariant = Color(0xFF57606A),
    outline = Color(0xFFD0D7DE),
    outlineVariant = Color(0xFFD8DEE4),
    error = Color(0xFFBA1A1A),
    onError = Color.White
)

private val AmberColorScheme = darkColorScheme(
    primary = AmberPrimary,
    onPrimary = Color(0xFF3E2700),
    primaryContainer = Color(0xFF593A00),
    onPrimaryContainer = Color(0xFFFFDF9E),
    secondary = AmberSecondary,
    onSecondary = Color(0xFF432C00),
    secondaryContainer = Color(0xFF604100),
    onSecondaryContainer = Color(0xFFFFE082),
    tertiary = Color(0xFFFF8F00),
    onTertiary = Color(0xFF3E2000),
    background = AmberDark950,
    onBackground = AmberCream,
    surface = AmberDark900,
    onSurface = AmberCream,
    surfaceVariant = AmberDark800,
    onSurfaceVariant = AmberCreamMuted,
    outline = AmberDark600,
    outlineVariant = AmberDark700,
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF680005)
)

@Composable
fun TermuxDeckTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        AppThemeMode.DARK -> DarkColorScheme
        AppThemeMode.LIGHT -> LightColorScheme
        AppThemeMode.AMBER -> AmberColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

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

@Composable
fun TermuxDeckTheme(
    darkTheme: Boolean = true, // Dark mode by default for terminal app
    dynamicColor: Boolean = false, // Keep sleek custom terminal colors
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Terminal Deck Dark Palette (Oscuro)
val SlateDark950 = Color(0xFF090D12)
val SlateDark900 = Color(0xFF0D1117)
val SlateDark800 = Color(0xFF161B22)
val SlateDark700 = Color(0xFF21262D)
val SlateDark600 = Color(0xFF30363D)

// Terminal Neon Accents
val TerminalCyan = Color(0xFF00E5FF)
val TerminalCyanVariant = Color(0xFF06B6D4)
val TerminalGreen = Color(0xFF10B981)
val TerminalGreenBright = Color(0xFF00FF9D)
val TerminalAmber = Color(0xFFF59E0B)
val TerminalRed = Color(0xFFEF4444)
val TerminalBlue = Color(0xFF3B82F6)
val TerminalPurple = Color(0xFF8B5CF6)

// Amber Warm Dark Palette (Ámbar)
val AmberDark950 = Color(0xFF120E08)
val AmberDark900 = Color(0xFF1A140B)
val AmberDark800 = Color(0xFF261E13)
val AmberDark700 = Color(0xFF34291B)
val AmberDark600 = Color(0xFF4A3C2A)
val AmberPrimary = Color(0xFFFFB300)
val AmberSecondary = Color(0xFFFFCA28)
val AmberCream = Color(0xFFFFF8E7)
val AmberCreamMuted = Color(0xFFD7C4A5)

// Button Palettes (Predefined Hexes)
val PaletteColors = listOf(
    "#10B981", // Esmeralda
    "#06B6D4", // Cian
    "#3B82F6", // Azul
    "#6366F1", // Índigo
    "#8B5CF6", // Violeta
    "#EC4899", // Rosa
    "#EF4444", // Rojo
    "#F59E0B", // Ámbar
    "#14B8A6", // Verde azulado
    "#64748B"  // Pizarra
)

fun parseHexColor(hex: String, defaultColor: Color = TerminalGreen): Color {
    return try {
        val clean = hex.removePrefix("#")
        val colorInt = if (clean.length == 6) {
            (0xFF000000 or clean.toLong(16)).toInt()
        } else if (clean.length == 8) {
            clean.toLong(16).toInt()
        } else {
            return defaultColor
        }
        Color(colorInt)
    } catch (_: Exception) {
        defaultColor
    }
}

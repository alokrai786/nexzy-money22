package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.utils.ThemeMode

// CompositionLocal to provide current dark theme state across the entire composition tree
val LocalIsDarkTheme = compositionLocalOf { false }
val LocalThemeMode = compositionLocalOf { ThemeMode.LIGHT }

// Static constants for fallback or non-composable uses
val StaticDarkBg = Color(0xFF0A0F1D)
val StaticDarkSurface = Color(0xFF10172A)
val StaticDarkSurfaceElevated = Color(0xFF162238)
val StaticLightBg = Color(0xFFF8FAFC)
val StaticLightSurface = Color(0xFFFFFFFF)
val StaticLightSurfaceElevated = Color(0xFFFFFFFF)

// -------------------------------------------------------------
// GEN-Z FIROZI (TURQUOISE/CYAN) & ELECTRIC PINK COLOR TOKENS
// -------------------------------------------------------------
val FiroziPrimary = Color(0xFF0891B2) // Rich high-contrast Firozi for text & buttons
val FiroziElectric = Color(0xFF06B6D4) // Bright Cyber Firozi
val FiroziNeon = Color(0xFF00F2FE) // Electric Neon Cyan Firozi for Dark Mode
val FiroziSoft = Color(0xFFE0F2FE) // Soft Ice Firozi for Light Mode cards
val FiroziDark = Color(0xFF0E7490) // Deep Firozi

val GenZPink = Color(0xFFEC4899) // Pop Gen-Z Pink
val GenZPinkNeon = Color(0xFFFF2E93) // Electric Cyber Hot Pink
val GenZPinkSoft = Color(0xFFFCE7F3) // Soft Pastel Pink
val GenZPinkDark = Color(0xFFDB2777) // Deep Fuchsia Pink

// Primary brand colors (Firozi palette for universal chart/icon/button consistency)
val EmeraldPrimary = Color(0xFF0891B2) // Rich Firozi
val EmeraldLight = Color(0xFF06B6D4)   // Bright Cyber Firozi
val EmeraldDark = Color(0xFF0E7490)    // Deep Firozi

// High-energy accents (Gen-Z Vibrant Pink)
val LimeAccent = Color(0xFFEC4899)     // Pop Gen-Z Pink
val LimeBright = Color(0xFFFF2E93)     // Electric Cyber Pink
val SageGreen = Color(0xFF38BDF8)      // Sky Firozi
val MintGreen = Color(0xFFE0F2FE)      // Soft Ice Firozi

// Complementary financial chart colors
val CyanAccent = Color(0xFF06B6D4)
val BlueAccent = Color(0xFF38BDF8)
val IndigoAccent = Color(0xFF818CF8)
val AmberAccent = Color(0xFFF59E0B)
val RoseExpense = Color(0xFFF43F5E)

// -------------------------------------------------------------
// DYNAMIC THEME-AWARE SURFACES (RESOLVE AUTOMATICALLY VIA LocalIsDarkTheme)
// -------------------------------------------------------------

val DarkBg: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0xFF0A0F1D) else Color(0xFFF8FAFC)

val DarkSurface: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0xFF10172A) else Color(0xFFFFFFFF)

val DarkSurfaceElevated: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0xFF162238) else Color(0xFFFFFFFF)

// Glassmorphism surfaces & borders
val GlassCardBg: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0xEE10172A) else Color(0xFFFFFFFF)

val GlassCardBgLight: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0xCC162238) else Color(0xFFF8FAFC)

val GlassBorderEmerald: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0x4400F2FE) else Color(0x330891B2)

val GlassBorderPink: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0x44FF2E93) else Color(0x33EC4899)

val GlassBorderSubtle: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0x1FFFFFFF) else Color(0xFFE2E8F0)

val GlassBorderActive: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0x66FF2E93) else Color(0xFFEC4899)

// Text tokens
val TextPrimary: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0xFFF8FAFC) else Color(0xFF0F172A)

val TextSecondary: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0xFF94A3B8) else Color(0xFF475569)

val TextMuted = Color(0xFF64748B)

val TextGreen: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0xFF00F2FE) else Color(0xFF0891B2)

val TextAccent: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0xFFFF2E93) else Color(0xFFDB2777)

val TextCardHighlight: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0xFF67E8F9) else Color(0xFF0891B2)

// Chip & control surfaces
val ChipUnselectedBg: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0x18FFFFFF) else Color(0xFFF1F5F9)

val ChipUnselectedBorder: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0x22FFFFFF) else Color(0xFFCBD5E1)

val InputBoxBg: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0x14FFFFFF) else Color(0xFFFFFFFF)

val DividerColor: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0x1FFFFFFF) else Color(0xFFE2E8F0)

val NavContainerBg: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0xF50A0F1D) else Color(0xF8FFFFFF)

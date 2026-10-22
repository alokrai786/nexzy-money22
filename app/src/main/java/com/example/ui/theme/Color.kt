package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.utils.ThemeMode

// CompositionLocal to provide current dark theme state across the entire composition tree
val LocalIsDarkTheme = compositionLocalOf { true }
val LocalThemeMode = compositionLocalOf { ThemeMode.DARK }

// Static constants for fallback or non-composable uses
val StaticDarkBg = Color(0xFF080C11)
val StaticDarkSurface = Color(0xFF0E1622)
val StaticDarkSurfaceElevated = Color(0xFF141E2D)
val StaticLightBg = Color(0xFFF8FAFC)
val StaticLightSurface = Color(0xFFFFFFFF)
val StaticLightSurfaceElevated = Color(0xFFF1F5F9)

// Primary accents (Emerald, Sage, Lime) - consistent branding
val EmeraldPrimary = Color(0xFF10B981)
val EmeraldLight = Color(0xFF34D399)
val EmeraldDark = Color(0xFF059669)

// Complementary financial chart colors
val CyanAccent = Color(0xFF06B6D4)
val BlueAccent = Color(0xFF38BDF8)
val IndigoAccent = Color(0xFF818CF8)
val AmberAccent = Color(0xFFF59E0B)
val RoseExpense = Color(0xFFF43F5E)

// -------------------------------------------------------------
// DYNAMIC THEME-AWARE TOKENS (RESOLVE AUTOMATICALLY VIA LocalIsDarkTheme)
// -------------------------------------------------------------

val DarkBg: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0xFF080C11) else Color(0xFFF8FAFC)

val DarkSurface: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0xFF0E1622) else Color(0xFFFFFFFF)

val DarkSurfaceElevated: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0xFF141E2D) else Color(0xFFFFFFFF)

// Glassmorphism surfaces & borders
val GlassCardBg: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0xCC111B29) else Color(0xFFFFFFFF)

val GlassCardBgLight: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0xAA18253A) else Color(0xFFF8FAFC)

val GlassBorderEmerald: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0x3310B981) else Color(0x33059669)

val GlassBorderSubtle: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0x1FFFFFFF) else Color(0xFFE2E8F0)

val GlassBorderActive: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0x6610B981) else Color(0xFF059669)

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
    get() = if (LocalIsDarkTheme.current) Color(0xFF34D399) else Color(0xFF047857)

val TextAccent: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) LimeAccent else Color(0xFF047857)

val TextCardHighlight: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) SageGreen else Color(0xFF059669)

// Primary and secondary brand accents
val MintGreen = Color(0xFFD1FAE5)
val SageGreen = Color(0xFF6EE7B7)
val LimeAccent = Color(0xFFA3E635)
val LimeBright = Color(0xFF84CC16)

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
    get() = if (LocalIsDarkTheme.current) Color(0xF5080C11) else Color(0xF8FFFFFF)


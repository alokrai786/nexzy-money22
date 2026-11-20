package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.utils.ThemeMode

// CompositionLocal to provide current dark theme state across the entire composition tree
val LocalIsDarkTheme = compositionLocalOf { false }
val LocalThemeMode = compositionLocalOf { ThemeMode.LIGHT }

// -------------------------------------------------------------
// MIDNIGHT INDIGO + EMERALD + GOLD PALETTE TOKENS
// -------------------------------------------------------------

// Light Palette Constants
val MidnightIndigoLight = Color(0xFF1E2A78)       // Primary (Light)
val MidnightIndigoLightVariant = Color(0xFF3E4EB8) // Indigo-Violet gradient end (Light)
val EmeraldSecondaryLight = Color(0xFF0FA968)     // Secondary (Light)
val EmeraldAccessibleLight = Color(0xFF0A7B4B)    // AA >= 4.5:1 text emerald on light surfaces
val GoldTertiaryLight = Color(0xFFF2B233)         // Tertiary / Gold (Light)
val GoldOnTertiary = Color(0xFF1B1B1F)            // High-contrast ink on Gold
val GoldAccessibleLight = Color(0xFF9A6700)       // AA >= 4.5:1 gold text on light surfaces
val LightBackground = Color(0xFFF5F7FC)           // Background (Light)
val LightSurface = Color(0xFFFFFFFF)              // Surface (Light)
val LightSurfaceVariant = Color(0xFFE9EDF8)       // SurfaceVariant (Light)
val LightOnSurface = Color(0xFF121829)            // onBackground / onSurface (Light)
val LightOnSurfaceVariant = Color(0xFF424B66)     // AA >= 4.5:1 secondary text (Light)
val SemanticError = Color(0xFFE5484D)             // Error / negative values

// Dark Palette Constants
val MidnightIndigoDark = Color(0xFF8FA2FF)        // Primary (Dark)
val MidnightIndigoDarkStart = Color(0xFF1E2A78)   // Featured card gradient start (Dark)
val MidnightIndigoDarkEnd = Color(0xFF4353C4)     // Featured card gradient end (Dark)
val EmeraldSecondaryDark = Color(0xFF35D38F)      // Secondary (Dark)
val GoldTertiaryDark = Color(0xFFFFC857)          // Tertiary / Gold (Dark)
val DarkBackground = Color(0xFF0B1020)            // Background (Dark)
val DarkSurfaceColor = Color(0xFF141A2E)          // Surface (Dark)
val DarkSurfaceVariantColor = Color(0xFF1E2640)   // SurfaceVariant (Dark)
val DarkOnSurface = Color(0xFFE8ECF8)             // onBackground / onSurface (Dark)
val DarkOnSurfaceVariant = Color(0xFFB4BED8)      // AA >= 4.5:1 secondary text (Dark)

// Static constants for fallback or non-composable uses
val StaticDarkBg = DarkBackground
val StaticDarkSurface = DarkSurfaceColor
val StaticDarkSurfaceElevated = DarkSurfaceVariantColor
val StaticLightBg = LightBackground
val StaticLightSurface = LightSurface
val StaticLightSurfaceElevated = LightSurface

// Legacy token aliases remapped cleanly to Midnight Indigo + Emerald + Gold
val FiroziPrimary = MidnightIndigoLight
val FiroziElectric = MidnightIndigoLightVariant
val FiroziNeon = MidnightIndigoDark
val FiroziSoft = LightSurfaceVariant
val FiroziDark = MidnightIndigoLight

val GenZPink = GoldTertiaryLight
val GenZPinkNeon = GoldTertiaryDark
val GenZPinkSoft = Color(0xFFFFF2CC)
val GenZPinkDark = GoldAccessibleLight

val EmeraldPrimary = EmeraldSecondaryLight
val EmeraldLight = EmeraldSecondaryDark
val EmeraldDark = EmeraldAccessibleLight

val LimeAccent = GoldTertiaryLight
val LimeBright = GoldTertiaryDark
val SageGreen = EmeraldSecondaryDark
val MintGreen = Color(0xFFD6F5E6)

// Complementary financial chart colors harmonized with Indigo / Emerald / Gold
val CyanAccent = Color(0xFF2E6CE6)
val BlueAccent = Color(0xFF4F7CFF)
val IndigoAccent = MidnightIndigoLight
val AmberAccent = GoldTertiaryLight
val RoseExpense = SemanticError

// -------------------------------------------------------------
// GRADIENT BRUSH HELPERS (THEME-BACKED)
// -------------------------------------------------------------

val FeaturedCardGradient: Brush
    @Composable
    get() = if (LocalIsDarkTheme.current) {
        Brush.linearGradient(listOf(MidnightIndigoDarkStart, MidnightIndigoDarkEnd))
    } else {
        Brush.linearGradient(listOf(MidnightIndigoLight, MidnightIndigoLightVariant))
    }

val PrimaryCtaEmeraldGradient: Brush
    @Composable
    get() = if (LocalIsDarkTheme.current) {
        Brush.horizontalGradient(listOf(EmeraldSecondaryLight, EmeraldSecondaryDark))
    } else {
        Brush.horizontalGradient(listOf(EmeraldAccessibleLight, EmeraldSecondaryLight))
    }

// -------------------------------------------------------------
// DYNAMIC THEME-AWARE SURFACES (BACKED BY MaterialTheme.colorScheme)
// -------------------------------------------------------------

val DarkBg: Color
    @Composable
    get() = MaterialTheme.colorScheme.background

val DarkSurface: Color
    @Composable
    get() = MaterialTheme.colorScheme.surface

val DarkSurfaceElevated: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) {
        MaterialTheme.colorScheme.surfaceVariant
    } else {
        MaterialTheme.colorScheme.surface
    }

// Surfaces & borders
val GlassCardBg: Color
    @Composable
    get() = MaterialTheme.colorScheme.surface

val GlassCardBgLight: Color
    @Composable
    get() = MaterialTheme.colorScheme.surfaceVariant

val GlassBorderEmerald: Color
    @Composable
    get() = MaterialTheme.colorScheme.secondary.copy(alpha = if (LocalIsDarkTheme.current) 0.42f else 0.30f)

val GlassBorderPink: Color
    @Composable
    get() = MaterialTheme.colorScheme.tertiary.copy(alpha = if (LocalIsDarkTheme.current) 0.48f else 0.38f)

val GlassBorderSubtle: Color
    @Composable
    get() = MaterialTheme.colorScheme.outlineVariant

val GlassBorderActive: Color
    @Composable
    get() = MaterialTheme.colorScheme.primary

// Text tokens (WCAG AA >= 4.5:1 in both Light and Dark)
val TextPrimary: Color
    @Composable
    get() = MaterialTheme.colorScheme.onBackground

val TextSecondary: Color
    @Composable
    get() = MaterialTheme.colorScheme.onSurfaceVariant

val TextMuted = Color(0xFF5A6482)

val TextGreen: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) EmeraldSecondaryDark else EmeraldAccessibleLight

val TextAccent: Color
    @Composable
    get() = MaterialTheme.colorScheme.primary

val TextGold: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) GoldTertiaryDark else GoldAccessibleLight

val TextCardHighlight: Color
    @Composable
    get() = MaterialTheme.colorScheme.primary

// Chip & control surfaces
val ChipUnselectedBg: Color
    @Composable
    get() = MaterialTheme.colorScheme.surfaceVariant

val ChipUnselectedBorder: Color
    @Composable
    get() = MaterialTheme.colorScheme.outlineVariant

val InputBoxBg: Color
    @Composable
    get() = MaterialTheme.colorScheme.surface

val DividerColor: Color
    @Composable
    get() = MaterialTheme.colorScheme.outlineVariant

val NavContainerBg: Color
    @Composable
    get() = MaterialTheme.colorScheme.surface

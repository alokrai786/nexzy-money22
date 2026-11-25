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
// NEXZYMONEY MIDNIGHT FINTECH BRAND PALETTE
// Midnight Navy #071426 | Deep Navy #0B1D35 | Royal Blue #123B72
// Electric Blue #2676F5 | Lime Accent #B9F36A
// Light Surface #F4F7FB | Pure White #FFFFFF
// -------------------------------------------------------------

val MidnightNavy = Color(0xFF071426)        // Dark background
val DeepNavy = Color(0xFF0B1D35)            // Dark primary card surface
val NavyElevated = Color(0xFF102743)        // Dark elevated / variant surface
val RoyalBlue = Color(0xFF123B72)           // Rich fintech accent container
val ElectricBlue = Color(0xFF2676F5)        // Core brand electric blue
val ElectricBlueButton = Color(0xFF1B5FD6)  // >= 5.2:1 contrast with #FFFFFF ink
val ElectricBlueLight = Color(0xFF7BB3FF)   // High-contrast blue ink on Deep Navy
val LimeAccentBrand = Color(0xFFB9F36A)     // Selective positive financial highlight (Dark)
val LimeAccessibleLight = Color(0xFF3A6900) // High-contrast lime ink on light surfaces
val LightBackground = Color(0xFFF4F7FB)     // Light Surface #F4F7FB
val LightSurface = Color(0xFFFFFFFF)        // White #FFFFFF
val LightSurfaceVariant = Color(0xFFE8EEF8) // Subtle cool slate input/chip surface
val LightOnSurface = Color(0xFF0B1D35)      // Deep Navy ink on Light
val LightOnSurfaceVariant = Color(0xFF475569) // >= 6.5:1 contrast secondary ink on Light

// Legacy & Semantic Palette Constants unified to Midnight Fintech System
val MidnightIndigoLight = ElectricBlueButton
val MidnightIndigoLightVariant = ElectricBlue
val EmeraldSecondaryLight = Color(0xFF0D945D)
val EmeraldAccessibleLight = Color(0xFF087448) // >= 5.1:1 text contrast on White / #F4F7FB
val GoldTertiaryLight = LimeAccentBrand
val GoldOnTertiary = Color(0xFF0B1D35)
val GoldAccessibleLight = Color(0xFF8A5300)    // >= 5.6:1 amber-gold ink on Light
val SemanticError = Color(0xFFE5484D)
val SemanticErrorLightInk = Color(0xFFB91C1C)

// Dark Palette Constants
val MidnightIndigoDark = ElectricBlueLight
val MidnightIndigoDarkStart = MidnightNavy
val MidnightIndigoDarkEnd = RoyalBlue
val EmeraldSecondaryDark = Color(0xFF35D38F)
val GoldTertiaryDark = Color(0xFFFFD166)
val DarkBackground = MidnightNavy
val DarkSurfaceColor = DeepNavy
val DarkSurfaceVariantColor = NavyElevated
val DarkOnSurface = Color(0xFFF1F5FB)
val DarkOnSurfaceVariant = Color(0xFFB3C3DC)   // >= 8.5:1 contrast on DeepNavy

// Static constants for fallback or non-composable uses
val StaticDarkBg = DarkBackground
val StaticDarkSurface = DarkSurfaceColor
val StaticDarkSurfaceElevated = DarkSurfaceVariantColor
val StaticLightBg = LightBackground
val StaticLightSurface = LightSurface
val StaticLightSurfaceElevated = LightSurface

// Legacy token aliases cleanly mapped to Electric Blue + Emerald + Lime
val FiroziPrimary = ElectricBlueButton
val FiroziElectric = ElectricBlue
val FiroziNeon = ElectricBlueLight
val FiroziSoft = LightSurfaceVariant
val FiroziDark = RoyalBlue

val GenZPink = ElectricBlue
val GenZPinkNeon = ElectricBlueLight
val GenZPinkSoft = Color(0xFFE6F0FF)
val GenZPinkDark = RoyalBlue

val EmeraldPrimary = EmeraldSecondaryLight
val EmeraldLight = EmeraldSecondaryDark
val EmeraldDark = EmeraldAccessibleLight

val LimeAccent = LimeAccentBrand
val LimeBright = LimeAccentBrand
val SageGreen = EmeraldSecondaryDark
val MintGreen = Color(0xFFE7F7EF)

// Complementary financial chart colors harmonized with Midnight Navy / Electric Blue / Lime
val CyanAccent = ElectricBlue
val BlueAccent = Color(0xFF4F8BFF)
val IndigoAccent = RoyalBlue
val AmberAccent = Color(0xFFF59E0B)
val RoseExpense = SemanticError

// Midnight Fintech Hero Card Tokens
val HeroMidnightNavy = MidnightNavy
val HeroDeepNavy = DeepNavy
val HeroRoyalBlue = RoyalBlue
val HeroElectricBlue = ElectricBlue
val HeroSoftBlue = Color(0xFFDCE8FA)
val HeroLimeAccent = LimeAccentBrand

val HeroCardNavyGradient: Brush = Brush.linearGradient(
    colors = listOf(HeroMidnightNavy, HeroDeepNavy, HeroRoyalBlue)
)

// CardMatch Midnight Fintech Palette Tokens (shared parity across app)
val CardMatchMidnightNavy = MidnightNavy
val CardMatchDeepNavy = DeepNavy
val CardMatchSecondarySurface = NavyElevated
val CardMatchElectricBlue = ElectricBlue
val CardMatchElectricBlueButton = ElectricBlueButton
val CardMatchLime = LimeAccentBrand
val CardMatchLightBg = LightBackground
val CardMatchLightPrimaryText = LightOnSurface
val CardMatchLightSecondaryText = LightOnSurfaceVariant
val CardMatchDarkSecondaryText = DarkOnSurfaceVariant

val CardMatchBlueGradient: Brush = Brush.linearGradient(
    colors = listOf(CardMatchMidnightNavy, CardMatchDeepNavy, HeroRoyalBlue)
)

// -------------------------------------------------------------
// GRADIENT BRUSH HELPERS (RESTRAINED FINTECH DEPTH)
// -------------------------------------------------------------

val FeaturedCardGradient: Brush
    @Composable
    get() = Brush.linearGradient(listOf(MidnightNavy, DeepNavy, RoyalBlue))

val PrimaryCtaEmeraldGradient: Brush
    @Composable
    get() = if (LocalIsDarkTheme.current) {
        Brush.horizontalGradient(listOf(ElectricBlue, ElectricBlueButton))
    } else {
        Brush.horizontalGradient(listOf(ElectricBlueButton, ElectricBlue))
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
        NavyElevated
    } else {
        MaterialTheme.colorScheme.surface
    }

// Surfaces & borders
val GlassCardBg: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) DeepNavy else MaterialTheme.colorScheme.surface

val GlassCardBgLight: Color
    @Composable
    get() = MaterialTheme.colorScheme.surfaceVariant

val GlassBorderEmerald: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) {
        ElectricBlue.copy(alpha = 0.34f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

val GlassBorderPink: Color
    @Composable
    get() = MaterialTheme.colorScheme.primary.copy(alpha = if (LocalIsDarkTheme.current) 0.42f else 0.28f)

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

val TextMuted: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0xFF90A3C2) else Color(0xFF56637A)

val TextGreen: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) EmeraldSecondaryDark else EmeraldAccessibleLight

val TextLimeHighlight: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) LimeAccentBrand else EmeraldAccessibleLight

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
    get() = if (LocalIsDarkTheme.current) NavyElevated else LightSurface

val DividerColor: Color
    @Composable
    get() = MaterialTheme.colorScheme.outlineVariant

val NavContainerBg: Color
    @Composable
    get() = MaterialTheme.colorScheme.surface

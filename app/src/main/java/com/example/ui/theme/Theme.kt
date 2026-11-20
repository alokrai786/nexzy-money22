package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import com.example.utils.ThemeMode

// NexzyMoney Dark Color Scheme (Midnight Indigo + Emerald + Gold)
private val NexzyMoneyDarkColorScheme = darkColorScheme(
    primary = MidnightIndigoDark,           // #8FA2FF
    onPrimary = Color(0xFF0E1747),
    primaryContainer = Color(0xFF283585),
    onPrimaryContainer = Color(0xFFE3E8FF),

    secondary = EmeraldSecondaryDark,       // #35D38F
    onSecondary = Color(0xFF042919),
    secondaryContainer = Color(0xFF0B462E),
    onSecondaryContainer = Color(0xFFC8F7E1),

    tertiary = GoldTertiaryDark,            // #FFC857
    onTertiary = GoldOnTertiary,            // #1B1B1F
    tertiaryContainer = Color(0xFF523C08),
    onTertiaryContainer = Color(0xFFFFEAB8),

    background = DarkBackground,            // #0B1020
    onBackground = DarkOnSurface,           // #E8ECF8

    surface = DarkSurfaceColor,             // #141A2E
    onSurface = DarkOnSurface,              // #E8ECF8
    surfaceVariant = DarkSurfaceVariantColor, // #1E2640
    onSurfaceVariant = DarkOnSurfaceVariant,  // #B4BED8

    outline = Color(0xFF47537A),
    outlineVariant = Color(0xFF283252),

    error = SemanticError,                  // #E5484D
    onError = Color.White
)

// NexzyMoney Light Color Scheme (Midnight Indigo + Emerald + Gold)
private val NexzyMoneyLightColorScheme = lightColorScheme(
    primary = MidnightIndigoLight,          // #1E2A78
    onPrimary = Color.White,                // #FFFFFF
    primaryContainer = Color(0xFFE0E5FF),
    onPrimaryContainer = Color(0xFF141D57),

    secondary = EmeraldSecondaryLight,      // #0FA968
    onSecondary = Color.White,              // #FFFFFF
    secondaryContainer = Color(0xFFD6F5E6),
    onSecondaryContainer = Color(0xFF064E30),

    tertiary = GoldTertiaryLight,           // #F2B233
    onTertiary = GoldOnTertiary,            // #1B1B1F
    tertiaryContainer = Color(0xFFFFF2CC),
    onTertiaryContainer = Color(0xFF5C3D00),

    background = LightBackground,           // #F5F7FC
    onBackground = LightOnSurface,          // #121829

    surface = LightSurface,                 // #FFFFFF
    onSurface = LightOnSurface,             // #121829
    surfaceVariant = LightSurfaceVariant,   // #E9EDF8
    onSurfaceVariant = LightOnSurfaceVariant, // #424B66

    outline = Color(0xFF6F7A99),
    outlineVariant = Color(0xFFD5DCEF),

    error = SemanticError,                  // #E5484D
    onError = Color.White
)

@Composable
fun NexzyMoneyTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    darkTheme: Boolean = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    },
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) NexzyMoneyDarkColorScheme else NexzyMoneyLightColorScheme

    CompositionLocalProvider(
        LocalIsDarkTheme provides darkTheme,
        LocalThemeMode provides themeMode
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

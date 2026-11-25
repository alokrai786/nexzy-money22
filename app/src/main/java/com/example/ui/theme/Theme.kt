package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.utils.ThemeMode

val NexzyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

// NexzyMoney Dark Color Scheme (Midnight Navy + Deep Navy + Royal Blue + Electric Blue + Lime)
private val NexzyMoneyDarkColorScheme = darkColorScheme(
    primary = ElectricBlueLight,            // #7BB3FF (AA contrast on DeepNavy)
    onPrimary = MidnightNavy,
    primaryContainer = RoyalBlue,           // #123B72
    onPrimaryContainer = Color(0xFFE6F0FF),

    secondary = EmeraldSecondaryDark,       // #35D38F
    onSecondary = Color(0xFF042919),
    secondaryContainer = Color(0xFF10352A),
    onSecondaryContainer = Color(0xFFC8F7E1),

    tertiary = LimeAccentBrand,             // #B9F36A
    onTertiary = DeepNavy,                  // #0B1D35
    tertiaryContainer = Color(0xFF1E3A1E),
    onTertiaryContainer = LimeAccentBrand,

    background = MidnightNavy,              // #071426
    onBackground = DarkOnSurface,           // #F1F5FB

    surface = DeepNavy,                     // #0B1D35
    onSurface = DarkOnSurface,              // #F1F5FB
    surfaceVariant = NavyElevated,          // #102743
    onSurfaceVariant = DarkOnSurfaceVariant,// #B3C3DC

    outline = Color(0xFF34527E),
    outlineVariant = Color(0xFF21385A),

    error = SemanticError,                  // #E5484D
    onError = Color.White,
    scrim = Color.Black
)

// NexzyMoney Light Color Scheme (Soft #F4F7FB + White #FFFFFF + Electric Blue + Lime)
private val NexzyMoneyLightColorScheme = lightColorScheme(
    primary = ElectricBlueButton,           // #1B5FD6 (AA >= 5.2:1 with #FFFFFF)
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5EEFF),
    onPrimaryContainer = RoyalBlue,         // #123B72

    secondary = EmeraldSecondaryLight,      // #0D945D
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3F7EE),
    onSecondaryContainer = Color(0xFF064E30),

    tertiary = LimeAccentBrand,             // #B9F36A
    onTertiary = DeepNavy,                  // #0B1D35
    tertiaryContainer = Color(0xFFEAFAD1),
    onTertiaryContainer = Color(0xFF234200),

    background = LightBackground,           // #F4F7FB
    onBackground = LightOnSurface,          // #0B1D35

    surface = LightSurface,                 // #FFFFFF
    onSurface = LightOnSurface,             // #0B1D35
    surfaceVariant = LightSurfaceVariant,   // #E8EEF8
    onSurfaceVariant = LightOnSurfaceVariant,// #475569

    outline = Color(0xFF6B7D99),
    outlineVariant = Color(0xFFD5DFEE),

    error = SemanticError,                  // #E5484D
    onError = Color.White,
    scrim = MidnightNavy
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
            shapes = NexzyShapes,
            content = content
        )
    }
}

package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import com.example.utils.ThemeMode

// NexzyMoney Dark Color Scheme (Primary: Purple, Secondary: Green)
private val NexzyMoneyDarkColorScheme = darkColorScheme(
    primary = Color(0xFFA78BFA), // Luminous Brand Purple
    onPrimary = Color(0xFF1E103C),
    primaryContainer = Color(0xFF3B1D7A),
    onPrimaryContainer = Color(0xFFEDE9FE),

    secondary = Color(0xFF34D399), // Vibrant Brand Green
    onSecondary = Color(0xFF022C22),
    secondaryContainer = Color(0xFF064E3B),
    onSecondaryContainer = Color(0xFFD1FAE5),

    tertiary = Color(0xFF00F2FE), // Cyan Accent
    onTertiary = Color(0xFF041922),
    tertiaryContainer = Color(0xFF083344),
    onTertiaryContainer = Color(0xFF67E8F9),

    background = Color(0xFF0A0F1D), // Deep Cyber Midnight
    onBackground = Color(0xFFF8FAFC),

    surface = Color(0xFF10172A), // Slate Surface
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF162238),
    onSurfaceVariant = Color(0xFF94A3B8),

    outline = Color(0x44A78BFA),
    outlineVariant = Color(0x1FFFFFFF),

    error = Color(0xFFFF3366),
    onError = Color.White
)

// NexzyMoney Light Color Scheme (Primary: Purple, Secondary: Green)
private val NexzyMoneyLightColorScheme = lightColorScheme(
    primary = Color(0xFF7C3AED), // Rich Brand Purple
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF4C1D95),

    secondary = Color(0xFF059669), // Rich Brand Green
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF064E3B),

    tertiary = Color(0xFF0891B2), // Teal Accent
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE0F2FE),
    onTertiaryContainer = Color(0xFF0C4A6E),

    background = Color(0xFFF8FAFC), // Crisp Canvas
    onBackground = Color(0xFF0F172A),

    surface = Color(0xFFFFFFFF), // Pure White Elevated Cards
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF475569),

    outline = Color(0x447C3AED),
    outlineVariant = Color(0xFFE2E8F0),

    error = Color(0xFFE11D48),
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

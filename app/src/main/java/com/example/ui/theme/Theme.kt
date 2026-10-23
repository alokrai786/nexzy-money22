package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import com.example.utils.ThemeMode

// Gen-Z Dark Cyberpunk Scheme (Electric Firozi Cyan & Neon Pink over Cyber Obsidian)
private val NexzyMoneyDarkColorScheme = darkColorScheme(
    primary = Color(0xFF00F2FE), // Electric Neon Cyan Firozi
    onPrimary = Color(0xFF041922),
    primaryContainer = Color(0xFF083344),
    onPrimaryContainer = Color(0xFF67E8F9),

    secondary = Color(0xFFFF2E93), // Cyber Neon Hot Pink
    onSecondary = Color(0xFF2E0016),
    secondaryContainer = Color(0xFF4C0519),
    onSecondaryContainer = Color(0xFFFBCFE8),

    tertiary = Color(0xFFA3E635), // Neon Lime Punch
    onTertiary = Color(0xFF14532D),
    tertiaryContainer = Color(0xFF1E3A2F),
    onTertiaryContainer = Color(0xFFD9F99D),

    background = Color(0xFF0A0F1D), // Deep Cyber Midnight
    onBackground = Color(0xFFF8FAFC),

    surface = Color(0xFF10172A), // Cyber Slate Surface
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF162238),
    onSurfaceVariant = Color(0xFF94A3B8),

    outline = Color(0x4400F2FE),
    outlineVariant = Color(0x33FF2E93),

    error = Color(0xFFFF3366),
    onError = Color.White
)

// Gen-Z Light Scheme (Firozi / Electric Turquoise & Vibrant Pink over Pure Crisp White)
private val NexzyMoneyLightColorScheme = lightColorScheme(
    primary = Color(0xFF0891B2), // Rich Firozi (Electric Turquoise)
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE), // Soft Ice Firozi
    onPrimaryContainer = Color(0xFF0C4A6E),

    secondary = Color(0xFFEC4899), // Gen-Z Vibrant Hot Pink
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFCE7F3), // Soft Pastel Pink
    onSecondaryContainer = Color(0xFF831843),

    tertiary = Color(0xFF8B5CF6), // Electric Violet Accent
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEDE9FE),
    onTertiaryContainer = Color(0xFF4C1D95),

    background = Color(0xFFF8FAFC), // Crisp Canvas
    onBackground = Color(0xFF0F172A),

    surface = Color(0xFFFFFFFF), // Pure White Elevated Cards
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF475569),

    outline = Color(0x440891B2), // Firozi outline
    outlineVariant = Color(0x33EC4899), // Pink subtle outline

    error = Color(0xFFE11D48),
    onError = Color.White
)

@Composable
fun NexzyMoneyTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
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

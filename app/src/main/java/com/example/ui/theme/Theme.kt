package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import com.example.utils.ThemeMode

private val NexzyMoneyDarkColorScheme = darkColorScheme(
    primary = Color(0xFF10B981),
    onPrimary = Color(0xFF022C22),
    primaryContainer = Color(0xFF064E3B),
    onPrimaryContainer = Color(0xFFA7F3D0),

    secondary = Color(0xFFA3E635),
    onSecondary = Color(0xFF14532D),
    secondaryContainer = Color(0xFF1E3A2F),
    onSecondaryContainer = Color(0xFFD9F99D),

    tertiary = Color(0xFF6EE7B7),
    onTertiary = Color(0xFF064E3B),
    tertiaryContainer = Color(0xFF042F2C),
    onTertiaryContainer = Color(0xFFA7F3D0),

    background = Color(0xFF080C11),
    onBackground = Color(0xFFF8FAFC),

    surface = Color(0xFF0E1622),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF141E2D),
    onSurfaceVariant = Color(0xFF94A3B8),

    outline = Color(0x3310B981),
    outlineVariant = Color(0x1FFFFFFF),

    error = Color(0xFFF43F5E),
    onError = Color.White
)

private val NexzyMoneyLightColorScheme = lightColorScheme(
    primary = Color(0xFF059669), // Executive Emerald
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF064E3B),

    secondary = Color(0xFF15803D), // Forest Green
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCFCE7),
    onSecondaryContainer = Color(0xFF14532D),

    tertiary = Color(0xFF0D9488), // Deep Teal
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCCFBF1),
    onTertiaryContainer = Color(0xFF115E59),

    background = Color(0xFFF8FAFC), // Slate 50
    onBackground = Color(0xFF0F172A), // Slate 900

    surface = Color(0xFFFFFFFF), // Pure White
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9), // Slate 100
    onSurfaceVariant = Color(0xFF475569), // Slate 600

    outline = Color(0xFFCBD5E1), // Slate 300
    outlineVariant = Color(0xFFE2E8F0), // Slate 200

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

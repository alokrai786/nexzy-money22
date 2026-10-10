package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val NexzyMoneyDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color(0xFF022C22),
    primaryContainer = Color(0xFF064E3B),
    onPrimaryContainer = Color(0xFFA7F3D0),

    secondary = LimeAccent,
    onSecondary = Color(0xFF14532D),
    secondaryContainer = Color(0xFF1E3A2F),
    onSecondaryContainer = Color(0xFFD9F99D),

    tertiary = SageGreen,
    onTertiary = Color(0xFF064E3B),
    tertiaryContainer = Color(0xFF042F2C),
    onTertiaryContainer = Color(0xFFA7F3D0),

    background = DarkBg,
    onBackground = TextPrimary,

    surface = DarkSurface,
    onSurface = TextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = TextSecondary,

    outline = GlassBorderEmerald,
    outlineVariant = GlassBorderSubtle,

    error = RoseExpense,
    onError = Color.White
)

@Composable
fun NexzyMoneyTheme(
    darkTheme: Boolean = true, // Default to dark fintech luxury mode
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NexzyMoneyDarkColorScheme,
        typography = Typography,
        content = content
    )
}

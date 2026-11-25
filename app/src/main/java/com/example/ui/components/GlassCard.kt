package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassCardBg
import com.example.ui.theme.LocalIsDarkTheme

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    border: BorderStroke? = null,
    borderBrush: Brush? = null,
    borderWidth: Dp = 1.dp,
    backgroundColor: Color = Color.Unspecified,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(cornerRadius)

    val effectiveBg = if (backgroundColor != Color.Unspecified) {
        backgroundColor
    } else {
        GlassCardBg
    }

    val defaultBorderBrush = borderBrush ?: if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                ElectricBlue.copy(alpha = 0.28f),
                colorScheme.outlineVariant,
                colorScheme.outlineVariant.copy(alpha = 0.7f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                colorScheme.outlineVariant,
                colorScheme.outlineVariant.copy(alpha = 0.85f)
            )
        )
    }

    val effectiveBorder = border ?: BorderStroke(borderWidth, defaultBorderBrush)

    Surface(
        modifier = modifier
            .clip(shape)
            .border(
                border = effectiveBorder,
                shape = shape
            ),
        shape = shape,
        color = effectiveBg,
        tonalElevation = if (isDark) 2.dp else 0.dp,
        shadowElevation = if (isDark) 0.dp else 1.dp
    ) {
        Box(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

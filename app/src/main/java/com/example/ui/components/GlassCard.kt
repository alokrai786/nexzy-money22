package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassBorderEmerald
import com.example.ui.theme.GlassCardBg
import com.example.ui.theme.LocalIsDarkTheme

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    border: BorderStroke? = null,
    borderBrush: Brush? = null,
    borderWidth: Dp = 1.dp,
    backgroundColor: Color = Color.Unspecified,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(cornerRadius)

    val effectiveBg = if (backgroundColor != Color.Unspecified) {
        backgroundColor
    } else {
        GlassCardBg
    }

    val defaultBorderBrush = borderBrush ?: if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color(0x3334D399),
                Color(0x1A10B981),
                Color(0x0DFFFFFF)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0x40059669),
                Color(0x2010B981),
                Color(0xFFE2E8F0)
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
        tonalElevation = if (isDark) 2.dp else 1.dp
    ) {
        Box(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

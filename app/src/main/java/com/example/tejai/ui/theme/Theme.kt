package com.example.tejai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val TejColorScheme = darkColorScheme(
    primary = TejColors.Accent,
    onPrimary = Color.White,
    secondary = TejColors.AccentAlt,
    background = TejColors.Background,
    onBackground = TejColors.TextPrimary,
    surface = TejColors.Surface,
    onSurface = TejColors.TextPrimary,
    surfaceVariant = TejColors.SurfaceHigh,
    outline = TejColors.Outline
)

@Composable
fun TEJAITheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TejColorScheme,
        typography = Typography,
        content = content
    )
}

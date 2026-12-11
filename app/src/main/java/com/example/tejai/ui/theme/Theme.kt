package com.example.tejai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color

internal enum class AppAppearance(val label: String) {
    DARK("Dark"), LIGHT("Light"), SYSTEM("System")
}

@Composable
fun TEJAITheme(dark: Boolean = true, content: @Composable () -> Unit) {
    val palette = if (dark) DarkTejPalette else LightTejPalette
    val scheme = remember(palette) {
        val base = if (dark) darkColorScheme() else lightColorScheme()
        base.copy(
            primary = palette.Accent,
            onPrimary = if (dark) palette.Background else Color.White,
            secondary = palette.AccentAlt,
            background = palette.Background,
            onBackground = palette.TextPrimary,
            surface = palette.Surface,
            onSurface = palette.TextPrimary,
            surfaceVariant = palette.SurfaceHigh,
            onSurfaceVariant = palette.TextSecondary,
            outline = palette.Outline,
            error = palette.ErrorText
        )
    }
    CompositionLocalProvider(LocalTejColors provides palette) {
        MaterialTheme(colorScheme = scheme, typography = Typography, content = content)
    }
}

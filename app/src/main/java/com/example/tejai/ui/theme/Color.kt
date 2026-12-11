package com.example.tejai.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
internal data class TejPalette(
    val isDark: Boolean = true,
    val Background: Color = Color(0xFF0B0D14),
    val BackgroundTop: Color = Color(0xFF161C33),
    val Surface: Color = Color(0xFF151927),
    val SurfaceHigh: Color = Color(0xFF1D2233),
    val Outline: Color = Color(0xFF2A3047),
    val TextPrimary: Color = Color(0xFFE8EAF2),
    val TextSecondary: Color = Color(0xFF8A91A8),
    val Accent: Color = Color(0xFF7C8CFF),
    val AccentAlt: Color = Color(0xFFB07CFF),
    val UserStart: Color = Color(0xFF4A5BE0),
    val UserEnd: Color = Color(0xFF7A4CE0),
    val Online: Color = Color(0xFF4ADE80),
    val ErrorBg: Color = Color(0xFF2C151B),
    val ErrorBorder: Color = Color(0xFF5A2630),
    val ErrorText: Color = Color(0xFFFFB4BE),
    val CodeBg: Color = Color(0xFF0D101A),
    val CodeText: Color = Color(0xFFC9D1F5),
    val InlineCodeBg: Color = Color(0xFF262D45)
)

internal val DarkTejPalette = TejPalette()
internal val LightTejPalette = TejPalette(
    isDark = false,
    Background = Color(0xFFFAFAFF),
    BackgroundTop = Color(0xFFEDEEFF),
    Surface = Color(0xFFFFFFFF),
    SurfaceHigh = Color(0xFFF0F1FA),
    Outline = Color(0xFFCED1E5),
    TextPrimary = Color(0xFF191C30),
    TextSecondary = Color(0xFF565C76),
    Accent = Color(0xFF414ABF),
    AccentAlt = Color(0xFF7136BE),
    Online = Color(0xFF137746),
    ErrorBg = Color(0xFFFFEFF0),
    ErrorBorder = Color(0xFFE5A4B0),
    ErrorText = Color(0xFFA92243),
    CodeBg = Color(0xFFF0F1FA),
    CodeText = Color(0xFF344071),
    InlineCodeBg = Color(0xFFE7E9F8)
)

internal val LocalTejColors = staticCompositionLocalOf { DarkTejPalette }

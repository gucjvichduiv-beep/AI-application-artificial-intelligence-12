package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Authentic Gemini-Style Color Palette
// Dark Mode: Deep Cool Grays & Elevated Surfaces
val GeminiDarkBg = Color(0xFF0E1015)
val GeminiDarkSurfaceLowest = Color(0xFF0A0C10)
val GeminiDarkSurfaceLow = Color(0xFF14171F)
val GeminiDarkSurface = Color(0xFF181B24)
val GeminiDarkSurfaceContainer = Color(0xFF1E222D)
val GeminiDarkSurfaceHigh = Color(0xFF252A37)
val GeminiDarkSurfaceHighest = Color(0xFF2F3545)
val GeminiDarkSurfaceVariant = Color(0xFF282D3C)
val GeminiDarkCard = Color(0xFF1A1E29)
val GeminiDarkOutline = Color(0xFF495065)
val GeminiDarkOutlineVariant = Color(0xFF323848)

// Light Mode: Crisp Cool Alabaster & Slate Surfaces
val GeminiLightBg = Color(0xFFF8FAFD)
val GeminiLightSurfaceLowest = Color(0xFFFFFFFF)
val GeminiLightSurfaceLow = Color(0xFFF2F5FA)
val GeminiLightSurface = Color(0xFFEEF2F9)
val GeminiLightSurfaceContainer = Color(0xFFE7ECF6)
val GeminiLightSurfaceHigh = Color(0xFFE0E6F2)
val GeminiLightSurfaceHighest = Color(0xFFD8E0EE)
val GeminiLightSurfaceVariant = Color(0xFFE1E7F5)
val GeminiLightCard = Color(0xFFFFFFFF)
val GeminiLightOutline = Color(0xFF74777F)
val GeminiLightOutlineVariant = Color(0xFFC4C6D0)

// Gemini Primary Accents, Vibrant Purples & High-Contrast Highlights
val GeminiBlue80 = Color(0xFFA8C7FA)
val GeminiBlue40 = Color(0xFF1B6EF3)
val GeminiBlueContainerDark = Color(0xFF1E3A7A)
val GeminiOnBlueContainerDark = Color(0xFFD8E6FF)

val GeminiPurple80 = Color(0xFFD0BCFF)
val GeminiPurpleVibrant = Color(0xFFB388FF)
val GeminiPurple40 = Color(0xFF6F42C1)
val GeminiPurpleContainerDark = Color(0xFF3B236A)
val GeminiOnPurpleContainerDark = Color(0xFFEFDBFF)

val GeminiRed80 = Color(0xFFFFB4AB)
val GeminiCoral80 = Color(0xFFF48FB1)
val GeminiCoral40 = Color(0xFFC2185B)
val GeminiEmerald80 = Color(0xFF81C995)

// High-Contrast Text Tokens
val GeminiDarkOnBackground = Color(0xFFF3F5F8)
val GeminiDarkOnSurface = Color(0xFFF1F3F9)
val GeminiDarkOnSurfaceVariant = Color(0xFFC4C9D6)
val GeminiLightOnBackground = Color(0xFF14171F)
val GeminiLightOnSurface = Color(0xFF181B24)
val GeminiLightOnSurfaceVariant = Color(0xFF434752)

// Aether AI Brand Gradient (Electric Blue -> Cyan Glow)
val GeminiSparkleGradient = Brush.linearGradient(
    colors = listOf(
        Color(0xFF0055FF),
        Color(0xFF00A8FF),
        Color(0xFF29E5FF)
    )
)

val GeminiSparkleGradientSoft = Brush.linearGradient(
    colors = listOf(
        Color(0xFF0055FF).copy(alpha = 0.18f),
        Color(0xFF00A8FF).copy(alpha = 0.18f),
        Color(0xFF29E5FF).copy(alpha = 0.18f)
    )
)

// Semantic Status Colors
val StatusSuccess = Color(0xFF34A853)
val StatusWarning = Color(0xFFFBBC04)
val StatusError = Color(0xFFFF5449)
val CodeBlockBackground = Color(0xFF12151C)
val CodeBlockBorder = Color(0xFF2E3446)

// Component Compatibility Aliases
val AetherCyan80 = GeminiBlue80
val AetherIndigo80 = GeminiPurpleVibrant
val AetherEmerald80 = GeminiEmerald80
val AetherBlue40 = GeminiBlue40
val AetherIndigo40 = GeminiPurple40
val AetherEmerald40 = GeminiEmerald80


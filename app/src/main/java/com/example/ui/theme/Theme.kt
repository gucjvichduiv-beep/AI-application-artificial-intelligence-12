package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = GeminiBlue80,
    onPrimary = Color(0xFF002D6C),
    primaryContainer = GeminiBlueContainerDark,
    onPrimaryContainer = GeminiOnBlueContainerDark,
    inversePrimary = GeminiBlue40,
    secondary = GeminiPurpleVibrant,
    onSecondary = Color(0xFF26124D),
    secondaryContainer = GeminiPurpleContainerDark,
    onSecondaryContainer = GeminiOnPurpleContainerDark,
    tertiary = GeminiCoral80,
    onTertiary = Color(0xFF4A1527),
    tertiaryContainer = Color(0xFF67233B),
    onTertiaryContainer = Color(0xFFFFD9E2),
    background = GeminiDarkBg,
    onBackground = GeminiDarkOnBackground,
    surface = GeminiDarkSurface,
    onSurface = GeminiDarkOnSurface,
    surfaceVariant = GeminiDarkSurfaceVariant,
    onSurfaceVariant = GeminiDarkOnSurfaceVariant,
    surfaceTint = GeminiBlue80,
    inverseSurface = Color(0xFFE4E7EF),
    inverseOnSurface = Color(0xFF1A1D24),
    error = StatusError,
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = GeminiDarkOutline,
    outlineVariant = GeminiDarkOutlineVariant,
    scrim = Color(0xFF000000),
    surfaceBright = GeminiDarkSurfaceHighest,
    surfaceContainer = GeminiDarkSurfaceContainer,
    surfaceContainerHigh = GeminiDarkSurfaceHigh,
    surfaceContainerHighest = GeminiDarkSurfaceHighest,
    surfaceContainerLow = GeminiDarkSurfaceLow,
    surfaceContainerLowest = GeminiDarkSurfaceLowest,
    surfaceDim = GeminiDarkBg
)

private val LightColorScheme = lightColorScheme(
    primary = GeminiBlue40,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E4FF),
    onPrimaryContainer = Color(0xFF001A41),
    inversePrimary = GeminiBlue80,
    secondary = GeminiPurple40,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEBDDFF),
    onSecondaryContainer = Color(0xFF230F46),
    tertiary = GeminiCoral40,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFD9E2),
    onTertiaryContainer = Color(0xFF3E001D),
    background = GeminiLightBg,
    onBackground = GeminiLightOnBackground,
    surface = GeminiLightSurface,
    onSurface = GeminiLightOnSurface,
    surfaceVariant = GeminiLightSurfaceVariant,
    onSurfaceVariant = GeminiLightOnSurfaceVariant,
    surfaceTint = GeminiBlue40,
    inverseSurface = Color(0xFF2D313A),
    inverseOnSurface = Color(0xFFF0F2FA),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = GeminiLightOutline,
    outlineVariant = GeminiLightOutlineVariant,
    scrim = Color(0xFF000000),
    surfaceBright = GeminiLightSurfaceLowest,
    surfaceContainer = GeminiLightSurfaceContainer,
    surfaceContainerHigh = GeminiLightSurfaceHigh,
    surfaceContainerHighest = GeminiLightSurfaceHighest,
    surfaceContainerLow = GeminiLightSurfaceLow,
    surfaceContainerLowest = GeminiLightSurfaceLowest,
    surfaceDim = GeminiLightSurfaceHighest
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    fontScale: Float = 1.0f,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.statusBarColor = colorScheme.background.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = colorScheme.surface.toArgb()
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = buildScaledTypography(fontScale),
        content = content
    )
}

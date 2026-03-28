package com.sentinel.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = SentinelBlue,
    onPrimary = TextPrimary,
    primaryContainer = SentinelBlueDark,
    onPrimaryContainer = SentinelTealLight,

    secondary = SentinelTeal,
    onSecondary = TextPrimary,
    secondaryContainer = SentinelTealDark(),
    onSecondaryContainer = SentinelTealLight,

    tertiary = AuthenticGreen,
    onTertiary = TextPrimary,

    error = AlertRed,
    onError = TextPrimary,
    errorContainer = AlertRedLight,
    onErrorContainer = Color.Black,

    background = BackgroundDark,
    onBackground = TextPrimary,

    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceLight,
    onSurfaceVariant = TextSecondary,

    outline = TextMuted,
    outlineVariant = SurfaceLight
)

private fun SentinelTealDark(): Color = Color(0xFF004D40)

@Composable
fun SentinelTheme(
    darkTheme: Boolean = true, // Always dark theme for better camera view
    dynamicColor: Boolean = false, // Disable dynamic colors for consistent theming
    content: @Composable () -> Unit
) {
    val colorScheme = DarkColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = BackgroundDark.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SentinelTypography,
        content = content
    )
}
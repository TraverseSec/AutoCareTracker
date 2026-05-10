package com.autocaretracker.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColors = lightColorScheme(
    primary = OceanBlue,
    secondary = Slate700,
    tertiary = GreenGood,
    background = SurfaceLight,
    surface = androidx.compose.ui.graphics.Color.White,
    surfaceVariant = Slate100,
    error = RedOverdue,
)

private val DarkColors = darkColorScheme(
    primary = SkyBlue,
    secondary = Slate100,
    tertiary = androidx.compose.ui.graphics.Color(0xFF7AD98A),
    background = Slate900,
    surface = SurfaceDark,
    surfaceVariant = Slate800,
    error = androidx.compose.ui.graphics.Color(0xFFFF8A80),
)

private val AppShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(10),
    small = androidx.compose.foundation.shape.RoundedCornerShape(16),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(22),
    large = androidx.compose.foundation.shape.RoundedCornerShape(28),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(34),
)

@Composable
fun AutoCareTrackerTheme(
    useDynamicColor: Boolean = true,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColors
        else -> LightColors
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content,
    )
}


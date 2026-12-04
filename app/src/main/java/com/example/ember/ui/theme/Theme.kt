package com.example.ember.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private fun materialScheme(c: EmberColors, dark: Boolean) =
    if (dark) darkColorScheme(
        primary = c.clay, onPrimary = c.paper, secondary = c.sage, onSecondary = c.ink,
        background = c.paper, onBackground = c.ink, surface = c.oat, onSurface = c.ink, outline = c.oat
    ) else lightColorScheme(
        primary = c.clay, onPrimary = c.paper, secondary = c.sage, onSecondary = c.ink,
        background = c.paper, onBackground = c.ink, surface = c.oat, onSurface = c.ink, outline = c.oat
    )

@Composable
fun EmberTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkEmberColors else LightEmberColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            // Edge-to-edge: the app draws behind the system bars, so only their icon colour is set here.
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalEmberColors provides colors) {
        MaterialTheme(
            colorScheme = materialScheme(colors, darkTheme),
            typography = Typography,
            content = content
        )
    }
}

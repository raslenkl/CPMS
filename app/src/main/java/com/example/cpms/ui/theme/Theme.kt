package com.example.cpms.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cpms.viewmodel.ThemeViewModel

private val DarkColorScheme = darkColorScheme(
    // Primary colors
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = Purple40,
    onPrimaryContainer = Purple80,

    // Secondary colors
    secondary = AccentPurple,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Purple40,
    onSecondaryContainer = Purple80,

    // Tertiary colors
    tertiary = ProgressBlue,
    onTertiary = Color(0xFFFFFFFF),

    // Background & Surface
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,

    // Functional colors
    outline = DarkOutline,
    outlineVariant = Color(0xFF49454F),
    error = ErrorRed,
    onError = Color(0xFFFFFFFF),

    // Container colors
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceVariant,
    surfaceContainerHighest = Color(0xFF36313D)
)

private val LightColorScheme = lightColorScheme(
    // Primary colors
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = Purple80,
    onPrimaryContainer = Purple20,

    // Secondary colors
    secondary = AccentPurple,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Purple80,
    onSecondaryContainer = Purple20,

    // Tertiary colors
    tertiary = ProgressBlue,
    onTertiary = Color(0xFFFFFFFF),

    // Background & Surface
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,

    // Functional colors
    outline = LightOutline,
    outlineVariant = Color(0xFFCAC4D0),
    error = ErrorRed,
    onError = Color(0xFFFFFFFF),

    // Container colors
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceVariant,
    surfaceContainerHighest = Color(0xFFE6E0E9)
)

@Composable
fun CPMSTheme(
    themeViewModel: ThemeViewModel = viewModel(),  // ← Inject ViewModel
    content: @Composable () -> Unit
) {
    val darkTheme = themeViewModel.isDarkMode.value  // ← Use ViewModel state

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            window?.statusBarColor = colorScheme.primary.toArgb()
            window?.let {
                WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
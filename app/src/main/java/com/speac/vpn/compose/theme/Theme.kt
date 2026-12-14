package com.speac.vpn.compose.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme =
    darkColorScheme(
        primary = SingBoxPrimary,
        onPrimary = Color(0xFF241342),
        primaryContainer = Color(0xFF3A2864),
        onPrimaryContainer = Color(0xFFE8DEFF),
        secondary = Color(0xFFBFAAFF),
        tertiary = SpeacTeal,
        background = Color(0xFF0B0A10),
        onBackground = Color(0xFFF1EEF7),
        surface = Color(0xFF100F16),
        onSurface = Color(0xFFF1EEF7),
        surfaceVariant = Color(0xFF211E2A),
        onSurfaceVariant = Color(0xFFBDB7C9),
        surfaceContainer = Color(0xFF15131C),
        surfaceContainerHigh = Color(0xFF201D29),
        surfaceContainerHighest = Color(0xFF2A2634),
        outline = Color(0xFF514B5B),
        error = SpeacRose,
    )

private val LightColorScheme =
    lightColorScheme(
        primary = Color(0xFF6447AE),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE9DEFF),
        onPrimaryContainer = Color(0xFF26124D),
        secondary = Color(0xFF7658BC),
        tertiary = Color(0xFF287A60),
        background = Color(0xFFF7F5FB),
        onBackground = Color(0xFF1A1721),
        surface = Color(0xFFFFFCFF),
        onSurface = Color(0xFF1A1721),
        surfaceVariant = Color(0xFFEAE5F1),
        onSurfaceVariant = Color(0xFF5F5969),
        surfaceContainer = Color(0xFFF0ECF5),
        surfaceContainerHigh = Color(0xFFE9E4F0),
        surfaceContainerHighest = Color(0xFFE1DCE9),
        outline = Color(0xFF817A8B),
        error = Color(0xFFB3263E),
    )

@Immutable
data class StatusColors(
    val good: Color,
    val medium: Color,
    val bad: Color,
    val info: Color,
)

@Immutable
data class ThemeController(
    val darkMode: Boolean,
    val setDarkMode: (Boolean) -> Unit,
)

private val DarkStatusColors =
    StatusColors(
        good = Color(0xFF7CB89E),
        medium = Color(0xFFD3A45E),
        bad = Color(0xFFDB8A62),
        info = Color(0xFF8FB4D6),
    )

private val LightStatusColors =
    StatusColors(
        good = Color(0xFF3D8168),
        medium = Color(0xFFA8742F),
        bad = Color(0xFFC25E32),
        info = Color(0xFF4A7BA6),
    )

val LocalStatusColors = staticCompositionLocalOf { LightStatusColors }
val LocalThemeController = staticCompositionLocalOf { ThemeController(true) {} }

@Composable
fun Theme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    onDarkThemeChange: (Boolean) -> Unit = {},
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= 31 -> {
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
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalStatusColors provides if (darkTheme) DarkStatusColors else LightStatusColors,
        LocalThemeController provides ThemeController(darkTheme, onDarkThemeChange),
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = Shapes,
            content = content,
        )
    }
}

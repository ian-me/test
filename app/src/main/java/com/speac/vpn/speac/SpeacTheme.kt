package com.speac.vpn.speac

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object SpeacPalette {
    val emerald = Color(0xFF22C55E)
    val emeraldBright = Color(0xFF4ADE80)
    // Legacy names remain as aliases for existing SPEAC UI call sites.
    val violet = emerald
    val violetBright = emeraldBright
    val mint = emerald
    val amber = Color(0xFFF59E0B)
    val dark = Color(0xFF111318)
    val darkPanel = Color(0xFF191D24)
    val darkRaised = Color(0xFF232832)
    val darkLine = Color(0xFF303641)
    val light = Color(0xFFF5F6F8)
    val lightPanel = Color(0xFFFFFFFF)
    val lightRaised = Color(0xFFEEF0F4)
    val ink = Color(0xFF171B22)
    val muted = Color(0xFF9BA4B2)
    val lightMuted = Color(0xFF687181)
    val danger = Color(0xFFEF4444)
}

@Composable
fun SpeacTheme(dark: Boolean, content: @Composable () -> Unit) {
    val scheme = if (dark) {
        darkColorScheme(
            primary = SpeacPalette.emerald,
            onPrimary = Color(0xFF052E16),
            primaryContainer = Color(0xFF17412C),
            onPrimaryContainer = Color(0xFFD8F9E5),
            secondary = Color(0xFF303641),
            onSecondary = Color(0xFFFAFAFA),
            tertiary = SpeacPalette.mint,
            background = SpeacPalette.dark,
            onBackground = Color(0xFFFAFAFA),
            surface = SpeacPalette.darkPanel,
            onSurface = Color(0xFFFAFAFA),
            surfaceVariant = SpeacPalette.darkRaised,
            onSurfaceVariant = SpeacPalette.muted,
            outline = SpeacPalette.darkLine,
            error = SpeacPalette.danger,
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF16864A),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFDDF7E7),
            onPrimaryContainer = Color(0xFF14532D),
            secondary = Color(0xFFEEF0F4),
            onSecondary = Color(0xFF18181B),
            tertiary = Color(0xFF16864A),
            background = SpeacPalette.light,
            onBackground = SpeacPalette.ink,
            surface = SpeacPalette.lightPanel,
            onSurface = SpeacPalette.ink,
            surfaceVariant = SpeacPalette.lightRaised,
            onSurfaceVariant = SpeacPalette.lightMuted,
            outline = Color(0xFFE1E5EB),
            error = Color(0xFFDC2626),
        )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

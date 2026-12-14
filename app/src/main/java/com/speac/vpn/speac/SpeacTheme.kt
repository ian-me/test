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
    val dark = Color(0xFF09090B)
    val darkPanel = Color(0xFF09090B)
    val darkRaised = Color(0xFF18181B)
    val darkLine = Color(0xFF27272A)
    val light = Color(0xFFFFFFFF)
    val lightPanel = Color(0xFFFFFFFF)
    val lightRaised = Color(0xFFF4F4F5)
    val ink = Color(0xFF09090B)
    val muted = Color(0xFFA1A1AA)
    val lightMuted = Color(0xFF71717A)
    val danger = Color(0xFFEF4444)
}

@Composable
fun SpeacTheme(dark: Boolean, content: @Composable () -> Unit) {
    val scheme = if (dark) {
        darkColorScheme(
            primary = SpeacPalette.emerald,
            onPrimary = Color(0xFF052E16),
            primaryContainer = Color(0xFF14532D),
            onPrimaryContainer = Color(0xFFDCFCE7),
            secondary = Color(0xFF27272A),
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
            primary = Color(0xFF15803D),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFDCFCE7),
            onPrimaryContainer = Color(0xFF14532D),
            secondary = Color(0xFFF4F4F5),
            onSecondary = Color(0xFF18181B),
            tertiary = Color(0xFF15803D),
            background = SpeacPalette.light,
            onBackground = SpeacPalette.ink,
            surface = SpeacPalette.lightPanel,
            onSurface = SpeacPalette.ink,
            surfaceVariant = SpeacPalette.lightRaised,
            onSurfaceVariant = SpeacPalette.lightMuted,
            outline = Color(0xFFE4E4E7),
            error = Color(0xFFDC2626),
        )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

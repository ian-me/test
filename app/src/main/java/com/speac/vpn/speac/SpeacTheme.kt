package com.speac.vpn.speac

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object SpeacPalette {
    val emerald = Color(0xFF39D99A)
    val emeraldBright = Color(0xFF9AF3CB)
    // Legacy names remain as aliases for existing SPEAC UI call sites.
    val violet = emerald
    val violetBright = emeraldBright
    val mint = Color(0xFF78E0B5)
    val amber = Color(0xFFFFC978)
    val dark = Color(0xFF070B09)
    val darkPanel = Color(0xFF101713)
    val darkRaised = Color(0xFF19231D)
    val darkLine = Color(0xFF293A30)
    val light = Color(0xFFF6F4FB)
    val lightPanel = Color(0xFFFFFFFF)
    val lightRaised = Color(0xFFEDE9F6)
    val ink = Color(0xFF17151D)
    val muted = Color(0xFFA4A2B0)
    val lightMuted = Color(0xFF706B7A)
    val danger = Color(0xFFFF7589)
}

@Composable
fun SpeacTheme(dark: Boolean, content: @Composable () -> Unit) {
    val scheme = if (dark) {
        darkColorScheme(
            primary = SpeacPalette.emerald,
            onPrimary = Color(0xFF032519),
            primaryContainer = Color(0xFF174B35),
            onPrimaryContainer = Color(0xFFD7FBE8),
            secondary = Color(0xFF9AF3CB),
            tertiary = SpeacPalette.mint,
            background = SpeacPalette.dark,
            onBackground = Color(0xFFF6F3FD),
            surface = SpeacPalette.darkPanel,
            onSurface = Color(0xFFF6F3FD),
            surfaceVariant = SpeacPalette.darkRaised,
            onSurfaceVariant = SpeacPalette.muted,
            outline = SpeacPalette.darkLine,
            error = SpeacPalette.danger,
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF0B8C60),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFC2F3DB),
            onPrimaryContainer = Color(0xFF002414),
            secondary = Color(0xFF167A56),
            tertiary = Color(0xFF2E8068),
            background = SpeacPalette.light,
            onBackground = SpeacPalette.ink,
            surface = SpeacPalette.lightPanel,
            onSurface = SpeacPalette.ink,
            surfaceVariant = SpeacPalette.lightRaised,
            onSurfaceVariant = SpeacPalette.lightMuted,
            outline = Color(0xFFD5CFDF),
            error = Color(0xFFB8324A),
        )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

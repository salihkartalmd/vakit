package com.salihkartal.vakit.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.salihkartal.vakit.data.ThemeMode
import io.github.neoruaa.glasmio.core.GlassAppearance
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.defaultGlassColors
import io.github.neoruaa.glasmio.core.glasmioColorScheme
import io.github.neoruaa.glasmio.core.glasmioTypography

val LocalIsDarkTheme = staticCompositionLocalOf { false }

// Native iOS 27 refined emerald accent (light & dark)
val VakitIosAccentLight = Color(0xFF147A58)
val VakitIosAccentDark = Color(0xFF32D79B)

@Composable
fun VakitTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val accent = if (useDark) VakitIosAccentDark else VakitIosAccentLight
    val colorScheme = remember(useDark, accent) {
        glasmioColorScheme(isDark = useDark, accent = accent)
    }
    val glassColors = remember(useDark, accent) {
        defaultGlassColors(isDark = useDark, accent = accent)
    }
    val typography = remember { glasmioTypography() }

    val glassAppearance = remember {
        // Keep real frosted glass backdrop blur enabled (reduceTransparency = false) while
        // disabling the multi-pass AGSL per-frame lens-refraction mip atlas on sliding thumbs
        // (nav bar, switches, segmented controls, sliders) for locked high-FPS touch response.
        GlassAppearance(
            liquidGlassEnabled = false,
            reduceTransparency = false,
            glassDiffusion = 0.55f,
        )
    }

    CompositionLocalProvider(LocalIsDarkTheme provides useDark) {
        GlasmioTheme(
            isDark = useDark,
            colorScheme = colorScheme,
            typography = typography,
            colors = glassColors,
            appearance = glassAppearance,
            content = content,
        )
    }
}

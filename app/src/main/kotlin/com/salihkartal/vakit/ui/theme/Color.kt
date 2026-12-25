package com.salihkartal.vakit.ui.theme

import androidx.compose.ui.graphics.Color
import com.salihkartal.vakit.data.PrayerType

// Base Light Palette (Warm Alabaster & Ink)
val LightBackground = Color(0xFFF6F5F0)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFECE9E0)
val LightOutline = Color(0xFFDAD6CA)
val LightTextPrimary = Color(0xFF1A1A17)
val LightTextSecondary = Color(0xFF636056)
val LightPrimary = Color(0xFF1E5649)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFD9EDE6)
val LightOnPrimaryContainer = Color(0xFF0E352B)

// Base Dark Palette (Deep Calm Obsidian)
val DarkBackground = Color(0xFF101216)
val DarkSurface = Color(0xFF191C22)
val DarkSurfaceVariant = Color(0xFF232730)
val DarkOutline = Color(0xFF343945)
val DarkTextPrimary = Color(0xFFF2F1EC)
val DarkTextSecondary = Color(0xFFA09E95)
val DarkPrimary = Color(0xFF69C5A8)
val DarkOnPrimary = Color(0xFF08261E)
val DarkPrimaryContainer = Color(0xFF193C33)
val DarkOnPrimaryContainer = Color(0xFFC8EFE1)

// Semantic Swipe Feedback Colors
val PrayedGreenLight = Color(0xFF237A4F)
val PrayedGreenDark = Color(0xFF4AD18E)
val MissedTerracottaLight = Color(0xFFC14933)
val MissedTerracottaDark = Color(0xFFF07560)

// Floating Frosted Glass Chrome Tokens
val GlassSurfaceLight = Color(0xFFFCFBF8)
val GlassSurfaceDark = Color(0xFF1E222B)
val GlassShadowLight = Color(0xFF1A1A17)
val GlassShadowDark = Color(0xFF000000)

data class PrayerPalette(
    val gradientStart: Color,
    val gradientEnd: Color,
    val accent: Color,
    val subtleGlow: Color,
)

fun PrayerType.palette(darkTheme: Boolean): PrayerPalette {
    return when (this) {
        PrayerType.SABAH -> if (!darkTheme) {
            PrayerPalette(
                gradientStart = Color(0xFF2A3B66),
                gradientEnd = Color(0xFFCA7F65),
                accent = Color(0xFFD6886A),
                subtleGlow = Color(0xFFFFD6BA),
            )
        } else {
            PrayerPalette(
                gradientStart = Color(0xFF1A2542),
                gradientEnd = Color(0xFF6A3D39),
                accent = Color(0xFFE59D82),
                subtleGlow = Color(0xFFF3B79D),
            )
        }

        PrayerType.OGLE -> if (!darkTheme) {
            PrayerPalette(
                gradientStart = Color(0xFF1F5D91),
                gradientEnd = Color(0xFF56A1CC),
                accent = Color(0xFF3482B5),
                subtleGlow = Color(0xFFC5EBFF),
            )
        } else {
            PrayerPalette(
                gradientStart = Color(0xFF133454),
                gradientEnd = Color(0xFF235B7D),
                accent = Color(0xFF66B2DE),
                subtleGlow = Color(0xFF9CD4F5),
            )
        }

        PrayerType.IKINDI -> if (!darkTheme) {
            PrayerPalette(
                gradientStart = Color(0xFFA5631E),
                gradientEnd = Color(0xFFDBA048),
                accent = Color(0xFFC47F29),
                subtleGlow = Color(0xFFFFE5B0),
            )
        } else {
            PrayerPalette(
                gradientStart = Color(0xFF4F2E0E),
                gradientEnd = Color(0xFF84531C),
                accent = Color(0xFFE7AE56),
                subtleGlow = Color(0xFFF8CF88),
            )
        }

        PrayerType.AKSAM -> if (!darkTheme) {
            PrayerPalette(
                gradientStart = Color(0xFF772F3C),
                gradientEnd = Color(0xFFC66546),
                accent = Color(0xFFBA5140),
                subtleGlow = Color(0xFFFFC9B5),
            )
        } else {
            PrayerPalette(
                gradientStart = Color(0xFF421825),
                gradientEnd = Color(0xFF783629),
                accent = Color(0xFFE27E62),
                subtleGlow = Color(0xFFF6A890),
            )
        }

        PrayerType.YATSI -> if (!darkTheme) {
            PrayerPalette(
                gradientStart = Color(0xFF1A2447),
                gradientEnd = Color(0xFF394D82),
                accent = Color(0xFF3D528C),
                subtleGlow = Color(0xFFBDCEFF),
            )
        } else {
            PrayerPalette(
                gradientStart = Color(0xFF11172E),
                gradientEnd = Color(0xFF26345C),
                accent = Color(0xFF839AD9),
                subtleGlow = Color(0xFFAEC1F5),
            )
        }

        PrayerType.VITIR -> if (!darkTheme) {
            PrayerPalette(
                gradientStart = Color(0xFF3A2B5B),
                gradientEnd = Color(0xFF66518F),
                accent = Color(0xFF6B5496),
                subtleGlow = Color(0xFFE1D4FF),
            )
        } else {
            PrayerPalette(
                gradientStart = Color(0xFF201738),
                gradientEnd = Color(0xFF3E2E63),
                accent = Color(0xFFB09AE0),
                subtleGlow = Color(0xFFD2C2F7),
            )
        }
    }
}

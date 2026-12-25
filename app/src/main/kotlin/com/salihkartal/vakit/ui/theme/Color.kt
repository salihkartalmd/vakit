package com.salihkartal.vakit.ui.theme

import androidx.compose.ui.graphics.Color
import com.salihkartal.vakit.data.PrayerType

// Base Light Palette (Warm Parchment / Alabaster & Deep Ink)
val LightBackground = Color(0xFFF6F2E9)
val LightSurface = Color(0xFFFFFDFA)
val LightSurfaceVariant = Color(0xFFECE5D8)
val LightSurfaceContainerLow = Color(0xFFFAF6EE)
val LightSurfaceContainer = Color(0xFFF3EDE1)
val LightSurfaceContainerHigh = Color(0xFFEBE4D6)
val LightOutline = Color(0xFFD8CEBC)
val LightTextPrimary = Color(0xFF1A1815)
val LightTextSecondary = Color(0xFF635D52)
val LightPrimary = Color(0xFF185347)
val LightOnPrimary = Color(0xFFFDFBF7)
val LightPrimaryContainer = Color(0xFFD7EAE3)
val LightOnPrimaryContainer = Color(0xFF0C332A)
val LightSecondary = Color(0xFF9C7232)
val LightOnSecondary = Color(0xFFFFFDFA)
val LightSecondaryContainer = Color(0xFFF3E6CE)
val LightOnSecondaryContainer = Color(0xFF422E0D)
val LightTertiary = Color(0xFF395075)
val LightOnTertiary = Color(0xFFFFFDFA)

// Base Dark Palette (Deep Nocturnal Obsidian & Burnished Gold / Emerald)
val DarkBackground = Color(0xFF0C0F14)
val DarkSurface = Color(0xFF151922)
val DarkSurfaceVariant = Color(0xFF1F2531)
val DarkSurfaceContainerLow = Color(0xFF12161E)
val DarkSurfaceContainer = Color(0xFF181D27)
val DarkSurfaceContainerHigh = Color(0xFF222936)
val DarkOutline = Color(0xFF313949)
val DarkTextPrimary = Color(0xFFF4EFE6)
val DarkTextSecondary = Color(0xFFA29D93)
val DarkPrimary = Color(0xFF69C9A9)
val DarkOnPrimary = Color(0xFF07251D)
val DarkPrimaryContainer = Color(0xFF163B32)
val DarkOnPrimaryContainer = Color(0xFFC9F2E3)
val DarkSecondary = Color(0xFFD8AF66)
val DarkOnSecondary = Color(0xFF2B1E07)
val DarkSecondaryContainer = Color(0xFF3B2E17)
val DarkOnSecondaryContainer = Color(0xFFF5DFB3)
val DarkTertiary = Color(0xFF8CA8DB)
val DarkOnTertiary = Color(0xFF10203D)

// Artisanal Muvakkithane Brass Accents
val BrassGoldLight = Color(0xFFA67B35)
val BrassGoldDark = Color(0xFFDAB46C)

// Semantic Swipe Feedback Colors
val PrayedGreenLight = Color(0xFF1E774C)
val PrayedGreenDark = Color(0xFF4ED494)
val MissedTerracottaLight = Color(0xFFB94732)
val MissedTerracottaDark = Color(0xFFEF7A64)

// Floating Frosted Glass Chrome Tokens
val GlassSurfaceLight = Color(0xFFFCF9F2)
val GlassSurfaceDark = Color(0xFF171C26)
val GlassShadowLight = Color(0xFF1A1712)
val GlassShadowDark = Color(0xFF000000)

data class PrayerPalette(
    val gradientStart: Color,
    val gradientMid: Color,
    val gradientEnd: Color,
    val accent: Color,
    val subtleGlow: Color,
    val ambientBackdrop: Color,
)

fun PrayerType.palette(darkTheme: Boolean): PrayerPalette {
    return when (this) {
        PrayerType.SABAH -> if (!darkTheme) {
            PrayerPalette(
                gradientStart = Color(0xFF1B274C),
                gradientMid = Color(0xFF5D466E),
                gradientEnd = Color(0xFFC9785D),
                accent = Color(0xFFC46B52),
                subtleGlow = Color(0xFFFFD8BD),
                ambientBackdrop = Color(0xFFE6A58B),
            )
        } else {
            PrayerPalette(
                gradientStart = Color(0xFF101830),
                gradientMid = Color(0xFF332747),
                gradientEnd = Color(0xFF743F3B),
                accent = Color(0xFFE69B80),
                subtleGlow = Color(0xFFF6C2A8),
                ambientBackdrop = Color(0xFF54333A),
            )
        }

        PrayerType.OGLE -> if (!darkTheme) {
            PrayerPalette(
                gradientStart = Color(0xFF154A7A),
                gradientMid = Color(0xFF236E9E),
                gradientEnd = Color(0xFF4794BA),
                accent = Color(0xFF2472A4),
                subtleGlow = Color(0xFFD6F2FF),
                ambientBackdrop = Color(0xFF7AB9DC),
            )
        } else {
            PrayerPalette(
                gradientStart = Color(0xFF0C2642),
                gradientMid = Color(0xFF153E61),
                gradientEnd = Color(0xFF215B7E),
                accent = Color(0xFF6AB8E6),
                subtleGlow = Color(0xFFAADAF7),
                ambientBackdrop = Color(0xFF1A4666),
            )
        }

        PrayerType.IKINDI -> if (!darkTheme) {
            PrayerPalette(
                gradientStart = Color(0xFF7D4514),
                gradientMid = Color(0xFFA9651E),
                gradientEnd = Color(0xFFC98B38),
                accent = Color(0xFFB36D1D),
                subtleGlow = Color(0xFFFFE5AC),
                ambientBackdrop = Color(0xFFE0B265),
            )
        } else {
            PrayerPalette(
                gradientStart = Color(0xFF381E09),
                gradientMid = Color(0xFF5C3510),
                gradientEnd = Color(0xFF85521C),
                accent = Color(0xFFE8B058),
                subtleGlow = Color(0xFFFAD391),
                ambientBackdrop = Color(0xFF5E3B14),
            )
        }

        PrayerType.AKSAM -> if (!darkTheme) {
            PrayerPalette(
                gradientStart = Color(0xFF4E1D34),
                gradientMid = Color(0xFF8C313F),
                gradientEnd = Color(0xFFC25C3E),
                accent = Color(0xFFB3443C),
                subtleGlow = Color(0xFFFFC9B0),
                ambientBackdrop = Color(0xFFD98470),
            )
        } else {
            PrayerPalette(
                gradientStart = Color(0xFF290F1D),
                gradientMid = Color(0xFF4F1B28),
                gradientEnd = Color(0xFF7A3327),
                accent = Color(0xFFE57F66),
                subtleGlow = Color(0xFFF8B09A),
                ambientBackdrop = Color(0xFF572228),
            )
        }

        PrayerType.YATSI -> if (!darkTheme) {
            PrayerPalette(
                gradientStart = Color(0xFF121A38),
                gradientMid = Color(0xFF21305E),
                gradientEnd = Color(0xFF344980),
                accent = Color(0xFF334A85),
                subtleGlow = Color(0xFFC5D7FF),
                ambientBackdrop = Color(0xFF788EC7),
            )
        } else {
            PrayerPalette(
                gradientStart = Color(0xFF0A0F24),
                gradientMid = Color(0xFF141E40),
                gradientEnd = Color(0xFF23325C),
                accent = Color(0xFF859EE0),
                subtleGlow = Color(0xFFBACDF9),
                ambientBackdrop = Color(0xFF1F2C52),
            )
        }

        PrayerType.VITIR -> if (!darkTheme) {
            PrayerPalette(
                gradientStart = Color(0xFF271B44),
                gradientMid = Color(0xFF422D68),
                gradientEnd = Color(0xFF5F417D),
                accent = Color(0xFF634890),
                subtleGlow = Color(0xFFFFDFA6),
                ambientBackdrop = Color(0xFFA08AC9),
            )
        } else {
            PrayerPalette(
                gradientStart = Color(0xFF140E26),
                gradientMid = Color(0xFF261A42),
                gradientEnd = Color(0xFF3D295E),
                accent = Color(0xFFB39AE6),
                subtleGlow = Color(0xFFFFD896),
                ambientBackdrop = Color(0xFF342354),
            )
        }
    }
}

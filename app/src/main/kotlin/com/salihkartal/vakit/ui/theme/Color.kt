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
    val inkPrimary: Color,
    val inkSecondary: Color,
    val sceneryFar: Color,
    val sceneryMid: Color,
    val sceneryNear: Color,
    val celestialCore: Color,
    val celestialHalo: Color,
    val pillContainer: Color,
    val pillContent: Color,
    val bottomVeil: Color,
)

fun PrayerType.palette(darkTheme: Boolean): PrayerPalette {
    return when (this) {
        // SABAH:
        // Light -> Airy pastel anime sunrise (periwinkle sky -> blossom peach -> buttercream dawn, deep plum ink)
        // Dark  -> Cosmic twilight navy -> velvet plum -> luminous ember-rose dawn aurora
        PrayerType.SABAH -> if (!darkTheme) {
            PrayerPalette(
                gradientStart = Color(0xFF8CA6F8),
                gradientMid = Color(0xFFF6B7BE),
                gradientEnd = Color(0xFFFFE5B8),
                accent = Color(0xFFD66A5A),
                subtleGlow = Color(0xFFFFF4DC),
                ambientBackdrop = Color(0xFFF7B9B4),
                inkPrimary = Color(0xFF231D3B),
                inkSecondary = Color(0xFF4B3E66),
                sceneryFar = Color(0xFF9BA1D4),
                sceneryMid = Color(0xFFCA8BA8),
                sceneryNear = Color(0xFFE9A89B),
                celestialCore = Color(0xFFFFF8E6),
                celestialHalo = Color(0xFFFFCF8A),
                pillContainer = Color(0xFFFFFFFF),
                pillContent = Color(0xFF2C2349),
                bottomVeil = Color(0xFFFFE1C2),
            )
        } else {
            PrayerPalette(
                gradientStart = Color(0xFF070C1E),
                gradientMid = Color(0xFF1F183B),
                gradientEnd = Color(0xFF6B2D45),
                accent = Color(0xFFFF9A84),
                subtleGlow = Color(0xFFFFCBB8),
                ambientBackdrop = Color(0xFF4B2542),
                inkPrimary = Color(0xFFFFF7F0),
                inkSecondary = Color(0xFFE7CFC6),
                sceneryFar = Color(0xFF1A1636),
                sceneryMid = Color(0xFF28193B),
                sceneryNear = Color(0xFF120D22),
                celestialCore = Color(0xFFFFE2C4),
                celestialHalo = Color(0xFFFF7D6B),
                pillContainer = Color(0xFF1A142D),
                pillContent = Color(0xFFFFF4EC),
                bottomVeil = Color(0xFF140D23),
            )
        }

        // OGLE:
        // Light -> Crisp Mediterranean anime midday (vibrant azure -> sky turquoise -> sunlit cream, deep marine ink)
        // Dark  -> Deep sapphire cosmos -> luminous ocean blue -> glowing cyan meridian horizon
        PrayerType.OGLE -> if (!darkTheme) {
            PrayerPalette(
                gradientStart = Color(0xFF3E9FF5),
                gradientMid = Color(0xFF79CFFA),
                gradientEnd = Color(0xFFDDF5FF),
                accent = Color(0xFF1A7AD4),
                subtleGlow = Color(0xFFFFFFFF),
                ambientBackdrop = Color(0xFF7ACBF8),
                inkPrimary = Color(0xFF0D2E4D),
                inkSecondary = Color(0xFF2B567A),
                sceneryFar = Color(0xFF8CCEF2),
                sceneryMid = Color(0xFFAADDF6),
                sceneryNear = Color(0xFFEFF9FF),
                celestialCore = Color(0xFFFFFBE2),
                celestialHalo = Color(0xFFFFDF73),
                pillContainer = Color(0xFFFFFFFF),
                pillContent = Color(0xFF0E3960),
                bottomVeil = Color(0xFFE5F6FF),
            )
        } else {
            PrayerPalette(
                gradientStart = Color(0xFF06162B),
                gradientMid = Color(0xFF0E355B),
                gradientEnd = Color(0xFF196182),
                accent = Color(0xFF66D1FF),
                subtleGlow = Color(0xFFB5ECFF),
                ambientBackdrop = Color(0xFF13486B),
                inkPrimary = Color(0xFFF2FAFF),
                inkSecondary = Color(0xFFB9DCF0),
                sceneryFar = Color(0xFF0D2C4A),
                sceneryMid = Color(0xFF092038),
                sceneryNear = Color(0xFF061526),
                celestialCore = Color(0xFFE6FAFF),
                celestialHalo = Color(0xFF4CC6FF),
                pillContainer = Color(0xFF0B253E),
                pillContent = Color(0xFFEBF8FF),
                bottomVeil = Color(0xFF061627),
            )
        }

        // IKINDI:
        // Light -> Warm golden-hour illustration (apricot honey -> sunlit mango -> buttercream sand, deep cocoa ink)
        // Dark  -> Espresso-amber twilight -> burnished bronze -> molten amber horizon
        PrayerType.IKINDI -> if (!darkTheme) {
            PrayerPalette(
                gradientStart = Color(0xFFF29B52),
                gradientMid = Color(0xFFFBC76E),
                gradientEnd = Color(0xFFFFF0C6),
                accent = Color(0xFFC96E1E),
                subtleGlow = Color(0xFFFFF6DC),
                ambientBackdrop = Color(0xFFF6C270),
                inkPrimary = Color(0xFF3E2208),
                inkSecondary = Color(0xFF6E431B),
                sceneryFar = Color(0xFFE7A25E),
                sceneryMid = Color(0xFFD68443),
                sceneryNear = Color(0xFFF5D29A),
                celestialCore = Color(0xFFFFFCEB),
                celestialHalo = Color(0xFFFFD166),
                pillContainer = Color(0xFFFFFFFF),
                pillContent = Color(0xFF4F2B0A),
                bottomVeil = Color(0xFFFFE8BC),
            )
        } else {
            PrayerPalette(
                gradientStart = Color(0xFF180C05),
                gradientMid = Color(0xFF44220B),
                gradientEnd = Color(0xFF8B4915),
                accent = Color(0xFFFFB954),
                subtleGlow = Color(0xFFFFDF9E),
                ambientBackdrop = Color(0xFF5D3110),
                inkPrimary = Color(0xFFFFF6E8),
                inkSecondary = Color(0xFFE6C7A1),
                sceneryFar = Color(0xFF331908),
                sceneryMid = Color(0xFF241105),
                sceneryNear = Color(0xFF150A03),
                celestialCore = Color(0xFFFFEBC2),
                celestialHalo = Color(0xFFFF9E3B),
                pillContainer = Color(0xFF2A1406),
                pillContent = Color(0xFFFFF2DD),
                bottomVeil = Color(0xFF170B03),
            )
        }

        // AKSAM:
        // Light -> Vivid pastel-coral sunset (berry rose -> tangerine dusk -> warm apricot water, crisp ivory ink)
        // Dark  -> Obsidian wine -> deep magenta-plum -> glowing ember sunset over midnight sea
        PrayerType.AKSAM -> if (!darkTheme) {
            PrayerPalette(
                gradientStart = Color(0xFFC5507D),
                gradientMid = Color(0xFFEF7E60),
                gradientEnd = Color(0xFFFFCE7A),
                accent = Color(0xFFC84654),
                subtleGlow = Color(0xFFFFE7BE),
                ambientBackdrop = Color(0xFFEB8A7B),
                inkPrimary = Color(0xFFFFFBF7),
                inkSecondary = Color(0xFFFFEAE0),
                sceneryFar = Color(0xFF8C3C66),
                sceneryMid = Color(0xFF6B2C52),
                sceneryNear = Color(0xFF4B2040),
                celestialCore = Color(0xFFFFF8E2),
                celestialHalo = Color(0xFFFFBA66),
                pillContainer = Color(0xFF3D1B35),
                pillContent = Color(0xFFFFF8F2),
                bottomVeil = Color(0xFF441B38),
            )
        } else {
            PrayerPalette(
                gradientStart = Color(0xFF150714),
                gradientMid = Color(0xFF47132B),
                gradientEnd = Color(0xFF9E382E),
                accent = Color(0xFFFF7A66),
                subtleGlow = Color(0xFFFFC1A6),
                ambientBackdrop = Color(0xFF5D1D2B),
                inkPrimary = Color(0xFFFFF6F2),
                inkSecondary = Color(0xFFEBC3BA),
                sceneryFar = Color(0xFF2D0D20),
                sceneryMid = Color(0xFF1D0816),
                sceneryNear = Color(0xFF11040D),
                celestialCore = Color(0xFFFFDFBF),
                celestialHalo = Color(0xFFFF6647),
                pillContainer = Color(0xFF270B1C),
                pillContent = Color(0xFFFFF2EC),
                bottomVeil = Color(0xFF13050F),
            )
        }

        // YATSI:
        // Light -> Storybook pastel twilight indigo (twilight sapphire -> soft iris -> misty periwinkle, warm ivory ink)
        // Dark  -> Pure midnight cosmos with subtle aurora-teal mist & crisp glowing crescent/starfield
        PrayerType.YATSI -> if (!darkTheme) {
            PrayerPalette(
                gradientStart = Color(0xFF2D4185),
                gradientMid = Color(0xFF4F66B5),
                gradientEnd = Color(0xFF879CE0),
                accent = Color(0xFF455BB0),
                subtleGlow = Color(0xFFE6EEFF),
                ambientBackdrop = Color(0xFF7D92D6),
                inkPrimary = Color(0xFFFFFDFE),
                inkSecondary = Color(0xFFE0E8FF),
                sceneryFar = Color(0xFF3A4E94),
                sceneryMid = Color(0xFF283978),
                sceneryNear = Color(0xFF1C295B),
                celestialCore = Color(0xFFFFFCEB),
                celestialHalo = Color(0xFFD5E3FF),
                pillContainer = Color(0xFF1B285A),
                pillContent = Color(0xFFF6F9FF),
                bottomVeil = Color(0xFF192657),
            )
        } else {
            PrayerPalette(
                gradientStart = Color(0xFF040814),
                gradientMid = Color(0xFF0D1738),
                gradientEnd = Color(0xFF172C5C),
                accent = Color(0xFF88AEFF),
                subtleGlow = Color(0xFFCAE0FF),
                ambientBackdrop = Color(0xFF172A58),
                inkPrimary = Color(0xFFF4F8FF),
                inkSecondary = Color(0xFFBDD0F5),
                sceneryFar = Color(0xFF0E1B3E),
                sceneryMid = Color(0xFF0A122C),
                sceneryNear = Color(0xFF050A1A),
                celestialCore = Color(0xFFFFFBE6),
                celestialHalo = Color(0xFF7AB8FF),
                pillContainer = Color(0xFF0E1836),
                pillContent = Color(0xFFF0F6FF),
                bottomVeil = Color(0xFF060B1B),
            )
        }

        // VITIR:
        // Light -> Enchanted wisteria-lavender dusk with swaying glowing pastel lanterns
        // Dark  -> Velvet obsidian-violet sanctuary with warm glowing Ottoman kandil lanterns & golden embers
        PrayerType.VITIR -> if (!darkTheme) {
            PrayerPalette(
                gradientStart = Color(0xFF4F3B8A),
                gradientMid = Color(0xFF7C5DB5),
                gradientEnd = Color(0xFFC295D8),
                accent = Color(0xFF714EA8),
                subtleGlow = Color(0xFFFFEBB8),
                ambientBackdrop = Color(0xFFB38CD4),
                inkPrimary = Color(0xFFFFFCF7),
                inkSecondary = Color(0xFFF3E6FF),
                sceneryFar = Color(0xFF5C4291),
                sceneryMid = Color(0xFF422C70),
                sceneryNear = Color(0xFF2E1E52),
                celestialCore = Color(0xFFFFF5CE),
                celestialHalo = Color(0xFFFFD480),
                pillContainer = Color(0xFF2D1D50),
                pillContent = Color(0xFFFFF8EE),
                bottomVeil = Color(0xFF2A1B4C),
            )
        } else {
            PrayerPalette(
                gradientStart = Color(0xFF0A0618),
                gradientMid = Color(0xFF20123D),
                gradientEnd = Color(0xFF3E1F59),
                accent = Color(0xFFC39EFF),
                subtleGlow = Color(0xFFFFDF9B),
                ambientBackdrop = Color(0xFF331B52),
                inkPrimary = Color(0xFFFFF8EE),
                inkSecondary = Color(0xFFE0D0F2),
                sceneryFar = Color(0xFF1B1034),
                sceneryMid = Color(0xFF130B26),
                sceneryNear = Color(0xFF0B0617),
                celestialCore = Color(0xFFFFF0C2),
                celestialHalo = Color(0xFFFFBE5C),
                pillContainer = Color(0xFF1D1138),
                pillContent = Color(0xFFFFF6E8),
                bottomVeil = Color(0xFF0D071B),
            )
        }
    }
}

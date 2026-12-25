package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class TalqentGlassTokens(
    val isDark: Boolean,
    val canvas: Color,
    val glassPanel: Color,
    val glassPanelBottom: Color,
    val glassPill: Color,
    val glassDock: Color,
    val glassHeader: Color,
    val glassBorder: Color,
    val glassDivider: Color,
    val glassHighlight: Color,
    val bloomPrimary: Color,
    val bloomSecondary: Color,
    val bloomTertiary: Color,
    val brand: Color,
    val brandDark: Color,
    val onBrand: Color,
    val avatarTint: Color,
    val avatarInk: Color,
    val onlineGreen: Color,
    val warning: Color,
    val danger: Color,
    val wallpaperId: String,
    val reduceMotion: Boolean = false
)

val LocalTalqentGlass = staticCompositionLocalOf {
    TalqentGlassTokens(
        isDark = false,
        canvas = WhiteCanvas,
        glassPanel = LightPanelSurface,
        glassPanelBottom = LightPanelBottom,
        glassPill = LightPillSurface,
        glassDock = LightDockSurface,
        glassHeader = LightHeaderSurface,
        glassBorder = LightHairlineBorder,
        glassDivider = LightDividerColor,
        glassHighlight = LightGlassHighlight,
        bloomPrimary = Color.Transparent,
        bloomSecondary = Color.Transparent,
        bloomTertiary = Color.Transparent,
        brand = ObsidianBlack,
        brandDark = Color.Black,
        onBrand = PureWhite,
        avatarTint = AvatarTintTeal,
        avatarInk = ObsidianBlack,
        onlineGreen = ObsidianBlack,
        warning = AshGray,
        danger = DeepCharcoal,
        wallpaperId = "white"
    )
}

@Composable
fun talqentAccentPair(accentId: String, isDark: Boolean): Triple<Color, Color, Pair<Color, Color>> {
    if (isDark) {
        return when (accentId) {
            "graphite", "slate" -> Triple(Color(0xFFE4E4E7), Color(0xFFFFFFFF), Color(0xFF27272A) to Color(0xFFFAFAFA))
            "charcoal", "sage" -> Triple(Color(0xFFD4D4D8), Color(0xFFF4F4F5), Color(0xFF242428) to Color(0xFFF4F4F5))
            "zinc", "terracotta" -> Triple(Color(0xFFC4C4CB), Color(0xFFE4E4E7), Color(0xFF222226) to Color(0xFFFAFAFA))
            else -> Triple(PureWhite, Color(0xFFE4E4E7), Color(0xFF232328) to PureWhite)
        }
    }
    return when (accentId) {
        "graphite", "slate" -> Triple(GraphiteTone, DeepCharcoal, Color(0xFFE2E2E6) to DeepCharcoal)
        "charcoal", "sage" -> Triple(SlateGray, GraphiteTone, Color(0xFFE6E6EA) to GraphiteTone)
        "zinc", "terracotta" -> Triple(Color(0xFF3F3F46), DeepCharcoal, Color(0xFFDFDFE4) to DeepCharcoal)
        else -> Triple(ObsidianBlack, Color.Black, Color(0xFFE4E4E7) to ObsidianBlack)
    }
}

fun fontScaleMultiplier(fontScale: String): Float = when (fontScale) {
    "small" -> 0.90f
    "large" -> 1.12f
    "xl" -> 1.24f
    else -> 1.0f
}

private fun buildLightScheme(brand: Color, brandDark: Color, tint: Color, ink: Color): ColorScheme =
    lightColorScheme(
        primary = brand,
        onPrimary = PureWhite,
        primaryContainer = brandDark,
        onPrimaryContainer = PureWhite,
        secondary = GraphiteTone,
        onSecondary = PureWhite,
        secondaryContainer = tint,
        onSecondaryContainer = ink,
        tertiary = SlateGray,
        onTertiary = PureWhite,
        tertiaryContainer = FrostSurface,
        onTertiaryContainer = ObsidianBlack,
        error = LightError,
        onError = PureWhite,
        errorContainer = LightErrorContainer,
        onErrorContainer = LightOnErrorContainer,
        background = LightBackground,
        onBackground = LightOnSurface,
        surface = LightBackground,
        onSurface = LightOnSurface,
        surfaceVariant = tint,
        onSurfaceVariant = LightOnSurfaceVariant,
        outline = LightOutline,
        outlineVariant = LightOutlineVariant,
        surfaceContainerLowest = LightSurfaceLowest,
        surfaceContainerLow = LightSurfaceLow,
        surfaceContainer = LightSurfaceContainer,
        surfaceContainerHigh = LightSurfaceHigh,
        surfaceContainerHighest = LightSurfaceHighest
    )

private fun buildDarkScheme(brand: Color): ColorScheme =
    darkColorScheme(
        primary = brand,
        onPrimary = DarkCanvas,
        primaryContainer = Color(0xFF27272A),
        onPrimaryContainer = PureWhite,
        secondary = Color(0xFFE4E4E7),
        onSecondary = DarkCanvas,
        secondaryContainer = DarkSecondaryContainer,
        onSecondaryContainer = DarkOnSecondaryContainer,
        tertiary = Color(0xFFA1A1AA),
        onTertiary = DarkCanvas,
        tertiaryContainer = DarkSurfaceHigh,
        onTertiaryContainer = PureWhite,
        error = DarkError,
        onError = DarkCanvas,
        errorContainer = DarkErrorContainer,
        onErrorContainer = DarkOnErrorContainer,
        background = DarkCanvas,
        onBackground = DarkOnSurface,
        surface = DarkCanvas,
        onSurface = DarkOnSurface,
        surfaceVariant = DarkSurfaceHigh,
        onSurfaceVariant = DarkOnSurfaceVariant,
        outline = DarkOutline,
        outlineVariant = DarkOutlineVariant,
        surfaceContainerLowest = DarkSurfaceLowest,
        surfaceContainerLow = DarkSurfaceLowest,
        surfaceContainer = DarkSurfaceContainer,
        surfaceContainerHigh = DarkSurfaceHigh,
        surfaceContainerHighest = DarkSurfaceHighest
    )

@Composable
fun TalqentTheme(
    themeMode: String = "light",
    accentId: String = "obsidian",
    fontScale: String = "normal",
    wallpaperId: String = "white",
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }

    val (brand, brandDark, tintInk) = talqentAccentPair(accentId, isDark)
    val (tint, ink) = tintInk

    // Subtle monochrome liquid-glass ambient light blooms (zero color, real frosted depth)
    val blooms = when (wallpaperId) {
        "pure" -> Triple(Color.Transparent, Color.Transparent, Color.Transparent)
        "smoke", "sage", "dusk" -> Triple(
            if (isDark) Color(0x22FFFFFF) else BloomSmoke,
            if (isDark) Color(0x18A1A1AA) else BloomSilver,
            if (isDark) Color(0x12FFFFFF) else BloomFrost
        )
        else -> Triple(
            if (isDark) Color(0x1CFFFFFF) else BloomFrost,
            if (isDark) Color(0x12A1A1AA) else BloomSilver,
            if (isDark) Color(0x14FFFFFF) else BloomSmoke
        )
    }

    val glassTokens = TalqentGlassTokens(
        isDark = isDark,
        canvas = if (isDark) DarkCanvas else WhiteCanvas,
        glassPanel = if (isDark) DarkPanelSurface else LightPanelSurface,
        glassPanelBottom = if (isDark) DarkPanelBottom else LightPanelBottom,
        glassPill = if (isDark) DarkPillSurface else LightPillSurface,
        glassDock = if (isDark) DarkDockSurface else LightDockSurface,
        glassHeader = if (isDark) DarkHeaderSurface else LightHeaderSurface,
        glassBorder = if (isDark) DarkHairlineBorder else LightHairlineBorder,
        glassDivider = if (isDark) DarkDividerColor else LightDividerColor,
        glassHighlight = if (isDark) DarkGlassHighlight else LightGlassHighlight,
        bloomPrimary = blooms.first,
        bloomSecondary = blooms.second,
        bloomTertiary = blooms.third,
        brand = brand,
        brandDark = brandDark,
        onBrand = if (isDark) ObsidianBlack else PureWhite,
        avatarTint = tint,
        avatarInk = ink,
        onlineGreen = if (isDark) PureWhite else ObsidianBlack,
        warning = if (isDark) Color(0xFFD4D4D8) else AshGray,
        danger = if (isDark) Color(0xFFE4E4E7) else DeepCharcoal,
        wallpaperId = wallpaperId,
        reduceMotion = reduceMotion
    )

    val colorScheme = if (isDark) buildDarkScheme(brand) else buildLightScheme(brand, brandDark, tint, ink)
    val typography = talqentTypography(fontScaleMultiplier(fontScale))

    CompositionLocalProvider(LocalTalqentGlass provides glassTokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = TalqentShapes,
            content = content
        )
    }
}

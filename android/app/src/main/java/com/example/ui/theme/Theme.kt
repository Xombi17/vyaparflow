package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ThemePreference(val label: String) {
    SYSTEM("System"),
    LIGHT("Ivory Glass"),
    DARK("Obsidian Dark")
}

@Immutable
data class VyaparGlassPalette(
    val isDark: Boolean,
    val glassSurfaceTop: Color,
    val glassSurfaceBottom: Color,
    val glassBorderHighlight: Color,
    val glassBorderBase: Color,
    val ambientBlobPrimary: Color,
    val ambientBlobSecondary: Color,
    val ambientBlobTertiary: Color,
    val emeraldBadgeBg: Color,
    val emeraldBadgeFg: Color,
    val saffronBadgeBg: Color,
    val saffronBadgeFg: Color,
    val marigoldBadgeBg: Color,
    val marigoldBadgeFg: Color,
    val navGlassBg: Color,
    val positiveText: Color,
    val warningText: Color,
    val accentEmerald: Color,
    val accentSaffron: Color,
    val accentMarigold: Color
)

private val LightGlassPalette = VyaparGlassPalette(
    isDark = false,
    glassSurfaceTop = Color(0xCCFFFFFF),
    glassSurfaceBottom = Color(0xA6FAF2E6),
    glassBorderHighlight = Color(0xF5FFFFFF),
    glassBorderBase = Color(0x6EB8A58F),
    ambientBlobPrimary = Color(0x45177A5C),
    ambientBlobSecondary = Color(0x42F3722C),
    ambientBlobTertiary = Color(0x38E59A1A),
    emeraldBadgeBg = Color(0xCCD5F0E3),
    emeraldBadgeFg = Color(0xFF0E352B),
    saffronBadgeBg = Color(0xCCFFE0CE),
    saffronBadgeFg = Color(0xFFA93B08),
    marigoldBadgeBg = Color(0xCCFFEDC9),
    marigoldBadgeFg = Color(0xFF633B00),
    navGlassBg = Color(0xDBFFFFFF),
    positiveText = Color(0xFF10683F),
    warningText = Color(0xFFC84910),
    accentEmerald = EmeraldDeep,
    accentSaffron = SaffronPrimary,
    accentMarigold = MarigoldGold
)

private val DarkGlassPalette = VyaparGlassPalette(
    isDark = true,
    glassSurfaceTop = Color(0xBA1E3730),
    glassSurfaceBottom = Color(0x9E0F1E1A),
    glassBorderHighlight = Color(0x5CAEF5D7),
    glassBorderBase = Color(0x453C5C52),
    ambientBlobPrimary = Color(0x521FA879),
    ambientBlobSecondary = Color(0x45F36B24),
    ambientBlobTertiary = Color(0x36E59A1A),
    emeraldBadgeBg = Color(0xCC164034),
    emeraldBadgeFg = Color(0xFF93F0C6),
    saffronBadgeBg = Color(0xCC4D200E),
    saffronBadgeFg = Color(0xFFFFB28A),
    marigoldBadgeBg = Color(0xCC44300B),
    marigoldBadgeFg = Color(0xFFFFD88A),
    navGlassBg = Color(0xDE0E1D19),
    positiveText = Color(0xFF6DD4A5),
    warningText = Color(0xFFFF9662),
    accentEmerald = EmeraldDarkAccent,
    accentSaffron = SaffronDarkAccent,
    accentMarigold = MarigoldDarkAccent
)

val LocalVyaparGlass = staticCompositionLocalOf { LightGlassPalette }

private val VyaparLightColorScheme = lightColorScheme(
    primary = EmeraldDeep,
    onPrimary = Color.White,
    primaryContainer = EmeraldTint,
    onPrimaryContainer = EmeraldDeep,
    secondary = SaffronPrimary,
    onSecondary = Color.White,
    secondaryContainer = SaffronContainer,
    onSecondaryContainer = Color(0xFF5D1F05),
    tertiary = MarigoldGold,
    onTertiary = Color.White,
    tertiaryContainer = MarigoldContainer,
    onTertiaryContainer = Color(0xFF4A2E00),
    background = WarmIvory,
    onBackground = InkPrimary,
    surface = CardWhite,
    onSurface = InkPrimary,
    surfaceVariant = SandstoneSurface,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = CardWhite,
    surfaceContainerLow = WarmIvory,
    surfaceContainer = SandstoneSurface,
    surfaceContainerHigh = SandstoneVariant,
    outline = OutlineWarm,
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = ErrorCrimson
)

private val VyaparDarkColorScheme = darkColorScheme(
    primary = EmeraldDarkAccent,
    onPrimary = EmeraldDeep,
    primaryContainer = EmeraldMedium,
    onPrimaryContainer = EmeraldTint,
    secondary = SaffronDarkAccent,
    onSecondary = Color(0xFF3E1300),
    secondaryContainer = Color(0xFF5B220B),
    onSecondaryContainer = SaffronContainer,
    tertiary = MarigoldDarkAccent,
    onTertiary = Color(0xFF2B1B00),
    tertiaryContainer = Color(0xFF4F3405),
    onTertiaryContainer = MarigoldContainer,
    background = DarkCanvas,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = DarkCanvas,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceVariant,
    surfaceContainerHigh = Color(0xFF243A33),
    outline = Color(0xFF3A524A),
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF5A0B0B),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

private val VyaparShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VyaparFlowTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }
    val colorScheme = if (darkTheme) VyaparDarkColorScheme else VyaparLightColorScheme
    val glassPalette = if (darkTheme) DarkGlassPalette else LightGlassPalette

    CompositionLocalProvider(LocalVyaparGlass provides glassPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VyaparTypography,
            shapes = VyaparShapes,
            content = content
        )
    }
}

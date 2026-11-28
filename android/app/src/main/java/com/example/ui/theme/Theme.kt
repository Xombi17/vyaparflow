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
    glassBorderBase = Color(0x6EA39B8B),
    ambientBlobPrimary = Color(0x456E2C33),
    ambientBlobSecondary = Color(0x427F3640),
    ambientBlobTertiary = Color(0x38B7791F),
    emeraldBadgeBg = Color(0xCCDAE0D3),
    emeraldBadgeFg = Color(0xFF3A1517),
    saffronBadgeBg = Color(0xCCEADBD6),
    saffronBadgeFg = Color(0xFF6E2C33),
    marigoldBadgeBg = Color(0xCCF3E6CF),
    marigoldBadgeFg = Color(0xFF633B00),
    navGlassBg = Color(0xDBFFFFFF),
    positiveText = Color(0xFF2F6B49),
    warningText = Color(0xFF7A4F10),
    accentEmerald = EmeraldDeep,
    accentSaffron = SaffronPrimary,
    accentMarigold = MarigoldGold
)

private val DarkGlassPalette = VyaparGlassPalette(
    isDark = true,
    glassSurfaceTop = Color(0xBA4B1D21),
    glassSurfaceBottom = Color(0x9E2B0F11),
    glassBorderHighlight = Color(0x5CF1ECE0),
    glassBorderBase = Color(0x456A3A3F),
    ambientBlobPrimary = Color(0x527F3640),
    ambientBlobSecondary = Color(0x456E2C33),
    ambientBlobTertiary = Color(0x36B7791F),
    emeraldBadgeBg = Color(0xCC27402F),
    emeraldBadgeFg = Color(0xFF9CD3B1),
    saffronBadgeBg = Color(0xCC4B1D21),
    saffronBadgeFg = Color(0xFFF0C4C1),
    marigoldBadgeBg = Color(0xCC44300B),
    marigoldBadgeFg = Color(0xFFF0D79B),
    navGlassBg = Color(0xDE2B0F11),
    positiveText = Color(0xFF7BC49A),
    warningText = Color(0xFFE0B25A),
    accentEmerald = EmeraldDarkAccent,
    accentSaffron = SaffronDarkAccent,
    accentMarigold = MarigoldDarkAccent
)

val LocalVyaparGlass = staticCompositionLocalOf { LightGlassPalette }

private val VyaparLightColorScheme = lightColorScheme(
    primary = SaffronPrimary, // burgundy, same as web .btn-primary and the iOS app
    onPrimary = Color.White,
    primaryContainer = SaffronContainer,
    onPrimaryContainer = EmeraldDeep, // maroon
    secondary = SaffronPrimary,
    onSecondary = Color.White,
    secondaryContainer = SaffronContainer,
    onSecondaryContainer = Color(0xFF3A1517),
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
    primary = SaffronDarkAccent, // soft pink on maroon, like the web's dark sections
    onPrimary = EmeraldDeep,
    primaryContainer = EmeraldMedium,
    onPrimaryContainer = SaffronContainer,
    secondary = SaffronDarkAccent,
    onSecondary = Color(0xFF3A1517),
    secondaryContainer = Color(0xFF4B1D21),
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
    surfaceContainerHigh = Color(0xFF5A2A2E),
    outline = Color(0xFF6A3A3F),
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF5A0B0B),
    errorContainer = Color(0xFF6B1F22),
    onErrorContainer = Color(0xFFF0DAD6)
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

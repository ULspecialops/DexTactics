package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

val LocalColorBlindTypes = compositionLocalOf { false }

private val WarmPaperHardwareColorScheme = lightColorScheme(
    primary = LightDexColors.crimson,
    onPrimary = LightDexColors.onAccent,
    primaryContainer = LightDexColors.crimsonContainer,
    onPrimaryContainer = Color(0xFF6E1616),
    secondary = LightDexColors.cyan,
    onSecondary = LightDexColors.onAccent,
    secondaryContainer = LightDexColors.cyanContainer,
    onSecondaryContainer = Color(0xFF0E3E44),
    tertiary = LightDexColors.amber,
    onTertiary = LightDexColors.onAccent,
    tertiaryContainer = LightDexColors.amberContainer,
    onTertiaryContainer = Color(0xFF5D3A03),
    background = LightDexColors.bg,
    onBackground = LightDexColors.inkPrimary,
    surface = LightDexColors.surface,
    onSurface = LightDexColors.inkPrimary,
    surfaceVariant = LightDexColors.panel,
    onSurfaceVariant = LightDexColors.inkSecondary,
    surfaceContainerLowest = Color(0xFFFCF9F1),
    surfaceContainerLow = LightDexColors.bg,
    surfaceContainer = LightDexColors.panel,
    surfaceContainerHigh = LightDexColors.panelHigh,
    surfaceContainerHighest = LightDexColors.borderBright,
    outline = LightDexColors.borderBright,
    outlineVariant = LightDexColors.border,
    error = Color(0xFFB3261E),
    onError = Color(0xFFFAF6EE),
    errorContainer = Color(0xFFF6D6D3),
    onErrorContainer = Color(0xFF601410)
)

private val TwilightHardwareColorScheme = darkColorScheme(
    primary = ObsidianDarkDexColors.crimson,
    onPrimary = Color(0xFF1F0908),
    primaryContainer = ObsidianDarkDexColors.crimsonContainer,
    onPrimaryContainer = Color(0xFFF9D8D6),
    secondary = ObsidianDarkDexColors.cyan,
    onSecondary = Color(0xFF082024),
    secondaryContainer = ObsidianDarkDexColors.cyanContainer,
    onSecondaryContainer = Color(0xFFCDECEF),
    tertiary = ObsidianDarkDexColors.amber,
    onTertiary = Color(0xFF211603),
    tertiaryContainer = ObsidianDarkDexColors.amberContainer,
    onTertiaryContainer = Color(0xFFF6E2BE),
    background = ObsidianDarkDexColors.bg,
    onBackground = ObsidianDarkDexColors.inkPrimary,
    surface = ObsidianDarkDexColors.surface,
    onSurface = ObsidianDarkDexColors.inkPrimary,
    surfaceVariant = ObsidianDarkDexColors.panel,
    onSurfaceVariant = ObsidianDarkDexColors.inkSecondary,
    surfaceContainerLowest = Color(0xFF0F1216),
    surfaceContainerLow = ObsidianDarkDexColors.bg,
    surfaceContainer = ObsidianDarkDexColors.panel,
    surfaceContainerHigh = ObsidianDarkDexColors.panelHigh,
    surfaceContainerHighest = ObsidianDarkDexColors.borderBright,
    outline = ObsidianDarkDexColors.borderBright,
    outlineVariant = ObsidianDarkDexColors.border,
    error = Color(0xFFEB7D78),
    onError = Color(0xFF3E0F0D),
    errorContainer = Color(0xFF5D1D1A),
    onErrorContainer = Color(0xFFF9D8D6)
)

/** Crisp DS Gen 4-5 window box corner radii. */
private val HardwareShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(2.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(4.dp),
    extraLarge = RoundedCornerShape(6.dp)
)

@Composable
fun DexTacticsTheme(
    darkTheme: Boolean = false,
    largeText: Boolean = false,
    colorBlindTypes: Boolean = false,
    content: @Composable () -> Unit
) {
    val curDensity = LocalDensity.current
    val adjustedDensity = androidx.compose.runtime.remember(curDensity.density, curDensity.fontScale, largeText) {
        if (largeText) Density(curDensity.density, curDensity.fontScale * 1.18f) else curDensity
    }
    val palette = if (darkTheme) ObsidianDarkDexColors else LightDexColors
    CompositionLocalProvider(
        LocalDensity provides adjustedDensity,
        LocalColorBlindTypes provides colorBlindTypes,
        LocalDexColors provides palette
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) TwilightHardwareColorScheme else WarmPaperHardwareColorScheme,
            typography = TacticalTypography,
            shapes = HardwareShapes,
            content = content
        )
    }
}

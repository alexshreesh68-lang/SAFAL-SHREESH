package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

private val AlexStudioDarkScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = CyanDim,
    onPrimaryContainer = CyanBright,
    secondary = AnalogAmber,
    onSecondary = ObsidianVoid,
    secondaryContainer = AmberDim,
    onSecondaryContainer = AmberBright,
    tertiary = UltraViolet,
    onTertiary = ObsidianVoid,
    tertiaryContainer = ObsidianElevated,
    onTertiaryContainer = VioletSoft,
    background = ObsidianVoid,
    onBackground = IceWhite,
    surface = ObsidianSurface,
    onSurface = IceWhite,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = SilverMist,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianBase,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianCard,
    surfaceContainerHighest = ObsidianElevated,
    outline = ObsidianBorder,
    outlineVariant = ConsoleRail,
    error = CrimsonPulse,
    onError = ObsidianVoid
)

val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object StudioTheme {
    val palette: StudioPalette
        @Composable get() = LocalStudioPalette.current
}

@Composable
fun AlexStudioTheme(
    content: @Composable () -> Unit
) {
    val palette = StudioPalette()
    CompositionLocalProvider(LocalStudioPalette provides palette) {
        MaterialTheme(
            colorScheme = AlexStudioDarkScheme,
            typography = StudioTypography,
            shapes = StudioShapes,
            content = content
        )
    }
}

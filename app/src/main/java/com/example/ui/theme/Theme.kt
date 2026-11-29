package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ShortCraftDarkColors = darkColorScheme(
    primary = CoralFlare,
    onPrimary = OnCoralFlare,
    primaryContainer = CoralFlareContainer,
    onPrimaryContainer = OnCoralContainer,
    secondary = TangerineGlow,
    onSecondary = OnTangerine,
    secondaryContainer = TangerineContainer,
    onSecondaryContainer = OnTangerineContainer,
    tertiary = MintLive,
    onTertiary = OnMint,
    tertiaryContainer = MintContainer,
    onTertiaryContainer = OnMintContainer,
    background = ObsidianBg,
    onBackground = WarmWhite,
    surface = StudioSurface,
    onSurface = WarmWhite,
    surfaceVariant = StudioSurfaceHigh,
    onSurfaceVariant = SoftLavenderInk,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = StudioSurface,
    surfaceContainer = StudioSurfaceHigh,
    surfaceContainerHigh = StudioSurfaceHighest,
    outline = StudioOutline,
    outlineVariant = StudioOutlineSubtle,
    error = ErrorCrimson
)

private val ShortCraftLightColors = lightColorScheme(
    primary = LightCoralPrimary,
    onPrimary = OnCoralFlare,
    primaryContainer = LightCoralContainer,
    onPrimaryContainer = LightStudioInk,
    secondary = LightTangerineSecondary,
    onSecondary = OnCoralFlare,
    secondaryContainer = LightTangerineContainer,
    onSecondaryContainer = LightStudioInk,
    tertiary = LightMintTertiary,
    onTertiary = OnCoralFlare,
    tertiaryContainer = LightMintContainer,
    onTertiaryContainer = LightStudioInk,
    background = LightStudioBg,
    onBackground = LightStudioInk,
    surface = LightStudioSurface,
    onSurface = LightStudioInk,
    surfaceVariant = LightStudioSurfaceHigh,
    onSurfaceVariant = LightStudioSubInk,
    outline = LightStudioSubInk.copy(alpha = 0.35f),
    outlineVariant = LightStudioSubInk.copy(alpha = 0.16f)
)

val ShortCraftShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ShortCraftTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) ShortCraftDarkColors else ShortCraftLightColors
    MaterialTheme(
        colorScheme = colors,
        typography = AppTypography,
        shapes = ShortCraftShapes,
        content = content
    )
}

package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NocturnalStudioColorScheme = darkColorScheme(
    primary = NeonGreen,
    onPrimary = ObsidianBlack,
    primaryContainer = NeonGreenDark,
    onPrimaryContainer = NeonGreenSoft,
    secondary = ElectricViolet,
    onSecondary = PureWhite,
    secondaryContainer = ElectricVioletDark,
    onSecondaryContainer = ElectricVioletSoft,
    tertiary = AmberGold,
    onTertiary = ObsidianBlack,
    tertiaryContainer = AmberGoldDark,
    onTertiaryContainer = PureWhite,
    background = ObsidianBlack,
    onBackground = PureWhite,
    surface = DeepCarbon,
    onSurface = PureWhite,
    surfaceVariant = ElevatedCarbon,
    onSurfaceVariant = SilverGray,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = DeepCarbon,
    surfaceContainer = ElevatedCarbon,
    surfaceContainerHigh = GlassSurface,
    surfaceContainerHighest = SubtleOutline,
    outline = SubtleOutline,
    outlineVariant = GlassSurface,
    error = CrimsonError,
    onError = ObsidianBlack,
    errorContainer = CrimsonContainer,
    onErrorContainer = PureWhite
)

private val StudioShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun YilmazMusicTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NocturnalStudioColorScheme,
        typography = AppTypography,
        shapes = StudioShapes,
        content = content
    )
}

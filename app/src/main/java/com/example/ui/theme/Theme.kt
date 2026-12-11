package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FfMaxDarkColorScheme = darkColorScheme(
    primary = CrimsonNeon,
    onPrimary = TacticalWhite,
    primaryContainer = CrimsonDim,
    onPrimaryContainer = EmberGlow,
    secondary = ScarletCore,
    onSecondary = TacticalWhite,
    secondaryContainer = CarbonElevated,
    onSecondaryContainer = TacticalWhite,
    tertiary = CyberEmerald,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = TacticalWhite,
    surface = CarbonSurface,
    onSurface = TacticalWhite,
    surfaceVariant = CarbonElevated,
    onSurfaceVariant = SteelGray,
    outline = CarbonBorder,
    outlineVariant = CarbonHighlight,
    error = DangerRed,
    onError = TacticalWhite,
)

private val GamingShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun FFMaxBoosterTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = FfMaxDarkColorScheme,
        typography = Typography,
        shapes = GamingShapes,
        content = content,
    )
}

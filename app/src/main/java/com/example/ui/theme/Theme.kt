package com.example.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TacticalDarkColorScheme = darkColorScheme(
    primary = AmberGold,
    onPrimary = TextOnAmber,
    primaryContainer = AmberGoldDark,
    onPrimaryContainer = TextPrimary,
    secondary = CyanTactical,
    onSecondary = ObsidianBg,
    secondaryContainer = CyanTacticalDark,
    onSecondaryContainer = TextPrimary,
    tertiary = TeamBlue,
    onTertiary = TextPrimary,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = TacticalSurface,
    onSurface = TextPrimary,
    surfaceVariant = TacticalSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    outline = TacticalBorder,
    outlineVariant = TacticalSurfaceBright,
    error = TeamRed,
    onError = TextPrimary
)

private val TacticalShapes = Shapes(
    small = CutCornerShape(4.dp),
    medium = CutCornerShape(6.dp),
    large = CutCornerShape(10.dp)
)

@Composable
fun ZeroBreachTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TacticalDarkColorScheme,
        typography = Typography,
        shapes = TacticalShapes,
        content = content
    )
}

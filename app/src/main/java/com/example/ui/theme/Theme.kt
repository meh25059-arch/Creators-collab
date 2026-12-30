package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CoCreateColorScheme = darkColorScheme(
    primary = PureWhite,
    onPrimary = MatteBlack,
    primaryContainer = GraphiteElevated,
    onPrimaryContainer = PureWhite,
    secondary = SoftWhite,
    onSecondary = MatteBlack,
    secondaryContainer = CharcoalSurface,
    onSecondaryContainer = PureWhite,
    tertiary = CrimsonRedTick,
    onTertiary = PureWhite,
    background = MatteBlack,
    onBackground = PureWhite,
    surface = CharcoalSurface,
    onSurface = PureWhite,
    surfaceVariant = GraphiteElevated,
    onSurfaceVariant = MutedSilver,
    outline = HairlineBorder,
    outlineVariant = GraphiteElevated,
    error = CrimsonRedTick,
    onError = PureWhite
)

val CoCreateShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CoCreateTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CoCreateColorScheme,
        typography = CoCreateTypography,
        shapes = CoCreateShapes,
        content = content
    )
}

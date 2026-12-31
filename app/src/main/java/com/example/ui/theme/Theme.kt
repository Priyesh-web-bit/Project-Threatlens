package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ThreatLensDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = ObsidianBg,
    primaryContainer = DeepBlueContainer,
    onPrimaryContainer = OnBlueContainer,
    secondary = CobaltPrimary,
    onSecondary = TextPrimary,
    secondaryContainer = SurfaceGlass,
    onSecondaryContainer = SkyGlow,
    tertiary = IndigoAccent,
    onTertiary = TextPrimary,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SurfaceNavy,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = SurfaceNavy,
    surfaceContainer = SurfaceElevated,
    surfaceContainerHigh = SurfaceGlass,
    surfaceContainerHighest = SurfaceHighlight,
    outline = BorderBright,
    outlineVariant = BorderSubtle,
    error = CriticalRed,
    onError = ObsidianBg,
    errorContainer = CriticalContainer,
    onErrorContainer = CriticalRed
)

private val ThreatLensShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ThreatLensTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ThreatLensDarkColorScheme,
        typography = ThreatLensTypography,
        shapes = ThreatLensShapes,
        content = content
    )
}

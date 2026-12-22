package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val OxyzDarkColorScheme = darkColorScheme(
    primary = HyperCyan,
    onPrimary = OnBrightAccent,
    primaryContainer = HyperCyanContainer,
    onPrimaryContainer = HyperCyan,
    secondary = PulseMint,
    onSecondary = OnBrightAccent,
    secondaryContainer = PulseMintContainer,
    onSecondaryContainer = PulseMint,
    tertiary = UltravioletRelay,
    onTertiary = TextPrimary,
    tertiaryContainer = UltravioletContainer,
    onTertiaryContainer = UltravioletRelay,
    error = PlasmaCoral,
    onError = TextPrimary,
    errorContainer = PlasmaCoralContainer,
    onErrorContainer = PlasmaCoral,
    background = VoidObsidian,
    onBackground = TextPrimary,
    surface = DeepSlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = VoidObsidian,
    surfaceContainerLow = DeepSlateSurface,
    surfaceContainer = ElevatedCard,
    surfaceContainerHigh = GlassHighlight,
    surfaceContainerHighest = HairlineBorder,
    outline = HairlineBorder,
    outlineVariant = SubtleBorder,
)

private val OxyzShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun OxyzTheme(
    content: @Composable () -> Unit,
) {
    // oxyz intentionally uses a hyper-sonic dark obsidian surface system
    MaterialTheme(
        colorScheme = OxyzDarkColorScheme,
        typography = OxyzTypography,
        shapes = OxyzShapes,
        content = content,
    )
}

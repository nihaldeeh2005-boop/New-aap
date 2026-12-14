package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CeoDarkColorScheme = darkColorScheme(
    primary = ElectricOrchid,
    onPrimary = ObsidianVoid,
    primaryContainer = DeepRoyalViolet,
    onPrimaryContainer = SoftLilac,
    secondary = LuminousLavender,
    onSecondary = ObsidianVoid,
    secondaryContainer = AmethystCardElevated,
    onSecondaryContainer = SoftLilac,
    tertiary = VerifiedEmerald,
    onTertiary = ObsidianVoid,
    tertiaryContainer = VerifiedEmeraldBg,
    onTertiaryContainer = VerifiedEmerald,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = DeepVelvetSurface,
    onSurface = TextPrimary,
    surfaceVariant = AmethystCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = DeepVelvetSurface,
    surfaceContainer = AmethystCard,
    surfaceContainerHigh = AmethystCardElevated,
    outline = AmethystOutline,
    outlineVariant = AmethystSubtleOutline,
    error = AlertRose,
    onError = TextPrimary,
    errorContainer = AlertRoseBg,
    onErrorContainer = AlertRose
)

val CeoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AiDigitalCeoTheme(
    isHindi: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CeoDarkColorScheme,
        typography = buildCeoTypography(isHindi = isHindi),
        shapes = CeoShapes,
        content = content
    )
}

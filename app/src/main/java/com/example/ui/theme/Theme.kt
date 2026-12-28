package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val VardiyaDarkColorScheme = darkColorScheme(
    primary = AuroraEmerald,
    onPrimary = ObsidianBg,
    primaryContainer = AuroraEmeraldDeep,
    onPrimaryContainer = TextPrimary,
    secondary = AuroraViolet,
    onSecondary = TextPrimary,
    secondaryContainer = AuroraVioletDeep,
    onSecondaryContainer = TextPrimary,
    tertiary = AuroraCoral,
    onTertiary = ObsidianBg,
    tertiaryContainer = AuroraCoralDeep,
    onTertiaryContainer = TextPrimary,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorder,
    outlineVariant = GlassBorderSoft,
    error = StatusCanceledByMe,
    onError = TextPrimary,
)

private val VardiyaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun VardiyaTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = VardiyaDarkColorScheme,
        typography = AppTypography,
        shapes = VardiyaShapes,
        content = content,
    )
}

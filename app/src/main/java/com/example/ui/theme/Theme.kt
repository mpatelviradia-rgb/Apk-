package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SmartFlirtDarkScheme = darkColorScheme(
    primary = ElectricViolet,
    onPrimary = Color(0xFF14072B),
    primaryContainer = VividPurple,
    onPrimaryContainer = TextPrimary,
    secondary = RoseMagenta,
    onSecondary = Color(0xFF2B0617),
    secondaryContainer = Color(0xFF4A1230),
    onSecondaryContainer = SoftBlush,
    tertiary = MintSuccess,
    onTertiary = Color(0xFF042214),
    background = ObsidianBlack,
    onBackground = TextPrimary,
    surface = DeepPlum,
    onSurface = TextPrimary,
    surfaceVariant = VelvetSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerHigh = VelvetElevated,
    outline = GlassBorder,
    error = CrimsonError,
    onError = Color(0xFF2E040C),
)

private val SmartFlirtShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun SmartFlirtTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = SmartFlirtDarkScheme,
        typography = Typography,
        shapes = SmartFlirtShapes,
        content = content,
    )
}

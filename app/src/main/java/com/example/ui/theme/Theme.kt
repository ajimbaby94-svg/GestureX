package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val GestureXColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = DeepCyanContainer,
    onPrimaryContainer = ElectricCyan,
    secondary = TelemetryEmerald,
    onSecondary = ObsidianVoid,
    secondaryContainer = DeepEmeraldContainer,
    onSecondaryContainer = TelemetryEmerald,
    tertiary = SignalAmber,
    onTertiary = ObsidianVoid,
    tertiaryContainer = DeepAmberContainer,
    onTertiaryContainer = SignalAmber,
    error = DiagnosticCoral,
    onError = ObsidianVoid,
    errorContainer = DeepCoralContainer,
    onErrorContainer = DiagnosticCoral,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = TacticalSlate,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedSlate,
    onSurfaceVariant = TextSecondary,
    outline = BorderSlate,
    outlineVariant = BorderSlate.copy(alpha = 0.6f)
)

private val GestureXShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun GestureXTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = GestureXColorScheme,
        typography = Typography,
        shapes = GestureXShapes,
        content = content
    )
}

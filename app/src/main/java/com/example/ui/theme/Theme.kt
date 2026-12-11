package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SportLightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = CyclingBlue,
    onSecondary = Color.White,
    secondaryContainer = CyclingBlueContainer,
    onSecondaryContainer = OnCyclingBlueContainer,
    tertiary = HeartRose,
    onTertiary = Color.White,
    tertiaryContainer = HeartRoseContainer,
    onTertiaryContainer = OnHeartRoseContainer,
    background = SportBackground,
    onBackground = TextPrimary,
    surface = SportSurface,
    onSurface = TextPrimary,
    surfaceVariant = SportSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = SportOutline,
    outlineVariant = SportOutlineStrong,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorRedContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

val SportShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SportTrackHRTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SportLightColorScheme,
        typography = SportTypography,
        shapes = SportShapes,
        content = content
    )
}

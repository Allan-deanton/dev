package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TrackRecordDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = OnEmerald,
    primaryContainer = CharcoalElevated,
    onPrimaryContainer = TextPrimary,
    secondary = SapphireSecondary,
    onSecondary = OnSapphire,
    secondaryContainer = CharcoalCard,
    onSecondaryContainer = TextPrimary,
    tertiary = AmberMilestone,
    onTertiary = NavyBackground,
    background = NavyBackground,
    onBackground = TextPrimary,
    surface = NavySurface,
    onSurface = TextPrimary,
    surfaceVariant = CharcoalCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = NavyBackground,
    surfaceContainerLow = NavySurface,
    surfaceContainer = CharcoalCard,
    surfaceContainerHigh = CharcoalElevated,
    outline = CharcoalBorder,
    outlineVariant = CharcoalBorder,
    error = CoralAlert,
    onError = TextPrimary
)

val TrackRecordShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TrackRecordTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TrackRecordDarkColorScheme,
        typography = TrackRecordTypography,
        shapes = TrackRecordShapes,
        content = content
    )
}

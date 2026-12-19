package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MiniWarriorsColorScheme = darkColorScheme(
    primary = MwGold,
    onPrimary = MwNavyDeep,
    primaryContainer = MwOrange,
    onPrimaryContainer = MwCream,
    secondary = MwCyan,
    onSecondary = MwNavyDeep,
    secondaryContainer = MwNavyCard,
    onSecondaryContainer = MwCream,
    tertiary = MwEmerald,
    onTertiary = MwNavyDeep,
    background = MwNavyDeep,
    onBackground = MwCream,
    surface = MwNavySurface,
    onSurface = MwCream,
    surfaceVariant = MwNavyCard,
    onSurfaceVariant = MwSlateText,
    outline = MwNavyCardBorder,
    error = MwCoral,
    onError = MwCream
)

private val MiniWarriorsShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MiniWarriorsTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MiniWarriorsColorScheme,
        typography = MiniWarriorsTypography,
        shapes = MiniWarriorsShapes,
        content = content
    )
}

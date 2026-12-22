package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SunDitDarkColorScheme = darkColorScheme(
    primary = StudioPrimary,
    onPrimary = StudioText,
    primaryContainer = StudioPrimaryContainer,
    onPrimaryContainer = StudioText,
    secondary = StudioSecondary,
    onSecondary = StudioText,
    secondaryContainer = StudioSecondaryContainer,
    onSecondaryContainer = StudioText,
    tertiary = StudioAccent,
    onTertiary = StudioText,
    tertiaryContainer = StudioAccentContainer,
    onTertiaryContainer = StudioText,
    background = StudioBackground,
    onBackground = StudioText,
    surface = StudioSurface,
    onSurface = StudioText,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = StudioMutedText,
    surfaceContainerLowest = StudioBackground,
    surfaceContainerLow = StudioSecondaryBg,
    surfaceContainer = StudioSurface,
    surfaceContainerHigh = StudioSurfaceElevated,
    surfaceContainerHighest = StudioSurfaceHighlight,
    outline = StudioBorder,
    outlineVariant = StudioBorderStrong,
    error = StudioError,
    onError = StudioText,
)

val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SunDitStudioTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = SunDitDarkColorScheme,
        typography = Typography,
        shapes = StudioShapes,
        content = content,
    )
}

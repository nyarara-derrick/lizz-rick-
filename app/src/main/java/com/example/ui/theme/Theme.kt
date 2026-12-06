package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val UsRoyalPurpleColorScheme = darkColorScheme(
    primary = OrchidPrimary,
    onPrimary = CrispWhiteText,
    primaryContainer = RoyalVioletContainer,
    onPrimaryContainer = LavenderPinkHighlight,
    secondary = ElectricLavender,
    onSecondary = RoyalVelvetBackground,
    secondaryContainer = RoyalAmethystSurfaceHigh,
    onSecondaryContainer = SoftLilacText,
    tertiary = LavenderPinkHighlight,
    onTertiary = RoyalVelvetBackground,
    tertiaryContainer = RoyalAmethystSurfaceHighest,
    onTertiaryContainer = CrispWhiteText,
    background = RoyalVelvetBackground,
    onBackground = CrispWhiteText,
    surface = RoyalAmethystSurface,
    onSurface = CrispWhiteText,
    surfaceVariant = RoyalAmethystSurfaceHigh,
    onSurfaceVariant = SoftLilacText,
    surfaceContainerLowest = RoyalVelvetBackground,
    surfaceContainerLow = RoyalAmethystSurface,
    surfaceContainer = RoyalAmethystSurfaceHigh,
    surfaceContainerHigh = RoyalAmethystSurfaceHighest,
    outline = RoyalOutline,
    outlineVariant = RoyalVioletContainer,
    error = ErrorBlush,
    onError = RoyalVelvetBackground
)

val UsShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun UsTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = UsRoyalPurpleColorScheme,
        typography = UsTypography,
        shapes = UsShapes,
        content = content
    )
}

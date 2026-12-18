package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

private fun buildColorScheme(spec: UsAppThemeSpec): ColorScheme = darkColorScheme(
    primary = spec.primary,
    onPrimary = spec.textPrimary,
    primaryContainer = spec.container,
    onPrimaryContainer = spec.highlight,
    secondary = spec.secondary,
    onSecondary = spec.background,
    secondaryContainer = spec.surfaceHigh,
    onSecondaryContainer = spec.textSecondary,
    tertiary = spec.highlight,
    onTertiary = spec.background,
    tertiaryContainer = spec.surfaceHighest,
    onTertiaryContainer = spec.textPrimary,
    background = spec.background,
    onBackground = spec.textPrimary,
    surface = spec.surface,
    onSurface = spec.textPrimary,
    surfaceVariant = spec.surfaceHigh,
    onSurfaceVariant = spec.textSecondary,
    surfaceContainerLowest = spec.background,
    surfaceContainerLow = spec.surface,
    surfaceContainer = spec.surfaceHigh,
    surfaceContainerHigh = spec.surfaceHighest,
    outline = spec.outline,
    outlineVariant = spec.container,
    error = ErrorBlush,
    onError = spec.background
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
    themeId: String = UsAppThemes.MidnightViolet.id,
    content: @Composable () -> Unit
) {
    val spec = UsAppThemes.byId(themeId)
    CompositionLocalProvider(LocalUsAppTheme provides spec) {
        MaterialTheme(
            colorScheme = buildColorScheme(spec),
            typography = UsTypography,
            shapes = UsShapes,
            content = content
        )
    }
}

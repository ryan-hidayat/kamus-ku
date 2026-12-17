package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KamusLightColorScheme = lightColorScheme(
    primary = TomatoLightPrimary,
    onPrimary = TomatoLightOnPrimary,
    primaryContainer = TomatoLightPrimaryContainer,
    onPrimaryContainer = TomatoLightOnPrimaryContainer,
    secondary = TomatoLightSecondary,
    onSecondary = TomatoLightOnSecondary,
    secondaryContainer = TomatoLightSecondaryContainer,
    onSecondaryContainer = TomatoLightOnSecondaryContainer,
    tertiary = TomatoLightTertiary,
    onTertiary = TomatoLightOnTertiary,
    tertiaryContainer = TomatoLightTertiaryContainer,
    onTertiaryContainer = TomatoLightOnTertiaryContainer,
    background = TomatoLightBackground,
    onBackground = TomatoLightOnBackground,
    surface = TomatoLightSurface,
    onSurface = TomatoLightOnSurface,
    surfaceVariant = TomatoLightSurfaceVariant,
    onSurfaceVariant = TomatoLightOnSurfaceVariant,
    outline = TomatoLightOutline,
    outlineVariant = TomatoLightOutlineVariant,
    surfaceContainerLowest = TomatoLightSurfaceContainerLowest,
    surfaceContainerLow = TomatoLightSurfaceContainerLow,
    surfaceContainer = TomatoLightSurfaceContainer,
    surfaceContainerHigh = TomatoLightSurfaceContainerHigh,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
)

private val KamusDarkColorScheme = darkColorScheme(
    primary = TomatoDarkPrimary,
    onPrimary = TomatoDarkOnPrimary,
    primaryContainer = TomatoDarkPrimaryContainer,
    onPrimaryContainer = TomatoDarkOnPrimaryContainer,
    secondary = TomatoDarkSecondary,
    onSecondary = TomatoDarkOnSecondary,
    secondaryContainer = TomatoDarkSecondaryContainer,
    onSecondaryContainer = TomatoDarkOnSecondaryContainer,
    tertiary = TomatoDarkTertiary,
    onTertiary = TomatoDarkOnTertiary,
    tertiaryContainer = TomatoDarkTertiaryContainer,
    onTertiaryContainer = TomatoDarkOnTertiaryContainer,
    background = TomatoDarkBackground,
    onBackground = TomatoDarkOnBackground,
    surface = TomatoDarkSurface,
    onSurface = TomatoDarkOnSurface,
    surfaceVariant = TomatoDarkSurfaceVariant,
    onSurfaceVariant = TomatoDarkOnSurfaceVariant,
    outline = TomatoDarkOutline,
    outlineVariant = TomatoDarkOutlineVariant,
    surfaceContainerLowest = TomatoDarkSurfaceContainerLowest,
    surfaceContainerLow = TomatoDarkSurfaceContainerLow,
    surfaceContainer = TomatoDarkSurfaceContainer,
    surfaceContainerHigh = TomatoDarkSurfaceContainerHigh,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark
)

val KamusShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KamusKuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) KamusDarkColorScheme else KamusLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = KamusTypography,
        shapes = KamusShapes,
        content = content
    )
}

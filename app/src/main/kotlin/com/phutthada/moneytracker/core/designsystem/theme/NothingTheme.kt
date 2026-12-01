package com.phutthada.moneytracker.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NothingLightColorScheme = lightColorScheme(
    primary = NothingColors.LightTextPrimary,
    onPrimary = Color.White,
    secondary = NothingColors.NothingRed,
    onSecondary = Color.White,
    background = NothingColors.LightBackground,
    onBackground = NothingColors.LightTextPrimary,
    surface = NothingColors.LightSurface,
    onSurface = NothingColors.LightTextPrimary,
    surfaceVariant = NothingColors.LightSurfaceSecondary,
    onSurfaceVariant = NothingColors.LightTextSecondary,
    error = NothingColors.NothingRed,
    onError = Color.White,
    outline = NothingColors.LightBorder,
    outlineVariant = NothingColors.LightDivider,
)

private val NothingDarkColorScheme = darkColorScheme(
    primary = NothingColors.DarkTextPrimary,
    onPrimary = Color.Black,
    secondary = NothingColors.NothingRed,
    onSecondary = Color.White,
    background = NothingColors.DarkBackground,
    onBackground = NothingColors.DarkTextPrimary,
    surface = NothingColors.DarkSurface,
    onSurface = NothingColors.DarkTextPrimary,
    surfaceVariant = NothingColors.DarkSurfaceSecondary,
    onSurfaceVariant = NothingColors.DarkTextSecondary,
    error = NothingColors.NothingRedLight,
    onError = Color.White,
    outline = NothingColors.DarkBorder,
    outlineVariant = NothingColors.DarkDivider,
)

val NothingShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

object NothingThemeTokens {
    val colors: NothingExtendedColors
        @Composable get() = LocalNothingExtendedColors.current
}

@Composable
fun NothingTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) NothingDarkColorScheme else NothingLightColorScheme
    val extendedColors = if (darkTheme) DarkNothingExtendedColors else LightNothingExtendedColors

    CompositionLocalProvider(LocalNothingExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NothingTypography,
            shapes = NothingShapes,
            content = content,
        )
    }
}

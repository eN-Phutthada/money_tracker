package com.phutthada.moneytracker.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Nothing OS Industrial Design System color tokens migrated from Flutter AppColors.
 * Monochrome-first palette anchored by Pitch Black / Ceramic White and Nothing Red (#D71921).
 */
object NothingColors {
    // Signature Nothing Red Accent
    val NothingRed = Color(0xFFD71921)
    val NothingRedLight = Color(0xFFFF3B30)
    val NothingRedDark = Color(0xFFB3141A)
    val AccentLight = Color(0xFFFF453A)

    // Light Mode Palette (Nothing OS Ceramic White)
    val LightBackground = Color(0xFFF4F4F6)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceSecondary = Color(0xFFEBEBF0)
    val LightBorder = Color(0xFFD1D1D6)
    val LightDivider = Color(0xFFE5E5EA)
    val LightTextPrimary = Color(0xFF000000)
    val LightTextSecondary = Color(0xFF636366)
    val LightTextTertiary = Color(0xFF8E8E93)

    // Dark Mode Palette (Nothing OS Pitch Black)
    val DarkBackground = Color(0xFF000000)
    val DarkSurface = Color(0xFF121212)
    val DarkSurfaceSecondary = Color(0xFF1C1C1E)
    val DarkBorder = Color(0x2EFFFFFF) // 18% White precision hairline
    val DarkDivider = Color(0x1FFFFFFF) // 12% White divider
    val DarkTextPrimary = Color(0xFFFFFFFF)
    val DarkTextSecondary = Color(0xFF8E8E93)
    val DarkTextTertiary = Color(0xFF636366)

    // Telemetry & 4-Pillar Financial Accents
    val NothingGreen = Color(0xFF34C759)
    val NothingGreenDark = Color(0xFF008736)
    val NothingBlue = Color(0xFF3B82F6)
    val NothingBlueLight = Color(0xFF60A5FA)
    val NothingAmber = Color(0xFFF59E0B)
    val NothingAmberLight = Color(0xFFFBBF24)
    val Warning = Color(0xFFFF9500)

    // Status Surfaces
    val SurplusBg = Color(0xFF1A1A1A)
    val SurplusBorder = Color(0x3DFFFFFF)
    val DeficitBg = Color(0xFF2B0A0D)
    val DeficitBorder = Color(0x66D71921)

    // Cost Nature
    val FixedCostDark = Color(0xFFE5E5EA)
    val FixedCostLight = Color(0xFF3A3A3C)
    val NothingSubtext = Color(0xFFA1A1AA)
    val NothingMuted = Color(0xFF8E8E93)
}

@Immutable
data class NothingExtendedColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceSecondary: Color,
    val border: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val statusRed: Color,
    val fixedCost: Color,
    val income: Color,
    val expense: Color,
    val savings: Color,
    val withdrawal: Color,
    val dotMatrix: Color,
)

val LightNothingExtendedColors = NothingExtendedColors(
    isDark = false,
    background = NothingColors.LightBackground,
    surface = NothingColors.LightSurface,
    surfaceSecondary = NothingColors.LightSurfaceSecondary,
    border = NothingColors.LightBorder,
    divider = NothingColors.LightDivider,
    textPrimary = NothingColors.LightTextPrimary,
    textSecondary = NothingColors.LightTextSecondary,
    textTertiary = NothingColors.LightTextTertiary,
    statusRed = NothingColors.NothingRed,
    fixedCost = NothingColors.FixedCostLight,
    income = NothingColors.NothingGreenDark,
    expense = NothingColors.NothingRed,
    savings = NothingColors.NothingBlue,
    withdrawal = NothingColors.NothingAmber,
    dotMatrix = Color(0x14000000),
)

val DarkNothingExtendedColors = NothingExtendedColors(
    isDark = true,
    background = NothingColors.DarkBackground,
    surface = NothingColors.DarkSurface,
    surfaceSecondary = NothingColors.DarkSurfaceSecondary,
    border = NothingColors.DarkBorder,
    divider = NothingColors.DarkDivider,
    textPrimary = NothingColors.DarkTextPrimary,
    textSecondary = NothingColors.DarkTextSecondary,
    textTertiary = NothingColors.DarkTextTertiary,
    statusRed = NothingColors.NothingRedLight,
    fixedCost = NothingColors.FixedCostDark,
    income = NothingColors.NothingGreen,
    expense = NothingColors.NothingRedLight,
    savings = NothingColors.NothingBlueLight,
    withdrawal = NothingColors.NothingAmberLight,
    dotMatrix = Color(0x1AFFFFFF),
)

val LocalNothingExtendedColors = staticCompositionLocalOf {
    DarkNothingExtendedColors
}

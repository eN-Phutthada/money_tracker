package com.phutthada.moneytracker.feature.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phutthada.moneytracker.R
import com.phutthada.moneytracker.core.common.CurrencyFormatter
import com.phutthada.moneytracker.core.designsystem.components.NothingBadgePill
import com.phutthada.moneytracker.core.designsystem.components.NothingCard
import com.phutthada.moneytracker.core.designsystem.components.NothingSegmentedBar
import com.phutthada.moneytracker.core.designsystem.theme.NothingColors
import com.phutthada.moneytracker.core.designsystem.theme.NothingThemeTokens
import com.phutthada.moneytracker.core.designsystem.theme.NothingTypographyHelper
import com.phutthada.moneytracker.domain.model.WalletHealthDimension
import com.phutthada.moneytracker.domain.model.WalletHealthDimensionKey
import com.phutthada.moneytracker.domain.model.WalletHealthResult
import com.phutthada.moneytracker.domain.model.WalletHealthStatusKey
import com.phutthada.moneytracker.domain.model.WalletHealthTier
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletHealthSheet(
    health: WalletHealthResult,
    onDismiss: () -> Unit,
) {
    val colors = NothingThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tierColor = walletTierColor(health.tier, colors.isDark)
    val tierLabel = stringResource(walletTierRes(health.tier))

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.dashboard_wallet_health),
                    color = colors.textPrimary,
                    style = NothingTypographyHelper.groteskStyle(
                        text = stringResource(R.string.dashboard_wallet_health),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                NothingBadgePill(
                    text = tierLabel,
                    ledColor = tierColor,
                    isPulsing = health.tier == WalletHealthTier.CRITICAL,
                )
            }

            NothingCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Box(
                        modifier = Modifier.size(96.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.size(90.dp)) {
                            val stroke = 10.dp.toPx()
                            val arcSize = Size(size.width - stroke, size.height - stroke)
                            val topLeft = Offset(stroke / 2f, stroke / 2f)
                            drawArc(
                                color = colors.surfaceSecondary,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round),
                            )
                            drawArc(
                                color = tierColor,
                                startAngle = -90f,
                                sweepAngle = (health.totalScore.coerceIn(0, 100) / 100f) * 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round),
                            )
                        }
                        Text(
                            text = "${health.totalScore}",
                            color = colors.textPrimary,
                            style = NothingTypographyHelper.monoStyle(fontSize = 26.sp),
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        HealthStatRow(
                            label = stringResource(R.string.health_runway_label),
                            value = stringResource(R.string.health_runway_days, health.runwayDays.roundToInt()),
                        )
                        HealthStatRow(
                            label = stringResource(R.string.health_burn_label),
                            value = stringResource(R.string.health_burn_fmt, health.burnRateMultiplier),
                        )
                        HealthStatRow(
                            label = stringResource(R.string.health_suggested_label),
                            value = CurrencyFormatter.formatThb(health.suggestedDailyPace, decimals = 0),
                        )
                    }
                }
            }

            health.dimensions.forEach { dim ->
                DimensionCard(dimension = dim)
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun HealthStatRow(label: String, value: String) {
    val colors = NothingThemeTokens.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            color = colors.textSecondary,
            style = NothingTypographyHelper.groteskStyle(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            color = colors.textPrimary,
            style = NothingTypographyHelper.monoStyle(fontSize = 12.sp),
        )
    }
}

@Composable
private fun DimensionCard(dimension: WalletHealthDimension) {
    val colors = NothingThemeTokens.colors
    val icon = when (dimension.key) {
        WalletHealthDimensionKey.BURN_RATE_PACE -> Icons.Rounded.Speed
        WalletHealthDimensionKey.FIXED_COVERAGE -> Icons.AutoMirrored.Rounded.ReceiptLong
        WalletHealthDimensionKey.SAVINGS_DISCIPLINE -> Icons.Rounded.Savings
        WalletHealthDimensionKey.RUNWAY_BUFFER -> Icons.Rounded.Timer
    }
    val title = stringResource(
        when (dimension.key) {
            WalletHealthDimensionKey.BURN_RATE_PACE -> R.string.health_dim_pace
            WalletHealthDimensionKey.FIXED_COVERAGE -> R.string.health_dim_commitment
            WalletHealthDimensionKey.SAVINGS_DISCIPLINE -> R.string.health_dim_savings
            WalletHealthDimensionKey.RUNWAY_BUFFER -> R.string.health_dim_runway
        },
    )
    val statusText = resolveDimensionStatusText(dimension)
    val activeColor = if (dimension.isHealthy) colors.income else NothingColors.NothingRed

    NothingCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = activeColor,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    color = colors.textPrimary,
                    style = NothingTypographyHelper.groteskStyle(
                        text = title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "${dimension.score.roundToInt()}/${dimension.maxScore.toInt()}",
                color = colors.textPrimary,
                style = NothingTypographyHelper.monoStyle(fontSize = 13.sp),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = statusText,
            color = colors.textSecondary,
            style = NothingTypographyHelper.groteskStyle(
                text = statusText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
            ),
        )
        Spacer(modifier = Modifier.height(10.dp))
        NothingSegmentedBar(
            progress = dimension.ratio.toFloat(),
            segmentCount = 14,
            activeColor = activeColor,
        )
    }
}

@Composable
private fun resolveDimensionStatusText(dim: WalletHealthDimension): String =
    when (dim.statusKey) {
        WalletHealthStatusKey.PACE_EXCELLENT -> stringResource(R.string.health_status_pace_excellent)
        WalletHealthStatusKey.PACE_ON_TRACK -> stringResource(R.string.health_status_pace_on_track, dim.metricPercent)
        WalletHealthStatusKey.PACE_SLIGHTLY_FAST -> stringResource(R.string.health_status_pace_slightly_fast, dim.speedMultiplier)
        WalletHealthStatusKey.PACE_FAST_WARNING -> stringResource(R.string.health_status_pace_fast_warning, dim.speedMultiplier)
        WalletHealthStatusKey.PACE_CRITICAL_FAST -> stringResource(R.string.health_status_pace_critical_fast, dim.speedMultiplier)
        WalletHealthStatusKey.COMMITMENT_CLEARED -> stringResource(R.string.health_status_commitment_cleared)
        WalletHealthStatusKey.COMMITMENT_SECURED -> stringResource(R.string.health_status_commitment_secured)
        WalletHealthStatusKey.COMMITMENT_RISK -> stringResource(R.string.health_status_commitment_risk, dim.metricPercent)
        WalletHealthStatusKey.SAVINGS_NO_TARGET -> stringResource(R.string.health_status_savings_no_target)
        WalletHealthStatusKey.SAVINGS_LEAKAGE_WARNING -> stringResource(R.string.health_status_savings_leakage)
        WalletHealthStatusKey.SAVINGS_TARGET_HIT -> stringResource(R.string.health_status_savings_hit)
        WalletHealthStatusKey.SAVINGS_ACCUMULATING -> stringResource(R.string.health_status_savings_accumulating, dim.metricPercent)
        WalletHealthStatusKey.RUNWAY_SUFFICIENT -> stringResource(R.string.health_status_runway_sufficient, dim.runwayDays)
        WalletHealthStatusKey.RUNWAY_SHORT -> stringResource(R.string.health_status_runway_short, dim.runwayDays, dim.shortDays)
    }

fun walletTierColor(tier: WalletHealthTier, isDark: Boolean): Color = when (tier) {
    WalletHealthTier.OPTIMAL -> if (isDark) NothingColors.NothingGreen else NothingColors.NothingGreenDark
    WalletHealthTier.HEALTHY -> if (isDark) NothingColors.NothingBlueLight else NothingColors.NothingBlue
    WalletHealthTier.FAIR -> if (isDark) NothingColors.NothingAmberLight else NothingColors.NothingAmber
    WalletHealthTier.CRITICAL -> if (isDark) NothingColors.NothingRedLight else NothingColors.NothingRed
}

fun walletTierRes(tier: WalletHealthTier): Int = when (tier) {
    WalletHealthTier.OPTIMAL -> R.string.health_tier_optimal
    WalletHealthTier.HEALTHY -> R.string.health_tier_healthy
    WalletHealthTier.FAIR -> R.string.health_tier_fair
    WalletHealthTier.CRITICAL -> R.string.health_tier_critical
}

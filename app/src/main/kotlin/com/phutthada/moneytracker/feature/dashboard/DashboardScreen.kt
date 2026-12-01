package com.phutthada.moneytracker.feature.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.phutthada.moneytracker.R
import com.phutthada.moneytracker.core.common.CurrencyFormatter
import com.phutthada.moneytracker.core.designsystem.components.NothingBadgePill
import com.phutthada.moneytracker.core.designsystem.components.NothingCard
import com.phutthada.moneytracker.core.designsystem.components.NothingLedIndicator
import com.phutthada.moneytracker.core.designsystem.components.NothingSegmentedBar
import com.phutthada.moneytracker.core.designsystem.theme.NothingColors
import com.phutthada.moneytracker.core.designsystem.theme.NothingThemeTokens
import com.phutthada.moneytracker.core.designsystem.theme.NothingTypographyHelper
import com.phutthada.moneytracker.domain.model.TimeFilterPeriod
import com.phutthada.moneytracker.domain.model.Transaction
import com.phutthada.moneytracker.domain.model.WalletHealthTier
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DashboardScreen(
    contentPadding: PaddingValues,
    onOpenQuickAdd: (Transaction?) -> Unit,
    onOpenSlipScanner: () -> Unit,
    onOpenScheduledPayments: () -> Unit,
    onNavigateToTransactions: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = NothingThemeTokens.colors
    var showHealthSheet by remember { mutableStateOf(false) }

    val greeting = if (state.settings.userName.isNotBlank()) {
        stringResource(R.string.dashboard_greeting_named, state.settings.userName)
    } else {
        stringResource(R.string.dashboard_greeting_default)
    }

    val periodLabel = when (state.period) {
        TimeFilterPeriod.MONTHLY ->
            state.selectedDate.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.getDefault()))
        TimeFilterPeriod.YEARLY -> state.selectedDate.year.toString()
        TimeFilterPeriod.ALL_TIME -> stringResource(R.string.period_all_time_label)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_subtitle),
                    color = colors.textSecondary,
                    style = NothingTypographyHelper.groteskStyle(
                        text = stringResource(R.string.app_subtitle),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    ),
                )
                Text(
                    text = greeting,
                    color = colors.textPrimary,
                    style = NothingTypographyHelper.groteskStyle(
                        text = greeting,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NothingBadgePill(
                    text = stringResource(R.string.health_score_fmt, state.walletHealth.totalScore),
                    ledColor = walletTierColor(state.walletHealth.tier, colors.isDark),
                    isPulsing = state.walletHealth.tier == WalletHealthTier.CRITICAL,
                    modifier = Modifier.clickable { showHealthSheet = true },
                )
                IconButton(
                    onClick = onOpenSlipScanner,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surface)
                        .border(0.8.dp, colors.border, RoundedCornerShape(14.dp)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCodeScanner,
                        contentDescription = stringResource(R.string.action_scan_slip),
                        tint = NothingColors.NothingRed,
                    )
                }
            }
        }

        // Quick Action Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = { onOpenQuickAdd(null) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.textPrimary,
                    contentColor = colors.background,
                ),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_add),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OutlinedButton(
                onClick = onOpenSlipScanner,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(0.8.dp, colors.border),
            ) {
                Icon(
                    Icons.Rounded.QrCodeScanner,
                    contentDescription = null,
                    tint = NothingColors.NothingRed,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_scan_slip),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Period Filter & Month Stepper
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PeriodChip(
                    label = stringResource(R.string.period_monthly),
                    selected = state.period == TimeFilterPeriod.MONTHLY,
                    onClick = { viewModel.setPeriod(TimeFilterPeriod.MONTHLY) },
                )
                PeriodChip(
                    label = stringResource(R.string.period_yearly),
                    selected = state.period == TimeFilterPeriod.YEARLY,
                    onClick = { viewModel.setPeriod(TimeFilterPeriod.YEARLY) },
                )
                PeriodChip(
                    label = stringResource(R.string.period_all_time),
                    selected = state.period == TimeFilterPeriod.ALL_TIME,
                    onClick = { viewModel.setPeriod(TimeFilterPeriod.ALL_TIME) },
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surface)
                .border(0.8.dp, colors.border, RoundedCornerShape(14.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = viewModel::previousPeriod,
                enabled = state.period != TimeFilterPeriod.ALL_TIME,
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = null,
                    tint = colors.textPrimary,
                )
            }
            Text(
                text = periodLabel,
                color = colors.textPrimary,
                style = NothingTypographyHelper.monoStyle(fontSize = 13.sp),
                modifier = Modifier.clickable(onClick = viewModel::resetToCurrentPeriod),
            )
            IconButton(
                onClick = viewModel::nextPeriod,
                enabled = state.period != TimeFilterPeriod.ALL_TIME,
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.textPrimary,
                )
            }
        }

        // Hero Balance Card
        NothingCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NothingLedIndicator(
                        color = if (state.metrics.isSurplus) colors.income else NothingColors.NothingRed,
                        isPulsing = !state.metrics.isSurplus,
                        size = 7.dp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.dashboard_total_balance),
                        color = colors.textSecondary,
                        style = NothingTypographyHelper.groteskStyle(
                            text = stringResource(R.string.dashboard_total_balance),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.0.sp,
                        ),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NothingBadgePill(
                        text = stringResource(
                            if (state.metrics.isSurplus) R.string.dashboard_surplus else R.string.dashboard_deficit,
                        ),
                        ledColor = if (state.metrics.isSurplus) colors.income else NothingColors.NothingRed,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(onClick = viewModel::toggleBalanceHidden) {
                        Icon(
                            imageVector = if (state.isBalanceHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = stringResource(
                                if (state.isBalanceHidden) R.string.dashboard_show_balance else R.string.dashboard_hide_balance,
                            ),
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = formatMasked(state.metrics.periodHeroBalance, state.isBalanceHidden),
                color = colors.textPrimary,
                style = NothingTypographyHelper.monoStyle(fontSize = 34.sp),
                maxLines = 1,
            )

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PillarStatCell(
                    label = stringResource(R.string.pillar_income),
                    value = formatMasked(state.metrics.actualIncome, state.isBalanceHidden, 0),
                    accentColor = colors.income,
                    modifier = Modifier.weight(1f),
                )
                PillarStatCell(
                    label = stringResource(R.string.pillar_expense),
                    value = formatMasked(state.metrics.actualExpenses, state.isBalanceHidden, 0),
                    accentColor = colors.expense,
                    modifier = Modifier.weight(1f),
                )
                PillarStatCell(
                    label = stringResource(R.string.pillar_savings),
                    value = formatMasked(state.metrics.netSavings, state.isBalanceHidden, 0),
                    accentColor = colors.savings,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Daily Allowance & Dynamic Quota Card
        NothingCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.dashboard_daily_allowance),
                    color = colors.textSecondary,
                    style = NothingTypographyHelper.groteskStyle(
                        text = stringResource(R.string.dashboard_daily_allowance),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.0.sp,
                    ),
                )
                Text(
                    text = formatMasked(state.budgetPlan.targetDailyAllowance, state.isBalanceHidden, 0),
                    color = colors.textPrimary,
                    style = NothingTypographyHelper.monoStyle(fontSize = 14.sp),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${stringResource(R.string.dashboard_today_remaining)}: ${
                    formatMasked(state.metrics.todayRemainingAllowance, state.isBalanceHidden, 0)
                }",
                color = colors.textPrimary,
                style = NothingTypographyHelper.groteskStyle(
                    text = stringResource(R.string.dashboard_today_remaining),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
            )
            Spacer(modifier = Modifier.height(10.dp))
            NothingSegmentedBar(
                progress = state.metrics.todayUsageProgress.toFloat().coerceIn(0f, 1f),
                segmentCount = 16,
                activeColor = if (state.metrics.todayRemainingAllowance >= 0) colors.income else NothingColors.NothingRed,
            )

            if (state.metrics.dynamicCalculatedDailyQuota > 0.0) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(
                            R.string.dashboard_dynamic_quota,
                            CurrencyFormatter.formatThb(state.metrics.dynamicCalculatedDailyQuota, 0),
                        ),
                        color = colors.textSecondary,
                        style = NothingTypographyHelper.groteskStyle(
                            text = stringResource(R.string.dashboard_dynamic_quota),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = viewModel::applyDynamicQuota) {
                        Text(
                            text = stringResource(R.string.dashboard_apply_quota),
                            color = NothingColors.NothingRed,
                        )
                    }
                }
            }
        }

        // Charts Card
        NothingCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.dashboard_charts_title),
                    color = colors.textSecondary,
                    style = NothingTypographyHelper.groteskStyle(
                        text = stringResource(R.string.dashboard_charts_title),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.0.sp,
                    ),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PeriodChip(
                        label = stringResource(R.string.dashboard_chart_spline),
                        selected = state.selectedChartIndex == 0,
                        onClick = { viewModel.setChartTab(0) },
                    )
                    PeriodChip(
                        label = stringResource(R.string.dashboard_chart_donut),
                        selected = state.selectedChartIndex == 1,
                        onClick = { viewModel.setChartTab(1) },
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (state.selectedChartIndex == 0) {
                NothingSplineAreaChart(points = state.trailing6Months)
            } else {
                NothingCategoryDonutChart(
                    shares = state.categoryBreakdown,
                    totalAmount = state.metrics.actualExpenses,
                    isBalanceHidden = state.isBalanceHidden,
                )
            }
        }

        // Upcoming Scheduled Payments Card
        NothingCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.dashboard_upcoming_payments),
                    color = colors.textSecondary,
                    style = NothingTypographyHelper.groteskStyle(
                        text = stringResource(R.string.dashboard_upcoming_payments),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.0.sp,
                    ),
                )
                TextButton(onClick = onOpenScheduledPayments) {
                    Text(
                        text = stringResource(R.string.dashboard_manage),
                        color = NothingColors.NothingRed,
                    )
                }
            }
            if (state.upcomingSchedules.isEmpty()) {
                Text(
                    text = stringResource(R.string.dashboard_empty_schedules),
                    color = colors.textSecondary,
                    style = NothingTypographyHelper.groteskStyle(
                        text = stringResource(R.string.dashboard_empty_schedules),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.upcomingSchedules.take(3).forEach { sched ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sched.title,
                                    color = colors.textPrimary,
                                    style = NothingTypographyHelper.groteskStyle(
                                        text = sched.title,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${sched.nextDueDate.toLocalDate()} • ${CurrencyFormatter.formatThb(sched.amount, 0)}",
                                    color = colors.textSecondary,
                                    style = NothingTypographyHelper.monoStyle(fontSize = 11.sp),
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = { viewModel.executeSchedule(sched) }) {
                                    Text(stringResource(R.string.action_pay), color = colors.income)
                                }
                                TextButton(onClick = { viewModel.skipSchedule(sched.id) }) {
                                    Text(stringResource(R.string.action_skip), color = colors.textSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent Transactions Card
        NothingCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.dashboard_recent_transactions),
                    color = colors.textSecondary,
                    style = NothingTypographyHelper.groteskStyle(
                        text = stringResource(R.string.dashboard_recent_transactions),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.0.sp,
                    ),
                )
                TextButton(onClick = onNavigateToTransactions) {
                    Text(
                        text = stringResource(R.string.dashboard_view_all),
                        color = NothingColors.NothingRed,
                    )
                }
            }
            if (state.metrics.filteredTransactions.isEmpty()) {
                Text(
                    text = stringResource(R.string.dashboard_empty_recent),
                    color = colors.textSecondary,
                    style = NothingTypographyHelper.groteskStyle(
                        text = stringResource(R.string.dashboard_empty_recent),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.metrics.filteredTransactions.take(5).forEach { tx ->
                        val amountColor = when {
                            tx.isSavingsWithdrawal -> colors.withdrawal
                            tx.isIncome -> colors.income
                            tx.isSavings -> colors.savings
                            else -> colors.expense
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenQuickAdd(tx) }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tx.title,
                                    color = colors.textPrimary,
                                    style = NothingTypographyHelper.groteskStyle(
                                        text = tx.title,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${tx.categoryName} • ${tx.date.toLocalDate()}",
                                    color = colors.textSecondary,
                                    style = NothingTypographyHelper.groteskStyle(
                                        text = tx.categoryName,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Normal,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = formatMasked(tx.amount, state.isBalanceHidden),
                                    color = amountColor,
                                    style = NothingTypographyHelper.monoStyle(fontSize = 13.sp),
                                )
                                IconButton(
                                    onClick = { viewModel.deleteTransaction(tx.id) },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.action_delete),
                                        tint = colors.textTertiary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(88.dp))
    }

    if (showHealthSheet) {
        WalletHealthSheet(
            health = state.walletHealth,
            onDismiss = { showHealthSheet = false },
        )
    }
}

@Composable
private fun PeriodChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = NothingThemeTokens.colors
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) colors.textPrimary else colors.surface)
            .border(0.8.dp, colors.border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            color = if (selected) colors.background else colors.textSecondary,
            style = NothingTypographyHelper.groteskStyle(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun PillarStatCell(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = NothingThemeTokens.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceSecondary)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            color = colors.textSecondary,
            style = NothingTypographyHelper.groteskStyle(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            color = accentColor,
            style = NothingTypographyHelper.monoStyle(fontSize = 13.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun formatMasked(amount: Double, isHidden: Boolean, decimals: Int = 2): String =
    if (isHidden) "••••••" else CurrencyFormatter.formatThb(amount, decimals)

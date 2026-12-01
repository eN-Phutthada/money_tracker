package com.phutthada.moneytracker.feature.budget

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.phutthada.moneytracker.R
import com.phutthada.moneytracker.core.common.CurrencyFormatter
import com.phutthada.moneytracker.core.designsystem.components.NothingCard
import com.phutthada.moneytracker.core.designsystem.theme.NothingColors
import com.phutthada.moneytracker.core.designsystem.theme.NothingThemeTokens
import com.phutthada.moneytracker.core.designsystem.theme.NothingTypographyHelper
import com.phutthada.moneytracker.domain.model.BudgetPresetType
import java.time.YearMonth

@Composable
fun BudgetScreen(
    contentPadding: PaddingValues,
    viewModel: BudgetViewModel = hiltViewModel(),
) {
    val plan by viewModel.budgetPlan.collectAsStateWithLifecycle()
    val colors = NothingThemeTokens.colors
    val daysInMonth = YearMonth.now().lengthOfMonth()
    val expectedEnding = plan.expectedEndingBalance(daysInMonth)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(R.string.budget_title),
            color = colors.textPrimary,
            style = NothingTypographyHelper.groteskStyle(
                text = stringResource(R.string.budget_title),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
            ),
        )

        NothingCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.budget_expected_ending),
                color = colors.textSecondary,
                style = NothingTypographyHelper.groteskStyle(
                    text = stringResource(R.string.budget_expected_ending),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.0.sp,
                ),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = CurrencyFormatter.formatThb(expectedEnding, 0),
                color = if (expectedEnding >= 0) colors.income else NothingColors.NothingRed,
                style = NothingTypographyHelper.monoStyle(fontSize = 30.sp),
            )
        }

        NothingCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.budget_presets_title),
                color = colors.textSecondary,
                style = NothingTypographyHelper.groteskStyle(
                    text = stringResource(R.string.budget_presets_title),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.0.sp,
                ),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PresetChip(
                    label = stringResource(R.string.budget_preset_50_30_20),
                    onClick = { viewModel.applyPreset(BudgetPresetType.RULE_50_30_20) },
                    modifier = Modifier.weight(1f),
                )
                PresetChip(
                    label = stringResource(R.string.budget_preset_60_20_20),
                    onClick = { viewModel.applyPreset(BudgetPresetType.RULE_60_20_20) },
                    modifier = Modifier.weight(1f),
                )
                PresetChip(
                    label = stringResource(R.string.budget_preset_40_30_30),
                    onClick = { viewModel.applyPreset(BudgetPresetType.RULE_40_30_30) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        NothingCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BudgetNumericField(
                    label = stringResource(R.string.budget_planned_income),
                    value = plan.plannedIncome,
                    onValueCommitted = { v -> viewModel.updatePlan { it.copy(plannedIncome = v) } },
                )
                BudgetNumericField(
                    label = stringResource(R.string.budget_daily_allowance),
                    value = plan.targetDailyAllowance,
                    onValueCommitted = { v -> viewModel.updatePlan { it.copy(targetDailyAllowance = v) } },
                )
                BudgetNumericField(
                    label = stringResource(R.string.budget_monthly_savings),
                    value = plan.targetMonthlySavings,
                    onValueCommitted = { v -> viewModel.updatePlan { it.copy(targetMonthlySavings = v) } },
                )
                BudgetNumericField(
                    label = stringResource(R.string.budget_fixed_costs),
                    value = plan.plannedFixedCosts,
                    enabled = !plan.autoSyncFixedWithSchedules,
                    onValueCommitted = { v -> viewModel.updatePlan { it.copy(plannedFixedCosts = v) } },
                )
                BudgetNumericField(
                    label = stringResource(R.string.budget_pending_salary),
                    value = plan.pendingSalary,
                    onValueCommitted = { v -> viewModel.updatePlan { it.copy(pendingSalary = v) } },
                )
            }
        }

        NothingCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.budget_auto_sync),
                    color = colors.textPrimary,
                    style = NothingTypographyHelper.groteskStyle(
                        text = stringResource(R.string.budget_auto_sync),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = plan.autoSyncFixedWithSchedules,
                    onCheckedChange = viewModel::toggleAutoSync,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = viewModel::syncSchedulesNow,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.8.dp, colors.border),
            ) {
                Text(stringResource(R.string.budget_sync_now), color = colors.textPrimary)
            }
        }

        Spacer(modifier = Modifier.height(88.dp))
    }
}

@Composable
private fun PresetChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NothingThemeTokens.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceSecondary)
            .border(0.8.dp, colors.border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = colors.textPrimary,
            style = NothingTypographyHelper.monoStyle(fontSize = 12.sp),
        )
    }
}

@Composable
private fun BudgetNumericField(
    label: String,
    value: Double,
    enabled: Boolean = true,
    onValueCommitted: (Double) -> Unit,
) {
    var text by remember { mutableStateOf(value.toLong().toString()) }
    LaunchedEffect(value) {
        val currentNumeric = text.toDoubleOrNull()
        if (currentNumeric == null || kotlin.math.abs(currentNumeric - value) >= 0.01) {
            text = if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
        }
    }

    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            val filtered = raw.filter { it.isDigit() || it == '.' }
            text = filtered
            filtered.toDoubleOrNull()?.let(onValueCommitted)
        },
        label = { Text(label) },
        enabled = enabled,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
    )
}

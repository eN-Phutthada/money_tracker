package com.phutthada.moneytracker.feature.quickadd

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.phutthada.moneytracker.domain.model.CostNature
import com.phutthada.moneytracker.domain.model.ScheduleFrequency
import com.phutthada.moneytracker.domain.model.Transaction
import com.phutthada.moneytracker.domain.model.TransactionType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddSheet(
    editingTransaction: Transaction?,
    onDismiss: () -> Unit,
    viewModel: QuickAddViewModel = hiltViewModel(),
) {
    LaunchedEffect(editingTransaction) {
        viewModel.loadForTransaction(editingTransaction)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = NothingThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val categories = when {
        state.isWithdrawal -> listOf(
            "ถอนเงินออม" to stringResource(R.string.cat_savings_withdrawal),
            "อื่นๆ" to stringResource(R.string.cat_other),
        )
        state.type == TransactionType.INCOME -> listOf(
            "เงินเดือน" to stringResource(R.string.cat_salary),
            "ขายของ/รายได้เสริม" to stringResource(R.string.cat_side_hustle),
            "อื่นๆ" to stringResource(R.string.cat_other),
        )
        state.type == TransactionType.SAVINGS_INVESTMENT -> listOf(
            "เงินออม/DCA" to stringResource(R.string.cat_savings),
            "อื่นๆ" to stringResource(R.string.cat_other),
        )
        else -> listOf(
            "อาหาร/ของกิน" to stringResource(R.string.cat_food),
            "กาแฟ/เครื่องดื่ม" to stringResource(R.string.cat_coffee),
            "การเดินทาง" to stringResource(R.string.cat_transport),
            "ช้อปปิ้ง" to stringResource(R.string.cat_shopping),
            "ที่อยู่อาศัย" to stringResource(R.string.cat_housing),
            "สาธารณูปโภค" to stringResource(R.string.cat_utilities),
            "บันเทิง/พักผ่อน" to stringResource(R.string.cat_entertainment),
            "สุขภาพ/ยา" to stringResource(R.string.cat_health),
            "ผ่อนชำระ/หนี้สิน" to stringResource(R.string.cat_installment),
            "อื่นๆ" to stringResource(R.string.cat_other),
        )
    }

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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        if (state.editingId != null) R.string.quick_add_edit else R.string.quick_add_new,
                    ),
                    color = colors.textPrimary,
                    style = NothingTypographyHelper.groteskStyle(
                        text = stringResource(R.string.quick_add_new),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                if (state.editingId != null) {
                    TextButton(onClick = { viewModel.deleteEditing(onDismiss) }) {
                        Text(stringResource(R.string.action_delete), color = NothingColors.NothingRed)
                    }
                }
            }

            // Type Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TypeChip(
                    label = stringResource(R.string.pillar_expense),
                    selected = state.type == TransactionType.EXPENSE,
                    onClick = { viewModel.setType(TransactionType.EXPENSE) },
                    modifier = Modifier.weight(1f),
                )
                TypeChip(
                    label = stringResource(R.string.pillar_income),
                    selected = state.type == TransactionType.INCOME && !state.isWithdrawal,
                    onClick = { viewModel.setType(TransactionType.INCOME, withdrawal = false) },
                    modifier = Modifier.weight(1f),
                )
                TypeChip(
                    label = stringResource(R.string.pillar_savings),
                    selected = state.type == TransactionType.SAVINGS_INVESTMENT,
                    onClick = { viewModel.setType(TransactionType.SAVINGS_INVESTMENT) },
                    modifier = Modifier.weight(1f),
                )
                TypeChip(
                    label = stringResource(R.string.pillar_withdrawal),
                    selected = state.isWithdrawal,
                    onClick = { viewModel.setType(TransactionType.INCOME, withdrawal = true) },
                    modifier = Modifier.weight(1f),
                )
            }

            // Calculator Readout
            NothingCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp,
            ) {
                Text(
                    text = state.amountBuffer.ifEmpty { "0" },
                    color = colors.textSecondary,
                    style = NothingTypographyHelper.monoStyle(fontSize = 13.sp),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.End,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = CurrencyFormatter.formatThb(state.evaluatedAmount),
                    color = colors.textPrimary,
                    style = NothingTypographyHelper.monoStyle(fontSize = 30.sp),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.End,
                )
                if (state.showInvalidAmountError) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.quick_add_invalid_amount),
                        color = NothingColors.NothingRed,
                        style = NothingTypographyHelper.groteskStyle(
                            text = stringResource(R.string.quick_add_invalid_amount),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                }
            }

            // Quick Amount Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(100.0, 500.0, 1000.0).forEach { delta ->
                    TypeChip(
                        label = "+${delta.toInt()}",
                        selected = false,
                        onClick = { viewModel.addQuickAmount(delta) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Calculator Keypad
            val rows = listOf(
                listOf("7", "8", "9", "÷"),
                listOf("4", "5", "6", "×"),
                listOf("1", "2", "3", "-"),
                listOf("C", "0", ".", "+"),
                listOf("(", ")", "⌫", "="),
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        row.forEach { key ->
                            val isAccent = key == "="
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isAccent) NothingColors.NothingRed else colors.surfaceSecondary,
                                    )
                                    .border(0.8.dp, colors.border, RoundedCornerShape(12.dp))
                                    .clickable { viewModel.appendKey(key) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = key,
                                    color = if (isAccent) androidx.compose.ui.graphics.Color.White else colors.textPrimary,
                                    style = NothingTypographyHelper.monoStyle(fontSize = 16.sp),
                                )
                            }
                        }
                    }
                }
            }

            if (state.type == TransactionType.EXPENSE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TypeChip(
                        label = stringResource(R.string.cost_nature_variable),
                        selected = state.costNature == CostNature.VARIABLE,
                        onClick = { viewModel.setCostNature(CostNature.VARIABLE) },
                        modifier = Modifier.weight(1f),
                    )
                    TypeChip(
                        label = stringResource(R.string.cost_nature_fixed),
                        selected = state.costNature == CostNature.FIXED,
                        onClick = { viewModel.setCostNature(CostNature.FIXED) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Categories
            Text(
                text = stringResource(R.string.quick_add_category_label),
                color = colors.textSecondary,
                style = NothingTypographyHelper.groteskStyle(
                    text = stringResource(R.string.quick_add_category_label),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                categories.forEach { (raw, label) ->
                    TypeChip(
                        label = label,
                        selected = state.categoryName == raw,
                        onClick = { viewModel.setCategory(raw) },
                    )
                }
            }

            OutlinedTextField(
                value = state.title,
                onValueChange = viewModel::setTitle,
                label = { Text(stringResource(R.string.quick_add_title_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.note,
                onValueChange = viewModel::setNote,
                label = { Text(stringResource(R.string.quick_add_note_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            // Installment Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.quick_add_installment_toggle))
                Switch(
                    checked = state.isInstallment,
                    onCheckedChange = viewModel::setInstallmentEnabled,
                )
            }
            if (state.isInstallment) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = state.currentInstallment,
                        onValueChange = viewModel::setInstallmentCurrent,
                        label = { Text(stringResource(R.string.quick_add_installment_current)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = state.totalInstallments,
                        onValueChange = viewModel::setInstallmentTotal,
                        label = { Text(stringResource(R.string.quick_add_installment_total)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = state.lenderName,
                    onValueChange = viewModel::setLenderName,
                    label = { Text(stringResource(R.string.quick_add_installment_lender)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (state.editingId == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.quick_add_schedule_toggle))
                    Switch(
                        checked = state.saveAsSchedule,
                        onCheckedChange = viewModel::setSaveAsSchedule,
                    )
                }
                if (state.saveAsSchedule) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val freqs = listOf(
                            ScheduleFrequency.MONTHLY to stringResource(R.string.freq_monthly),
                            ScheduleFrequency.WEEKLY to stringResource(R.string.freq_weekly),
                            ScheduleFrequency.DAILY to stringResource(R.string.freq_daily),
                            ScheduleFrequency.YEARLY to stringResource(R.string.freq_yearly),
                            ScheduleFrequency.ONE_TIME to stringResource(R.string.freq_one_time),
                        )
                        freqs.forEach { (freq, label) ->
                            TypeChip(
                                label = label,
                                selected = state.frequency == freq,
                                onClick = { viewModel.setFrequency(freq) },
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.quick_add_auto_record))
                        Switch(
                            checked = state.autoRecord,
                            onCheckedChange = viewModel::setAutoRecord,
                        )
                    }
                }
            }

            Button(
                onClick = { viewModel.save(onDismiss) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NothingColors.NothingRed,
                    contentColor = androidx.compose.ui.graphics.Color.White,
                ),
            ) {
                Text(stringResource(R.string.action_save))
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun TypeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NothingThemeTokens.colors
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) colors.textPrimary else colors.surfaceSecondary)
            .border(0.8.dp, colors.border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) colors.background else colors.textPrimary,
            style = NothingTypographyHelper.groteskStyle(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            maxLines = 1,
        )
    }
}

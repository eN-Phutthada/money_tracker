package com.phutthada.moneytracker.feature.scheduled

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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.phutthada.moneytracker.core.designsystem.theme.NothingColors
import com.phutthada.moneytracker.core.designsystem.theme.NothingThemeTokens
import com.phutthada.moneytracker.core.designsystem.theme.NothingTypographyHelper
import com.phutthada.moneytracker.domain.model.ScheduledPaymentStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduledPaymentsSheet(
    onDismiss: () -> Unit,
    viewModel: ScheduledPaymentsViewModel = hiltViewModel(),
) {
    val schedules by viewModel.schedules.collectAsStateWithLifecycle()
    val colors = NothingThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
            Text(
                text = stringResource(R.string.scheduled_title),
                color = colors.textPrimary,
                style = NothingTypographyHelper.groteskStyle(
                    text = stringResource(R.string.scheduled_title),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )

            Text(
                text = stringResource(R.string.scheduled_presets_title),
                color = colors.textSecondary,
                style = NothingTypographyHelper.groteskStyle(
                    text = stringResource(R.string.scheduled_presets_title),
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
                viewModel.presets.forEach { preset ->
                    val label = stringResource(preset.titleResId)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceSecondary)
                            .border(0.8.dp, colors.border, RoundedCornerShape(12.dp))
                            .clickable { viewModel.createFromPreset(preset, label) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = "+ $label",
                            color = colors.textPrimary,
                            style = NothingTypographyHelper.groteskStyle(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                    }
                }
            }

            if (schedules.isEmpty()) {
                NothingCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                    Text(
                        text = stringResource(R.string.dashboard_empty_schedules),
                        color = colors.textSecondary,
                        style = NothingTypographyHelper.groteskStyle(
                            text = stringResource(R.string.dashboard_empty_schedules),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                    )
                }
            } else {
                schedules.forEach { item ->
                    val daysLeft = item.daysUntilDue()
                    val statusBadge = when (item.status) {
                        ScheduledPaymentStatus.PAUSED -> stringResource(R.string.scheduled_status_paused)
                        ScheduledPaymentStatus.COMPLETED -> stringResource(R.string.scheduled_status_completed)
                        ScheduledPaymentStatus.ACTIVE -> when {
                            daysLeft < 0 -> stringResource(R.string.scheduled_overdue_days, -daysLeft)
                            daysLeft == 0 -> stringResource(R.string.scheduled_due_today)
                            else -> stringResource(R.string.scheduled_due_in_days, daysLeft)
                        }
                    }
                    val ledColor = when {
                        item.isPaused || item.isCompleted -> colors.textTertiary
                        daysLeft <= 0 -> NothingColors.NothingRed
                        else -> colors.income
                    }

                    NothingCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    color = colors.textPrimary,
                                    style = NothingTypographyHelper.groteskStyle(
                                        text = item.title,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = CurrencyFormatter.formatThb(item.amount),
                                    color = colors.textSecondary,
                                    style = NothingTypographyHelper.monoStyle(fontSize = 12.sp),
                                )
                            }
                            NothingBadgePill(
                                text = statusBadge,
                                ledColor = ledColor,
                                isPulsing = item.isActive && daysLeft <= 0,
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            if (item.isActive) {
                                TextButton(onClick = { viewModel.executeNow(item) }) {
                                    Text(stringResource(R.string.action_pay), color = colors.income)
                                }
                                TextButton(onClick = { viewModel.skip(item.id) }) {
                                    Text(stringResource(R.string.action_skip), color = colors.textSecondary)
                                }
                            }
                            if (!item.isCompleted) {
                                TextButton(onClick = { viewModel.togglePause(item) }) {
                                    Text(
                                        text = stringResource(
                                            if (item.isPaused) R.string.action_resume else R.string.action_pause,
                                        ),
                                        color = colors.textPrimary,
                                    )
                                }
                            }
                            TextButton(onClick = { viewModel.delete(item.id) }) {
                                Text(stringResource(R.string.action_delete), color = NothingColors.NothingRed)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

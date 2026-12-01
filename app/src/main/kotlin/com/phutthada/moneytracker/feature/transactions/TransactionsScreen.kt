package com.phutthada.moneytracker.feature.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.phutthada.moneytracker.R
import com.phutthada.moneytracker.core.common.CurrencyFormatter
import com.phutthada.moneytracker.core.designsystem.components.NothingBadgePill
import com.phutthada.moneytracker.core.designsystem.components.NothingCard
import com.phutthada.moneytracker.core.designsystem.components.NothingSegmentedBar
import com.phutthada.moneytracker.core.designsystem.theme.NothingColors
import com.phutthada.moneytracker.core.designsystem.theme.NothingThemeTokens
import com.phutthada.moneytracker.core.designsystem.theme.NothingTypographyHelper
import com.phutthada.moneytracker.domain.model.Transaction
import java.io.File

@Composable
fun TransactionsScreen(
    contentPadding: PaddingValues,
    onEditTransaction: (Transaction) -> Unit,
    viewModel: TransactionsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = NothingThemeTokens.colors
    var viewingSlipFile by remember { mutableStateOf<File?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.transactions_title),
            color = colors.textPrimary,
            style = NothingTypographyHelper.groteskStyle(
                text = stringResource(R.string.transactions_title),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
            ),
        )

        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::setQuery,
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            placeholder = { Text(stringResource(R.string.transactions_search_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val tabs = listOf(
                TransactionFilterTab.ALL to stringResource(R.string.transactions_filter_all),
                TransactionFilterTab.EXPENSE to stringResource(R.string.pillar_expense),
                TransactionFilterTab.INCOME to stringResource(R.string.pillar_income),
                TransactionFilterTab.SAVINGS to stringResource(R.string.pillar_savings),
                TransactionFilterTab.INSTALLMENTS to stringResource(R.string.transactions_filter_installments),
            )
            tabs.forEach { (tab, label) ->
                val selected = state.filter == tab
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) colors.textPrimary else colors.surface)
                        .border(0.8.dp, colors.border, RoundedCornerShape(12.dp))
                        .clickable { viewModel.setFilter(tab) }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = label,
                        color = if (selected) colors.background else colors.textSecondary,
                        style = NothingTypographyHelper.groteskStyle(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
        }

        if (state.items.isEmpty()) {
            NothingCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.transactions_empty),
                    color = colors.textSecondary,
                    style = NothingTypographyHelper.groteskStyle(
                        text = stringResource(R.string.transactions_empty),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 96.dp),
            ) {
                items(state.items, key = { it.id }) { tx ->
                    val amountColor = when {
                        tx.isSavingsWithdrawal -> colors.withdrawal
                        tx.isIncome -> colors.income
                        tx.isSavings -> colors.savings
                        else -> colors.expense
                    }

                    NothingCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 20.dp,
                        onClick = { onEditTransaction(tx) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tx.title,
                                    color = colors.textPrimary,
                                    style = NothingTypographyHelper.groteskStyle(
                                        text = tx.title,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${tx.categoryName} • ${tx.date.toLocalDate()}",
                                    color = colors.textSecondary,
                                    style = NothingTypographyHelper.groteskStyle(
                                        text = tx.categoryName,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Normal,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = CurrencyFormatter.formatThb(tx.amount),
                                    color = amountColor,
                                    style = NothingTypographyHelper.monoStyle(fontSize = 14.sp),
                                )
                                IconButton(
                                    onClick = { viewModel.deleteTransaction(tx.id) },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.action_delete),
                                        tint = colors.textTertiary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }

                        if (!tx.note.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = tx.note,
                                color = colors.textTertiary,
                                style = NothingTypographyHelper.groteskStyle(
                                    text = tx.note,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Normal,
                                ),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (tx.hasInstallmentInfo) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                NothingBadgePill(
                                    text = stringResource(
                                        R.string.transactions_installment_badge,
                                        tx.currentInstallment ?: 1,
                                        tx.totalInstallments ?: 1,
                                    ),
                                    ledColor = if (tx.isInstallmentCompleted) colors.income else NothingColors.NothingRed,
                                )
                                if (!tx.isInstallmentCompleted) {
                                    TextButton(onClick = { viewModel.advanceInstallment(tx) }) {
                                        Text(
                                            text = stringResource(R.string.transactions_advance_installment),
                                            color = NothingColors.NothingRed,
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            NothingSegmentedBar(
                                progress = tx.installmentProgress.toFloat(),
                                segmentCount = (tx.totalInstallments ?: 6).coerceIn(3, 12),
                                activeColor = if (tx.isInstallmentCompleted) colors.income else NothingColors.NothingRed,
                            )
                        }

                        if (tx.hasSlipImage) {
                            val slipFile = remember(tx.imagePath) { viewModel.resolveSlipFile(tx.imagePath) }
                            if (slipFile != null) {
                                Spacer(modifier = Modifier.height(6.dp))
                                TextButton(
                                    onClick = { viewingSlipFile = slipFile },
                                    contentPadding = PaddingValues(0.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.Image,
                                        contentDescription = null,
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.transactions_view_slip),
                                        color = colors.textPrimary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val slipToShow = viewingSlipFile
    if (slipToShow != null) {
        Dialog(onDismissRequest = { viewingSlipFile = null }) {
            NothingCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(12.dp),
            ) {
                AsyncImage(
                    model = slipToShow,
                    contentDescription = stringResource(R.string.transactions_view_slip),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp)
                        .clip(RoundedCornerShape(14.dp)),
                )
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = { viewingSlipFile = null },
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text(stringResource(R.string.action_cancel), color = colors.textPrimary)
                }
            }
        }
    }
}

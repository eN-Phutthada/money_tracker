package com.phutthada.moneytracker.feature.datamanagement

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.phutthada.moneytracker.R
import com.phutthada.moneytracker.core.designsystem.components.NothingBadgePill
import com.phutthada.moneytracker.core.designsystem.components.NothingCard
import com.phutthada.moneytracker.core.designsystem.theme.NothingColors
import com.phutthada.moneytracker.core.designsystem.theme.NothingThemeTokens
import com.phutthada.moneytracker.core.designsystem.theme.NothingTypographyHelper
import java.time.LocalDate

@Composable
fun DataManagementScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    viewModel: DataManagementViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val status by viewModel.status.collectAsStateWithLifecycle()
    val colors = NothingThemeTokens.colors
    var showClearConfirm by remember { mutableStateOf(false) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) viewModel.exportJsonToUri(context, uri)
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) viewModel.exportCsvToUri(context, uri)
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.importJsonFromUri(context, uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = colors.textPrimary,
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.data_management_title),
                color = colors.textPrimary,
                style = NothingTypographyHelper.groteskStyle(
                    text = stringResource(R.string.data_management_title),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }

        when (val s = status) {
            DataActionStatus.Idle -> Unit
            DataActionStatus.Exported -> NothingBadgePill(
                text = stringResource(R.string.data_status_exported),
                ledColor = colors.income,
            )
            is DataActionStatus.Restored -> NothingBadgePill(
                text = stringResource(R.string.data_status_restored, s.txCount, s.scheduleCount),
                ledColor = colors.income,
            )
            DataActionStatus.Cleared -> NothingBadgePill(
                text = stringResource(R.string.data_status_cleared),
                ledColor = colors.withdrawal,
            )
            DataActionStatus.Failed -> NothingBadgePill(
                text = stringResource(R.string.data_status_failed),
                ledColor = NothingColors.NothingRed,
                isPulsing = true,
            )
        }

        ActionOptionCard(
            title = stringResource(R.string.data_export_json),
            description = stringResource(R.string.data_export_json_desc),
            onClick = { exportJsonLauncher.launch("money_tracker_backup_${LocalDate.now()}.json") },
        )

        ActionOptionCard(
            title = stringResource(R.string.data_import_json),
            description = stringResource(R.string.data_import_json_desc),
            onClick = { importJsonLauncher.launch(arrayOf("application/json", "text/plain")) },
        )

        ActionOptionCard(
            title = stringResource(R.string.data_export_csv),
            description = stringResource(R.string.data_export_csv_desc),
            onClick = { exportCsvLauncher.launch("money_tracker_${LocalDate.now()}.csv") },
        )

        ActionOptionCard(
            title = stringResource(R.string.data_clear_all),
            description = stringResource(R.string.data_clear_all_desc),
            isDestructive = true,
            onClick = { showClearConfirm = true },
        )

        Spacer(modifier = Modifier.height(32.dp))
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(stringResource(R.string.data_clear_all)) },
            text = { Text(stringResource(R.string.data_clear_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearAllData()
                        showClearConfirm = false
                    },
                ) {
                    Text(stringResource(R.string.action_confirm), color = NothingColors.NothingRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(stringResource(R.string.action_cancel), color = colors.textPrimary)
                }
            },
        )
    }
}

@Composable
private fun ActionOptionCard(
    title: String,
    description: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = NothingThemeTokens.colors
    NothingCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        borderColor = if (isDestructive) NothingColors.NothingRed.copy(alpha = 0.5f) else colors.border,
        onClick = onClick,
    ) {
        Text(
            text = title,
            color = if (isDestructive) NothingColors.NothingRed else colors.textPrimary,
            style = NothingTypographyHelper.groteskStyle(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            ),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = description,
            color = colors.textSecondary,
            style = NothingTypographyHelper.groteskStyle(
                text = description,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
            ),
        )
    }
}

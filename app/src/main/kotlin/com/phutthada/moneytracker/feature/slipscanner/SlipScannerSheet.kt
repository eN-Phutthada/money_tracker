package com.phutthada.moneytracker.feature.slipscanner

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.phutthada.moneytracker.R
import com.phutthada.moneytracker.core.designsystem.components.NothingBadgePill
import com.phutthada.moneytracker.core.designsystem.components.NothingCard
import com.phutthada.moneytracker.core.designsystem.theme.NothingColors
import com.phutthada.moneytracker.core.designsystem.theme.NothingThemeTokens
import com.phutthada.moneytracker.core.designsystem.theme.NothingTypographyHelper
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SlipScannerSheet(
    onDismiss: () -> Unit,
    viewModel: SlipScannerViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = NothingThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val singlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) viewModel.scanImageUris(context, listOf(uri))
    }

    val batchPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 15),
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.scanImageUris(context, uris)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            viewModel.scanImageUris(context, listOf(uri))
        }
    }

    fun launchCamera() {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        pendingCameraUri = uri
        cameraLauncher.launch(uri)
    }

    ModalBottomSheet(
        onDismissRequest = {
            viewModel.resetSession()
            onDismiss()
        },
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
                text = stringResource(R.string.slip_scanner_title),
                color = colors.textPrimary,
                style = NothingTypographyHelper.groteskStyle(
                    text = stringResource(R.string.slip_scanner_title),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        singlePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.8.dp, colors.border),
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.slip_pick_single), color = colors.textPrimary, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = {
                        batchPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.8.dp, colors.border),
                ) {
                    Icon(Icons.Rounded.Collections, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.slip_pick_batch), color = colors.textPrimary, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = ::launchCamera,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.8.dp, colors.border),
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = NothingColors.NothingRed, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.slip_take_photo), color = colors.textPrimary, fontSize = 12.sp)
                }
            }

            if (state.isScanning) {
                NothingCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = NothingColors.NothingRed,
                            strokeWidth = 2.dp,
                        )
                        Text(
                            text = stringResource(R.string.slip_scanning),
                            color = colors.textPrimary,
                            style = NothingTypographyHelper.groteskStyle(
                                text = stringResource(R.string.slip_scanning),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                    }
                }
            }

            if (state.savedCount > 0) {
                NothingBadgePill(
                    text = stringResource(R.string.slip_saved_count, state.savedCount),
                    ledColor = colors.income,
                )
            }

            if (state.unrecognizedCount > 0 && state.drafts.isEmpty() && !state.isScanning) {
                NothingCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                    Text(
                        text = stringResource(R.string.slip_unrecognized),
                        color = NothingColors.NothingRed,
                        style = NothingTypographyHelper.groteskStyle(
                            text = stringResource(R.string.slip_unrecognized),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                }
            }

            if (!state.isScanning && state.drafts.isEmpty() && state.unrecognizedCount == 0) {
                NothingCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                    Text(
                        text = stringResource(R.string.slip_empty_hint),
                        color = colors.textSecondary,
                        style = NothingTypographyHelper.groteskStyle(
                            text = stringResource(R.string.slip_empty_hint),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                    )
                }
            }

            val nonDuplicatePending = state.drafts.count { !it.isSaved && !it.isDuplicate }
            if (nonDuplicatePending > 1) {
                Button(
                    onClick = viewModel::saveAllNonDuplicates,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NothingColors.NothingRed,
                        contentColor = Color.White,
                    ),
                ) {
                    Text(stringResource(R.string.slip_save_all, nonDuplicatePending))
                }
            }

            state.drafts.forEach { draft ->
                NothingCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = draft.slip.bankName,
                            color = colors.textSecondary,
                            style = NothingTypographyHelper.groteskStyle(
                                text = draft.slip.bankName,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        NothingBadgePill(
                            text = stringResource(
                                R.string.slip_confidence_fmt,
                                (draft.slip.predictionConfidence * 100).roundToInt(),
                            ),
                            ledColor = if (draft.slip.predictionConfidence >= 0.7) colors.income else colors.withdrawal,
                        )
                    }

                    if (draft.isDuplicate) {
                        Spacer(modifier = Modifier.height(6.dp))
                        NothingBadgePill(
                            text = stringResource(R.string.slip_duplicate_warning),
                            ledColor = NothingColors.NothingRed,
                            isPulsing = true,
                        )
                    }

                    if (draft.slip.receiptItems.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.slip_items_count, draft.slip.totalItemCount),
                            color = colors.textSecondary,
                            style = NothingTypographyHelper.groteskStyle(
                                text = stringResource(R.string.slip_items_count),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                        draft.slip.receiptItems.forEach { item ->
                            Text(
                                text = item,
                                color = colors.textPrimary,
                                style = NothingTypographyHelper.groteskStyle(
                                    text = item,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Normal,
                                ),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = draft.title,
                        onValueChange = { viewModel.updateDraftTitle(draft.id, it) },
                        label = { Text(stringResource(R.string.quick_add_title_label)) },
                        singleLine = true,
                        enabled = !draft.isSaved,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = draft.amountText,
                        onValueChange = { viewModel.updateDraftAmount(draft.id, it) },
                        singleLine = true,
                        enabled = !draft.isSaved,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    if (draft.isSaved) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = colors.income,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = draft.categoryName,
                                color = colors.income,
                                style = NothingTypographyHelper.groteskStyle(
                                    text = draft.categoryName,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            )
                        }
                    } else {
                        Button(
                            onClick = { viewModel.saveDraft(draft.id) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.textPrimary,
                                contentColor = colors.background,
                            ),
                        ) {
                            Text(stringResource(R.string.action_save))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

package com.phutthada.moneytracker.feature.slipscanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phutthada.moneytracker.domain.model.BankSlipData
import com.phutthada.moneytracker.domain.repository.SettingsRepository
import com.phutthada.moneytracker.domain.repository.TransactionRepository
import com.phutthada.moneytracker.domain.usecase.slip.ScanBankSlipUseCase
import com.phutthada.moneytracker.domain.usecase.slip.SlipScanOutcome
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ScannedSlipDraft(
    val id: String = UUID.randomUUID().toString(),
    val slip: BankSlipData,
    val title: String,
    val amountText: String,
    val categoryName: String,
    val isDuplicate: Boolean,
    val isSaved: Boolean = false,
)

data class SlipScannerUiState(
    val isScanning: Boolean = false,
    val drafts: List<ScannedSlipDraft> = emptyList(),
    val unrecognizedCount: Int = 0,
    val errorMessage: String? = null,
    val savedCount: Int = 0,
)

@HiltViewModel
class SlipScannerViewModel @Inject constructor(
    private val scanBankSlipUseCase: ScanBankSlipUseCase,
    private val transactionRepository: TransactionRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SlipScannerUiState())
    val uiState: StateFlow<SlipScannerUiState> = _uiState.asStateFlow()

    fun resetSession() {
        _uiState.value = SlipScannerUiState()
    }

    fun scanImageUris(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isScanning = true,
                errorMessage = null,
                unrecognizedCount = 0,
            )
            val settings = settingsRepository.observeSettings().first()
            val langCode = if (settings.language.code == "en") "en" else "th"

            val newDrafts = mutableListOf<ScannedSlipDraft>()
            var unrecognized = 0
            var autoSaved = 0

            for (uri in uris) {
                val bitmap = decodeBitmap(context, uri)
                if (bitmap == null) {
                    unrecognized++
                    continue
                }
                try {
                    when (val outcome = scanBankSlipUseCase(bitmap, saveImage = true)) {
                        is SlipScanOutcome.Success -> {
                            val title = outcome.slipData.getPredictedTitle(langCode = langCode)
                            val isDup = outcome.duplicateTransaction != null
                            if (settings.slipAutoSave && !isDup && outcome.slipData.amount > 0.0) {
                                transactionRepository.upsert(
                                    outcome.slipData.toTransaction(
                                        titleOverride = title,
                                        langCode = langCode,
                                    ),
                                )
                                autoSaved++
                                newDrafts.add(
                                    ScannedSlipDraft(
                                        slip = outcome.slipData,
                                        title = title,
                                        amountText = outcome.slipData.amount.toString(),
                                        categoryName = outcome.slipData.suggestedCategory,
                                        isDuplicate = false,
                                        isSaved = true,
                                    ),
                                )
                            } else {
                                newDrafts.add(
                                    ScannedSlipDraft(
                                        slip = outcome.slipData,
                                        title = title,
                                        amountText = outcome.slipData.amount.toString(),
                                        categoryName = outcome.slipData.suggestedCategory,
                                        isDuplicate = isDup,
                                    ),
                                )
                            }
                        }
                        is SlipScanOutcome.Unrecognized -> unrecognized++
                        is SlipScanOutcome.Error -> _uiState.value =
                            _uiState.value.copy(errorMessage = outcome.message)
                    }
                } finally {
                    bitmap.recycle()
                }
            }

            _uiState.value = _uiState.value.copy(
                isScanning = false,
                drafts = newDrafts,
                unrecognizedCount = unrecognized,
                savedCount = _uiState.value.savedCount + autoSaved,
            )
        }
    }

    fun updateDraftTitle(draftId: String, title: String) {
        _uiState.value = _uiState.value.copy(
            drafts = _uiState.value.drafts.map {
                if (it.id == draftId) it.copy(title = title) else it
            },
        )
    }

    fun updateDraftAmount(draftId: String, amountText: String) {
        _uiState.value = _uiState.value.copy(
            drafts = _uiState.value.drafts.map {
                if (it.id == draftId) it.copy(amountText = amountText) else it
            },
        )
    }

    fun saveDraft(draftId: String) {
        val target = _uiState.value.drafts.firstOrNull { it.id == draftId && !it.isSaved } ?: return
        val amount = target.amountText.replace(",", "").toDoubleOrNull() ?: target.slip.amount
        if (amount <= 0.0) return

        viewModelScope.launch {
            val tx = target.slip.toTransaction(
                titleOverride = target.title.trim().ifEmpty { target.slip.bankName },
                categoryOverride = target.categoryName,
                customAmountFallback = amount,
            )
            transactionRepository.upsert(tx)
            _uiState.value = _uiState.value.copy(
                drafts = _uiState.value.drafts.map {
                    if (it.id == draftId) it.copy(isSaved = true) else it
                },
                savedCount = _uiState.value.savedCount + 1,
            )
        }
    }

    fun saveAllNonDuplicates() {
        val pending = _uiState.value.drafts.filter { !it.isSaved && !it.isDuplicate }
        if (pending.isEmpty()) return
        viewModelScope.launch {
            val txList = pending.mapNotNull { draft ->
                val amt = draft.amountText.replace(",", "").toDoubleOrNull() ?: draft.slip.amount
                if (amt <= 0.0) return@mapNotNull null
                draft.slip.toTransaction(
                    titleOverride = draft.title.trim().ifEmpty { draft.slip.bankName },
                    categoryOverride = draft.categoryName,
                    customAmountFallback = amt,
                )
            }
            transactionRepository.upsertAll(txList)
            val savedIds = pending.map { it.id }.toSet()
            _uiState.value = _uiState.value.copy(
                drafts = _uiState.value.drafts.map {
                    if (savedIds.contains(it.id)) it.copy(isSaved = true) else it
                },
                savedCount = _uiState.value.savedCount + txList.size,
            )
        }
    }

    private fun BankSlipData.toTransaction(
        titleOverride: String,
        categoryOverride: String,
        customAmountFallback: Double,
    ) = toTransaction(
        titleOverride = titleOverride,
        categoryOverride = categoryOverride,
    ).copy(amount = customAmountFallback)

    private suspend fun decodeBitmap(context: Context, uri: Uri): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        decoder.isMutableRequired = true
                    }
                } else {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }
            }.getOrNull()
        }
}

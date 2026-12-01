package com.phutthada.moneytracker.data.ocr

import android.content.Context
import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.googlecode.tesseract.android.TessBaseAPI
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * 100% On-Device Dual OCR Engine:
 * 1. Primary: Tesseract4Android OpenMP with bundled Thai + English traineddata (tha+eng)
 * 2. Fallback: Google ML Kit Text Recognition (on-device)
 */
@Singleton
class BankOcrEngine @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val initMutex = Mutex()
    @Volatile
    private var tessDataParentPath: String? = null

    suspend fun recognizeText(bitmap: Bitmap): String? {
        val tesseractText = runTesseract(bitmap)
        if (!tesseractText.isNullOrBlank()) {
            return tesseractText
        }
        return runMlKit(bitmap)
    }

    private suspend fun runTesseract(bitmap: Bitmap): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dataPath = ensureTessDataReady()
            val tessApi = TessBaseAPI()
            try {
                if (!tessApi.init(dataPath, "tha+eng")) {
                    return@runCatching null
                }
                tessApi.setVariable("preserve_interword_spaces", "1")
                tessApi.setImage(bitmap)
                tessApi.utF8Text?.trim()?.takeIf { it.isNotEmpty() }
            } finally {
                tessApi.recycle()
            }
        }.getOrNull()
    }

    private suspend fun runMlKit(bitmap: Bitmap): String? =
        suspendCancellableCoroutine { cont ->
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            val image = InputImage.fromBitmap(bitmap, 0)
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    recognizer.close()
                    val text = result.text.trim().takeIf { it.isNotEmpty() }
                    if (cont.isActive) cont.resume(text)
                }
                .addOnFailureListener {
                    recognizer.close()
                    if (cont.isActive) cont.resume(null)
                }
        }

    private suspend fun ensureTessDataReady(): String = initMutex.withLock {
        tessDataParentPath?.let { return@withLock it }

        val rootDir = File(context.filesDir, "tesseract")
        val tessDir = File(rootDir, "tessdata")
        if (!tessDir.exists()) {
            tessDir.mkdirs()
        }

        for (fileName in listOf("tha.traineddata", "eng.traineddata")) {
            val outFile = File(tessDir, fileName)
            if (!outFile.exists() || outFile.length() == 0L) {
                context.assets.open("tessdata/$fileName").use { input ->
                    FileOutputStream(outFile).use { output ->
                        input.copyTo(output)
                    }
                }
            }
        }

        val resolved = rootDir.absolutePath
        tessDataParentPath = resolved
        resolved
    }
}

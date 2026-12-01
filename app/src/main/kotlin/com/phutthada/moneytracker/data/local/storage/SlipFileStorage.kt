package com.phutthada.moneytracker.data.local.storage

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class SlipFileStorage @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private fun getSlipsDirectory(): File {
        val dir = File(context.filesDir, SLIPS_DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    suspend fun saveBytes(
        bytes: ByteArray,
        extension: String = "jpg",
    ): String? = withContext(Dispatchers.IO) {
        if (bytes.isEmpty()) return@withContext null
        runCatching {
            val cleanExt = extension.trimStart('.').ifBlank { "jpg" }
            val fileName = "slip_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.$cleanExt"
            val target = File(getSlipsDirectory(), fileName)
            target.writeBytes(bytes)
            fileName
        }.getOrNull()
    }

    suspend fun copyFromFile(source: File): String? = withContext(Dispatchers.IO) {
        if (!source.exists() || !source.isFile) return@withContext null
        runCatching {
            val ext = source.extension.ifBlank { "jpg" }
            val fileName = "slip_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.$ext"
            val target = File(getSlipsDirectory(), fileName)
            source.copyTo(target, overwrite = true)
            fileName
        }.getOrNull()
    }

    fun resolveFile(pathOrName: String?): File? {
        if (pathOrName.isNullOrBlank()) return null
        val trimmed = pathOrName.trim()
        val direct = File(trimmed)
        if (direct.isAbsolute) {
            return if (direct.exists()) direct else null
        }
        val relative = File(getSlipsDirectory(), File(trimmed).name)
        return if (relative.exists()) relative else null
    }

    suspend fun deleteFile(pathOrName: String?): Boolean = withContext(Dispatchers.IO) {
        val file = resolveFile(pathOrName) ?: return@withContext false
        runCatching { file.delete() }.getOrDefault(false)
    }

    suspend fun listSlipFiles(): List<File> = withContext(Dispatchers.IO) {
        getSlipsDirectory().listFiles()?.filter { it.isFile }?.sortedByDescending { it.lastModified() }
            ?: emptyList()
    }

    companion object {
        private const val SLIPS_DIR_NAME = "slips"
    }
}

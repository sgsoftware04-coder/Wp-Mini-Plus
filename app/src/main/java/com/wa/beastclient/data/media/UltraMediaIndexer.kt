package com.wa.beastclient.data.media

import android.content.Context
import android.net.Uri
import com.wa.beastclient.domain.accounts.AccountManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

enum class UltraMediaCategory(val label: String) {
    ALL("Tümü"),
    PHOTO("Fotoğraf"),
    VIDEO("Video"),
    AUDIO("Ses"),
    VIEW_ONCE("Bir Kez"),
    STATUS("Durum"),
    CALL_RECORDING("Arama Kaydı"),
    DOCUMENT("Belge")
}

data class UltraMediaItem(
    val file: File,
    val name: String,
    val category: UltraMediaCategory,
    val mimeType: String,
    val sizeBytes: Long,
    val modifiedAtMs: Long,
    val sourceBucket: String
)

/**
 * Indexes all real locally stored media files across Wp Mini Plus vaults and media directories
 * for the Ultra Media Center.
 */
object UltraMediaIndexer {

    suspend fun scanLocalMedia(context: Context): List<UltraMediaItem> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        AccountManager.init(appCtx)
        val dataRoot = AccountManager.dataDir(appCtx)

        val scanSpecs = listOf(
            File(dataRoot, "media") to "Medya",
            File(dataRoot, "wa_vault") to "Arşiv",
            File(dataRoot, "vault/viewonce") to "Bir Kez",
            File(dataRoot, "vault/status") to "Durum",
            File(dataRoot, "vault/calls") to "Arama Kaydı",
            File(dataRoot, "vault/custom") to "Kasa",
            File(dataRoot, "stickers/custom") to "Çıkartma"
        )

        val seenPaths = HashSet<String>()
        val results = mutableListOf<UltraMediaItem>()

        for ((dir, bucketLabel) in scanSpecs) {
            if (!dir.exists()) continue
            dir.walkTopDown()
                .filter { it.isFile && it.length() > 0L }
                .forEach { file ->
                    val path = file.absolutePath
                    if (!seenPaths.add(path)) return@forEach
                    val ext = file.extension.lowercase()
                    if (ext == "txt" || ext == "json" || ext == "tmp") return@forEach

                    val mime = resolveMime(ext)
                    val category = when (bucketLabel) {
                        "Bir Kez" -> UltraMediaCategory.VIEW_ONCE
                        "Durum" -> UltraMediaCategory.STATUS
                        "Arama Kaydı" -> UltraMediaCategory.CALL_RECORDING
                        else -> when {
                            mime.startsWith("image/") -> UltraMediaCategory.PHOTO
                            mime.startsWith("video/") -> UltraMediaCategory.VIDEO
                            mime.startsWith("audio/") -> UltraMediaCategory.AUDIO
                            else -> UltraMediaCategory.DOCUMENT
                        }
                    }

                    results += UltraMediaItem(
                        file = file,
                        name = file.name,
                        category = category,
                        mimeType = mime,
                        sizeBytes = file.length(),
                        modifiedAtMs = file.lastModified(),
                        sourceBucket = bucketLabel
                    )
                }
        }

        results.sortedByDescending { it.modifiedAtMs }
    }

    suspend fun exportItemToGallery(context: Context, item: UltraMediaItem): Result<Uri> =
        EagerMediaVault.exportToGallery(
            context = context,
            sourceFile = item.file,
            displayName = item.name,
            mimeType = item.mimeType
        )

    private fun resolveMime(ext: String): String = when (ext) {
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        "mp4" -> "video/mp4"
        "webm" -> "video/webm"
        "mkv" -> "video/x-matroska"
        "ogg", "opus" -> "audio/ogg"
        "mp3" -> "audio/mpeg"
        "m4a" -> "audio/mp4"
        "wav" -> "audio/wav"
        "pdf" -> "application/pdf"
        "zip" -> "application/zip"
        else -> "application/octet-stream"
    }
}

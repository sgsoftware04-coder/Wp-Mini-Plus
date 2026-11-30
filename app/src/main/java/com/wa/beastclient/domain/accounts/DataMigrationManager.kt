package com.wa.beastclient.domain.accounts

import android.content.Context
import android.net.Uri
import com.wa.beastclient.BuildConfig
import com.wa.beastclient.data.db.WaUiDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupArchiveSummary(
    val sourcePackage: String,
    val sourceVersionName: String,
    val exportedAtMs: Long,
    val fileCount: Int,
    val totalBytes: Long,
    val sha256Verified: Boolean
)

data class MigrationImportResult(
    val success: Boolean,
    val restoredFiles: Int,
    val message: String
)

/**
 * Provides integrity-verified local export/import of WP Mini Plus / Wupp account databases,
 * linked device SQLite state (`wa_rust.db`), and scoped preferences so users can safely migrate
 * across package IDs (e.g., if moving from `com.wupp.app` to an independent package ID after explicit confirmation).
 */
object DataMigrationManager {
    private const val MANIFEST_ENTRY = "migration_manifest.json"
    private const val FORMAT_VERSION = 1

    suspend fun exportBackupArchive(
        context: Context,
        outputUri: Uri
    ): BackupArchiveSummary = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val entries = collectExportableFiles(appCtx)

        val manifestFiles = JSONArray()
        var totalBytes = 0L

        appCtx.contentResolver.openOutputStream(outputUri)?.use { rawOut ->
            ZipOutputStream(rawOut).use { zip ->
                for ((archivePath, file) in entries) {
                    if (!file.exists() || !file.isFile) continue
                    val sha = computeSha256(file)
                    val len = file.length()
                    totalBytes += len

                    manifestFiles.put(
                        JSONObject().apply {
                            put("path", archivePath)
                            put("size", len)
                            put("sha256", sha)
                        }
                    )

                    zip.putNextEntry(ZipEntry(archivePath))
                    FileInputStream(file).use { it.copyTo(zip) }
                    zip.closeEntry()
                }

                val manifest = JSONObject().apply {
                    put("formatVersion", FORMAT_VERSION)
                    put("sourcePackage", appCtx.packageName)
                    put("sourceVersionName", BuildConfig.VERSION_NAME)
                    put("exportedAtMs", System.currentTimeMillis())
                    put("files", manifestFiles)
                }

                zip.putNextEntry(ZipEntry(MANIFEST_ENTRY))
                zip.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        } ?: throw IllegalStateException("Yedek dosyası yazılmak üzere açılamadı.")

        BackupArchiveSummary(
            sourcePackage = appCtx.packageName,
            sourceVersionName = BuildConfig.VERSION_NAME,
            exportedAtMs = System.currentTimeMillis(),
            fileCount = manifestFiles.length(),
            totalBytes = totalBytes,
            sha256Verified = true
        )
    }

    suspend fun inspectBackupArchive(
        context: Context,
        inputUri: Uri
    ): BackupArchiveSummary = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val tempDir = File(appCtx.cacheDir, "migration_inspect_${System.currentTimeMillis()}").apply { mkdirs() }
        try {
            val extracted = extractAndVerifyToTemp(appCtx, inputUri, tempDir)
            extracted.summary
        } finally {
            tempDir.deleteRecursively()
        }
    }

    suspend fun importBackupArchive(
        context: Context,
        inputUri: Uri
    ): MigrationImportResult = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val tempDir = File(appCtx.cacheDir, "migration_import_${System.currentTimeMillis()}").apply { mkdirs() }
        try {
            val extracted = extractAndVerifyToTemp(appCtx, inputUri, tempDir)
            if (!extracted.summary.sha256Verified) {
                return@withContext MigrationImportResult(
                    success = false,
                    restoredFiles = 0,
                    message = "Yedek dosyası SHA-256 bütünlük kontrolünden geçemedi."
                )
            }

            WaUiDatabase.closeAndResetInstance()
            var restored = 0
            val dataRoot = appCtx.filesDir.parentFile ?: appCtx.filesDir

            for (relativePath in extracted.verifiedPaths) {
                val stagedFile = File(tempDir, relativePath)
                val destFile = resolveSafeDestination(appCtx, dataRoot, relativePath) ?: continue
                destFile.parentFile?.mkdirs()
                stagedFile.copyTo(destFile, overwrite = true)
                restored++
            }

            MigrationImportResult(
                success = true,
                restoredFiles = restored,
                message = "$restored dosya doğrulandı ve geri yüklendi. Değişikliklerin etkinleşmesi için uygulamayı yeniden başlatın."
            )
        } catch (t: Throwable) {
            MigrationImportResult(
                success = false,
                restoredFiles = 0,
                message = t.message?.takeIf { it.isNotBlank() } ?: "Yedek içe aktarma başarısız."
            )
        } finally {
            tempDir.deleteRecursively()
        }
    }

    private data class VerifiedExtraction(
        val summary: BackupArchiveSummary,
        val verifiedPaths: List<String>
    )

    private fun extractAndVerifyToTemp(
        context: Context,
        inputUri: Uri,
        tempDir: File
    ): VerifiedExtraction {
        val extractedHashes = linkedMapOf<String, Pair<Long, String>>()
        var manifestRaw: String? = null

        context.contentResolver.openInputStream(inputUri)?.use { rawIn ->
            ZipInputStream(rawIn).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val name = entry.name
                    if (entry.isDirectory) {
                        zip.closeEntry()
                        continue
                    }
                    if (!isSafeArchiveEntry(name)) {
                        throw SecurityException("Güvensiz arşiv yolu tespit edildi: $name")
                    }
                    if (name == MANIFEST_ENTRY) {
                        manifestRaw = zip.readBytes().toString(Charsets.UTF_8)
                    } else {
                        val outFile = File(tempDir, name)
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { out -> zip.copyTo(out) }
                        extractedHashes[name] = outFile.length() to computeSha256(outFile)
                    }
                    zip.closeEntry()
                }
            }
        } ?: throw IllegalStateException("Yedek dosyası okunamadı.")

        val manifestJson = JSONObject(
            manifestRaw ?: throw IllegalStateException("Yedek manifestosu ($MANIFEST_ENTRY) bulunamadı.")
        )
        val filesArr = manifestJson.getJSONArray("files")
        var allMatched = filesArr.length() > 0
        var totalBytes = 0L
        val verifiedPaths = mutableListOf<String>()

        for (i in 0 until filesArr.length()) {
            val fObj = filesArr.getJSONObject(i)
            val path = fObj.getString("path")
            val expectedSha = fObj.getString("sha256")
            val actual = extractedHashes[path]
            if (actual == null || !actual.second.equals(expectedSha, ignoreCase = true)) {
                allMatched = false
            } else {
                totalBytes += actual.first
                verifiedPaths += path
            }
        }

        return VerifiedExtraction(
            summary = BackupArchiveSummary(
                sourcePackage = manifestJson.optString("sourcePackage", "unknown"),
                sourceVersionName = manifestJson.optString("sourceVersionName", "unknown"),
                exportedAtMs = manifestJson.optLong("exportedAtMs", 0L),
                fileCount = verifiedPaths.size,
                totalBytes = totalBytes,
                sha256Verified = allMatched
            ),
            verifiedPaths = verifiedPaths
        )
    }

    internal fun collectExportableFiles(context: Context): List<Pair<String, File>> {
        val result = mutableListOf<Pair<String, File>>()
        val filesDir = context.filesDir
        filesDir.walkTopDown()
            .filter { it.isFile }
            .filter { file ->
                val rel = file.relativeTo(filesDir).invariantSeparatorsPath
                !rel.startsWith("updates/") &&
                    !rel.startsWith("logs/") &&
                    (rel.endsWith(".db") || rel.contains(".db-") || rel.startsWith("accounts/") || rel.contains("wa_"))
            }
            .forEach { file ->
                val rel = file.relativeTo(filesDir).invariantSeparatorsPath
                result += "files/$rel" to file
            }

        val dataRoot = filesDir.parentFile ?: filesDir
        val databasesDir = File(dataRoot, "databases")
        if (databasesDir.exists() && databasesDir.isDirectory) {
            databasesDir.listFiles()
                ?.filter { it.isFile && (it.name.endsWith(".db") || it.name.contains(".db-")) }
                ?.forEach { dbFile ->
                    result += "databases/${dbFile.name}" to dbFile
                }
        }

        val prefsDir = File(dataRoot, "shared_prefs")
        if (prefsDir.exists() && prefsDir.isDirectory) {
            prefsDir.listFiles()
                ?.filter { it.isFile && it.name.endsWith(".xml") }
                ?.filter {
                    it.name.startsWith("wupp_") ||
                        it.name.startsWith("wp_") ||
                        it.name.startsWith("external_link")
                }
                ?.forEach { prefFile ->
                    result += "shared_prefs/${prefFile.name}" to prefFile
                }
        }
        return result
    }

    internal fun isSafeArchiveEntry(entryName: String): Boolean {
        if (entryName.isBlank() || entryName.startsWith("/") || entryName.contains("..")) return false
        if (entryName == MANIFEST_ENTRY) return true
        return entryName.startsWith("files/") ||
            entryName.startsWith("databases/") ||
            entryName.startsWith("shared_prefs/")
    }

    private fun resolveSafeDestination(context: Context, dataRoot: File, relativePath: String): File? {
        return when {
            relativePath.startsWith("files/") -> {
                val sub = relativePath.removePrefix("files/")
                val target = File(context.filesDir, sub).canonicalFile
                if (target.path.startsWith(context.filesDir.canonicalPath)) target else null
            }
            relativePath.startsWith("databases/") -> {
                val dbRoot = File(dataRoot, "databases").canonicalFile
                val sub = relativePath.removePrefix("databases/")
                val target = File(dbRoot, sub).canonicalFile
                if (target.path.startsWith(dbRoot.path)) target else null
            }
            relativePath.startsWith("shared_prefs/") -> {
                val prefsRoot = File(dataRoot, "shared_prefs").canonicalFile
                val sub = relativePath.removePrefix("shared_prefs/")
                val target = File(prefsRoot, sub).canonicalFile
                if (target.path.startsWith(prefsRoot.path)) target else null
            }
            else -> null
        }
    }

    internal fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}

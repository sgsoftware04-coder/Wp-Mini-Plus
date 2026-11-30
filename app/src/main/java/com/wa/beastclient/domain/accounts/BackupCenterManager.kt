package com.wa.beastclient.domain.accounts

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import androidx.core.content.FileProvider
import com.wa.beastclient.core.service.WpMaintenanceJobService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class BackupScheduleInterval(val storageKey: String, val label: String, val hours: Int) {
    OFF("off", "Kapalı", 0),
    DAILY("daily", "Günlük (24 saat)", 24),
    WEEKLY("weekly", "Haftalık (7 gün)", 168);

    companion object {
        fun fromKey(raw: String?): BackupScheduleInterval =
            entries.firstOrNull { it.storageKey.equals(raw, ignoreCase = true) } ?: OFF
    }
}

data class BackupHistoryEntry(
    val id: String = UUID.randomUUID().toString(),
    val fileName: String,
    val filePath: String,
    val createdAtMs: Long,
    val fileCount: Int,
    val sizeBytes: Long,
    val archiveSha256: String,
    val triggerType: String = "MANUAL"
)

/**
 * Full Backup Center orchestrator:
 * - Creates local verified ZIP snapshots in `filesDir/backups/`
 * - Tracks Backup History (`backup_history.json`) with SHA-256 verification
 * - Imports/exports via Android Storage Access Framework URIs
 * - Schedules periodic automatic snapshots via JobScheduler (`WpMaintenanceJobService`)
 */
object BackupCenterManager {
    private const val PREFS_NAME = "wupp_backup_center_prefs"
    private const val HISTORY_FILE = "backup_history.json"
    private const val KEY_SCHEDULE = "backup_schedule_interval"
    private const val KEY_LAST_BACKUP_MS = "last_backup_epoch_ms"
    private const val MAX_LOCAL_BACKUPS = 10

    private val lock = Any()
    private var prefs: SharedPreferences? = null

    private val _history = MutableStateFlow<List<BackupHistoryEntry>>(emptyList())
    val history: StateFlow<List<BackupHistoryEntry>> = _history.asStateFlow()

    private val _schedule = MutableStateFlow(BackupScheduleInterval.OFF)
    val schedule: StateFlow<BackupScheduleInterval> = _schedule.asStateFlow()

    private val _lastBackupMs = MutableStateFlow(0L)
    val lastBackupMs: StateFlow<Long> = _lastBackupMs.asStateFlow()

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        synchronized(lock) {
            if (initialized) return
            val appCtx = context.applicationContext
            val sp = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            _schedule.value = BackupScheduleInterval.fromKey(sp.getString(KEY_SCHEDULE, null))
            _lastBackupMs.value = sp.getLong(KEY_LAST_BACKUP_MS, 0L)
            _history.value = loadHistory(appCtx)
            initialized = true
        }
    }

    fun setSchedule(context: Context, interval: BackupScheduleInterval) {
        init(context)
        val appCtx = context.applicationContext
        synchronized(lock) {
            _schedule.value = interval
            prefs?.edit()?.putString(KEY_SCHEDULE, interval.storageKey)?.apply()
            if (interval == BackupScheduleInterval.OFF) {
                WpMaintenanceJobService.cancelBackup(appCtx)
            } else {
                WpMaintenanceJobService.scheduleBackup(appCtx, interval.hours)
            }
        }
    }

    fun backupsDir(context: Context): File =
        File(context.applicationContext.filesDir, "backups").apply { mkdirs() }

    suspend fun createLocalSnapshot(
        context: Context,
        triggerType: String = "MANUAL"
    ): Result<BackupHistoryEntry> = withContext(Dispatchers.IO) {
        runCatching {
            val appCtx = context.applicationContext
            init(appCtx)
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val outFile = File(backupsDir(appCtx), "wp_mini_plus_backup_$stamp.zip")
            val uri = Uri.fromFile(outFile)
            val summary = DataMigrationManager.exportBackupArchive(appCtx, uri)
            val sha = computeFileSha256(outFile)
            val entry = BackupHistoryEntry(
                fileName = outFile.name,
                filePath = outFile.absolutePath,
                createdAtMs = summary.exportedAtMs,
                fileCount = summary.fileCount,
                sizeBytes = outFile.length(),
                archiveSha256 = sha,
                triggerType = triggerType
            )
            recordEntry(appCtx, entry)
            entry
        }
    }

    suspend fun exportToExternalUri(
        context: Context,
        outputUri: Uri
    ): Result<BackupArchiveSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val appCtx = context.applicationContext
            init(appCtx)
            val summary = DataMigrationManager.exportBackupArchive(appCtx, outputUri)
            val entry = BackupHistoryEntry(
                fileName = "Harici Yedek (${SimpleDateFormat("dd.MM HH:mm", Locale.US).format(Date())})",
                filePath = outputUri.toString(),
                createdAtMs = summary.exportedAtMs,
                fileCount = summary.fileCount,
                sizeBytes = summary.totalBytes,
                archiveSha256 = "SAF-URI",
                triggerType = "EXPORT"
            )
            recordEntry(appCtx, entry)
            summary
        }
    }

    suspend fun restoreFromEntry(context: Context, entry: BackupHistoryEntry): MigrationImportResult =
        withContext(Dispatchers.IO) {
            val appCtx = context.applicationContext
            init(appCtx)
            val uri = if (entry.filePath.startsWith("content://")) {
                Uri.parse(entry.filePath)
            } else {
                val file = File(entry.filePath)
                if (!file.exists()) {
                    return@withContext MigrationImportResult(
                        success = false,
                        restoredFiles = 0,
                        message = "Yerel yedek dosyası bulunamadı."
                    )
                }
                Uri.fromFile(file)
            }
            DataMigrationManager.importBackupArchive(appCtx, uri)
        }

    suspend fun verifyEntry(context: Context, entry: BackupHistoryEntry): Result<BackupArchiveSummary> =
        withContext(Dispatchers.IO) {
            runCatching {
                val uri = if (entry.filePath.startsWith("content://")) {
                    Uri.parse(entry.filePath)
                } else {
                    Uri.fromFile(File(entry.filePath))
                }
                DataMigrationManager.inspectBackupArchive(context.applicationContext, uri)
            }
        }

    fun getShareUri(context: Context, entry: BackupHistoryEntry): Uri? {
        val file = File(entry.filePath)
        if (!file.exists() || !file.isFile) return null
        return runCatching {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        }.getOrNull()
    }

    fun deleteEntry(context: Context, entry: BackupHistoryEntry) {
        init(context)
        val appCtx = context.applicationContext
        synchronized(lock) {
            if (!entry.filePath.startsWith("content://")) {
                runCatching { File(entry.filePath).delete() }
            }
            val next = _history.value.filterNot { it.id == entry.id }
            _history.value = next
            saveHistory(appCtx, next)
        }
    }

    private fun recordEntry(context: Context, entry: BackupHistoryEntry) {
        synchronized(lock) {
            val combined = listOf(entry) + _history.value
            val trimmed = combined.take(MAX_LOCAL_BACKUPS)
            val dropped = combined.drop(MAX_LOCAL_BACKUPS)
            dropped.forEach { old ->
                if (!old.filePath.startsWith("content://")) {
                    runCatching { File(old.filePath).delete() }
                }
            }
            _history.value = trimmed
            _lastBackupMs.value = entry.createdAtMs
            prefs?.edit()?.putLong(KEY_LAST_BACKUP_MS, entry.createdAtMs)?.apply()
            saveHistory(context, trimmed)
        }
    }

    private fun loadHistory(context: Context): List<BackupHistoryEntry> {
        val file = File(backupsDir(context), HISTORY_FILE)
        if (!file.exists() || !file.isFile) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        BackupHistoryEntry(
                            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                            fileName = o.optString("fileName", "backup.zip"),
                            filePath = o.optString("filePath", ""),
                            createdAtMs = o.optLong("createdAtMs", 0L),
                            fileCount = o.optInt("fileCount", 0),
                            sizeBytes = o.optLong("sizeBytes", 0L),
                            archiveSha256 = o.optString("archiveSha256", ""),
                            triggerType = o.optString("triggerType", "MANUAL")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveHistory(context: Context, entries: List<BackupHistoryEntry>) {
        runCatching {
            val arr = JSONArray()
            entries.forEach { e ->
                arr.put(
                    JSONObject().apply {
                        put("id", e.id)
                        put("fileName", e.fileName)
                        put("filePath", e.filePath)
                        put("createdAtMs", e.createdAtMs)
                        put("fileCount", e.fileCount)
                        put("sizeBytes", e.sizeBytes)
                        put("archiveSha256", e.archiveSha256)
                        put("triggerType", e.triggerType)
                    }
                )
            }
            File(backupsDir(context), HISTORY_FILE).writeText(arr.toString())
        }
    }

    private fun computeFileSha256(file: File): String {
        if (!file.exists()) return ""
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}

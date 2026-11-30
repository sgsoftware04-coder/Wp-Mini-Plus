package com.wa.beastclient.domain.storage

import android.content.Context
import android.content.SharedPreferences
import coil.Coil
import com.wa.beastclient.core.logging.AppLogManager
import com.wa.beastclient.core.service.WaRealtimeService
import com.wa.beastclient.core.service.WpMaintenanceJobService
import com.wa.beastclient.domain.accounts.AccountManager
import com.wa.beastclient.domain.appearance.HomeAppearanceManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

data class DetailedStorageBreakdown(
    val roomDbBytes: Long = 0L,
    val rustDbBytes: Long = 0L,
    val mediaPhotosBytes: Long = 0L,
    val mediaVideosBytes: Long = 0L,
    val mediaAudioBytes: Long = 0L,
    val vaultSavedBytes: Long = 0L,
    val stickersBytes: Long = 0L,
    val backupsBytes: Long = 0L,
    val logsBytes: Long = 0L,
    val cacheBytes: Long = 0L,
    val freeDiskBytes: Long = 0L,
    val totalDiskBytes: Long = 0L
) {
    val totalAppBytes: Long
        get() = roomDbBytes + rustDbBytes + mediaPhotosBytes + mediaVideosBytes +
            mediaAudioBytes + vaultSavedBytes + stickersBytes + backupsBytes +
            logsBytes + cacheBytes
}

data class PerformanceConfig(
    val autoCachePurgeEnabled: Boolean = false,
    val autoCachePurgeIntervalHours: Int = 24,
    val maxCacheLimitMb: Int = 250,
    val imageDecodeQualityHigh: Boolean = true,
    val reducedMotionUi: Boolean = false,
    val lastMaintenanceRunMs: Long = 0L,
    val lastFreedBytes: Long = 0L
)

/**
 * Provides detailed on-device disk analytics, Coil/temp/log cleanup, and
 * OS JobScheduler periodic cache maintenance.
 */
object StoragePerformanceManager {
    private const val PREFS_NAME = "wupp_storage_perf_prefs"
    private const val KEY_AUTO_PURGE = "auto_cache_purge_enabled"
    private const val KEY_PURGE_HOURS = "auto_cache_purge_hours"
    private const val KEY_MAX_CACHE_MB = "max_cache_limit_mb"
    private const val KEY_IMAGE_HQ = "image_decode_quality_high"
    private const val KEY_LAST_RUN_MS = "last_maintenance_run_ms"
    private const val KEY_LAST_FREED_BYTES = "last_freed_bytes"

    private val lock = Any()
    private var prefs: SharedPreferences? = null

    private val _perfConfig = MutableStateFlow(PerformanceConfig())
    val perfConfig: StateFlow<PerformanceConfig> = _perfConfig.asStateFlow()

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        synchronized(lock) {
            if (initialized) return
            val appCtx = context.applicationContext
            val sp = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            HomeAppearanceManager.init(appCtx)
            _perfConfig.value = PerformanceConfig(
                autoCachePurgeEnabled = sp.getBoolean(KEY_AUTO_PURGE, false),
                autoCachePurgeIntervalHours = sp.getInt(KEY_PURGE_HOURS, 24).coerceIn(6, 168),
                maxCacheLimitMb = sp.getInt(KEY_MAX_CACHE_MB, 250).coerceIn(50, 2048),
                imageDecodeQualityHigh = sp.getBoolean(KEY_IMAGE_HQ, true),
                reducedMotionUi = HomeAppearanceManager.config.value.reducedMotion,
                lastMaintenanceRunMs = sp.getLong(KEY_LAST_RUN_MS, 0L),
                lastFreedBytes = sp.getLong(KEY_LAST_FREED_BYTES, 0L)
            )
            initialized = true
        }
    }

    fun updatePerfConfig(context: Context, transform: (PerformanceConfig) -> PerformanceConfig) {
        init(context)
        val appCtx = context.applicationContext
        synchronized(lock) {
            val next = transform(_perfConfig.value)
            _perfConfig.value = next
            prefs?.edit()
                ?.putBoolean(KEY_AUTO_PURGE, next.autoCachePurgeEnabled)
                ?.putInt(KEY_PURGE_HOURS, next.autoCachePurgeIntervalHours)
                ?.putInt(KEY_MAX_CACHE_MB, next.maxCacheLimitMb)
                ?.putBoolean(KEY_IMAGE_HQ, next.imageDecodeQualityHigh)
                ?.putLong(KEY_LAST_RUN_MS, next.lastMaintenanceRunMs)
                ?.putLong(KEY_LAST_FREED_BYTES, next.lastFreedBytes)
                ?.apply()
            HomeAppearanceManager.update { it.copy(reducedMotion = next.reducedMotionUi) }
            if (next.autoCachePurgeEnabled) {
                WpMaintenanceJobService.scheduleMaintenance(appCtx, next.autoCachePurgeIntervalHours)
            } else {
                WpMaintenanceJobService.cancelMaintenance(appCtx)
            }
        }
    }

    suspend fun computeDetailedBreakdown(context: Context): DetailedStorageBreakdown =
        withContext(Dispatchers.IO) {
            val appCtx = context.applicationContext
            AccountManager.init(appCtx)
            val uiDb = AccountManager.roomDatabaseFile(appCtx)
            val dataRoot = AccountManager.dataDir(appCtx)
            val rustDb = File(dataRoot, "wa_rust.db")

            val roomDbBytes = sumExistingFiles(
                uiDb,
                File("${uiDb.absolutePath}-wal"),
                File("${uiDb.absolutePath}-shm")
            )
            val rustDbBytes = sumExistingFiles(
                rustDb,
                File("${rustDb.absolutePath}-wal"),
                File("${rustDb.absolutePath}-shm")
            )

            var photos = 0L
            var videos = 0L
            var audio = 0L
            val mediaDirs = listOf(
                File(dataRoot, "media"),
                File(dataRoot, "wa_vault")
            )
            mediaDirs.filter { it.exists() }.forEach { root ->
                root.walkTopDown().filter { it.isFile }.forEach { f ->
                    when (f.extension.lowercase()) {
                        "jpg", "jpeg", "png", "webp", "gif", "heic" -> photos += f.length()
                        "mp4", "mkv", "mov", "webm", "3gp" -> videos += f.length()
                        "ogg", "opus", "mp3", "m4a", "wav", "aac" -> audio += f.length()
                        else -> photos += f.length()
                    }
                }
            }

            val vaultSavedBytes = folderByteSize(File(dataRoot, "vault"))
            val stickersBytes = folderByteSize(File(dataRoot, "stickers"))
            val backupsBytes = folderByteSize(File(appCtx.filesDir, "backups"))
            val logsBytes = folderByteSize(File(appCtx.filesDir, "logs"))
            val cacheBytes = folderByteSize(appCtx.cacheDir) + folderByteSize(appCtx.codeCacheDir)

            val filesRoot = appCtx.filesDir
            DetailedStorageBreakdown(
                roomDbBytes = roomDbBytes,
                rustDbBytes = rustDbBytes,
                mediaPhotosBytes = photos,
                mediaVideosBytes = videos,
                mediaAudioBytes = audio,
                vaultSavedBytes = vaultSavedBytes,
                stickersBytes = stickersBytes,
                backupsBytes = backupsBytes,
                logsBytes = logsBytes,
                cacheBytes = cacheBytes,
                freeDiskBytes = runCatching { filesRoot.usableSpace }.getOrDefault(0L),
                totalDiskBytes = runCatching { filesRoot.totalSpace }.getOrDefault(0L)
            )
        }

    suspend fun runCacheAndMemoryClean(context: Context): Long = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        init(appCtx)
        var freed = WaRealtimeService.clearSafeTempCache(appCtx)
        appCtx.codeCacheDir?.let { cc ->
            freed += folderByteSize(cc)
            cc.listFiles()?.forEach { child ->
                runCatching { if (child.isDirectory) child.deleteRecursively() else child.delete() }
            }
        }
        withContext(Dispatchers.Main) {
            runCatching {
                val loader = Coil.imageLoader(appCtx)
                loader.memoryCache?.clear()
                loader.diskCache?.clear()
            }
        }
        updatePerfConfig(appCtx) {
            it.copy(
                lastMaintenanceRunMs = System.currentTimeMillis(),
                lastFreedBytes = freed
            )
        }
        freed
    }

    suspend fun clearLogsOnly(context: Context): Long = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val logDir = File(appCtx.filesDir, "logs")
        val before = folderByteSize(logDir)
        AppLogManager.clearLogs(appCtx)
        before
    }

    fun getMemoryTelemetry(): Pair<Long, Long> {
        val rt = Runtime.getRuntime()
        val used = (rt.totalMemory() - rt.freeMemory()).coerceAtLeast(0L)
        val max = rt.maxMemory().coerceAtLeast(1L)
        return used to max
    }

    private fun sumExistingFiles(vararg files: File): Long =
        files.sumOf { if (it.exists() && it.isFile) it.length() else 0L }

    private fun folderByteSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        var total = 0L
        dir.walkTopDown().forEach { f ->
            if (f.isFile) total += f.length()
        }
        return total
    }
}

package com.wa.beastclient.core.update

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.wa.beastclient.BuildConfig
import com.wa.beastclient.MainActivity
import com.wa.beastclient.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import kotlin.coroutines.coroutineContext

data class WpReleaseAsset(
    val name: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val sha256Digest: String? = null
)

data class WpReleaseInfo(
    val tagName: String,
    val versionName: String,
    val title: String,
    val changelog: String,
    val htmlUrl: String,
    val publishedAt: String,
    val isPreRelease: Boolean,
    val selectedApk: WpReleaseAsset?,
    val checksumAssetUrl: String?,
    val allApkAssets: List<WpReleaseAsset>
)

enum class SignatureCheckStatus {
    MATCHED,
    MISMATCHED,
    UNAVAILABLE
}

data class ApkVerificationReport(
    val apkPath: String,
    val actualSha256: String,
    val expectedSha256: String?,
    val sha256Verified: Boolean,
    val installedCertSha256: String?,
    val archiveCertSha256: String?,
    val signatureStatus: SignatureCheckStatus,
    val packageName: String?,
    val versionName: String?
) {
    val isSafeToDeliver: Boolean
        get() = sha256Verified && signatureStatus != SignatureCheckStatus.MISMATCHED
}

sealed interface WpUpdateUiState {
    data object Idle : WpUpdateUiState
    data class Checking(val manual: Boolean) : WpUpdateUiState
    data class UpToDate(val currentVersion: String, val checkedAtMs: Long) : WpUpdateUiState
    data class UpdateAvailable(val release: WpReleaseInfo) : WpUpdateUiState
    data class Downloading(
        val release: WpReleaseInfo,
        val progressPercent: Int,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : WpUpdateUiState
    data class Verifying(val release: WpReleaseInfo) : WpUpdateUiState
    data class ReadyToInstall(
        val release: WpReleaseInfo,
        val verification: ApkVerificationReport
    ) : WpUpdateUiState
    data class Error(
        val message: String,
        val manual: Boolean,
        val release: WpReleaseInfo? = null
    ) : WpUpdateUiState
}

interface UpdateNetworkTransport {
    suspend fun getText(httpsUrl: String): String
    suspend fun downloadFile(
        httpsUrl: String,
        destinationFile: File,
        expectedSizeBytes: Long,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    )
}

interface ApkSecurityVerifier {
    fun getInstalledSigningCertSha256(context: Context): String?
    fun inspectAndVerifyApk(
        context: Context,
        apkFile: File,
        expectedSha256: String?
    ): ApkVerificationReport
}

object DefaultHttpsUpdateTransport : UpdateNetworkTransport {
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 25_000

    override suspend fun getText(httpsUrl: String): String = withContext(Dispatchers.IO) {
        WpUpdateManager.requireHttpsUrl(httpsUrl)
        val conn = (URL(httpsUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            setRequestProperty("User-Agent", "WP-Mini-Plus/${BuildConfig.VERSION_NAME} (Android)")
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException("GitHub API HTTP $code")
            }
            body
        } finally {
            conn.disconnect()
        }
    }

    override suspend fun downloadFile(
        httpsUrl: String,
        destinationFile: File,
        expectedSizeBytes: Long,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ) = withContext(Dispatchers.IO) {
        WpUpdateManager.requireHttpsUrl(httpsUrl)
        destinationFile.parentFile?.mkdirs()
        val tempFile = File(destinationFile.parentFile, "${destinationFile.name}.part")
        if (tempFile.exists()) tempFile.delete()

        val conn = (URL(httpsUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/octet-stream")
            setRequestProperty("User-Agent", "WP-Mini-Plus/${BuildConfig.VERSION_NAME} (Android)")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("APK indirme hatası: HTTP $code")
            }
            val total = conn.contentLengthLong.takeIf { it > 0L } ?: expectedSizeBytes
            var downloaded = 0L
            val buf = ByteArray(16 * 1024)
            conn.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    while (true) {
                        if (!coroutineContext.isActive) {
                            throw CancellationException("İndirme iptal edildi.")
                        }
                        val read = input.read(buf)
                        if (read < 0) break
                        if (read > 0) {
                            output.write(buf, 0, read)
                            downloaded += read
                            onProgress(downloaded, total)
                        }
                    }
                    output.flush()
                }
            }
            if (destinationFile.exists()) destinationFile.delete()
            if (!tempFile.renameTo(destinationFile)) {
                tempFile.copyTo(destinationFile, overwrite = true)
                tempFile.delete()
            }
        } catch (t: Throwable) {
            tempFile.delete()
            throw t
        } finally {
            conn.disconnect()
        }
    }
}

object AndroidApkSecurityVerifier : ApkSecurityVerifier {
    override fun getInstalledSigningCertSha256(context: Context): String? {
        return runCatching {
            val pm = context.packageManager
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                @Suppress("DEPRECATION")
                PackageManager.GET_SIGNATURES
            }
            val pkgInfo = pm.getPackageInfo(context.packageName, flags)
            extractPrimarySignerSha256(pkgInfo)
        }.getOrNull()
    }

    override fun inspectAndVerifyApk(
        context: Context,
        apkFile: File,
        expectedSha256: String?
    ): ApkVerificationReport {
        val actualSha = WpUpdateManager.computeFileSha256(apkFile)
        val cleanExpected = expectedSha256?.trim()?.lowercase(Locale.ROOT)?.removePrefix("sha256:")
        val shaOk = cleanExpected != null && cleanExpected.length == 64 && actualSha.equals(cleanExpected, ignoreCase = true)

        val installedCert = getInstalledSigningCertSha256(context)
        val archiveInfo = runCatching {
            val pm = context.packageManager
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                @Suppress("DEPRECATION")
                PackageManager.GET_SIGNATURES
            }
            pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
        }.getOrNull()

        val archiveCert = archiveInfo?.let { extractPrimarySignerSha256(it) }
        val sigStatus = when {
            installedCert == null || archiveCert == null -> SignatureCheckStatus.UNAVAILABLE
            installedCert.equals(archiveCert, ignoreCase = true) -> SignatureCheckStatus.MATCHED
            else -> SignatureCheckStatus.MISMATCHED
        }

        return ApkVerificationReport(
            apkPath = apkFile.absolutePath,
            actualSha256 = actualSha,
            expectedSha256 = cleanExpected,
            sha256Verified = shaOk,
            installedCertSha256 = installedCert,
            archiveCertSha256 = archiveCert,
            signatureStatus = sigStatus,
            packageName = archiveInfo?.packageName,
            versionName = archiveInfo?.versionName
        )
    }

    private fun extractPrimarySignerSha256(pkgInfo: PackageInfo): String? {
        val rawBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = pkgInfo.signingInfo
            val signers = if (signingInfo?.hasMultipleSigners() == true) {
                signingInfo.apkContentsSigners
            } else {
                signingInfo?.signingCertificateHistory
            }
            signers?.firstOrNull()?.toByteArray()
        } else {
            @Suppress("DEPRECATION")
            pkgInfo.signatures?.firstOrNull()?.toByteArray()
        }
        if (rawBytes == null || rawBytes.isEmpty()) return null
        val digest = MessageDigest.getInstance("SHA-256").digest(rawBytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}

object WpUpdateManager {
    const val TARGET_GITHUB_OWNER = "sgsoftware04-coder"
    const val TARGET_GITHUB_REPO = "Wp-Mini-Plus"
    const val REPO_SLUG = "$TARGET_GITHUB_OWNER/$TARGET_GITHUB_REPO"
    const val REPO_HTML_URL = "https://github.com/$REPO_SLUG"
    const val LATEST_RELEASE_API = "https://api.github.com/repos/$REPO_SLUG/releases/latest"
    const val RELEASES_HISTORY_API = "https://api.github.com/repos/$REPO_SLUG/releases?per_page=15"

    private const val PREFS_NAME = "wp_mini_plus_updater"
    private const val KEY_AUTO_CHECK = "auto_check_enabled"
    private const val KEY_INCLUDE_PRERELEASE = "include_prereleases"
    private const val KEY_LAST_CHECK_MS = "last_check_ms"
    private const val KEY_LAST_NOTIFIED_TAG = "last_notified_tag"
    private const val AUTO_CHECK_COOLDOWN_MS = 6 * 60 * 60 * 1000L

    const val UPDATE_CHANNEL_ID = "wp_updates_channel"
    private const val UPDATE_NOTIFICATION_ID = 4910

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var activeDownloadJob: Job? = null

    @Volatile
    var transport: UpdateNetworkTransport = DefaultHttpsUpdateTransport

    @Volatile
    var verifier: ApkSecurityVerifier = AndroidApkSecurityVerifier

    private val _state = MutableStateFlow<WpUpdateUiState>(WpUpdateUiState.Idle)
    val state: StateFlow<WpUpdateUiState> = _state.asStateFlow()

    private val _releaseHistory = MutableStateFlow<List<WpReleaseInfo>>(emptyList())
    val releaseHistory: StateFlow<List<WpReleaseInfo>> = _releaseHistory.asStateFlow()

    private val _autoCheckEnabled = MutableStateFlow(true)
    val autoCheckEnabled: StateFlow<Boolean> = _autoCheckEnabled.asStateFlow()

    private val _includePreReleases = MutableStateFlow(false)
    val includePreReleases: StateFlow<Boolean> = _includePreReleases.asStateFlow()

    private val _lastCheckedMs = MutableStateFlow(0L)
    val lastCheckedMs: StateFlow<Long> = _lastCheckedMs.asStateFlow()

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _autoCheckEnabled.value = prefs.getBoolean(KEY_AUTO_CHECK, true)
        _includePreReleases.value = prefs.getBoolean(KEY_INCLUDE_PRERELEASE, false)
        _lastCheckedMs.value = prefs.getLong(KEY_LAST_CHECK_MS, 0L)
        initialized = true
    }

    fun setAutoCheckEnabled(context: Context, enabled: Boolean) {
        init(context)
        _autoCheckEnabled.value = enabled
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_AUTO_CHECK, enabled).apply()
    }

    fun setIncludePreReleases(context: Context, include: Boolean) {
        init(context)
        _includePreReleases.value = include
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_INCLUDE_PRERELEASE, include).apply()
    }

    fun maybeAutoCheckOnLaunch(context: Context) {
        init(context)
        if (!_autoCheckEnabled.value) return
        val now = System.currentTimeMillis()
        if (now - _lastCheckedMs.value < AUTO_CHECK_COOLDOWN_MS) return
        scope.launch {
            checkForUpdates(context.applicationContext, manual = false)
        }
    }

    suspend fun checkForUpdates(
        context: Context,
        manual: Boolean = true,
        supportedAbis: List<String> = Build.SUPPORTED_ABIS.toList()
    ) {
        val appCtx = context.applicationContext
        init(appCtx)
        if (_state.value is WpUpdateUiState.Checking || _state.value is WpUpdateUiState.Downloading) {
            return
        }
        _state.value = WpUpdateUiState.Checking(manual = manual)

        try {
            val historyRaw = transport.getText(RELEASES_HISTORY_API)
            val parsedHistory = parseReleasesArrayJson(historyRaw, supportedAbis)
            _releaseHistory.value = parsedHistory

            val latestCandidate = if (_includePreReleases.value) {
                parsedHistory.firstOrNull()
            } else {
                val latestStable = runCatching {
                    val latestRaw = transport.getText(LATEST_RELEASE_API)
                    parseSingleReleaseJson(JSONObject(latestRaw), supportedAbis)
                }.getOrNull()
                latestStable ?: parsedHistory.firstOrNull { !it.isPreRelease }
            }

            val now = System.currentTimeMillis()
            _lastCheckedMs.value = now
            appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putLong(KEY_LAST_CHECK_MS, now).apply()

            if (latestCandidate == null) {
                _state.value = WpUpdateUiState.UpToDate(BuildConfig.VERSION_NAME, now)
                return
            }

            if (compareSemanticVersions(latestCandidate.versionName, BuildConfig.VERSION_NAME) > 0) {
                _state.value = WpUpdateUiState.UpdateAvailable(latestCandidate)
                if (!manual) {
                    maybeNotifyNewRelease(appCtx, latestCandidate)
                }
            } else {
                _state.value = WpUpdateUiState.UpToDate(BuildConfig.VERSION_NAME, now)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            val msg = t.message?.takeIf { it.isNotBlank() } ?: "Sürüm kontrolü başarısız."
            _state.value = WpUpdateUiState.Error(
                message = if (manual) msg else "Otomatik güncelleme kontrolü başarısız: $msg",
                manual = manual
            )
        }
    }

    fun startDownloadAndVerify(context: Context, release: WpReleaseInfo) {
        val appCtx = context.applicationContext
        val apkAsset = release.selectedApk
        if (apkAsset == null) {
            _state.value = WpUpdateUiState.Error(
                message = "Bu sürümde cihaz mimarinize uygun APK dosyası bulunamadı.",
                manual = true,
                release = release
            )
            return
        }
        activeDownloadJob?.cancel()
        activeDownloadJob = scope.launch {
            downloadAndVerifyInternal(appCtx, release, apkAsset)
        }
    }

    fun cancelDownload() {
        activeDownloadJob?.cancel()
        activeDownloadJob = null
        val current = _state.value
        if (current is WpUpdateUiState.Downloading) {
            _state.value = WpUpdateUiState.UpdateAvailable(current.release)
        }
    }

    internal suspend fun downloadAndVerifyInternal(
        context: Context,
        release: WpReleaseInfo,
        apkAsset: WpReleaseAsset
    ) {
        val updatesDir = File(context.filesDir, "updates").apply { mkdirs() }
        val safeName = apkAsset.name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val destFile = File(updatesDir, safeName)

        try {
            _state.value = WpUpdateUiState.Downloading(
                release = release,
                progressPercent = 0,
                downloadedBytes = 0L,
                totalBytes = apkAsset.sizeBytes
            )

            transport.downloadFile(
                httpsUrl = apkAsset.downloadUrl,
                destinationFile = destFile,
                expectedSizeBytes = apkAsset.sizeBytes
            ) { downloaded, total ->
                val pct = if (total > 0L) ((downloaded * 100L) / total).toInt().coerceIn(0, 100) else 0
                _state.value = WpUpdateUiState.Downloading(
                    release = release,
                    progressPercent = pct,
                    downloadedBytes = downloaded,
                    totalBytes = total
                )
            }

            _state.value = WpUpdateUiState.Verifying(release)

            val expectedSha = resolveExpectedSha256(release, apkAsset)
            val report = withContext(Dispatchers.IO) {
                verifier.inspectAndVerifyApk(context, destFile, expectedSha)
            }

            if (!report.sha256Verified) {
                destFile.delete()
                _state.value = WpUpdateUiState.Error(
                    message = if (expectedSha == null) {
                        "SHA-256 doğrulama özeti (SHA256SUMS.txt / digest) bulunamadı; güvenlik nedeniyle dosya silindi."
                    } else {
                        "SHA-256 doğrulaması başarısız! İndirilen dosya bozuk veya değiştirilmiş olabilir."
                    },
                    manual = true,
                    release = release
                )
                return
            }

            if (report.signatureStatus == SignatureCheckStatus.MISMATCHED) {
                destFile.delete()
                _state.value = WpUpdateUiState.Error(
                    message = "APK imza sertifikası yüklü uygulama imzasıyla eşleşmiyor. Güvenlik nedeniyle kurulum engellendi.",
                    manual = true,
                    release = release
                )
                return
            }

            _state.value = WpUpdateUiState.ReadyToInstall(release = release, verification = report)
        } catch (ce: CancellationException) {
            destFile.delete()
            _state.value = WpUpdateUiState.UpdateAvailable(release)
            throw ce
        } catch (t: Throwable) {
            destFile.delete()
            _state.value = WpUpdateUiState.Error(
                message = t.message?.takeIf { it.isNotBlank() } ?: "APK indirme/doğrulama hatası.",
                manual = true,
                release = release
            )
        }
    }

    private suspend fun resolveExpectedSha256(
        release: WpReleaseInfo,
        apkAsset: WpReleaseAsset
    ): String? {
        apkAsset.sha256Digest?.trim()?.takeIf { it.isNotBlank() }?.let { raw ->
            val cleaned = raw.removePrefix("sha256:").lowercase(Locale.ROOT)
            if (cleaned.length == 64) return cleaned
        }
        val sumsUrl = release.checksumAssetUrl ?: return null
        val sumsText = runCatching { transport.getText(sumsUrl) }.getOrNull() ?: return null
        return parseSha256Sums(sumsText)[apkAsset.name]
    }

    suspend fun exportVerifiedApkToUri(
        context: Context,
        apkPath: String,
        targetUri: Uri
    ): Boolean = withContext(Dispatchers.IO) {
        val src = File(apkPath)
        if (!src.exists() || !src.isFile) return@withContext false
        runCatching {
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                FileInputStream(src).use { input ->
                    input.copyTo(out)
                }
                out.flush()
            } ?: return@withContext false
            true
        }.getOrDefault(false)
    }

    private fun maybeNotifyNewRelease(context: Context, release: WpReleaseInfo) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_LAST_NOTIFIED_TAG, null) == release.tagName) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                UPDATE_CHANNEL_ID,
                "WP Mini Plus Güncellemeleri",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "GitHub Releases üzerinden yeni WP Mini Plus sürümlerini bildirir"
            }
            nm.createNotificationChannel(channel)
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = Uri.parse("wpminiplus://updates")
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            UPDATE_NOTIFICATION_ID,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, UPDATE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_wupp)
            .setContentTitle("Yeni WP Mini Plus Güncellemesi: v${release.versionName}")
            .setContentText("Sürüm notlarını incelemek ve SHA-256 doğrulamalı APK indirmek için dokunun.")
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()

        nm.notify(UPDATE_NOTIFICATION_ID, notif)
        prefs.edit().putString(KEY_LAST_NOTIFIED_TAG, release.tagName).apply()
    }

    fun requireHttpsUrl(url: String): String {
        val trimmed = url.trim()
        require(trimmed.startsWith("https://", ignoreCase = true)) {
            "Güvenlik politikası: Yalnızca HTTPS bağlantılarına izin verilir."
        }
        return trimmed
    }

    fun computeFileSha256(file: File): String {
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

    fun parseSha256Sums(raw: String): Map<String, String> {
        val out = linkedMapOf<String, String>()
        raw.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) return@forEach
            val match = Regex("""^([a-fA-F0-9]{64})\s+\*?(.+)$""").find(trimmed) ?: return@forEach
            val hash = match.groupValues[1].lowercase(Locale.ROOT)
            val fileName = match.groupValues[2].trim().substringAfterLast('/')
            if (fileName.isNotEmpty()) {
                out[fileName] = hash
            }
        }
        return out
    }

    fun parseReleasesArrayJson(
        rawJson: String,
        supportedAbis: List<String> = Build.SUPPORTED_ABIS.toList()
    ): List<WpReleaseInfo> {
        val arr = JSONArray(rawJson)
        val out = ArrayList<WpReleaseInfo>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            if (obj.optBoolean("draft", false)) continue
            out += parseSingleReleaseJson(obj, supportedAbis)
        }
        return out
    }

    fun parseSingleReleaseJson(
        obj: JSONObject,
        supportedAbis: List<String> = Build.SUPPORTED_ABIS.toList()
    ): WpReleaseInfo {
        val tagName = obj.optString("tag_name").trim()
        val versionName = tagName.removePrefix("v").removePrefix("V").trim()
        val title = obj.optString("name").ifBlank { tagName }
        val body = obj.optString("body").ifBlank { "Bu sürüm için sürüm notu eklenmemiş." }
        val htmlUrl = obj.optString("html_url").ifBlank { "$REPO_HTML_URL/releases" }
        val publishedAt = obj.optString("published_at")
        val isPreRelease = obj.optBoolean("prerelease", false)

        val assetsArr = obj.optJSONArray("assets") ?: JSONArray()
        val apks = mutableListOf<WpReleaseAsset>()
        var checksumUrl: String? = null

        for (i in 0 until assetsArr.length()) {
            val assetObj = assetsArr.optJSONObject(i) ?: continue
            val name = assetObj.optString("name").trim()
            val url = assetObj.optString("browser_download_url").trim()
            if (!url.startsWith("https://", ignoreCase = true)) continue
            val size = assetObj.optLong("size", 0L)
            val digest = assetObj.optString("digest").takeIf { it.isNotBlank() }

            if (name.equals("SHA256SUMS.txt", ignoreCase = true) ||
                name.endsWith(".sha256", ignoreCase = true)
            ) {
                if (checksumUrl == null || name.equals("SHA256SUMS.txt", ignoreCase = true)) {
                    checksumUrl = url
                }
            } else if (name.endsWith(".apk", ignoreCase = true)) {
                apks += WpReleaseAsset(
                    name = name,
                    downloadUrl = url,
                    sizeBytes = size,
                    sha256Digest = digest
                )
            }
        }

        val preferredApk = selectBestApkAsset(apks, supportedAbis)
        return WpReleaseInfo(
            tagName = tagName,
            versionName = versionName,
            title = title,
            changelog = body,
            htmlUrl = htmlUrl,
            publishedAt = publishedAt,
            isPreRelease = isPreRelease,
            selectedApk = preferredApk,
            checksumAssetUrl = checksumUrl,
            allApkAssets = apks
        )
    }

    fun selectBestApkAsset(
        assets: List<WpReleaseAsset>,
        supportedAbis: List<String>
    ): WpReleaseAsset? {
        if (assets.isEmpty()) return null
        val releaseOnly = assets.filterNot { it.name.contains("debug", ignoreCase = true) }
        val pool = releaseOnly.ifEmpty { assets }
        for (abi in supportedAbis) {
            pool.firstOrNull { it.name.contains(abi, ignoreCase = true) }?.let { return it }
        }
        pool.firstOrNull { it.name.contains("universal", ignoreCase = true) }?.let { return it }
        return pool.firstOrNull()
    }

    fun compareSemanticVersions(remote: String, current: String): Int {
        fun parseParts(v: String): Pair<List<Int>, String> {
            val cleaned = v.trim().removePrefix("v").removePrefix("V")
            val core = cleaned.substringBefore("-")
            val pre = cleaned.substringAfter("-", "")
            val nums = core.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
            return nums to pre.lowercase(Locale.ROOT)
        }
        val (rNums, rPre) = parseParts(remote)
        val (cNums, cPre) = parseParts(current)
        val maxLen = maxOf(rNums.size, cNums.size)
        for (i in 0 until maxLen) {
            val rv = rNums.getOrElse(i) { 0 }
            val cv = cNums.getOrElse(i) { 0 }
            if (rv != cv) return rv.compareTo(cv)
        }
        return when {
            rPre.isEmpty() && cPre.isNotEmpty() -> 1
            rPre.isNotEmpty() && cPre.isEmpty() -> -1
            else -> rPre.compareTo(cPre)
        }
    }

    fun resetForTesting() {
        activeDownloadJob?.cancel()
        activeDownloadJob = null
        initialized = false
        transport = DefaultHttpsUpdateTransport
        verifier = AndroidApkSecurityVerifier
        _state.value = WpUpdateUiState.Idle
        _releaseHistory.value = emptyList()
        _autoCheckEnabled.value = true
        _includePreReleases.value = false
        _lastCheckedMs.value = 0L
    }
}

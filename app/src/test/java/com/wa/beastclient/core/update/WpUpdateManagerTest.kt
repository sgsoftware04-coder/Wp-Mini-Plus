package com.wa.beastclient.core.update

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.wa.beastclient.BuildConfig
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WpUpdateManagerTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        WpUpdateManager.resetForTesting()
    }

    @After
    fun tearDown() {
        WpUpdateManager.resetForTesting()
    }

    @Test
    fun `repository endpoints strictly target sgsoftware04-coder Wp-Mini-Plus over HTTPS`() {
        assertEquals("sgsoftware04-coder/Wp-Mini-Plus", BuildConfig.GITHUB_REPO)
        assertEquals(
            "https://api.github.com/repos/sgsoftware04-coder/Wp-Mini-Plus/releases/latest",
            WpUpdateManager.LATEST_RELEASE_API
        )
        assertEquals(
            "https://api.github.com/repos/sgsoftware04-coder/Wp-Mini-Plus/releases?per_page=15",
            WpUpdateManager.RELEASES_HISTORY_API
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun `requireHttpsUrl rejects cleartext http urls`() {
        WpUpdateManager.requireHttpsUrl("http://github.com/sgsoftware04-coder/Wp-Mini-Plus/releases")
    }

    @Test
    fun `semantic version comparison orders stable and prerelease builds accurately`() {
        assertTrue(WpUpdateManager.compareSemanticVersions("0.3.12", "0.3.11") > 0)
        assertTrue(WpUpdateManager.compareSemanticVersions("v0.4.0", "0.3.11") > 0)
        assertTrue(WpUpdateManager.compareSemanticVersions("0.3.11", "0.3.11-rc.1") > 0)
        assertEquals(0, WpUpdateManager.compareSemanticVersions("v0.3.11", "0.3.11"))
        assertTrue(WpUpdateManager.compareSemanticVersions("0.3.10", "0.3.11") < 0)
    }

    @Test
    fun `parseSingleReleaseJson filters non-https assets and selects matching ABI APK`() {
        val raw = """
            {
              "tag_name": "v0.4.0",
              "name": "WP Mini Plus 0.4.0",
              "body": "## Yenilikler\n- Güvenlik güncellemesi",
              "html_url": "https://github.com/sgsoftware04-coder/Wp-Mini-Plus/releases/tag/v0.4.0",
              "published_at": "2026-12-01T12:00:00Z",
              "prerelease": false,
              "assets": [
                {
                  "name": "WP-Mini-Plus-v0.4.0-armeabi-v7a-release.apk",
                  "browser_download_url": "https://github.com/sgsoftware04-coder/Wp-Mini-Plus/releases/download/v0.4.0/arm32.apk",
                  "size": 1024
                },
                {
                  "name": "WP-Mini-Plus-v0.4.0-arm64-v8a-release.apk",
                  "browser_download_url": "https://github.com/sgsoftware04-coder/Wp-Mini-Plus/releases/download/v0.4.0/arm64.apk",
                  "size": 2048,
                  "digest": "sha256:0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
                },
                {
                  "name": "insecure-release.apk",
                  "browser_download_url": "http://example.com/bad.apk",
                  "size": 999
                },
                {
                  "name": "SHA256SUMS.txt",
                  "browser_download_url": "https://github.com/sgsoftware04-coder/Wp-Mini-Plus/releases/download/v0.4.0/SHA256SUMS.txt",
                  "size": 128
                }
              ]
            }
        """.trimIndent()

        val parsed = WpUpdateManager.parseSingleReleaseJson(
            org.json.JSONObject(raw),
            supportedAbis = listOf("arm64-v8a", "armeabi-v7a")
        )
        assertEquals("0.4.0", parsed.versionName)
        assertEquals("WP-Mini-Plus-v0.4.0-arm64-v8a-release.apk", parsed.selectedApk?.name)
        assertEquals(2, parsed.allApkAssets.size) // insecure http asset dropped
        assertNotNull(parsed.checksumAssetUrl)
    }

    @Test
    fun `checkForUpdates detects newer release and downloadAndVerify validates SHA256 and signature`() = runTest {
        val fakeApkBytes = "FAKE_SIGNED_APK_PAYLOAD_WP_MINI_PLUS".toByteArray()
        val expectedSha = MessageDigest.getInstance("SHA-256").digest(fakeApkBytes)
            .joinToString("") { "%02x".format(it) }

        val releasesArrayJson = """
            [
              {
                "tag_name": "v0.9.0",
                "name": "WP Mini Plus v0.9.0",
                "body": "Test release notes",
                "html_url": "https://github.com/sgsoftware04-coder/Wp-Mini-Plus/releases/tag/v0.9.0",
                "published_at": "2026-12-01T10:00:00Z",
                "prerelease": false,
                "assets": [
                  {
                    "name": "WP-Mini-Plus-v0.9.0-arm64-v8a-release.apk",
                    "browser_download_url": "https://github.com/sgsoftware04-coder/Wp-Mini-Plus/releases/download/v0.9.0/WP-Mini-Plus-v0.9.0-arm64-v8a-release.apk",
                    "size": ${fakeApkBytes.size}
                  },
                  {
                    "name": "SHA256SUMS.txt",
                    "browser_download_url": "https://github.com/sgsoftware04-coder/Wp-Mini-Plus/releases/download/v0.9.0/SHA256SUMS.txt",
                    "size": 120
                  }
                ]
              }
            ]
        """.trimIndent()

        val latestObjJson = org.json.JSONArray(releasesArrayJson).getJSONObject(0).toString()

        WpUpdateManager.transport = object : UpdateNetworkTransport {
            override suspend fun getText(httpsUrl: String): String {
                return when {
                    httpsUrl.contains("/releases/latest") -> latestObjJson
                    httpsUrl.contains("SHA256SUMS.txt") -> "$expectedSha  WP-Mini-Plus-v0.9.0-arm64-v8a-release.apk\n"
                    else -> releasesArrayJson
                }
            }

            override suspend fun downloadFile(
                httpsUrl: String,
                destinationFile: File,
                expectedSizeBytes: Long,
                onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
            ) {
                destinationFile.writeBytes(fakeApkBytes)
                onProgress(fakeApkBytes.size.toLong(), fakeApkBytes.size.toLong())
            }
        }

        WpUpdateManager.verifier = object : ApkSecurityVerifier {
            override fun getInstalledSigningCertSha256(context: Context): String = "cert_abc"
            override fun inspectAndVerifyApk(
                context: Context,
                apkFile: File,
                expectedSha256: String?
            ): ApkVerificationReport {
                val actual = WpUpdateManager.computeFileSha256(apkFile)
                return ApkVerificationReport(
                    apkPath = apkFile.absolutePath,
                    actualSha256 = actual,
                    expectedSha256 = expectedSha256,
                    sha256Verified = actual == expectedSha256,
                    installedCertSha256 = "cert_abc",
                    archiveCertSha256 = "cert_abc",
                    signatureStatus = SignatureCheckStatus.MATCHED,
                    packageName = BuildConfig.APPLICATION_ID,
                    versionName = "0.9.0"
                )
            }
        }

        WpUpdateManager.checkForUpdates(context, manual = true, supportedAbis = listOf("arm64-v8a"))
        val available = WpUpdateManager.state.value as WpUpdateUiState.UpdateAvailable
        assertEquals("0.9.0", available.release.versionName)

        WpUpdateManager.downloadAndVerifyInternal(context, available.release, available.release.selectedApk!!)
        val ready = WpUpdateManager.state.value as WpUpdateUiState.ReadyToInstall
        assertTrue(ready.verification.sha256Verified)
        assertEquals(SignatureCheckStatus.MATCHED, ready.verification.signatureStatus)
        assertTrue(File(ready.verification.apkPath).exists())
    }

    @Test
    fun `downloadAndVerify rejects and deletes APK on SHA256 or signature mismatch`() = runTest {
        val release = WpReleaseInfo(
            tagName = "v0.9.1",
            versionName = "0.9.1",
            title = "v0.9.1",
            changelog = "notes",
            htmlUrl = "https://github.com/sgsoftware04-coder/Wp-Mini-Plus/releases/tag/v0.9.1",
            publishedAt = "",
            isPreRelease = false,
            selectedApk = WpReleaseAsset(
                name = "tampered.apk",
                downloadUrl = "https://github.com/sgsoftware04-coder/Wp-Mini-Plus/releases/download/v0.9.1/tampered.apk",
                sizeBytes = 10,
                sha256Digest = "sha256:${"a".repeat(64)}"
            ),
            checksumAssetUrl = null,
            allApkAssets = emptyList()
        )

        WpUpdateManager.transport = object : UpdateNetworkTransport {
            override suspend fun getText(httpsUrl: String): String = ""
            override suspend fun downloadFile(
                httpsUrl: String,
                destinationFile: File,
                expectedSizeBytes: Long,
                onProgress: (Long, Long) -> Unit
            ) {
                destinationFile.writeBytes("TAMPERED".toByteArray())
            }
        }

        // Case 1: SHA-256 mismatch
        WpUpdateManager.verifier = AndroidApkSecurityVerifier
        WpUpdateManager.downloadAndVerifyInternal(context, release, release.selectedApk!!)
        val shaErr = WpUpdateManager.state.value as WpUpdateUiState.Error
        assertTrue(shaErr.message.contains("SHA-256"))
        assertFalse(File(context.filesDir, "updates/tampered.apk").exists())

        // Case 2: Valid SHA-256, Signature mismatch
        WpUpdateManager.verifier = object : ApkSecurityVerifier {
            override fun getInstalledSigningCertSha256(context: Context): String = "cert_1"
            override fun inspectAndVerifyApk(
                context: Context,
                apkFile: File,
                expectedSha256: String?
            ): ApkVerificationReport {
                return ApkVerificationReport(
                    apkPath = apkFile.absolutePath,
                    actualSha256 = "a".repeat(64),
                    expectedSha256 = "a".repeat(64),
                    sha256Verified = true,
                    installedCertSha256 = "cert_1",
                    archiveCertSha256 = "cert_other",
                    signatureStatus = SignatureCheckStatus.MISMATCHED,
                    packageName = BuildConfig.APPLICATION_ID,
                    versionName = "0.9.1"
                )
            }
        }
        WpUpdateManager.downloadAndVerifyInternal(context, release, release.selectedApk!!)
        val sigErr = WpUpdateManager.state.value as WpUpdateUiState.Error
        assertTrue(sigErr.message.contains("imza"))
        assertFalse(File(context.filesDir, "updates/tampered.apk").exists())
    }
}

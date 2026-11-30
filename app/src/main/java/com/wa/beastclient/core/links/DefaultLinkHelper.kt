package com.wa.beastclient.core.links

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.verify.domain.DomainVerificationManager
import android.content.pm.verify.domain.DomainVerificationUserState
import android.net.Uri
import android.os.Build
import android.provider.Settings
import org.json.JSONArray
import java.security.MessageDigest

data class DomainVerificationItem(
    val domain: String,
    val stateLabel: String,
    val isVerified: Boolean
)

data class DomainVerificationSnapshot(
    val supportsDomainVerificationApi: Boolean,
    val isLinkHandlingAllowed: Boolean,
    val items: List<DomainVerificationItem>,
    val signingSha256: String
)

enum class DefaultSettingsRoute {
    OPEN_BY_DEFAULT,
    APPLICATION_DETAILS,
    FAILED
}

data class AssetLinksValidationResult(
    val isValidJson: Boolean,
    val hasHandleAllUrlsRelation: Boolean,
    val packageMatches: Boolean,
    val fingerprintMatches: Boolean,
    val issues: List<String>
) {
    val isVerifiedMatch: Boolean
        get() = isValidJson && hasHandleAllUrlsRelation && packageMatches && fingerprintMatches
}

object DefaultLinkHelper {
    const val RELATION_HANDLE_ALL_URLS = "delegate_permission/common.handle_all_urls"

    val ASSOCIATED_DOMAINS = listOf(
        "wupp.app",
        "website-with-animated-background-rzvm.b12sites.com"
    )

    fun buildOpenByDefaultIntent(packageName: String): Intent =
        Intent(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun buildAppDetailsIntent(packageName: String): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun openDefaultLinkSettings(context: Context): Boolean =
        openDefaultLinkSettingsDetailed(context) != DefaultSettingsRoute.FAILED

    fun openDefaultLinkSettingsDetailed(
        context: Context,
        sdkInt: Int = Build.VERSION.SDK_INT,
        intentDispatcher: (Intent) -> Boolean = { intent ->
            runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
        }
    ): DefaultSettingsRoute {
        if (sdkInt >= Build.VERSION_CODES.S) {
            val openByDefault = buildOpenByDefaultIntent(context.packageName)
            if (intentDispatcher(openByDefault)) {
                return DefaultSettingsRoute.OPEN_BY_DEFAULT
            }
        }

        val appDetails = buildAppDetailsIntent(context.packageName)
        return if (intentDispatcher(appDetails)) {
            DefaultSettingsRoute.APPLICATION_DETAILS
        } else {
            DefaultSettingsRoute.FAILED
        }
    }

    fun getDomainVerificationSnapshot(context: Context): DomainVerificationSnapshot {
        val sha256 = getAppSigningSha256(context)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return mapDomainStates(
                hostToStateMap = emptyMap(),
                signingSha256 = sha256,
                isLinkHandlingAllowed = true,
                supportsDomainVerificationApi = false
            )
        }

        val manager = runCatching {
            context.getSystemService(DomainVerificationManager::class.java)
        }.getOrNull()

        val userState = runCatching {
            manager?.getDomainVerificationUserState(context.packageName)
        }.getOrNull()

        return mapDomainStates(
            hostToStateMap = userState?.hostToStateMap.orEmpty(),
            signingSha256 = sha256,
            isLinkHandlingAllowed = userState?.isLinkHandlingAllowed ?: true,
            supportsDomainVerificationApi = true
        )
    }

    fun mapDomainStates(
        hostToStateMap: Map<String, Int>,
        signingSha256: String,
        isLinkHandlingAllowed: Boolean,
        supportsDomainVerificationApi: Boolean
    ): DomainVerificationSnapshot {
        if (!supportsDomainVerificationApi) {
            return DomainVerificationSnapshot(
                supportsDomainVerificationApi = false,
                isLinkHandlingAllowed = isLinkHandlingAllowed,
                items = ASSOCIATED_DOMAINS.map {
                    DomainVerificationItem(
                        domain = it,
                        stateLabel = "Android 11 ve altı: Sistem Seçici / Intent Filter",
                        isVerified = false
                    )
                },
                signingSha256 = signingSha256
            )
        }

        val domains = (ASSOCIATED_DOMAINS + hostToStateMap.keys).distinct()
        val items = domains.map { domain ->
            val rawState = hostToStateMap[domain]
            val (label, verified) = when (rawState) {
                DomainVerificationUserState.DOMAIN_STATE_VERIFIED ->
                    "Doğrulandı (App Link Aktif)" to true
                DomainVerificationUserState.DOMAIN_STATE_SELECTED ->
                    "Kullanıcı Tarafından Seçildi" to true
                DomainVerificationUserState.DOMAIN_STATE_NONE ->
                    "Doğrulanmadı (Digital Asset Links bekleniyor)" to false
                else ->
                    "Bildirildi (Manifest / assetlinks.json gerekir)" to false
            }
            DomainVerificationItem(domain = domain, stateLabel = label, isVerified = verified)
        }

        return DomainVerificationSnapshot(
            supportsDomainVerificationApi = true,
            isLinkHandlingAllowed = isLinkHandlingAllowed,
            items = items,
            signingSha256 = signingSha256
        )
    }

    fun getAppSigningSha256(context: Context): String {
        return runCatching {
            val pm = context.packageManager
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pm.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
            }

            val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val signingInfo = pkgInfo.signingInfo
                val sigs = signingInfo?.apkContentsSigners ?: signingInfo?.signingCertificateHistory
                sigs?.firstOrNull()?.toByteArray()
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.signatures?.firstOrNull()?.toByteArray()
            } ?: return@runCatching "SHA-256 sertifikası okunamadı"

            val digest = MessageDigest.getInstance("SHA-256").digest(certBytes)
            digest.joinToString(":") { b -> "%02X".format(b) }
        }.getOrElse { "SHA-256 okunamadı" }
    }

    fun buildAssetLinksJson(packageName: String, sha256: String): String = """
        [
          {
            "relation": ["$RELATION_HANDLE_ALL_URLS"],
            "target": {
              "namespace": "android_app",
              "package_name": "$packageName",
              "sha256_cert_fingerprints": [
                "$sha256"
              ]
            }
          }
        ]
    """.trimIndent()

    fun validateAssetLinksJson(
        rawJson: String,
        expectedPackageName: String,
        expectedSha256: String
    ): AssetLinksValidationResult {
        val issues = mutableListOf<String>()
        val statements = runCatching { JSONArray(rawJson) }.getOrElse {
            return AssetLinksValidationResult(
                isValidJson = false,
                hasHandleAllUrlsRelation = false,
                packageMatches = false,
                fingerprintMatches = false,
                issues = listOf("Geçersiz JSON formatı: ${it.message ?: "çözümlenemedi"}")
            )
        }

        val normalizedExpectedSha = expectedSha256.trim().uppercase()
        var foundRelation = false
        var foundPackage = false
        var foundFingerprint = false

        for (i in 0 until statements.length()) {
            val obj = statements.optJSONObject(i) ?: continue
            val relations = obj.optJSONArray("relation")
            val hasRelation = (0 until (relations?.length() ?: 0)).any { idx ->
                relations?.optString(idx) == RELATION_HANDLE_ALL_URLS
            }
            if (hasRelation) foundRelation = true

            val target = obj.optJSONObject("target") ?: continue
            val namespace = target.optString("namespace")
            val pkg = target.optString("package_name")
            val pkgOk = namespace == "android_app" && pkg == expectedPackageName
            if (pkgOk) foundPackage = true

            val fingerprints = target.optJSONArray("sha256_cert_fingerprints")
            val fpOk = (0 until (fingerprints?.length() ?: 0)).any { idx ->
                fingerprints?.optString(idx)?.trim()?.uppercase() == normalizedExpectedSha
            }
            if (fpOk) foundFingerprint = true
        }

        if (!foundRelation) issues += "Eksik relation: $RELATION_HANDLE_ALL_URLS"
        if (!foundPackage) issues += "Paket adı veya android_app namespace eşleşmiyor: $expectedPackageName"
        if (!foundFingerprint) issues += "SHA-256 sertifika parmak izi eşleşmiyor"

        return AssetLinksValidationResult(
            isValidJson = true,
            hasHandleAllUrlsRelation = foundRelation,
            packageMatches = foundPackage,
            fingerprintMatches = foundFingerprint,
            issues = issues
        )
    }
}

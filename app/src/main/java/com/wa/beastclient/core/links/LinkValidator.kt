package com.wa.beastclient.core.links

import android.content.Intent
import android.net.Uri
import java.net.URI
import java.util.Locale

sealed interface LinkValidationResult {
    data class Valid(
        val normalizedUrl: String,
        val scheme: String,
        val host: String,
        val isHttps: Boolean
    ) : LinkValidationResult

    data class Invalid(
        val rawInput: String,
        val reason: String
    ) : LinkValidationResult
}

sealed interface IncomingLinkAction {
    data class OpenChatPhone(val digits: String, val sourceUrl: String) : IncomingLinkAction
    data class OpenAboutAndLegal(val sectionKey: String? = null) : IncomingLinkAction
    data object OpenUpdateCenter : IncomingLinkAction
    data object OpenSupportCenter : IncomingLinkAction
    data object OpenPermissionManager : IncomingLinkAction
    data class OpenExternalUrl(val normalizedUrl: String) : IncomingLinkAction
    data class Ignore(val reason: String) : IncomingLinkAction
}

object LinkValidator {
    private const val MAX_URL_LENGTH = 2048

    private val BLOCKED_SCHEMES = setOf(
        "javascript",
        "vbscript",
        "data",
        "file",
        "content",
        "intent",
        "android-app",
        "blob",
        "about"
    )

    private val VALID_HOST_REGEX = Regex(
        """^(\[[0-9a-fA-F:]+\]|[a-zA-Z0-9]([a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?(\.[a-zA-Z0-9]([a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?)*)$"""
    )

    private val WA_ME_PATH_REGEX = Regex("""^/(\+?\d{6,16})(?:[/?#].*)?$""")

    fun validateAndNormalizeUrl(rawInput: String): LinkValidationResult {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return LinkValidationResult.Invalid(rawInput, "Bağlantı adresi boş olamaz.")
        }
        if (trimmed.length > MAX_URL_LENGTH) {
            return LinkValidationResult.Invalid(rawInput, "Bağlantı adresi izin verilen uzunluğu aşıyor.")
        }
        if (trimmed.any { it.isWhitespace() || it.code < 0x20 || it.code == 0x7F }) {
            return LinkValidationResult.Invalid(rawInput, "Bağlantı geçersiz boşluk veya kontrol karakteri içeriyor.")
        }

        val cleaned = trimmed.trimEnd('.', ',', ';', '!', ')')
        val schemeMatch = Regex("""^([a-zA-Z][a-zA-Z0-9+.-]*):""").find(cleaned)
        if (schemeMatch != null) {
            val rawScheme = schemeMatch.groupValues[1].lowercase(Locale.ROOT)
            if (rawScheme in BLOCKED_SCHEMES) {
                return LinkValidationResult.Invalid(
                    rawInput,
                    "Güvenlik nedeniyle '$rawScheme:' şemasına izin verilmiyor."
                )
            }
            if (rawScheme != "http" && rawScheme != "https") {
                return LinkValidationResult.Invalid(
                    rawInput,
                    "Yalnızca HTTP ve HTTPS bağlantıları desteklenir."
                )
            }
        }

        val candidate = when {
            cleaned.startsWith("http://", ignoreCase = true) ||
                cleaned.startsWith("https://", ignoreCase = true) -> cleaned
            cleaned.startsWith("www.", ignoreCase = true) -> "https://$cleaned"
            cleaned.contains('.') && !cleaned.contains(':') -> "https://$cleaned"
            else -> return LinkValidationResult.Invalid(
                rawInput,
                "Geçerli bir http:// veya https:// bağlantısı girin."
            )
        }

        val parsed = runCatching { URI(candidate) }.getOrNull()
            ?: return LinkValidationResult.Invalid(rawInput, "Bağlantı biçimi çözümlenemedi.")

        val scheme = parsed.scheme?.lowercase(Locale.ROOT).orEmpty()
        if (scheme != "http" && scheme != "https") {
            return LinkValidationResult.Invalid(rawInput, "Yalnızca HTTP ve HTTPS şemaları desteklenir.")
        }

        if (!parsed.rawUserInfo.isNullOrBlank()) {
            return LinkValidationResult.Invalid(
                rawInput,
                "Kullanıcı adı/parola gömülü bağlantılar güvenlik amacıyla engellendi."
            )
        }

        val host = parsed.host?.lowercase(Locale.ROOT)?.trim().orEmpty()
        if (host.isEmpty() || !VALID_HOST_REGEX.matches(host)) {
            return LinkValidationResult.Invalid(rawInput, "Geçerli bir alan adı bulunamadı.")
        }

        val port = parsed.port
        if (port != -1 && port !in 1..65535) {
            return LinkValidationResult.Invalid(rawInput, "Geçersiz port numarası.")
        }

        val normalizedScheme = scheme
        val normalized = URI(
            normalizedScheme,
            null,
            host,
            port,
            parsed.rawPath,
            parsed.rawQuery,
            parsed.rawFragment
        ).toASCIIString()

        return LinkValidationResult.Valid(
            normalizedUrl = normalized,
            scheme = normalizedScheme,
            host = host,
            isHttps = normalizedScheme == "https"
        )
    }

    fun isSafeHttpOrHttps(rawUrl: String): Boolean =
        validateAndNormalizeUrl(rawUrl) is LinkValidationResult.Valid

    fun validateIncomingAppLink(intent: Intent?): IncomingLinkAction {
        if (intent == null || intent.action != Intent.ACTION_VIEW) {
            return IncomingLinkAction.Ignore("Desteklenmeyen intent eylemi.")
        }
        val uri: Uri = intent.data ?: return IncomingLinkAction.Ignore("Bağlantı verisi bulunamadı.")
        val scheme = uri.scheme?.lowercase(Locale.ROOT).orEmpty()
        val host = uri.host?.lowercase(Locale.ROOT).orEmpty()
        val path = uri.path.orEmpty()

        return when (scheme) {
            "wupp", "wpminiplus" -> handleAppScheme(scheme, uri, host, path)
            "http", "https" -> handleHttpAppLink(uri.toString(), host, path, uri)
            else -> IncomingLinkAction.Ignore("Desteklenmeyen URI şeması: $scheme")
        }
    }

    private fun handleAppScheme(scheme: String, uri: Uri, host: String, path: String): IncomingLinkAction {
        return when (host) {
            "about" -> IncomingLinkAction.OpenAboutAndLegal(sectionKey = "developer_profile")
            "legal" -> {
                val section = path.trim('/').takeIf { it.isNotBlank() }
                IncomingLinkAction.OpenAboutAndLegal(sectionKey = section)
            }
            "links" -> IncomingLinkAction.OpenAboutAndLegal(sectionKey = "external_link_prefs")
            "updates" -> IncomingLinkAction.OpenUpdateCenter
            "support" -> IncomingLinkAction.OpenSupportCenter
            "permissions" -> IncomingLinkAction.OpenPermissionManager
            "chat" -> {
                val rawPhone = path.trim('/').ifBlank { uri.getQueryParameter("phone").orEmpty() }
                val digits = rawPhone.filter { it.isDigit() }
                if (digits.length in 6..16) {
                    IncomingLinkAction.OpenChatPhone(digits = digits, sourceUrl = uri.toString())
                } else {
                    IncomingLinkAction.Ignore("Geçersiz telefon numarası.")
                }
            }
            else -> IncomingLinkAction.Ignore("Bilinmeyen $scheme:// hedefi: $host")
        }
    }

    private fun handleHttpAppLink(
        rawUrl: String,
        host: String,
        path: String,
        uri: Uri
    ): IncomingLinkAction {
        val validation = validateAndNormalizeUrl(rawUrl)
        if (validation !is LinkValidationResult.Valid) {
            return IncomingLinkAction.Ignore("Geçersiz veya güvensiz gelen bağlantı.")
        }

        if (host == "wupp.app" || host == "www.wupp.app") {
            val cleanPath = path.trim('/').lowercase(Locale.ROOT)
            return when {
                cleanPath.startsWith("about") -> IncomingLinkAction.OpenAboutAndLegal("developer_profile")
                cleanPath.startsWith("legal") || cleanPath.startsWith("privacy") ->
                    IncomingLinkAction.OpenAboutAndLegal("privacy_policy")
                cleanPath.startsWith("links") -> IncomingLinkAction.OpenAboutAndLegal("external_link_prefs")
                else -> IncomingLinkAction.OpenAboutAndLegal(null)
            }
        }

        if (host == "website-with-animated-background-rzvm.b12sites.com") {
            return IncomingLinkAction.OpenExternalUrl(validation.normalizedUrl)
        }

        if (host == "wa.me" || host == "www.wa.me") {
            val match = WA_ME_PATH_REGEX.find(path)
            val digits = match?.groupValues?.getOrNull(1)?.filter { it.isDigit() }.orEmpty()
            if (digits.length in 6..16) {
                return IncomingLinkAction.OpenChatPhone(digits = digits, sourceUrl = validation.normalizedUrl)
            }
        }

        if (host == "api.whatsapp.com" && path.startsWith("/send")) {
            val digits = uri.getQueryParameter("phone")?.filter { it.isDigit() }.orEmpty()
            if (digits.length in 6..16) {
                return IncomingLinkAction.OpenChatPhone(digits = digits, sourceUrl = validation.normalizedUrl)
            }
        }

        return IncomingLinkAction.OpenExternalUrl(validation.normalizedUrl)
    }
}

package com.wa.beastclient.data.links

import android.content.Context
import android.net.Uri
import android.text.Html
import com.wa.beastclient.core.links.LinkValidationResult
import com.wa.beastclient.core.links.LinkValidator
import com.wa.beastclient.data.db.LinkMetadataEntity
import com.wa.beastclient.data.db.WaDao
import com.wa.beastclient.data.db.WaUiDatabase
import com.wa.beastclient.domain.accounts.AccountManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

data class FetchedLinkMetadata(
    val title: String?,
    val faviconUrl: String?
)

object LinkMetadataFetcher {
    private val titleRegex = Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val linkTagRegex = Regex("""<link\b[^>]*>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val relRegex = Regex("""rel\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    private val hrefRegex = Regex("""href\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)

    fun defaultFaviconUrl(normalizedUrl: String): String {
        val parsed = runCatching { Uri.parse(normalizedUrl) }.getOrNull() ?: return ""
        val scheme = parsed.scheme?.lowercase().orEmpty()
        val host = parsed.host.orEmpty()
        if ((scheme != "https" && scheme != "http") || host.isBlank()) return ""
        return "$scheme://$host/favicon.ico"
    }

    suspend fun fetchFromPage(normalizedUrl: String): FetchedLinkMetadata? = withContext(Dispatchers.IO) {
        if (!LinkValidator.isSafeHttpOrHttps(normalizedUrl)) return@withContext null
        runCatching {
            val conn = (URL(normalizedUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 3500
                readTimeout = 3500
                requestMethod = "GET"
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36")
                setRequestProperty("Accept", "text/html,application/xhtml+xml;q=0.9,*/*;q=0.8")
            }
            try {
                val code = conn.responseCode
                if (code !in 200..399) return@runCatching null
                val contentType = conn.contentType.orEmpty().lowercase()
                if (contentType.isNotBlank() && !contentType.contains("html") && !contentType.contains("xml")) {
                    return@runCatching null
                }
                val finalUrl = conn.url?.toString()?.takeIf { LinkValidator.isSafeHttpOrHttps(it) } ?: normalizedUrl
                val buffer = ByteArray(96 * 1024)
                val readBytes = BufferedInputStream(conn.inputStream).use { stream ->
                    var total = 0
                    while (total < buffer.size) {
                        val n = stream.read(buffer, total, buffer.size - total)
                        if (n <= 0) break
                        total += n
                    }
                    total
                }
                if (readBytes <= 0) return@runCatching null
                val htmlSnippet = String(buffer, 0, readBytes, Charsets.UTF_8)
                parseHtmlMetadata(baseUrl = finalUrl, html = htmlSnippet)
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    internal fun parseHtmlMetadata(baseUrl: String, html: String): FetchedLinkMetadata {
        val rawTitle = titleRegex.find(html)?.groupValues?.getOrNull(1)?.trim().orEmpty()
        val decodedTitle = if (rawTitle.isNotBlank()) {
            Html.fromHtml(rawTitle, Html.FROM_HTML_MODE_LEGACY)
                .toString()
                .replace(Regex("\\s+"), " ")
                .trim()
                .take(180)
        } else {
            ""
        }

        var iconCandidate: String? = null
        var bestScore = -1
        for (match in linkTagRegex.findAll(html)) {
            val tag = match.value
            val rel = relRegex.find(tag)?.groupValues?.getOrNull(1)?.lowercase().orEmpty()
            val href = hrefRegex.find(tag)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            if (href.isBlank()) continue
            val score = when {
                rel.contains("apple-touch-icon") -> 3
                rel == "icon" || rel.split(Regex("\\s+")).contains("icon") -> 2
                rel.contains("shortcut icon") -> 1
                else -> -1
            }
            if (score > bestScore) {
                val resolved = resolveUrl(baseUrl, href)
                if (resolved != null && LinkValidator.isSafeHttpOrHttps(resolved)) {
                    bestScore = score
                    iconCandidate = resolved
                }
            }
        }

        return FetchedLinkMetadata(
            title = decodedTitle.takeIf { it.isNotBlank() },
            faviconUrl = iconCandidate ?: defaultFaviconUrl(baseUrl).takeIf { it.isNotBlank() }
        )
    }

    private fun resolveUrl(baseUrl: String, href: String): String? = runCatching {
        URI(baseUrl).resolve(href).toString()
    }.getOrNull()
}

class LinkMetadataRepository(private val appContext: Context) {
    private val dao: WaDao
        get() = WaUiDatabase.getInstance(appContext).waDao()

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeRecentLinks(limit: Int = 50): Flow<List<LinkMetadataEntity>> {
        AccountManager.init(appContext)
        return AccountManager.accountGeneration.flatMapLatest {
            WaUiDatabase.getInstance(appContext).waDao().observeRecentLinkMetadata(limit)
        }
    }

    suspend fun getByUrl(rawOrNormalizedUrl: String): LinkMetadataEntity? {
        val valid = LinkValidator.validateAndNormalizeUrl(rawOrNormalizedUrl) as? LinkValidationResult.Valid ?: return null
        return dao.getLinkMetadata(valid.normalizedUrl)
    }

    suspend fun recordLinkAccess(
        rawUrl: String,
        openMode: String,
        titleHint: String? = null,
        faviconHint: String? = null,
        enrichFromNetwork: Boolean = true
    ): LinkMetadataEntity? {
        val valid = LinkValidator.validateAndNormalizeUrl(rawUrl) as? LinkValidationResult.Valid ?: return null
        val defaultFavicon = faviconHint?.takeIf { it.isNotBlank() }
            ?: LinkMetadataFetcher.defaultFaviconUrl(valid.normalizedUrl)
        val initialTitle = titleHint?.trim().orEmpty()
        dao.recordLinkAccess(
            normalizedUrl = valid.normalizedUrl,
            host = valid.host,
            scheme = valid.scheme,
            openMode = openMode,
            title = initialTitle,
            faviconUrl = defaultFavicon,
            accessedAt = System.currentTimeMillis()
        )
        if (enrichFromNetwork) {
            val fetched = LinkMetadataFetcher.fetchFromPage(valid.normalizedUrl)
            if (fetched != null) {
                dao.updateLinkMetadataTitleAndFavicon(
                    normalizedUrl = valid.normalizedUrl,
                    title = fetched.title,
                    faviconUrl = fetched.faviconUrl
                )
            }
        }
        return dao.getLinkMetadata(valid.normalizedUrl)
    }

    suspend fun updateLiveMetadata(
        normalizedUrl: String,
        title: String? = null,
        faviconUrl: String? = null
    ) {
        val valid = LinkValidator.validateAndNormalizeUrl(normalizedUrl) as? LinkValidationResult.Valid ?: return
        val existing = dao.getLinkMetadata(valid.normalizedUrl)
        if (existing == null) {
            dao.recordLinkAccess(
                normalizedUrl = valid.normalizedUrl,
                host = valid.host,
                scheme = valid.scheme,
                openMode = "IN_APP_BROWSER",
                title = title?.trim().orEmpty(),
                faviconUrl = faviconUrl?.trim().orEmpty().ifBlank {
                    LinkMetadataFetcher.defaultFaviconUrl(valid.normalizedUrl)
                },
                accessedAt = System.currentTimeMillis()
            )
        } else {
            dao.updateLinkMetadataTitleAndFavicon(
                normalizedUrl = valid.normalizedUrl,
                title = title,
                faviconUrl = faviconUrl
            )
        }
    }

    suspend fun deleteLink(normalizedUrl: String) {
        dao.deleteLinkMetadata(normalizedUrl)
    }

    suspend fun clearAllLinks() {
        dao.clearAllLinkMetadata()
    }
}

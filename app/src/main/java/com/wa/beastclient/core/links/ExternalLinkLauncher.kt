package com.wa.beastclient.core.links

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.ui.platform.UriHandler
import com.wa.beastclient.data.links.LinkMetadataRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ExternalLinkOverlayState(
    val inAppViewerUrl: String? = null,
    val chooserUrl: String? = null,
    val invalidLinkReason: String? = null
)

interface LinkIntentGateway {
    fun startActivity(context: Context, intent: Intent): Boolean
}

object AndroidLinkIntentGateway : LinkIntentGateway {
    override fun startActivity(context: Context, intent: Intent): Boolean {
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}

object ExternalLinkCoordinator {
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _overlayState = MutableStateFlow(ExternalLinkOverlayState())
    val overlayState: StateFlow<ExternalLinkOverlayState> = _overlayState.asStateFlow()

    fun dismissAllOverlays() {
        _overlayState.value = ExternalLinkOverlayState()
    }

    fun dismissInAppViewer() {
        _overlayState.value = _overlayState.value.copy(inAppViewerUrl = null)
    }

    fun dismissChooser() {
        _overlayState.value = _overlayState.value.copy(chooserUrl = null)
    }

    fun dismissInvalidDialog() {
        _overlayState.value = _overlayState.value.copy(invalidLinkReason = null)
    }

    private fun recordAccessAsync(
        context: Context,
        normalizedUrl: String,
        openMode: String
    ) {
        val appCtx = context.applicationContext ?: return
        ioScope.launch {
            runCatching {
                LinkMetadataRepository(appCtx).recordLinkAccess(
                    rawUrl = normalizedUrl,
                    openMode = openMode,
                    enrichFromNetwork = true
                )
            }
        }
    }

    fun openUrl(
        context: Context,
        rawUrl: String,
        overrideMode: LinkOpenMode? = null,
        gateway: LinkIntentGateway = AndroidLinkIntentGateway
    ) {
        ExternalLinkPreferences.init(context)
        when (val result = LinkValidator.validateAndNormalizeUrl(rawUrl)) {
            is LinkValidationResult.Invalid -> {
                _overlayState.value = _overlayState.value.copy(invalidLinkReason = result.reason)
            }
            is LinkValidationResult.Valid -> {
                val prefs = ExternalLinkPreferences.state.value
                val effectiveMode = overrideMode ?: prefs.openMode
                when (effectiveMode) {
                    LinkOpenMode.IN_APP_BROWSER -> {
                        recordAccessAsync(context, result.normalizedUrl, LinkOpenMode.IN_APP_BROWSER.name)
                        _overlayState.value = _overlayState.value.copy(
                            inAppViewerUrl = result.normalizedUrl,
                            chooserUrl = null
                        )
                    }
                    LinkOpenMode.ASK_EVERY_TIME -> {
                        _overlayState.value = _overlayState.value.copy(
                            chooserUrl = result.normalizedUrl
                        )
                    }
                    LinkOpenMode.PREFERRED_BROWSER -> {
                        if (!result.isHttps && prefs.warnOnUnencryptedHttp) {
                            _overlayState.value = _overlayState.value.copy(chooserUrl = result.normalizedUrl)
                        } else {
                            openInExternalBrowser(
                                context = context,
                                normalizedUrl = result.normalizedUrl,
                                browserPackage = prefs.preferredBrowserPackage,
                                gateway = gateway
                            )
                        }
                    }
                    LinkOpenMode.SYSTEM_DEFAULT -> {
                        if (!result.isHttps && prefs.warnOnUnencryptedHttp) {
                            _overlayState.value = _overlayState.value.copy(chooserUrl = result.normalizedUrl)
                        } else {
                            openInExternalBrowser(
                                context = context,
                                normalizedUrl = result.normalizedUrl,
                                browserPackage = null,
                                gateway = gateway
                            )
                        }
                    }
                }
            }
        }
    }

    fun openInAppViewer(rawUrl: String, context: Context? = null) {
        when (val result = LinkValidator.validateAndNormalizeUrl(rawUrl)) {
            is LinkValidationResult.Valid -> {
                if (context != null) {
                    recordAccessAsync(context, result.normalizedUrl, LinkOpenMode.IN_APP_BROWSER.name)
                }
                _overlayState.value = _overlayState.value.copy(
                    inAppViewerUrl = result.normalizedUrl,
                    chooserUrl = null
                )
            }
            is LinkValidationResult.Invalid -> {
                _overlayState.value = _overlayState.value.copy(
                    invalidLinkReason = result.reason,
                    chooserUrl = null
                )
            }
        }
    }

    fun buildExternalBrowserIntent(
        normalizedUrl: String,
        browserPackage: String? = null
    ): Intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalizedUrl)).apply {
        addCategory(Intent.CATEGORY_BROWSABLE)
        if (!browserPackage.isNullOrBlank()) {
            `package` = browserPackage
        }
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun openInExternalBrowser(
        context: Context,
        normalizedUrl: String,
        browserPackage: String? = null,
        gateway: LinkIntentGateway = AndroidLinkIntentGateway
    ): Boolean {
        val valid = LinkValidator.validateAndNormalizeUrl(normalizedUrl)
        if (valid !is LinkValidationResult.Valid) {
            _overlayState.value = _overlayState.value.copy(
                invalidLinkReason = (valid as LinkValidationResult.Invalid).reason
            )
            return false
        }

        if (!browserPackage.isNullOrBlank()) {
            val targeted = buildExternalBrowserIntent(valid.normalizedUrl, browserPackage)
            if (gateway.startActivity(context, targeted)) {
                recordAccessAsync(context, valid.normalizedUrl, browserPackage)
                return true
            }
        }

        val fallback = buildExternalBrowserIntent(valid.normalizedUrl, browserPackage = null)
        if (gateway.startActivity(context, fallback)) {
            recordAccessAsync(context, valid.normalizedUrl, LinkOpenMode.SYSTEM_DEFAULT.name)
            return true
        }

        val chooser = Intent.createChooser(fallback, "Tarayıcı Seç").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooserOpened = gateway.startActivity(context, chooser)
        if (chooserOpened) {
            recordAccessAsync(context, valid.normalizedUrl, LinkOpenMode.SYSTEM_DEFAULT.name)
        } else {
            Toast.makeText(context, "Bağlantıyı açacak uyumlu bir tarayıcı bulunamadı.", Toast.LENGTH_SHORT).show()
        }
        return chooserOpened
    }

    fun copyLink(context: Context, rawUrl: String): Boolean {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
        clipboard.setPrimaryClip(ClipData.newPlainText("Bağlantı", rawUrl))
        Toast.makeText(context, "Bağlantı panoya kopyalandı", Toast.LENGTH_SHORT).show()
        return true
    }

    fun shareLink(
        context: Context,
        rawUrl: String,
        title: String? = null,
        gateway: LinkIntentGateway = AndroidLinkIntentGateway
    ): Boolean {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, rawUrl)
            if (!title.isNullOrBlank()) {
                putExtra(Intent.EXTRA_SUBJECT, title)
            }
        }
        val chooser = Intent.createChooser(sendIntent, "Bağlantıyı Paylaş").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = gateway.startActivity(context, chooser)
        if (!launched) {
            Toast.makeText(context, "Paylaşım menüsü açılamadı.", Toast.LENGTH_SHORT).show()
        }
        return launched
    }

    fun openEmail(
        context: Context,
        email: String,
        subject: String? = null,
        gateway: LinkIntentGateway = AndroidLinkIntentGateway
    ): Boolean {
        val uriBuilder = StringBuilder("mailto:").append(Uri.encode(email))
        if (!subject.isNullOrBlank()) {
            uriBuilder.append("?subject=").append(Uri.encode(subject))
        }
        val mailIntent = Intent(Intent.ACTION_SENDTO, Uri.parse(uriBuilder.toString())).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (gateway.startActivity(context, mailIntent)) return true

        val chooser = Intent.createChooser(mailIntent, "E-posta Uygulaması Seç").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooserLaunched = gateway.startActivity(context, chooser)
        if (!chooserLaunched) {
            copyLink(context, email)
            Toast.makeText(context, "E-posta uygulaması bulunamadı; adres kopyalandı.", Toast.LENGTH_SHORT).show()
        }
        return chooserLaunched
    }

    fun openDialer(
        context: Context,
        phone: String,
        gateway: LinkIntentGateway = AndroidLinkIntentGateway
    ): Boolean {
        val cleaned = phone.filter { it.isDigit() || it == '+' }
        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = gateway.startActivity(context, dialIntent)
        if (!launched) {
            copyLink(context, phone)
            Toast.makeText(context, "Arama ekranı açılamadı; numara kopyalandı.", Toast.LENGTH_SHORT).show()
        }
        return launched
    }

    fun createComposeUriHandler(context: Context): UriHandler = object : UriHandler {
        override fun openUri(uri: String) {
            openUrl(context = context, rawUrl = uri)
        }
    }
}

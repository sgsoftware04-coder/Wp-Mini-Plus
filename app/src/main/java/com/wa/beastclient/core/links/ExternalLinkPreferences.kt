package com.wa.beastclient.core.links

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class LinkOpenMode(
    val storageKey: String,
    val title: String,
    val subtitle: String
) {
    SYSTEM_DEFAULT(
        storageKey = "system_default",
        title = "Sistem Varsayılan Tarayıcısı",
        subtitle = "Bağlantıları Android'in seçtiği varsayılan tarayıcıda aç"
    ),
    ASK_EVERY_TIME(
        storageKey = "ask_every_time",
        title = "Her Zaman Sor",
        subtitle = "Uygulama içi veya Chrome/Firefox/Edge gibi tarayıcılar arasından seç"
    ),
    IN_APP_BROWSER(
        storageKey = "in_app_browser",
        title = "Uygulama İçi Görüntüleyici",
        subtitle = "Güvenli uygulama içi önizleme ile aç; tek dokunuşla dış tarayıcıya aktar"
    ),
    PREFERRED_BROWSER(
        storageKey = "preferred_browser",
        title = "Tercih Edilen Harici Tarayıcı",
        subtitle = "Seçili tarayıcıyla doğrudan aç (kurulu değilse sistem varsayılanına düşer)"
    );

    companion object {
        fun fromKey(raw: String?): LinkOpenMode =
            entries.firstOrNull { it.storageKey.equals(raw, ignoreCase = true) } ?: SYSTEM_DEFAULT
    }
}

data class KnownBrowserSpec(
    val packageName: String,
    val fallbackLabel: String
)

data class InstalledBrowserInfo(
    val packageName: String,
    val displayName: String,
    val isPriorityKnown: Boolean
)

data class LinkPreferencesState(
    val openMode: LinkOpenMode = LinkOpenMode.SYSTEM_DEFAULT,
    val preferredBrowserPackage: String? = null,
    val warnOnUnencryptedHttp: Boolean = true,
    val confirmExternalFromOutside: Boolean = true
)

object ExternalLinkPreferences {
    private const val PREFS_NAME = "wupp_link_prefs"
    private const val KEY_OPEN_MODE = "open_mode"
    private const val KEY_PREFERRED_BROWSER = "preferred_browser_pkg"
    private const val KEY_WARN_HTTP = "warn_unencrypted_http"
    private const val KEY_CONFIRM_OUTSIDE = "confirm_external_outside"

    val KNOWN_BROWSERS = listOf(
        KnownBrowserSpec("com.android.chrome", "Google Chrome"),
        KnownBrowserSpec("org.mozilla.firefox", "Mozilla Firefox"),
        KnownBrowserSpec("org.mozilla.firefox_beta", "Firefox Beta"),
        KnownBrowserSpec("org.mozilla.fenix", "Firefox Nightly"),
        KnownBrowserSpec("com.microsoft.emmx", "Microsoft Edge"),
        KnownBrowserSpec("com.sec.android.app.sbrowser", "Samsung Internet"),
        KnownBrowserSpec("com.brave.browser", "Brave"),
        KnownBrowserSpec("com.opera.browser", "Opera"),
        KnownBrowserSpec("com.opera.mini.native", "Opera Mini"),
        KnownBrowserSpec("com.vivaldi.browser", "Vivaldi"),
        KnownBrowserSpec("com.duckduckgo.mobile.android", "DuckDuckGo")
    )

    private val _state = MutableStateFlow(LinkPreferencesState())
    val state: StateFlow<LinkPreferencesState> = _state.asStateFlow()

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            _state.value = LinkPreferencesState(
                openMode = LinkOpenMode.fromKey(prefs.getString(KEY_OPEN_MODE, null)),
                preferredBrowserPackage = prefs.getString(KEY_PREFERRED_BROWSER, null)?.takeIf { it.isNotBlank() },
                warnOnUnencryptedHttp = prefs.getBoolean(KEY_WARN_HTTP, true),
                confirmExternalFromOutside = prefs.getBoolean(KEY_CONFIRM_OUTSIDE, true)
            )
            initialized = true
        }
    }

    internal fun resetForTesting(context: Context? = null) {
        synchronized(this) {
            initialized = false
            _state.value = LinkPreferencesState()
            context?.applicationContext
                ?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                ?.edit()
                ?.clear()
                ?.commit()
        }
    }

    fun update(context: Context, transform: (LinkPreferencesState) -> LinkPreferencesState) {
        init(context)
        val updated = transform(_state.value)
        _state.value = updated
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_OPEN_MODE, updated.openMode.storageKey)
            .putString(KEY_PREFERRED_BROWSER, updated.preferredBrowserPackage)
            .putBoolean(KEY_WARN_HTTP, updated.warnOnUnencryptedHttp)
            .putBoolean(KEY_CONFIRM_OUTSIDE, updated.confirmExternalFromOutside)
            .apply()
    }

    fun queryInstalledBrowsers(context: Context): List<InstalledBrowserInfo> {
        val pm = context.packageManager
        val probeIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
        }
        val flags = PackageManager.MATCH_ALL
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(probeIntent, PackageManager.ResolveInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(probeIntent, flags)
        }

        val knownOrder = KNOWN_BROWSERS.withIndex().associate { it.value.packageName to it.index }
        val knownLabels = KNOWN_BROWSERS.associate { it.packageName to it.fallbackLabel }

        val byPackage = LinkedHashMap<String, InstalledBrowserInfo>()
        for (info in resolved) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == context.packageName) continue
            if (byPackage.containsKey(pkg)) continue
            val label = runCatching { info.loadLabel(pm).toString() }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: knownLabels[pkg]
                ?: pkg
            byPackage[pkg] = InstalledBrowserInfo(
                packageName = pkg,
                displayName = label,
                isPriorityKnown = pkg in knownOrder
            )
        }

        return byPackage.values.sortedWith(
            compareBy<InstalledBrowserInfo>(
                { knownOrder[it.packageName] ?: Int.MAX_VALUE },
                { it.displayName.lowercase() }
            )
        )
    }
}

package com.wa.beastclient.ui.theme

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

data class SupportedLanguage(
    val code: String,
    val nativeName: String,
    val turkishName: String
)

object LocaleHelper {
    private const val PREFS_NAME = "wa_stealth_prefs"
    private const val KEY_APP_LANGUAGE = "app_language"

    const val LANG_SYSTEM = "system"
    const val LANG_EN = "en"
    const val LANG_TR = "tr"

    /**
     * 25 supported languages (> 20) with Turkish ("tr") placed at the exact midpoint (index 12: 12 before, 12 after).
     */
    val SUPPORTED_LANGUAGES: List<SupportedLanguage> = listOf(
        SupportedLanguage("ar", "العربية", "Arapça"),
        SupportedLanguage("az", "Azərbaycanca", "Azerbaycan Türkçesi"),
        SupportedLanguage("bn", "বাংলা", "Bengalce"),
        SupportedLanguage("de", "Deutsch", "Almanca"),
        SupportedLanguage("el", "Ελληνικά", "Yunanca"),
        SupportedLanguage("en", "English", "İngilizce"),
        SupportedLanguage("es", "Español", "İspanyolca"),
        SupportedLanguage("fa", "فارسی", "Farsça"),
        SupportedLanguage("fr", "Français", "Fransızca"),
        SupportedLanguage("hi", "हिन्दी", "Hintçe"),
        SupportedLanguage("it", "Italiano", "İtalyanca"),
        SupportedLanguage("ja", "日本語", "Japonca"),
        SupportedLanguage(LANG_TR, "Türkçe", "Türkçe"),
        SupportedLanguage("kk", "Қазақша", "Kazakça"),
        SupportedLanguage("ko", "한국어", "Korece"),
        SupportedLanguage("nl", "Nederlands", "Felemenkçe"),
        SupportedLanguage("pl", "Polski", "Lehçe"),
        SupportedLanguage("pt", "Português", "Portekizce"),
        SupportedLanguage("ro", "Română", "Rumence"),
        SupportedLanguage("ru", "Русский", "Rusça"),
        SupportedLanguage("sv", "Svenska", "İsveççe"),
        SupportedLanguage("th", "ไทย", "Tayca"),
        SupportedLanguage("uk", "Українська", "Ukraynaca"),
        SupportedLanguage("uz", "Oʻzbekcha", "Özbekçe"),
        SupportedLanguage("zh", "中文", "Çince")
    )

    private val languagesByCode = SUPPORTED_LANGUAGES.associateBy { it.code }

    fun isSupportedLanguage(code: String): Boolean =
        code == LANG_SYSTEM || languagesByCode.containsKey(code)

    fun findLanguage(code: String): SupportedLanguage? = languagesByCode[code]

    fun displayLabel(code: String, systemFallbackLabel: String = "System"): String {
        if (code == LANG_SYSTEM) return systemFallbackLabel
        val spec = findLanguage(code) ?: return code
        return if (spec.nativeName == spec.turkishName) spec.nativeName else "${spec.nativeName} (${spec.turkishName})"
    }

    fun getSavedLanguage(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_APP_LANGUAGE, LANG_SYSTEM) ?: LANG_SYSTEM
        return if (isSupportedLanguage(raw)) raw else LANG_SYSTEM
    }

    fun wrapContext(base: Context): Context {
        val lang = getSavedLanguage(base)
        if (lang == LANG_SYSTEM || lang.isBlank()) return base
        val targetLocale = Locale.forLanguageTag(lang)
        Locale.setDefault(targetLocale)
        val config = Configuration(base.resources.configuration)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            config.setLocales(LocaleList(targetLocale))
        } else {
            @Suppress("DEPRECATION")
            config.locale = targetLocale
        }
        return base.createConfigurationContext(config)
    }
}

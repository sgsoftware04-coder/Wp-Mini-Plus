package com.wa.beastclient.ui.theme

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.wa.beastclient.R
import com.wa.beastclient.ui.components.AppLanguageDialog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocaleHelperTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `supported languages exceed 20 and turkish is positioned in the exact middle`() {
        val languages = LocaleHelper.SUPPORTED_LANGUAGES
        assertTrue("Expected more than 20 languages", languages.size > 20)
        assertEquals(25, languages.size)
        val mid = languages.size / 2
        assertEquals(LocaleHelper.LANG_TR, languages[mid].code)
        assertEquals(mid, languages.size - 1 - mid)
    }

    @Test
    fun `wrapContext loads localized resources across multiple languages`() {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val prefs = base.getSharedPreferences("wa_stealth_prefs", Context.MODE_PRIVATE)

        val expectedByLang = mapOf(
            "tr" to "Ayarlar",
            "de" to "Einstellungen",
            "fr" to "Paramètres",
            "es" to "Ajustes",
            "ja" to "設定"
        )

        expectedByLang.forEach { (code, expectedNavSettings) ->
            prefs.edit().putString("app_language", code).commit()
            val wrapped = LocaleHelper.wrapContext(base)
            assertEquals(expectedNavSettings, wrapped.getString(R.string.nav_settings))
        }

        prefs.edit().putString("app_language", LocaleHelper.LANG_SYSTEM).commit()
    }

    @Test
    fun `app language dialog renders system option and selects centered turkish`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var chosen: String? = null

        composeTestRule.setContent {
            WhatsAppTheme(themeMode = WuppThemeMode.LIGHT, assetManager = context.assets) {
                AppLanguageDialog(
                    currentLanguage = LocaleHelper.LANG_SYSTEM,
                    onSelectLanguage = { chosen = it },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("language_option_system").assertIsDisplayed()
        composeTestRule
            .onNode(hasScrollToIndexAction())
            .performScrollToNode(hasTestTag("language_option_tr"))
        composeTestRule.onNodeWithTag("language_option_tr").assertIsDisplayed().performClick()
        assertEquals(LocaleHelper.LANG_TR, chosen)
    }
}

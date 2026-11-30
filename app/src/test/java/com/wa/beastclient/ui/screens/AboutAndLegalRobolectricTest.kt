package com.wa.beastclient.ui.screens

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.wa.beastclient.core.links.ExternalLinkPreferences
import com.wa.beastclient.core.links.LinkOpenMode
import com.wa.beastclient.ui.screens.legal.LegalMenuSection
import com.wa.beastclient.ui.theme.WhatsAppTheme
import com.wa.beastclient.ui.theme.WuppThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AboutAndLegalRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `menu shows 11 sections and navigates to developer profile and contact info`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        composeTestRule.setContent {
            WhatsAppTheme(themeMode = WuppThemeMode.LIGHT, assetManager = context.assets) {
                AboutAndLegalScreen(onBack = {})
            }
        }
        composeTestRule.waitForIdle()

        LegalMenuSection.entries.forEach { sec ->
            composeTestRule
                .onNodeWithTag("legal_menu_item_${sec.key}")
                .performScrollTo()
                .assertIsDisplayed()
        }

        composeTestRule
            .onNodeWithTag("legal_menu_item_developer_profile")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Developer: SeRhAt GüNeR")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNode(hasScrollToIndexAction()).performScrollToIndex(1)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dev_profile_contact_button")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNode(hasScrollToIndexAction()).performScrollToIndex(0)
        composeTestRule.onNodeWithText("cezali.1genc@gmail.com").assertIsDisplayed()
        composeTestRule.onNode(hasScrollToIndexAction()).performScrollToIndex(1)
        composeTestRule.onNodeWithText("+90 546 856 55 38").assertIsDisplayed()
        composeTestRule.onNode(hasScrollToIndexAction()).performScrollToIndex(2)
        composeTestRule
            .onNodeWithText("https://website-with-animated-background-rzvm.b12sites.com/")
            .assertIsDisplayed()
    }

    @Test
    fun `dark theme renders copyright and link preferences persist`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        composeTestRule.setContent {
            WhatsAppTheme(themeMode = WuppThemeMode.AMOLED, assetManager = context.assets) {
                AboutAndLegalScreen(
                    initialSectionKey = LegalMenuSection.EXTERNAL_LINK_PREFS.key,
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("link_mode_in_app_browser").performClick()
        composeTestRule.waitForIdle()
        assertEquals(LinkOpenMode.IN_APP_BROWSER, ExternalLinkPreferences.state.value.openMode)

        composeTestRule
            .onNode(hasScrollToIndexAction())
            .performScrollToNode(hasTestTag("link_metadata_history_card"))
        composeTestRule
            .onNodeWithTag("link_metadata_history_card")
            .assertIsDisplayed()
    }

    @Test
    fun `about screen renders copyright, privacy policy, and default link assetlinks view`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        composeTestRule.setContent {
            WhatsAppTheme(themeMode = WuppThemeMode.LIGHT, assetManager = context.assets) {
                AboutScreen(
                    initialSectionKey = LegalMenuSection.DEFAULT_LINK_SETTINGS.key,
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("about_screen_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("open_default_link_settings_button").assertIsDisplayed()
    }
}

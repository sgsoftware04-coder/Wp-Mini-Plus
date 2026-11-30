package com.wa.beastclient.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.wa.beastclient.core.links.IncomingLinkAction
import com.wa.beastclient.core.links.LinkValidator
import com.wa.beastclient.core.update.WpUpdateManager
import com.wa.beastclient.domain.stealth.StealthMatrixManager
import com.wa.beastclient.ui.theme.WhatsAppTheme
import com.wa.beastclient.ui.theme.WuppThemeMode
import com.wa.bridge.whatsbridge.Whatsbridge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WpMiniPlusScreensRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `update center renders repository info, toggles, and manual check button`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        WpUpdateManager.resetForTesting()
        composeTestRule.setContent {
            WhatsAppTheme(themeMode = WuppThemeMode.DARK, assetManager = context.assets) {
                UpdateCenterScreen(onBack = {})
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("update_center_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("sgsoftware04-coder/Wp-Mini-Plus", substring = true).assertIsDisplayed()
        composeTestRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("update_check_now_button"))
        composeTestRule.onNodeWithTag("update_check_now_button").assertIsDisplayed()
    }

    @Test
    fun `support center renders contact actions and migration buttons`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        composeTestRule.setContent {
            WhatsAppTheme(themeMode = WuppThemeMode.AMOLED, assetManager = context.assets) {
                SupportCenterScreen(
                    onOpenUpdateCenter = {},
                    onOpenPermissions = {},
                    onOpenAboutLegal = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("support_center_screen").assertIsDisplayed()
        composeTestRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("support_export_backup_button"))
        composeTestRule.onNodeWithTag("support_export_backup_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("support_import_backup_button").assertIsDisplayed()
    }

    @Test
    fun `permission manager screen displays status banner and permission items`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        composeTestRule.setContent {
            WhatsAppTheme(themeMode = WuppThemeMode.LIGHT, assetManager = context.assets) {
                PermissionManagerScreen(onBack = {})
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("permission_manager_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("İzin Yönetimi").assertIsDisplayed()
        val evaluated = evaluateManagedPermissions(context)
        assertTrue(evaluated.size >= 6)
    }

    @Test
    fun `first install setup allows switching between AMOLED, Dark, and Light themes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        composeTestRule.setContent {
            WhatsAppTheme(themeMode = WuppThemeMode.AMOLED, assetManager = context.assets) {
                FirstInstallSetupScreen(onCompleteSetup = {})
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("setup_theme_chip_light").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(WuppThemeMode.LIGHT, StealthMatrixManager.config.value.themeMode)

        composeTestRule.onNodeWithTag("setup_theme_chip_dark").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(WuppThemeMode.DARK, StealthMatrixManager.config.value.themeMode)

        composeTestRule.onNodeWithTag("setup_theme_chip_amoled").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(WuppThemeMode.AMOLED, StealthMatrixManager.config.value.themeMode)
    }

    @Test
    fun `link validator routes wpminiplus deep links to Update, Support, and Permission screens`() {
        val updatesIntent = Intent(Intent.ACTION_VIEW, Uri.parse("wpminiplus://updates"))
        val supportIntent = Intent(Intent.ACTION_VIEW, Uri.parse("wpminiplus://support"))
        val permIntent = Intent(Intent.ACTION_VIEW, Uri.parse("wpminiplus://permissions"))

        assertEquals(IncomingLinkAction.OpenUpdateCenter, LinkValidator.validateIncomingAppLink(updatesIntent))
        assertEquals(IncomingLinkAction.OpenSupportCenter, LinkValidator.validateIncomingAppLink(supportIntent))
        assertEquals(IncomingLinkAction.OpenPermissionManager, LinkValidator.validateIncomingAppLink(permIntent))
    }

    @Test
    fun `whatsbridge JNI package and core native method declarations remain intact`() {
        assertEquals("com.wa.bridge.whatsbridge.Whatsbridge", Whatsbridge::class.java.name)
        val declaredNames = Whatsbridge::class.java.declaredMethods.map { it.name }.toSet()
        assertTrue(declaredNames.contains("nativeInitClient"))
        assertTrue(declaredNames.contains("nativeSendTextMessage"))
        assertTrue(declaredNames.contains("nativePairWithPhoneNumber"))
        assertTrue(declaredNames.contains("nativeDisconnectClient"))
    }
}

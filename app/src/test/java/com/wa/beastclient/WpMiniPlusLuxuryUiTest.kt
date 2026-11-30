package com.wa.beastclient

import android.content.Context
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.wa.beastclient.domain.accounts.BackupCenterManager
import com.wa.beastclient.domain.accounts.BackupScheduleInterval
import com.wa.beastclient.domain.notifications.SmartNotificationCategory
import com.wa.beastclient.domain.notifications.SmartNotificationManager
import com.wa.beastclient.domain.stealth.StealthMatrixManager
import com.wa.beastclient.domain.storage.StoragePerformanceManager
import com.wa.beastclient.ui.components.OwnProfileUi
import com.wa.beastclient.ui.screens.settings.DilSubPage
import com.wa.beastclient.ui.screens.settings.WpSettingsCategory
import com.wa.beastclient.ui.screens.settings.WpSettingsHubScreen
import com.wa.beastclient.ui.theme.LocaleHelper
import com.wa.beastclient.ui.theme.WhatsAppTheme
import com.wa.beastclient.ui.theme.WuppThemeMode
import com.wa.beastclient.ui.theme.colorsForTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WpMiniPlusLuxuryUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `all 22 themes resolve cleanly with custom RGB accents and pure black OLED invariant`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(22, WuppThemeMode.entries.size)

        val customPrimary = 0xFF14B8A6L
        val customSecondary = 0xFF0F766EL
        StealthMatrixManager.init(context)
        StealthMatrixManager.setCustomAccentColors(customPrimary, customSecondary)
        assertEquals(customPrimary, StealthMatrixManager.config.value.customAccentPrimaryArgb)
        assertEquals(customSecondary, StealthMatrixManager.config.value.customAccentSecondaryArgb)

        val customColors = colorsForTheme(
            mode = WuppThemeMode.CUSTOM_COLOR,
            customPrimaryArgb = customPrimary,
            customSecondaryArgb = customSecondary
        )
        assertEquals(Color(customPrimary), customColors.accentGreen)
        assertTrue(customColors.isDark)

        WuppThemeMode.entries.forEach { mode ->
            val normal = colorsForTheme(
                mode = mode,
                customPrimaryArgb = customPrimary,
                customSecondaryArgb = customSecondary
            )
            assertEquals(mode, normal.themeMode)

            val oled = colorsForTheme(
                mode = mode,
                pureBlackOled = true,
                customPrimaryArgb = customPrimary,
                customSecondaryArgb = customSecondary
            )
            assertTrue("Expected isDark=true for $mode with pureBlackOled", oled.isDark)
            assertEquals("Expected Color.Black appSurface for $mode", Color.Black, oled.appSurface)
            assertEquals("Expected Color.Black chatCanvas for $mode", Color.Black, oled.chatCanvas)
        }
    }

    @Test
    fun `smart notification manager filters categories and manages persisted history`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        SmartNotificationManager.init(context)
        SmartNotificationManager.clearHistory(context)

        SmartNotificationManager.updateConfig(context) {
            it.copy(
                smartFilteringEnabled = true,
                dmAlertsEnabled = true,
                groupAlertsEnabled = false,
                listenerCaptureEnabled = true,
                listenerConsentAccepted = false
            )
        }

        val cfg = SmartNotificationManager.config.value
        assertTrue(SmartNotificationManager.shouldAllowCategory(SmartNotificationCategory.DM, cfg))
        assertFalse(SmartNotificationManager.shouldAllowCategory(SmartNotificationCategory.GROUP, cfg))
        assertFalse(SmartNotificationManager.shouldAllowCategory(SmartNotificationCategory.LISTENER_CAPTURE, cfg))

        SmartNotificationManager.updateConfig(context) { it.copy(listenerConsentAccepted = true) }
        assertTrue(
            SmartNotificationManager.shouldAllowCategory(
                SmartNotificationCategory.LISTENER_CAPTURE,
                SmartNotificationManager.config.value
            )
        )

        SmartNotificationManager.recordNotification(
            context = context,
            category = SmartNotificationCategory.DM,
            sender = "Serhat",
            preview = "Merhaba Wp Mini Plus",
            timestampMs = 10_000L
        )
        SmartNotificationManager.recordNotification(
            context = context,
            category = SmartNotificationCategory.SYSTEM,
            sender = "Sistem",
            preview = "Bağlantı hazır",
            timestampMs = 20_000L
        )
        assertEquals(2, SmartNotificationManager.history.value.size)
        assertTrue(SmartNotificationManager.history.value.all { it.isUnread })

        SmartNotificationManager.markAllRead(context)
        assertTrue(SmartNotificationManager.history.value.none { it.isUnread })

        val firstId = SmartNotificationManager.history.value.first().id
        SmartNotificationManager.deleteEntry(context, firstId)
        assertEquals(1, SmartNotificationManager.history.value.size)

        SmartNotificationManager.clearHistory(context)
        assertTrue(SmartNotificationManager.history.value.isEmpty())
    }

    @Test
    fun `storage performance manager computes breakdown, updates config, and cleans cache`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        StoragePerformanceManager.init(context)

        val tempCache = File(context.cacheDir, "wupp_test_cache.tmp").apply {
            writeBytes(ByteArray(2048) { 7 })
        }
        assertTrue(tempCache.exists())

        val breakdown = StoragePerformanceManager.computeDetailedBreakdown(context)
        assertTrue(breakdown.cacheBytes >= 2048L)

        StoragePerformanceManager.updatePerfConfig(context) {
            it.copy(reducedMotionUi = true, autoCachePurgeEnabled = true, autoCachePurgeIntervalHours = 12)
        }
        assertTrue(StoragePerformanceManager.perfConfig.value.reducedMotionUi)
        assertTrue(StoragePerformanceManager.perfConfig.value.autoCachePurgeEnabled)

        val freed = StoragePerformanceManager.runCacheAndMemoryClean(context)
        assertTrue(freed >= 2048L)
        assertFalse(tempCache.exists())

        StoragePerformanceManager.updatePerfConfig(context) {
            it.copy(reducedMotionUi = false, autoCachePurgeEnabled = false)
        }
    }

    @Test
    fun `backup center manager creates, verifies, restores, schedules, and deletes local snapshots`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        BackupCenterManager.init(context)
        BackupCenterManager.history.value.toList().forEach { BackupCenterManager.deleteEntry(context, it) }

        val seedFile = File(context.filesDir, "wp_mini_plus_test_seed.txt").apply {
            writeText("Wp Mini Plus SG Edition Seed")
        }
        assertTrue(seedFile.exists())

        val snapshotRes = BackupCenterManager.createLocalSnapshot(context, triggerType = "TEST")
        assertTrue("Snapshot creation failed: ${snapshotRes.exceptionOrNull()}", snapshotRes.isSuccess)
        val entry = snapshotRes.getOrThrow()
        assertTrue(File(entry.filePath).exists())
        assertTrue(entry.archiveSha256.length >= 32)
        assertNotNull(BackupCenterManager.history.value.firstOrNull { it.id == entry.id })

        val verifyRes = BackupCenterManager.verifyEntry(context, entry)
        assertTrue(verifyRes.isSuccess)

        val restoreRes = BackupCenterManager.restoreFromEntry(context, entry)
        assertTrue(restoreRes.success)

        BackupCenterManager.setSchedule(context, BackupScheduleInterval.DAILY)
        assertEquals(BackupScheduleInterval.DAILY, BackupCenterManager.schedule.value)
        BackupCenterManager.setSchedule(context, BackupScheduleInterval.OFF)
        assertEquals(BackupScheduleInterval.OFF, BackupCenterManager.schedule.value)

        BackupCenterManager.deleteEntry(context, entry)
        assertFalse(File(entry.filePath).exists())
        assertTrue(BackupCenterManager.history.value.none { it.id == entry.id })
        seedFile.delete()
    }

    @Test
    fun `settings hub renders 13 luxury categories, developer profile, search filter, and centered turkish language page`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var selectedLanguage = LocaleHelper.LANG_SYSTEM

        composeTestRule.setContent {
            WhatsAppTheme(themeMode = WuppThemeMode.AMOLED, assetManager = context.assets) {
                val listState = rememberLazyListState()
                var activeCategory by remember { mutableStateOf<WpSettingsCategory?>(null) }

                if (activeCategory == WpSettingsCategory.DIL) {
                    DilSubPage(
                        bottomPadding = 16.dp,
                        currentLanguage = selectedLanguage,
                        onSelectLanguage = { selectedLanguage = it },
                        onBack = { activeCategory = null }
                    )
                } else {
                    WpSettingsHubScreen(
                        listState = listState,
                        bottomPadding = 16.dp,
                        ownProfile = OwnProfileUi(
                            name = "CEZALI 1GENÇ [S-G] ꪜ",
                            about = "SeRHaT GüNeR | Geliştirici"
                        ),
                        ownJid = "905468565538@s.whatsapp.net",
                        privacyActive = true,
                        appLockActive = true,
                        updateBadge = "Yeni",
                        onBackToChats = {},
                        onEditProfile = {},
                        onOpenQr = {},
                        onOpenCategory = { activeCategory = it }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        assertEquals(13, WpSettingsCategory.entries.size)
        composeTestRule.onNodeWithTag("settings_profile_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("CEZALI 1GENÇ [S-G] ꪜ").assertIsDisplayed()
        composeTestRule.onNodeWithText("SeRHaT GüNeR | Geliştirici").assertIsDisplayed()

        WpSettingsCategory.entries.forEach { cat ->
            composeTestRule
                .onNode(hasScrollToIndexAction())
                .performScrollToNode(hasTestTag("settings_category_${cat.key}"))
            composeTestRule.onNodeWithTag("settings_category_${cat.key}").assertIsDisplayed()
        }

        // Filter settings using search bar for Dil category
        composeTestRule.onNodeWithTag("settings_search_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_search_input").performTextInput("dil")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_category_dil").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // Verify DilSubPage shows 25 languages with Turkish centered and selectable
        val languages = LocaleHelper.SUPPORTED_LANGUAGES
        assertEquals(25, languages.size)
        assertEquals(LocaleHelper.LANG_TR, languages[languages.size / 2].code)

        composeTestRule.onNodeWithTag("lang_page_option_tr").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(LocaleHelper.LANG_TR, selectedLanguage)
    }
}

package com.wa.beastclient.core.links

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ResolveInfo
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExternalLinkRoutingTest {

    private lateinit var context: Context

    private class RecordingGateway(
        private val shouldSucceed: (Intent) -> Boolean = { true }
    ) : LinkIntentGateway {
        val launchedIntents = mutableListOf<Intent>()
        override fun startActivity(context: Context, intent: Intent): Boolean {
            launchedIntents += intent
            return shouldSucceed(intent)
        }
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        ExternalLinkCoordinator.dismissAllOverlays()
        ExternalLinkPreferences.resetForTesting(context)
    }

    @After
    fun tearDown() {
        ExternalLinkCoordinator.dismissAllOverlays()
        ExternalLinkPreferences.resetForTesting(context)
    }

    @Test
    fun `system default and preferred browser modes dispatch expected VIEW intents`() {
        val gateway = RecordingGateway()
        ExternalLinkPreferences.update(context) {
            it.copy(openMode = LinkOpenMode.SYSTEM_DEFAULT, warnOnUnencryptedHttp = true)
        }

        ExternalLinkCoordinator.openUrl(
            context = context,
            rawUrl = "https://website-with-animated-background-rzvm.b12sites.com/",
            gateway = gateway
        )
        assertEquals(1, gateway.launchedIntents.size)
        val defaultIntent = gateway.launchedIntents[0]
        assertEquals(Intent.ACTION_VIEW, defaultIntent.action)
        assertNull(defaultIntent.`package`)
        assertTrue(defaultIntent.hasCategory(Intent.CATEGORY_BROWSABLE))
        assertEquals(
            "https://website-with-animated-background-rzvm.b12sites.com/",
            defaultIntent.dataString
        )

        gateway.launchedIntents.clear()
        ExternalLinkPreferences.update(context) {
            it.copy(
                openMode = LinkOpenMode.PREFERRED_BROWSER,
                preferredBrowserPackage = "org.mozilla.firefox"
            )
        }
        ExternalLinkCoordinator.openUrl(
            context = context,
            rawUrl = "https://github.com/hanzalaramz/Wupp",
            gateway = gateway
        )
        assertEquals(1, gateway.launchedIntents.size)
        assertEquals("org.mozilla.firefox", gateway.launchedIntents[0].`package`)
    }

    @Test
    fun `preferred browser falls back to system default and chooser when target unavailable`() {
        val gateway = RecordingGateway { intent ->
            intent.`package` != "com.android.chrome" && intent.action != Intent.ACTION_VIEW
        }

        val opened = ExternalLinkCoordinator.openInExternalBrowser(
            context = context,
            normalizedUrl = "https://wupp.app/about",
            browserPackage = "com.android.chrome",
            gateway = gateway
        )

        assertTrue(opened)
        assertEquals(3, gateway.launchedIntents.size)
        assertEquals("com.android.chrome", gateway.launchedIntents[0].`package`)
        assertEquals(Intent.ACTION_VIEW, gateway.launchedIntents[1].action)
        assertNull(gateway.launchedIntents[1].`package`)
        assertEquals(Intent.ACTION_CHOOSER, gateway.launchedIntents[2].action)
    }

    @Test
    fun `unencrypted http, ask every time, in-app viewer, and invalid urls update overlay state safely`() {
        val gateway = RecordingGateway()
        ExternalLinkPreferences.update(context) {
            it.copy(openMode = LinkOpenMode.SYSTEM_DEFAULT, warnOnUnencryptedHttp = true)
        }

        ExternalLinkCoordinator.openUrl(context, "http://example.com/news", gateway = gateway)
        assertTrue(gateway.launchedIntents.isEmpty())
        assertEquals("http://example.com/news", ExternalLinkCoordinator.overlayState.value.chooserUrl)

        ExternalLinkCoordinator.dismissAllOverlays()
        ExternalLinkPreferences.update(context) {
            it.copy(openMode = LinkOpenMode.IN_APP_BROWSER)
        }
        ExternalLinkCoordinator.openUrl(context, "https://example.com/page", gateway = gateway)
        assertTrue(gateway.launchedIntents.isEmpty())
        assertEquals("https://example.com/page", ExternalLinkCoordinator.overlayState.value.inAppViewerUrl)

        ExternalLinkCoordinator.dismissAllOverlays()
        ExternalLinkCoordinator.openUrl(context, "javascript:alert(1)", gateway = gateway)
        assertTrue(gateway.launchedIntents.isEmpty())
        assertNotNull(ExternalLinkCoordinator.overlayState.value.invalidLinkReason)
    }

    @Test
    fun `email and dialer helpers construct mailto and tel intents`() {
        val gateway = RecordingGateway()
        assertTrue(
            ExternalLinkCoordinator.openEmail(
                context = context,
                email = "cezali.1genc@gmail.com",
                subject = "Wupp",
                gateway = gateway
            )
        )
        assertEquals(Intent.ACTION_SENDTO, gateway.launchedIntents[0].action)
        assertTrue(gateway.launchedIntents[0].dataString!!.startsWith("mailto:cezali.1genc%40gmail.com"))

        gateway.launchedIntents.clear()
        assertTrue(
            ExternalLinkCoordinator.openDialer(
                context = context,
                phone = "+90 546 856 55 38",
                gateway = gateway
            )
        )
        assertEquals(Intent.ACTION_DIAL, gateway.launchedIntents[0].action)
        assertEquals("tel:+905468565538", gateway.launchedIntents[0].dataString)
    }

    @Test
    fun `queryInstalledBrowsers sorts known browsers by priority and excludes self`() {
        val shadowPm = shadowOf(context.packageManager)
        val probe = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
        }

        fun makeResolveInfo(pkg: String, name: String): ResolveInfo = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = pkg
                this.name = "$pkg.BrowserActivity"
            }
            nonLocalizedLabel = name
        }

        shadowPm.addResolveInfoForIntent(probe, makeResolveInfo(context.packageName, "Wupp"))
        shadowPm.addResolveInfoForIntent(probe, makeResolveInfo("com.microsoft.emmx", "Microsoft Edge"))
        shadowPm.addResolveInfoForIntent(probe, makeResolveInfo("org.mozilla.firefox", "Mozilla Firefox"))
        shadowPm.addResolveInfoForIntent(probe, makeResolveInfo("com.android.chrome", "Google Chrome"))
        shadowPm.addResolveInfoForIntent(probe, makeResolveInfo("com.custom.zeta", "Zeta Browser"))

        val browsers = ExternalLinkPreferences.queryInstalledBrowsers(context)
        assertFalse(browsers.any { it.packageName == context.packageName })
        assertEquals(
            listOf("com.android.chrome", "org.mozilla.firefox", "com.microsoft.emmx", "com.custom.zeta"),
            browsers.map { it.packageName }
        )
    }
}

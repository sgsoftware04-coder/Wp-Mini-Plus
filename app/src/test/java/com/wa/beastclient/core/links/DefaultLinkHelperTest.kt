package com.wa.beastclient.core.links

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.verify.domain.DomainVerificationUserState
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import com.wa.beastclient.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DefaultLinkHelperTest {

    @Test
    fun `buildAssetLinksJson produces valid statement matching package and sha256`() {
        val sampleSha = "AA:BB:CC:DD:EE:FF:00:11:22:33:44:55:66:77:88:99:AA:BB:CC:DD:EE:FF:00:11:22:33:44:55:66:77:88:99"
        val json = DefaultLinkHelper.buildAssetLinksJson("com.wupp.app", sampleSha)

        val validReport = DefaultLinkHelper.validateAssetLinksJson(
            rawJson = json,
            expectedPackageName = "com.wupp.app",
            expectedSha256 = sampleSha.lowercase()
        )
        assertTrue(validReport.isValidJson)
        assertTrue(validReport.hasHandleAllUrlsRelation)
        assertTrue(validReport.packageMatches)
        assertTrue(validReport.fingerprintMatches)
        assertTrue(validReport.isVerifiedMatch)
        assertTrue(validReport.issues.isEmpty())

        val wrongPkgReport = DefaultLinkHelper.validateAssetLinksJson(
            rawJson = json,
            expectedPackageName = "com.other.app",
            expectedSha256 = sampleSha
        )
        assertFalse(wrongPkgReport.packageMatches)
        assertFalse(wrongPkgReport.isVerifiedMatch)

        val badJsonReport = DefaultLinkHelper.validateAssetLinksJson(
            rawJson = "{not-an-array",
            expectedPackageName = "com.wupp.app",
            expectedSha256 = sampleSha
        )
        assertFalse(badJsonReport.isValidJson)
        assertFalse(badJsonReport.isVerifiedMatch)
    }

    @Test
    fun `mapDomainStates accurately maps Android 12 verification states and pre-S fallback`() {
        val snapshot = DefaultLinkHelper.mapDomainStates(
            hostToStateMap = mapOf(
                "wupp.app" to DomainVerificationUserState.DOMAIN_STATE_VERIFIED,
                "website-with-animated-background-rzvm.b12sites.com" to DomainVerificationUserState.DOMAIN_STATE_SELECTED,
                "unverified.example" to DomainVerificationUserState.DOMAIN_STATE_NONE
            ),
            signingSha256 = "AB:CD",
            isLinkHandlingAllowed = true,
            supportsDomainVerificationApi = true
        )

        assertTrue(snapshot.supportsDomainVerificationApi)
        assertTrue(snapshot.isLinkHandlingAllowed)
        assertEquals(3, snapshot.items.size)
        assertTrue(snapshot.items.first { it.domain == "wupp.app" }.isVerified)
        assertTrue(snapshot.items.first { it.domain == "website-with-animated-background-rzvm.b12sites.com" }.isVerified)
        assertFalse(snapshot.items.first { it.domain == "unverified.example" }.isVerified)

        val preSSnapshot = DefaultLinkHelper.mapDomainStates(
            hostToStateMap = emptyMap(),
            signingSha256 = "AB:CD",
            isLinkHandlingAllowed = true,
            supportsDomainVerificationApi = false
        )
        assertFalse(preSSnapshot.supportsDomainVerificationApi)
        assertEquals(DefaultLinkHelper.ASSOCIATED_DOMAINS.size, preSSnapshot.items.size)
        assertTrue(preSSnapshot.items.none { it.isVerified })
    }

    @Test
    fun `openDefaultLinkSettingsDetailed routes to OpenByDefault on API 31+ and falls back cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dispatched = mutableListOf<Intent>()

        val primaryRoute = DefaultLinkHelper.openDefaultLinkSettingsDetailed(
            context = context,
            sdkInt = Build.VERSION_CODES.S,
            intentDispatcher = { intent ->
                dispatched += intent
                true
            }
        )
        assertEquals(DefaultSettingsRoute.OPEN_BY_DEFAULT, primaryRoute)
        assertEquals(1, dispatched.size)
        assertEquals(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS, dispatched[0].action)
        assertEquals("package:${context.packageName}", dispatched[0].dataString)
        assertTrue((dispatched[0].flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)

        dispatched.clear()
        val fallbackRoute = DefaultLinkHelper.openDefaultLinkSettingsDetailed(
            context = context,
            sdkInt = Build.VERSION_CODES.S,
            intentDispatcher = { intent ->
                dispatched += intent
                intent.action == Settings.ACTION_APPLICATION_DETAILS_SETTINGS
            }
        )
        assertEquals(DefaultSettingsRoute.APPLICATION_DETAILS, fallbackRoute)
        assertEquals(2, dispatched.size)
        assertEquals(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS, dispatched[0].action)
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, dispatched[1].action)

        dispatched.clear()
        val preSRoute = DefaultLinkHelper.openDefaultLinkSettingsDetailed(
            context = context,
            sdkInt = Build.VERSION_CODES.R,
            intentDispatcher = { intent ->
                dispatched += intent
                true
            }
        )
        assertEquals(DefaultSettingsRoute.APPLICATION_DETAILS, preSRoute)
        assertEquals(1, dispatched.size)
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, dispatched[0].action)
    }

    @Test
    fun `manifest resolves MainActivity for wupp scheme and associated App Links domains`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pm = context.packageManager

        val uris = listOf(
            "wupp://about",
            "https://wupp.app/legal",
            "http://wupp.app/links",
            "https://website-with-animated-background-rzvm.b12sites.com/"
        )

        for (raw in uris) {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(raw)).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                `package` = context.packageName
            }
            val matches = pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
            assertTrue("Expected MainActivity to match $raw", matches.any {
                it.activityInfo.name == MainActivity::class.java.name
            })
        }
    }
}

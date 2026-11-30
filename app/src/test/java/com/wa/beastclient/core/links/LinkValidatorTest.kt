package com.wa.beastclient.core.links

import android.content.Intent
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LinkValidatorTest {

    @Test
    fun `valid https and www urls normalize cleanly`() {
        val site = LinkValidator.validateAndNormalizeUrl(
            "https://website-with-animated-background-rzvm.b12sites.com/"
        )
        assertTrue(site is LinkValidationResult.Valid)
        site as LinkValidationResult.Valid
        assertTrue(site.isHttps)
        assertEquals("website-with-animated-background-rzvm.b12sites.com", site.host)

        val www = LinkValidator.validateAndNormalizeUrl("www.example.com/path.")
        assertTrue(www is LinkValidationResult.Valid)
        assertEquals("https://www.example.com/path", (www as LinkValidationResult.Valid).normalizedUrl)
    }

    @Test
    fun `unsafe and malformed urls are rejected`() {
        val blocked = listOf(
            "",
            "   ",
            "javascript:alert(1)",
            "file:///data/local/tmp/secret",
            "data:text/html,<script>alert(1)</script>",
            "intent://scan/#Intent;end",
            "https://user:pass@example.com/phish",
            "https://bad host.com",
            "ftp://example.com/file"
        )
        for (raw in blocked) {
            val res = LinkValidator.validateAndNormalizeUrl(raw)
            assertTrue("Expected invalid for $raw", res is LinkValidationResult.Invalid)
            assertFalse(LinkValidator.isSafeHttpOrHttps(raw))
        }
    }

    @Test
    fun `incoming app links route safely without crashing`() {
        val aboutIntent = Intent(Intent.ACTION_VIEW, Uri.parse("wupp://about"))
        val aboutAction = LinkValidator.validateIncomingAppLink(aboutIntent)
        assertTrue(aboutAction is IncomingLinkAction.OpenAboutAndLegal)
        assertEquals("developer_profile", (aboutAction as IncomingLinkAction.OpenAboutAndLegal).sectionKey)

        val legalIntent = Intent(Intent.ACTION_VIEW, Uri.parse("wupp://legal/privacy_policy"))
        val legalAction = LinkValidator.validateIncomingAppLink(legalIntent)
        assertEquals("privacy_policy", (legalAction as IncomingLinkAction.OpenAboutAndLegal).sectionKey)

        val chatIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/905468565538"))
        val chatAction = LinkValidator.validateIncomingAppLink(chatIntent)
        assertTrue(chatAction is IncomingLinkAction.OpenChatPhone)
        assertEquals("905468565538", (chatAction as IncomingLinkAction.OpenChatPhone).digits)

        val badIntent = Intent(Intent.ACTION_VIEW, Uri.parse("javascript:evil()"))
        assertTrue(LinkValidator.validateIncomingAppLink(badIntent) is IncomingLinkAction.Ignore)
    }
}

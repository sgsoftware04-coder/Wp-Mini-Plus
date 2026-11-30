package com.wa.beastclient.data.links

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.wa.beastclient.data.db.WaDao
import com.wa.beastclient.data.db.WaUiDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LinkMetadataRepositoryTest {

    private lateinit var db: WaUiDatabase
    private lateinit var dao: WaDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, WaUiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.waDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `recordLinkAccess inserts and increments count while preserving title and favicon`() = runBlocking {
        val url = "https://website-with-animated-background-rzvm.b12sites.com/"
        dao.recordLinkAccess(
            normalizedUrl = url,
            host = "website-with-animated-background-rzvm.b12sites.com",
            scheme = "https",
            openMode = "IN_APP_BROWSER",
            title = "CEZALI 1GENÇ Portfolio",
            faviconUrl = "https://website-with-animated-background-rzvm.b12sites.com/favicon.ico",
            accessedAt = 1000L
        )

        dao.recordLinkAccess(
            normalizedUrl = url,
            host = "website-with-animated-background-rzvm.b12sites.com",
            scheme = "https",
            openMode = "PREFERRED_BROWSER",
            title = "",
            faviconUrl = "",
            accessedAt = 2500L
        )

        val stored = dao.getLinkMetadata(url)
        assertNotNull(stored)
        assertEquals("CEZALI 1GENÇ Portfolio", stored!!.title)
        assertEquals("https://website-with-animated-background-rzvm.b12sites.com/favicon.ico", stored.faviconUrl)
        assertEquals(2, stored.accessCount)
        assertEquals(1000L, stored.firstAccessedAt)
        assertEquals(2500L, stored.lastAccessedAt)
        assertEquals("PREFERRED_BROWSER", stored.openMode)
    }

    @Test
    fun `updateLinkMetadataTitleAndFavicon and delete operations update flow`() = runBlocking {
        val url = "https://github.com/hanzalaramz/Wupp"
        dao.recordLinkAccess(
            normalizedUrl = url,
            host = "github.com",
            scheme = "https",
            openMode = "SYSTEM_DEFAULT",
            title = "",
            faviconUrl = "https://github.com/favicon.ico",
            accessedAt = 5000L
        )

        dao.updateLinkMetadataTitleAndFavicon(
            normalizedUrl = url,
            title = "hanzalaramz/Wupp",
            faviconUrl = "https://github.githubassets.com/favicons/favicon.svg"
        )

        val listAfterUpdate = dao.observeRecentLinkMetadata(10).first()
        assertEquals(1, listAfterUpdate.size)
        assertEquals("hanzalaramz/Wupp", listAfterUpdate.first().title)
        assertEquals("https://github.githubassets.com/favicons/favicon.svg", listAfterUpdate.first().faviconUrl)

        dao.deleteLinkMetadata(url)
        assertNull(dao.getLinkMetadata(url))
    }

    @Test
    fun `html metadata parser extracts title and resolves relative favicon url`() {
        val html = """
            <html>
              <head>
                <title>  Wupp &amp; Companion Client  </title>
                <link rel="shortcut icon" href="/assets/favicon.png" />
                <link rel="apple-touch-icon" href="/assets/apple-touch.png" />
              </head>
            </html>
        """.trimIndent()

        val parsed = LinkMetadataFetcher.parseHtmlMetadata("https://wupp.app/docs", html)
        assertEquals("Wupp & Companion Client", parsed.title)
        assertTrue(parsed.faviconUrl == "https://wupp.app/assets/apple-touch.png")
    }
}

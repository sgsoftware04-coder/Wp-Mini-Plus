package com.wa.beastclient.domain.accounts

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DataMigrationManagerTest {

    @Test
    fun `export and import backup preserves databases and shared preferences with SHA256 verification`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dataRoot = context.filesDir.parentFile ?: context.filesDir
        val rustDb = File(context.filesDir, "wa_rust.db").apply {
            parentFile?.mkdirs()
            writeText("rust-sqlite-state-v1")
        }
        val uiDb = File(File(dataRoot, "databases"), "wa_ui.db").apply {
            parentFile?.mkdirs()
            writeText("room-ui-db-v10")
        }
        val prefs = File(File(dataRoot, "shared_prefs"), "wp_mini_plus_prefs.xml").apply {
            parentFile?.mkdirs()
            writeText("<map><boolean name=\"ok\" value=\"true\"/></map>")
        }

        val backupZip = File(context.cacheDir, "wp-mini-plus-migration-test.zip")
        val exportSummary = DataMigrationManager.exportBackupArchive(context, Uri.fromFile(backupZip))
        assertTrue(exportSummary.sha256Verified)
        assertTrue(exportSummary.fileCount >= 3)
        assertTrue(backupZip.exists())

        val inspected = DataMigrationManager.inspectBackupArchive(context, Uri.fromFile(backupZip))
        assertTrue(inspected.sha256Verified)
        assertEquals(exportSummary.fileCount, inspected.fileCount)

        // Wipe local files and restore from archive
        rustDb.delete()
        uiDb.delete()
        prefs.delete()
        assertFalse(rustDb.exists())
        assertFalse(uiDb.exists())

        val importResult = DataMigrationManager.importBackupArchive(context, Uri.fromFile(backupZip))
        assertTrue(importResult.success)
        assertTrue(importResult.restoredFiles >= 3)
        assertEquals("rust-sqlite-state-v1", rustDb.readText())
        assertEquals("room-ui-db-v10", uiDb.readText())
        assertTrue(prefs.readText().contains("ok"))

        backupZip.delete()
    }

    @Test
    fun `import rejects tampered zip and path traversal entries`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val evilZip = File(context.cacheDir, "evil-traversal.zip")
        ZipOutputStream(FileOutputStream(evilZip)).use { zip ->
            zip.putNextEntry(ZipEntry("../../etc/passwd"))
            zip.write("bad".toByteArray())
            zip.closeEntry()
        }

        val result = DataMigrationManager.importBackupArchive(context, Uri.fromFile(evilZip))
        assertFalse(result.success)
        assertTrue(result.message.contains("Güvensiz"))
        evilZip.delete()
    }
}

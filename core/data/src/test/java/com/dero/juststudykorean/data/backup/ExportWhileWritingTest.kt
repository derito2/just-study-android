package com.dero.juststudykorean.data.backup

import android.content.Context
import android.net.Uri
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.db.JustStudyDatabase
import com.dero.juststudykorean.data.documents.DocumentFiles
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.io.OutputStream
import java.util.Random

/** A1 (audit of Dec 28): a backup made while a PDF or Notes is processed must be importable. Invented text only. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class ExportWhileWritingTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val db = Room.inMemoryDatabaseBuilder(context, JustStudyDatabase::class.java).setDriver(AndroidSQLiteDriver()).build()
    private val files = DocumentFiles(context).also { File(context.filesDir, BackupFormat.FILES_DIR).deleteRecursively() }

    @After
    fun close() = db.close()

    @Test
    fun aTextRewrittenDuringTheExportDoesNotBreakTheBackup() = runBlocking {
        val random = Random(1) // does not compress: the exporter is still on the first file when the second one changes
        files.writeExtracted(1, "{\"pages\":[],\"x\":\"" + CharArray(400_000) { 'a' + random.nextInt(26) }.concatToString() + "\"}")
        files.writeExtracted(2, "{\"pages\":[],\"x\":\"before\"}")
        val after = "{\"pages\":[],\"x\":\"after\"}"
        val out = File(context.cacheDir, "live.zip")
        val uri = Uri.parse("content://test/live.zip")
        val sink = out.outputStream()
        var written = 0L
        var changed = false
        shadowOf(context.contentResolver).registerOutputStream(uri, object : OutputStream() {
            override fun write(b: Int) = write(byteArrayOf(b.toByte()), 0, 1)
            override fun write(b: ByteArray, off: Int, len: Int) {
                sink.write(b, off, len)
                written += len
                if (!changed && written > 200_000) { changed = true; files.writeExtracted(2, after) }
            }
            override fun close() = sink.close()
        })
        val exported = BackupExporter(context, db).export(uri)
        assertTrue("changed during the export", changed)
        assertTrue("$exported", exported is ExportResult.Ok)
        val imported = BackupImporter(context, db).import(Uri.fromFile(out))
        assertTrue("$imported", imported is ImportResult.Ok)
        assertEquals(after, files.extracted(2).readText())
    }
}

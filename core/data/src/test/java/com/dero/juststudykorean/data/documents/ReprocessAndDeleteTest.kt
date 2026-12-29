package com.dero.juststudykorean.data.documents

import android.content.Context
import android.content.ContextWrapper
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.backup.BackupFormat
import com.dero.juststudykorean.data.db.JustStudyDatabase
import com.dero.juststudykorean.data.flashcards.FlashcardRepository
import com.dero.juststudykorean.data.notes.NotesSource
import com.dero.juststudykorean.data.processing.ProcessingQueue
import com.dero.juststudykorean.data.processing.UploadResult
import com.dero.juststudykorean.data.progress.ProgressRepository
import com.dero.juststudykorean.data.time.FixedClock
import com.dero.juststudykorean.pdf.PageContent
import com.dero.juststudykorean.pdf.ParsedDocument
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException
import java.time.Instant
import java.time.ZoneId

/** What you had stays when reprocessing or deleting a PDF doesn't end well (audit of Dec 28: A8, A9). Invented data only. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class ReprocessAndDeleteTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val clock = FixedClock(Instant.parse("2026-11-09T12:00:00Z"), ZoneId.of("America/Mexico_City"))
    private val db = Room.inMemoryDatabaseBuilder(context, JustStudyDatabase::class.java).setDriver(AndroidSQLiteDriver()).build()
    private val files = DocumentFiles(context).also { File(context.filesDir, BackupFormat.FILES_DIR).deleteRecursively() }
    @Volatile private var onNotes: () -> Unit = {}
    private val notes = NotesSource(object : ContextWrapper(context) { override fun getFilesDir(): File { onNotes(); return super.getFilesDir() } })
    private val progress = ProgressRepository(db, clock)
    private val indexer = DocumentIndexer(db, clock, progress, notes, files)
    private var reader: (File) -> ParsedDocument = { goldenParsed("Korean_Notes_Example") }
    private val queue = ProcessingQueue(db, clock, progress, files, indexer) { reader(it) }
    private val repo = DocumentRepository(db, clock, notes, files, indexer, FlashcardRepository(db, clock, progress, notes), queue)

    @After fun close() = db.close()

    private suspend fun upload(tag: String) = (queue.upload("%PDF-1.4\n% $tag\n".toByteArray().inputStream(), "$tag.pdf") as UploadResult.Queued).documentId

    @Test
    fun aReprocessThatFailsKeepsTheWordsYouAdded() = runBlocking {
        val text = "Vocabulary list of the lesson, invented for this test only\n사과\napple"
        val good: (File) -> ParsedDocument = { ParsedDocument(1, listOf(PageContent(1, text, emptyList(), "Vocabulary", emptyList(), 0, text.length)), text.length, 0, 0, listOf("a warning")) }
        reader = good
        val id = upload("messy"); queue.runAll()
        files.writeExtracted(id, files.extracted(id).readText().replace("\\napple", "\\napple\\n사과 = apple")) // what accepting a messy pair writes
        indexer.index(id)
        val before = db.documentsDao().all().single(); val rows = db.notesFtsDao().count()

        reader = { throw IOException("write failed: ENOSPC (No space left on device)") }
        repo.reprocess(id); queue.runAll()
        assertEquals(before.copy(errorMessage = "Unexpected error while processing the PDF. Nothing changed."), db.documentsDao().all().single())
        assertEquals(rows, db.notesFtsDao().count())
        assertTrue("사과 = apple" in files.extracted(id).readText())
        assertTrue("it is not taken again by itself", db.processingJobsDao().all().isEmpty())

        reader = good
        repo.reprocess(id); queue.runAll()
        assertEquals("the notice goes when it works", before, db.documentsDao().all().single())
        assertTrue("사과 = apple" in files.extracted(id).readText())
    }

    /** Notes writes another PDF under the same document and looks at the state to put the one before back. */
    @Test
    fun aPdfReplacedByOneThatCannotBeReadIsNotReady() = runBlocking {
        val id = upload("notes"); queue.runAll()
        reader = { throw IOException("read error") }
        val other = File(context.cacheDir, "other.pdf").apply { writeText("%PDF-1.4\n% other\n") }
        repo.replacePdf(id, other); queue.runAll()
        assertEquals("failed", db.documentsDao().all().single().status)
    }

    @Test
    fun aDeleteCutShortKeepsTheOtherPdfsGrammar() = runBlocking {
        val keep = upload("keep"); queue.runAll()
        reader = { goldenParsed("Vocab_cafe_y_comida") }
        val gone = upload("gone"); queue.runAll()
        val grammar = db.grammarPointsDao().all().count { it.documentId == keep }
        assertTrue(grammar > 0)
        val job = launch(Dispatchers.Default, CoroutineStart.LAZY) { repo.delete(gone, withCards = false) }
        var cut = false
        onNotes = { if (Thread.currentThread().stackTrace.any { "storeGrammar" in it.className }) { cut = true; job.cancel() } } // the app closes here
        job.start(); job.join(); onNotes = {}
        assertTrue("the cut happened", cut)
        assertEquals(grammar, db.grammarPointsDao().all().count { it.documentId == keep })
    }
}

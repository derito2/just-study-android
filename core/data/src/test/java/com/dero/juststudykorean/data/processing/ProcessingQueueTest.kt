package com.dero.juststudykorean.data.processing

import android.content.Context
import android.content.ContextWrapper
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.backup.BackupFormat
import com.dero.juststudykorean.data.db.JustStudyDatabase
import com.dero.juststudykorean.data.documents.DocumentFiles
import com.dero.juststudykorean.data.documents.DocumentIndexer
import com.dero.juststudykorean.data.documents.DocumentRepository
import com.dero.juststudykorean.data.documents.STAGE_CHUNKING
import com.dero.juststudykorean.data.documents.STAGE_EXTRACTING
import com.dero.juststudykorean.data.documents.STAGE_INDEXING
import com.dero.juststudykorean.data.documents.goldenParsed
import com.dero.juststudykorean.data.flashcards.FlashcardRepository
import com.dero.juststudykorean.data.notes.NotesSource
import com.dero.juststudykorean.data.progress.ProgressRepository
import com.dero.juststudykorean.data.time.FixedClock
import com.dero.juststudykorean.korean.coach.topicName
import com.dero.juststudykorean.korean.referencePoints
import com.dero.juststudykorean.pdf.ParsedDocument
import com.dero.juststudykorean.pdf.PdfError
import com.dero.juststudykorean.pdf.SCANNED_MESSAGE
import com.dero.juststudykorean.pdf.imagesMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.CoroutineContext

/** The queue's risks 1–4 of the phase plan, with MuPDF replaced by the golden pages (it is checked on the phone). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class ProcessingQueueTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val clock = FixedClock(Instant.parse("2026-11-09T12:00:00Z"), ZoneId.of("America/Mexico_City"))
    private lateinit var db: JustStudyDatabase
    private lateinit var files: DocumentFiles
    private lateinit var notes: NotesSource
    private lateinit var indexer: DocumentIndexer
    private val parses = AtomicInteger()
    /** What the next parse gives: a document's golden pages, or an error. */
    private var reader: (File) -> ParsedDocument = { parses.incrementAndGet(); goldenParsed("Korean_Notes_Example") }
    /** Runs whenever [files] looks for its folder. */
    @Volatile private var onFiles: () -> Unit = {}
    private lateinit var queue: ProcessingQueue
    private lateinit var repo: DocumentRepository

    @Before
    fun open() {
        File(context.filesDir, BackupFormat.FILES_DIR).deleteRecursively()
        db = Room.inMemoryDatabaseBuilder(context, JustStudyDatabase::class.java).setDriver(AndroidSQLiteDriver()).build()
        files = DocumentFiles(object : ContextWrapper(context) {
            override fun getFilesDir(): File { onFiles(); return super.getFilesDir() }
        })
        notes = NotesSource(context)
        val progress = ProgressRepository(db, clock)
        indexer = DocumentIndexer(db, clock, progress, notes, files)
        queue = ProcessingQueue(db, clock, progress, files, indexer) { reader(it) }
        repo = DocumentRepository(db, clock, notes, files, indexer, FlashcardRepository(db, clock, progress, notes), queue)
    }

    @After
    fun close() = db.close()

    private fun pdf(tag: String) = "%PDF-1.4\n% $tag\n".toByteArray()

    private suspend fun upload(tag: String, name: String = "$tag.pdf") =
        (queue.upload(pdf(tag).inputStream(), name) as UploadResult.Queued).documentId

    /** Every row the document can have, by table (none left after a failure or a delete). */
    private suspend fun rows(id: Long) = mapOf(
        "grammar_points" to db.grammarPointsDao().all().count { it.documentId == id },
        "notes_fts" to db.notesFtsDao().forDocument(id).size,
        "document_topics" to db.documentTopicsDao().all().count { it.documentId == id },
        "processing_jobs" to listOfNotNull(db.processingJobsDao().get(id)).size,
    )

    @Test
    fun resumesFromLastStage() = runBlocking {
        val id = upload("notes")
        // ColorOS kills the app when CHUNKING starts: EXTRACTING and PARSING are saved, the rest is not.
        runCatching {
            coroutineScope { launch { queue.runAll { _, stage -> if (stage == STAGE_CHUNKING) this@coroutineScope.cancel() } } }
        }.exceptionOrNull()?.let { assertTrue(it is CancellationException) }
        assertEquals(STAGE_CHUNKING, db.processingJobsDao().get(id)!!.stage)
        assertEquals("processing", db.documentsDao().all().single().status)

        queue.runAll()
        val doc = db.documentsDao().all().single()
        assertEquals("ready", doc.status)
        assertEquals("MuPDF read it once", 1, parses.get())
        val chunks = notes.chunks(doc)
        assertEquals(mapOf("grammar_points" to chunks.sumOf { referencePoints(it).size }, "notes_fts" to chunks.size,
            "document_topics" to chunks.filter { it.topic != "General" }.map { topicName(it).lowercase() }.distinct().size, "processing_jobs" to 0), rows(id))
        // A stage run twice (killed after its work, before saving the next stage) writes the same rows again.
        indexer.storeGrammar(id); indexer.index(id); indexer.syncTopics(id)
        assertEquals(rows(id), rows(id).also { indexer.storeGrammar(id) })
        assertEquals(chunks.sumOf { referencePoints(it).size }, rows(id)["grammar_points"])
    }

    /** D0236-6: after an update your documents are read again without the PDF, and keep what you had. */
    @Test
    fun anUpdatedReaderReadsYourDocumentsAgainWithoutThePdf() = runBlocking {
        val first = upload("first")
        val second = upload("second")
        queue.runAll()
        val before = listOf(first, second).map { rows(it) }
        val text = files.extracted(first).readText()
        db.grammarPointsDao().all().forEach { db.grammarPointsDao().delete(it) } // as an older reader left it
        db.notesFtsDao().deleteAll()
        db.documentsDao().all().forEach { db.documentsDao().update(it.copy(warnings = "[\"Page 2 has no text\"]")) }

        queue.readAgain()
        assertEquals("they can be studied meanwhile", listOf("ready", "ready"), db.documentsDao().all().map { it.status })
        queue.runAll()

        assertEquals(before, listOf(first, second).map { rows(it) })
        assertEquals("MuPDF did not read them again", 2, parses.get())
        assertEquals(text, files.extracted(first).readText())
        assertEquals(List(2) { "[\"Page 2 has no text\"]" }, db.documentsDao().all().map { it.warnings })
        assertEquals(listOf("ready", "ready"), db.documentsDao().all().map { it.status })
        assertFalse(queue.hasWork())
    }

    @Test
    fun samePdfTwiceIsRejected() = runBlocking {
        upload("same")
        val again = queue.upload(pdf("same").inputStream(), "renamed.pdf")
        assertEquals(UploadResult.Rejected(ALREADY_IN_LIBRARY), again)
        assertEquals(1, db.documentsDao().all().size)
        assertEquals(1, File(context.filesDir, "${BackupFormat.FILES_DIR}/pdfs").listFiles()!!.size)
        assertEquals(UploadResult.Rejected("The file is not a valid PDF."), queue.upload("hello".byteInputStream(), "fake.pdf"))
        assertEquals(UploadResult.Rejected("Only .pdf files are accepted."), queue.upload(pdf("x").inputStream(), "notes.docx"))
    }

    @Test
    fun deleteWhileProcessingCancelsCleanly() = runBlocking {
        val inside = CountDownLatch(1)
        val release = CountDownLatch(1)
        val first = upload("first")
        val second = upload("second")
        reader = { file ->
            if (parses.incrementAndGet() == 1) { inside.countDown(); release.await(5, TimeUnit.SECONDS) }
            goldenParsed(if (file.name == db.run { runBlocking { documentsDao().all() } }.first { it.id == second }.storedName) "Vocab_cafe_y_comida" else "Korean_Notes_Example")
        }
        val run = async(Dispatchers.Default) { queue.runAll() }
        withContext(Dispatchers.IO) { inside.await(5, TimeUnit.SECONDS) }
        val delete = async(Dispatchers.Default) { repo.delete(first, withCards = false) }
        release.countDown() // MuPDF returns; the cancelled stage must not write anything
        delete.await()
        run.await()
        assertTrue(db.documentsDao().all().none { it.id == first })
        assertEquals(mapOf("grammar_points" to 0, "notes_fts" to 0, "document_topics" to 0, "processing_jobs" to 0), rows(first))
        assertFalse(files.extracted(first).exists())
        assertEquals(1, File(context.filesDir, "${BackupFormat.FILES_DIR}/pdfs").listFiles()!!.size)
        assertEquals("the other one goes on", "ready", db.documentsDao().all().single { it.id == second }.status)
        assertTrue(rows(second).getValue("notes_fts") > 0)
        // Deleting a ready document leaves no topic that nothing uses.
        repo.delete(second, withCards = false)
        assertEquals(0, db.topicsDao().all().size)
    }

    /** Waits for a step of the other side, never for a time; the limit only keeps a broken test from hanging. */
    private fun until(what: String, reached: () -> Boolean) {
        val limit = System.nanoTime() + TimeUnit.SECONDS.toNanos(30)
        while (!reached()) { check(System.nanoTime() < limit) { "never: $what" }; Thread.sleep(1) }
    }

    /**
     * Deletes a document at an exact step of its processing (issue #163), with each side waiting for the other's steps:
     * if the work goes on while it is deleted, it writes the index after the delete has cleared it and the topics after
     * the document is gone. A work that is stopped ([stopped]) waits for nothing.
     */
    private inner class Steps {
        val works = CopyOnWriteArrayList<Job>()
        @Volatile var chunking = false
        @Volatile var cleared = false
        @Volatile var indexed = false
        @Volatile var deleted = false
        @Volatile var next = false // runAll is already with the other document
        fun stopped() = next || works.last().isCancelled

        fun stage(stage: String) = when (stage) {
            STAGE_CHUNKING -> { chunking = true; until("cleared") { cleared || stopped() } }
            STAGE_INDEXING -> { indexed = true; until("deleted") { deleted || stopped() } }
            else -> Unit
        }

        suspend fun delete(id: Long) {
            // deleteExtracted comes right after discard has cleared the rows.
            onFiles = {
                if (!cleared && Thread.currentThread().stackTrace.any { it.methodName == "deleteExtracted" }) { cleared = true; until("indexed") { indexed || stopped() } }
            }
            repo.delete(id, withCards = false)
            deleted = true
        }

        suspend fun check(first: Long, second: Long) {
            assertTrue(db.documentsDao().all().none { it.id == first })
            assertEquals(mapOf("grammar_points" to 0, "notes_fts" to 0, "document_topics" to 0, "processing_jobs" to 0), rows(first))
            assertFalse(files.extracted(first).exists())
            assertEquals("the other one goes on", "ready", db.documentsDao().all().single { it.id == second }.status)
        }
    }

    private suspend fun two(): Pair<Long, Long> {
        val first = upload("first")
        val second = upload("second")
        val vocabulary = db.documentsDao().all().single { it.id == second }.storedName
        reader = { goldenParsed(if (it.name == vocabulary) "Vocab_cafe_y_comida" else "Korean_Notes_Example") }
        return first to second
    }

    /** Gap 1: the work has started and runAll has not gone on yet from starting it. */
    @Test
    fun deleteWhileTheWorkStartsStopsIt() = runBlocking {
        val (first, second) = two()
        val steps = Steps()
        lateinit var delete: Deferred<Unit>
        queue.dispatcher = object : CoroutineDispatcher() {
            override fun dispatch(context: CoroutineContext, block: Runnable) {
                val starts = steps.works.isEmpty()
                if (starts) steps.works += context[Job]!!
                Dispatchers.Default.dispatch(context, block)
                if (!starts) return
                until("chunking") { steps.chunking }
                delete = this@runBlocking.async(Dispatchers.IO) { steps.delete(first) }
                until("the delete has looked for it") { steps.cleared || steps.stopped() }
            }
        }
        withContext(Dispatchers.IO) { queue.runAll { id, stage -> if (id == first) steps.stage(stage) } }
        delete.await()
        steps.check(first, second)
    }

    /** Gap 2: the work has been stopped, and runAll reads the queue again before the delete goes on. */
    @Test
    fun aDeletedDocumentIsNotTakenAgain() = runBlocking {
        val (first, second) = two()
        val steps = Steps()
        val taken = CopyOnWriteArrayList<Long>()
        queue.dispatcher = object : CoroutineDispatcher() {
            override fun dispatch(context: CoroutineContext, block: Runnable) {
                context[Job]!!.let { if (it !in steps.works) steps.works += it }
                Dispatchers.Default.dispatch(context, block)
            }
        }
        val runner = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
        val deleter = Executors.newSingleThreadExecutor()
        val run = async(runner) {
            queue.runAll { id, stage ->
                if (stage == STAGE_EXTRACTING) {
                    taken += id
                    if (taken.size == 1) until("stopped") { steps.works[0].isCancelled }
                }
                if (id == second) steps.next = true else if (taken.size > 1) steps.stage(stage)
            }
        }
        withContext(Dispatchers.IO) { until("taken") { taken.isNotEmpty() } }
        withContext(runner) { } // runAll waits for the work: it is no longer in gap 1
        var held = false
        val gate = object : CoroutineDispatcher() {
            override fun dispatch(context: CoroutineContext, block: Runnable) = deleter.execute {
                if (!held && steps.works[0].isCompleted) { held = true; until("runAll goes on") { steps.chunking || steps.next } }
                block.run()
            }
        }
        withContext(gate) { steps.delete(first) }
        run.await()
        runner.close(); deleter.shutdown()
        steps.check(first, second)
        assertEquals(listOf(first, second), taken)
    }

    /** The app closes in the middle of a delete, with the text already gone: the document is still queued and ends well. */
    @Test
    fun aDeleteCutShortLeavesTheDocumentQueued() = runBlocking {
        val id = upload("cut")
        runCatching {
            coroutineScope { launch { queue.runAll { _, stage -> if (stage == STAGE_CHUNKING) this@coroutineScope.cancel() } } }
        }
        runCatching {
            queue.whileDeleting(id) {
                assertFalse("not taken while it is deleted", queue.hasWork())
                indexer.discard(id)
                throw CancellationException()
            }
        }
        assertTrue(queue.hasWork())
        queue.runAll()
        assertEquals("ready", db.documentsDao().all().single().status)
        assertTrue(rows(id).getValue("notes_fts") > 0)
        assertTrue(rows(id).getValue("grammar_points") > 0)
        assertEquals(0, rows(id)["processing_jobs"])
    }

    @Test
    fun nothingIsWrittenForADocumentThatIsGone() = runBlocking {
        val id = upload("gone")
        queue.runAll()
        val doc = db.documentsDao().all().single()
        // Its text is still there and so are its index rows: only the document is not.
        db.documentsDao().delete(doc)
        db.documentTopicsDao().all().forEach { db.documentTopicsDao().delete(it) }
        indexer.syncTopics(id)
        assertEquals(0, rows(id)["document_topics"])
        db.notesFtsDao().deleteDocument(id)
        assertTrue(files.extracted(id).exists())
        assertEquals(0, indexer.index(id))
        assertEquals(0, rows(id)["notes_fts"])
    }

    @Test
    fun failedPdfLeavesNoRows() = runBlocking {
        val id = upload("ok")
        queue.runAll()
        assertTrue(rows(id).getValue("notes_fts") > 0)
        // Reprocessed, and now it is rejected: the old index goes too (_discard_previous_index).
        reader = { throw PdfError.Corrupt("The PDF is password-protected and cannot be processed.") }
        repo.reprocess(id)
        queue.runAll()
        val failed = db.documentsDao().all().single()
        assertEquals("failed" to "The PDF is password-protected and cannot be processed.", failed.status to failed.errorMessage)
        assertEquals(mapOf("grammar_points" to 0, "notes_fts" to 0, "document_topics" to 0, "processing_jobs" to 0), rows(id))
        assertFalse(files.extracted(id).exists())
        assertEquals(0, db.topicsDao().all().size)

        // Scanned, or with large images (ImagesNotSupportedError is a NoDigitalTextError in the web): Not supported.
        for ((tag, error) in listOf("scanned" to PdfError.NoDigitalText(SCANNED_MESSAGE), "images" to PdfError.ImagesNotSupported(imagesMessage(listOf(1))))) {
            reader = { throw error }
            val other = upload(tag)
            queue.runAll()
            val doc = db.documentsDao().all().single { it.id == other }
            assertEquals(Triple("unsupported_scanned", error.message, false), Triple(doc.status, doc.errorMessage, doc.hasDigitalText))
        }
    }
}

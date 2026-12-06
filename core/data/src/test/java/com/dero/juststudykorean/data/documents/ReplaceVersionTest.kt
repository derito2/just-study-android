package com.dero.juststudykorean.data.documents

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.backup.BackupFormat
import com.dero.juststudykorean.data.db.JustStudyDatabase
import com.dero.juststudykorean.data.flashcards.FlashcardRepository
import com.dero.juststudykorean.data.games.GameContentProvider
import com.dero.juststudykorean.data.notes.NotesSource
import com.dero.juststudykorean.data.processing.ALREADY_IN_LIBRARY
import com.dero.juststudykorean.data.processing.ProcessingQueue
import com.dero.juststudykorean.data.processing.UploadResult
import com.dero.juststudykorean.data.progress.ProgressRepository
import com.dero.juststudykorean.data.time.FixedClock
import com.dero.juststudykorean.korean.Rating
import com.dero.juststudykorean.korean.referencePoints
import com.dero.juststudykorean.pdf.PageContent
import com.dero.juststudykorean.pdf.ParsedDocument
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File
import java.time.Instant
import java.time.ZoneId

/** Plan 0.18.0, 15.3: Replace with a New Version keeps the document, its cards, their reviews and the pairs you accepted. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class ReplaceVersionTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val clock = FixedClock(Instant.parse("2026-12-05T12:00:00Z"), ZoneId.of("America/Mexico_City"))
    private lateinit var db: JustStudyDatabase
    private lateinit var files: DocumentFiles
    private lateinit var queue: ProcessingQueue
    private lateinit var repo: DocumentRepository
    private lateinit var cards: FlashcardRepository
    private val v1 = goldenParsed("Korean_Notes_Example")
    /** The new version: the same notes, plus an invented word and an invented grammar point on page 1. */
    private val v2 = ParsedDocument(v1.pageCount, v1.pages.mapIndexed { i, p ->
        if (i > 0) p else PageContent(p.pageNumber, p.text + "\n## Vocabulary\n1. 뀨뀨 = Invented word\n## Grammar\n1. -뀨요\nMeaning: an invented ending\nExamples:\n뀨뀨해요. = I invent.",
            p.headings, p.section, p.tables, p.imageCount, p.charCount)
    }, v1.charCount, v1.imageCount, v1.tableCount, v1.warnings)
    private var parsed: ParsedDocument = v1

    @Before
    fun open() {
        File(context.filesDir, BackupFormat.FILES_DIR).deleteRecursively()
        db = Room.inMemoryDatabaseBuilder(context, JustStudyDatabase::class.java).setDriver(AndroidSQLiteDriver()).build()
        files = DocumentFiles(context)
        val notes = NotesSource(context)
        val progress = ProgressRepository(db, clock)
        val indexer = DocumentIndexer(db, clock, progress, notes, files)
        queue = ProcessingQueue(db, clock, progress, files, indexer) { parsed }
        cards = FlashcardRepository(db, clock, progress, notes)
        repo = DocumentRepository(db, clock, notes, files, indexer, cards, queue)
    }

    @After
    fun close() = db.close()

    private fun pdf(tag: String) = "%PDF-1.4\n% $tag\n".toByteArray()

    /** What MessyNotes.accept does: a "Korean = English" line added to the extracted text of a page. */
    private fun acceptPair(id: Long, line: String) {
        val json = Json.parseToJsonElement(files.extracted(id).readText()).jsonObject
        val pages = json.getValue("pages").jsonArray.mapIndexed { i, p ->
            val o = p.jsonObject
            if (i == 0) JsonObject(o + ("text" to JsonPrimitive(o.getValue("text").jsonPrimitive.content + "\n$line"))) else o
        }
        files.writeExtracted(id, JsonObject(json + ("pages" to JsonArray(pages))).toString())
    }

    @Test
    fun theNewVersionKeepsCardsReviewsAndAcceptedPairs() = runBlocking {
        val id = (queue.upload(pdf("v1").inputStream(), "Unit 3.pdf") as UploadResult.Queued).documentId
        queue.runAll()
        cards.createCards(listOf(id))
        val card = db.flashcardsDao().all().first()
        cards.review(card.id, Rating.Good, 4_000)
        val reviews = db.flashcardReviewsDao().all()
        assertEquals(1, reviews.size)
        acceptPair(id, "쀼쀼 = accepted pair")
        val bank = GameContentProvider(db, NotesSource(context), files)
        assertFalse(bank.bank().isWord("뀨뀨"))
        val grammarBefore = db.grammarPointsDao().all().count { it.documentId == id }

        parsed = v2
        assertNull(repo.replaceWithNewVersion(id, pdf("v2").inputStream()))
        queue.runAll()

        val doc = db.documentsDao().all().single()
        assertEquals(id to "Unit 3.pdf", doc.id to doc.originalName)
        assertEquals("ready", doc.status)
        assertTrue("the stored PDF is the new one", files.pdf(doc.storedName).readBytes().contentEquals(pdf("v2")))
        assertTrue(db.flashcardsDao().all().any { it.id == card.id })
        assertEquals(reviews, db.flashcardReviewsDao().all())
        assertEquals(1, files.extracted(id).readText().split("쀼쀼 = accepted pair").size - 1)
        val chunks = NotesSource(context).chunks(doc)
        val grammar = db.grammarPointsDao().all().count { it.documentId == id }
        assertEquals(chunks.sumOf { referencePoints(it).size }, grammar)
        assertTrue("Grammar has the new point", grammar > grammarBefore)
        assertTrue("the Games bank has the new word", bank.bank().isWord("뀨뀨"))
        // New cards come from Create cards, as always.
        assertTrue(db.flashcardsDao().all().none { it.koreanWord == "뀨뀨" })
        cards.createCards(listOf(id))
        assertTrue(db.flashcardsDao().all().any { it.koreanWord == "뀨뀨" })
    }

    @Test
    fun aFileThatIsNotAPdfOrIsAnotherDocumentChangesNothing() = runBlocking {
        val id = (queue.upload(pdf("v1").inputStream(), "a.pdf") as UploadResult.Queued).documentId
        val other = (queue.upload(pdf("other").inputStream(), "b.pdf") as UploadResult.Queued).documentId
        queue.runAll()
        val before = db.documentsDao().all()
        assertEquals("The file is not a valid PDF.", repo.replaceWithNewVersion(id, "hello".toByteArray().inputStream()))
        assertEquals("The file is empty.", repo.replaceWithNewVersion(id, ByteArray(0).inputStream()))
        assertEquals(ALREADY_IN_LIBRARY, repo.replaceWithNewVersion(id, pdf("other").inputStream()))
        assertEquals(before, db.documentsDao().all())
        assertTrue(files.pdf(before.single { it.id == id }.storedName).readBytes().contentEquals(pdf("v1")))
        assertNull(db.processingJobsDao().get(id))
        assertEquals("no file left behind", 2, File(context.filesDir, "${BackupFormat.FILES_DIR}/pdfs").listFiles()!!.size)
        assertTrue(other != id)
    }
}

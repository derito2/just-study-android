package com.dero.juststudykorean.data.notes

import android.util.Log
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dero.juststudykorean.data.backup.BackupFormat
import com.dero.juststudykorean.data.db.JustStudyDatabase
import com.dero.juststudykorean.data.documents.DocumentFiles
import com.dero.juststudykorean.data.documents.DocumentIndexer
import com.dero.juststudykorean.data.documents.DocumentRepository
import com.dero.juststudykorean.data.flashcards.FlashcardRepository
import com.dero.juststudykorean.data.flashcards.deckOf
import com.dero.juststudykorean.data.prefs.UserPrefs
import com.dero.juststudykorean.data.processing.MuPdfReader
import com.dero.juststudykorean.data.processing.ProcessingQueue
import com.dero.juststudykorean.data.progress.ProgressRepository
import com.dero.juststudykorean.data.time.SystemClock
import com.dero.juststudykorean.korean.Rating
import com.dero.juststudykorean.korean.notes.NoteKind
import com.dero.juststudykorean.korean.notes.NoteTemplate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * FASE_14_PLAN PR 2 tasks 5–8 on the phone: the whole pipeline (PdfDocument, MuPDF, Room) on an in-memory database of
 * the test app, never yours, with the 30 invented notes (D14-8). Logs only times.
 */
@RunWith(AndroidJUnit4::class)
class NotesBookTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val db = Room.inMemoryDatabaseBuilder(context, JustStudyDatabase::class.java).setDriver(BundledSQLiteDriver()).build()
    private val clock = SystemClock()
    private val progress = ProgressRepository(db, clock)
    private val files = DocumentFiles(context).also { File(context.filesDir, BackupFormat.FILES_DIR).deleteRecursively() }
    private val notes = NotesSource(context)
    private val indexer = DocumentIndexer(db, clock, progress, notes, files)
    private val queue = ProcessingQueue(db, clock, progress, files, indexer, reader = MuPdfReader())
    private val cards = FlashcardRepository(db, clock, progress, notes)
    private val documents = DocumentRepository(db, clock, notes, files, indexer, cards, queue)
    private val prefs = UserPrefs(PreferenceDataStoreFactory.create(scope = scope) { File(context.cacheDir, "notes-test-${System.nanoTime()}.preferences_pb") })
    private val book = NotesBook(context, db, clock, notes, files, documents, queue, cards, prefs, NotesPdfWriter())
    private val samples = NOTES_30.map(NoteTemplate::normalize)

    @After
    fun close() {
        db.close()
        scope.cancel()
        File(context.filesDir, BackupFormat.FILES_DIR).deleteRecursively()
    }

    private fun strip(list: List<com.dero.juststudykorean.korean.notes.NoteEntry>) = list.map { it.copy(created = 0) }

    @Test
    fun addReplaceDeleteAndAReviewedCardKeepsItsHistory() = runBlocking {
        val apple = samples[0]
        book.add(listOf(apple))
        val doc = book.document()!!
        assertEquals(NOTES_PDF, doc.originalName)
        assertEquals("ready", doc.status)
        assertEquals(listOf(apple), strip(book.entries()))
        val card = db.flashcardsDao().all().single { deckOf(it) == doc.id && it.koreanWord == apple.korean }
        cards.review(card.id, Rating.Good, 3000)

        book.add(listOf(samples[1])) // task 6: the PDF is replaced and processed again
        assertEquals(doc.id, book.document()!!.id)
        assertTrue("the reviewed card is still there", db.flashcardsDao().all().any { it.id == card.id })
        assertEquals(1, db.flashcardReviewsDao().all().count { it.flashcardId == card.id })

        book.replace(1, book.entries()[1], samples[1].copy(meaning = "school building"))
        assertEquals("school building", book.entries()[1].meaning)

        book.delete(0, book.entries()[0], withCard = true)
        assertEquals(listOf("학교"), book.entries().map { it.korean })
        assertTrue("its card and history are gone", db.flashcardsDao().all().none { it.id == card.id } && db.flashcardReviewsDao().all().none { it.flashcardId == card.id })
        assertTrue("the other note keeps its card", db.flashcardsDao().all().any { deckOf(it) == doc.id && it.koreanWord == "학교" })
    }

    @Test
    fun aBatchOfTenIsOneWriteUnderTenSecondsAndCallsWaitForEachOther() = runBlocking {
        val start = System.nanoTime()
        book.add(samples.take(10))
        val ms = (System.nanoTime() - start) / 1_000_000
        Log.i("JustStudy", "notes_batch n=10 ms=$ms")
        assertTrue("10 notes in $ms ms", ms < 10_000)
        assertEquals(samples.take(10), strip(book.entries()))

        listOf(samples.subList(10, 15), samples.subList(15, 20)).map { async(Dispatchers.Default) { book.add(it) } }.awaitAll()
        assertEquals("both calls kept, one after the other", samples.take(20).toSet(), strip(book.entries()).toSet())
        assertEquals(1, db.documentsDao().all().size)
    }

    @Test
    fun allThirtyAndTheRulesFindWhatYouHave() = runBlocking {
        book.add(samples)
        assertEquals(samples, strip(book.entries()))
        val notesId = book.document()!!.id
        assertEquals(ExistingNote(notesId, NOTES_PDF, 2), book.findExisting(NoteKind.Word, "사과"))
        assertEquals(NOTES_PDF, book.findExisting(NoteKind.Grammar, "-지만")?.filename)
        assertNull(book.findExisting(NoteKind.Word, "기린"))
        assertNull(book.findExisting(NoteKind.Grammar, "-거든요"))
    }

    @Test
    fun afterABackupImportItIsFoundByItsName() = runBlocking {
        book.add(listOf(samples[3]))
        val id = book.document()!!.id
        val fresh = NotesBook(
            context, db, clock, notes, files, documents, queue, cards,
            UserPrefs(PreferenceDataStoreFactory.create(scope = scope) { File(context.cacheDir, "notes-test-${System.nanoTime()}.preferences_pb") }), NotesPdfWriter(),
        )
        assertEquals(id, fresh.document()?.id)
    }

    @Test
    fun deletingADuplicateKeepsTheCardTheOtherNoteUses() = runBlocking {
        book.add(listOf(samples[0]))
        book.add(listOf(samples[0].copy(note = "seen twice")))
        val id = book.document()!!.id
        assertEquals(1, db.flashcardsDao().all().count { deckOf(it) == id && it.koreanWord == samples[0].korean })
        book.delete(1, book.entries()[1], withCard = true)
        assertEquals("found in the QA round of PR 5", 1, db.flashcardsDao().all().count { deckOf(it) == id && it.koreanWord == samples[0].korean })
        book.delete(0, book.entries()[0], withCard = true)
        assertEquals(0, db.flashcardsDao().all().count { deckOf(it) == id && it.koreanWord == samples[0].korean })
    }
}

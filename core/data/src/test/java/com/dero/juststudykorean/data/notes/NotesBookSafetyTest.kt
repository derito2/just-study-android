package com.dero.juststudykorean.data.notes

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.backup.BackupFormat
import com.dero.juststudykorean.data.db.JustStudyDatabase
import com.dero.juststudykorean.data.documents.DocumentFiles
import com.dero.juststudykorean.data.documents.DocumentIndexer
import com.dero.juststudykorean.data.documents.DocumentRepository
import com.dero.juststudykorean.data.flashcards.FlashcardRepository
import com.dero.juststudykorean.data.prefs.UserPrefs
import com.dero.juststudykorean.data.processing.ProcessingQueue
import com.dero.juststudykorean.data.processing.UploadResult
import com.dero.juststudykorean.data.progress.ProgressRepository
import com.dero.juststudykorean.data.time.FixedClock
import com.dero.juststudykorean.korean.Rating
import com.dero.juststudykorean.korean.notes.NoteEntry
import com.dero.juststudykorean.korean.notes.NoteKind
import com.dero.juststudykorean.korean.notes.NoteTemplate
import com.dero.juststudykorean.pdf.PageContent
import com.dero.juststudykorean.pdf.ParsedDocument
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.time.Instant
import java.time.ZoneId

/** Your notes when something goes wrong or two things happen at once (audit of Dec 28: A2, A3, A4). Invented notes only. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], shadows = [TextNotesPdf::class], instrumentedPackages = ["com.dero.juststudykorean.data.notes"])
class NotesBookSafetyTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val clock = FixedClock(Instant.parse("2026-11-09T12:00:00Z"), ZoneId.of("America/Mexico_City"))
    private val db = Room.inMemoryDatabaseBuilder(context, JustStudyDatabase::class.java).setDriver(AndroidSQLiteDriver()).build()
    private val files = DocumentFiles(context).also { File(context.filesDir, BackupFormat.FILES_DIR).deleteRecursively() }
    private val notes = NotesSource(context)
    private val progress = ProgressRepository(db, clock)
    private val indexer = DocumentIndexer(db, clock, progress, notes, files)
    private var reader: (File) -> ParsedDocument = ::written
    private val queue = ProcessingQueue(db, clock, progress, files, indexer) { reader(it) }
    private val cards = FlashcardRepository(db, clock, progress, notes)
    private val documents = DocumentRepository(db, clock, notes, files, indexer, cards, queue)
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val prefs = UserPrefs(PreferenceDataStoreFactory.create(scope = scope) { File(Files.createTempDirectory("p").toFile(), "p.preferences_pb") })
    private val book = NotesBook(context, db, clock, notes, files, documents, queue, cards, prefs, NotesPdfWriter())

    private val giraffe = NoteEntry(NoteKind.Word, "기린", "giraffe")
    private val hippo = NoteEntry(NoteKind.Word, "하마", "hippo")
    private val penguin = NoteEntry(NoteKind.Word, "펭귄", "penguin")

    @After
    fun close() { scope.cancel(); db.close() }

    private fun page(n: Int, text: String, section: String?) = PageContent(n, text, emptyList(), section, emptyList(), 0, text.length)
    private fun parsed(pages: List<PageContent>) = ParsedDocument(pages.size, pages, pages.sumOf { it.charCount }, 0, 0, emptyList())

    /** What the reader finds in a [TextNotesPdf]: the cover, then one note per page. */
    private fun written(f: File) = parsed(
        listOf(page(1, NOTES_COVER.joinToString("\n"), null)) + f.readLines().filter { "=" in it }.mapIndexed { i, line ->
            val (ko, en) = line.split("=")
            val text = NoteTemplate.render(NoteTemplate.normalize(NoteEntry(NoteKind.Word, ko, en)))
            page(i + 2, (listOf("## " + text[0]) + text.drop(1)).joinToString("\n"), text[0])
        },
    )

    private val textbook = "%PDF-1.4\n% textbook\n".toByteArray()

    /** Another PDF, of one page, read after Notes was deleted. */
    private suspend fun uploadTextbook(): Long {
        val text = "One page of a textbook, invented for this test only, long enough"
        reader = { parsed(listOf(page(1, text, null))) }
        val id = (queue.upload(textbook.inputStream(), "textbook.pdf") as UploadResult.Queued).documentId
        queue.runAll()
        reader = ::written
        return id
    }

    private suspend fun korean() = book.entries().map { it.korean }

    @Test
    fun aPdfUploadedAfterDeletingNotesIsNotTakenForNotes() = runBlocking {
        book.add(listOf(giraffe))
        documents.delete(book.document()!!.id, withCards = true)
        uploadTextbook()
        assertNull(book.document())
    }

    @Test
    fun addingANoteNeverReplacesAnotherPdf() = runBlocking {
        book.add(listOf(giraffe))
        documents.delete(book.document()!!.id, withCards = true)
        val other = uploadTextbook()
        book.add(listOf(hippo))
        val stored = db.documentsDao().all().single { it.id == other }.storedName
        assertArrayEquals(textbook, files.pdf(stored).readBytes())
        assertEquals(listOf("하마"), korean())
    }

    @Test
    fun twoDeletesInARowDeleteTheTwoNotesYouTouched() = runBlocking {
        book.add(listOf(giraffe, hippo, penguin))
        val shown = book.entries()
        val one = async(Dispatchers.IO, CoroutineStart.UNDISPATCHED) { book.delete(0, shown[0], withCard = false) }
        val two = async(Dispatchers.IO, CoroutineStart.UNDISPATCHED) { book.delete(1, shown[1], withCard = false) } // the list on screen is still the old one
        assertEquals("기린", one.await().entry.korean)
        assertEquals("하마", two.await().entry.korean)
        assertEquals(listOf("펭귄"), korean())
    }

    @Test
    fun anEditGoesToTheNoteYouOpenedOrNowhere() = runBlocking {
        book.add(listOf(giraffe, hippo, penguin))
        val shown = book.entries()
        book.delete(0, shown[0], withCard = false)
        book.replace(1, shown[1], hippo.copy(meaning = "big hippo"))
        assertEquals(listOf("big hippo", "penguin"), book.entries().map { it.meaning })
        val r = runCatching { book.replace(0, shown[0], giraffe.copy(meaning = "tall giraffe")) }
        assertTrue("$r", r.exceptionOrNull() is NotesException)
        assertEquals(listOf("big hippo", "penguin"), book.entries().map { it.meaning })
    }

    @Test
    fun aNoteThatCouldNotBeDeletedKeepsItsCardAndHistory() = runBlocking {
        book.add(listOf(giraffe, hippo))
        val card = db.flashcardsDao().all().first { it.koreanWord == "기린" }
        cards.review(card.id, Rating.Good, 1000)
        var reads = 0
        reader = { if (reads++ == 0) throw IOException("ENOSPC") else written(it) }
        val r = runCatching { book.delete(0, book.entries()[0], withCard = true) }
        assertTrue("$r", r.exceptionOrNull() is NotesException)
        assertEquals(listOf("기린", "하마"), korean())
        assertTrue(db.flashcardsDao().all().any { it.id == card.id })
        assertEquals(1, db.flashcardReviewsDao().all().size)
    }

    @Test
    fun aDeletedNoteTakesItsCardAndUndoBringsBothBack() = runBlocking {
        book.add(listOf(giraffe, hippo))
        val card = db.flashcardsDao().all().first { it.koreanWord == "기린" }
        cards.review(card.id, Rating.Good, 1000)
        val gone = book.delete(0, book.entries()[0], withCard = true)
        assertTrue(db.flashcardsDao().all().none { it.id == card.id })
        assertEquals(0, db.flashcardReviewsDao().all().size)
        book.undo(gone)
        assertEquals(listOf("기린", "하마"), korean())
        assertTrue(db.flashcardsDao().all().any { it.id == card.id })
        assertEquals(1, db.flashcardReviewsDao().all().size)
    }
}

/** Robolectric has no PdfDocument: here the "PDF" holds the notes as text; the rest of NotesBook is the real one. */
@Implements(NotesPdfWriter::class)
class TextNotesPdf {
    @Implementation
    fun write(entries: List<NoteEntry>, out: File) = out.writeText("%PDF-1.4\n" + entries.joinToString("\n") { it.korean + "=" + it.meaning })
}

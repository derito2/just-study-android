package com.dero.juststudykorean.data.backup

import android.content.Context
import android.net.Uri
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.db.JustStudyDatabase
import com.dero.juststudykorean.data.documents.DocumentFiles
import com.dero.juststudykorean.data.documents.DocumentIndexer
import com.dero.juststudykorean.data.documents.DocumentRepository
import com.dero.juststudykorean.data.documents.goldenParsed
import com.dero.juststudykorean.data.flashcards.FlashcardRepository
import com.dero.juststudykorean.data.flashcards.deckOf
import com.dero.juststudykorean.data.notes.NotesSource
import com.dero.juststudykorean.data.processing.ProcessingQueue
import com.dero.juststudykorean.data.processing.UploadResult
import com.dero.juststudykorean.data.progress.ProgressRepository
import com.dero.juststudykorean.data.time.FixedClock
import com.dero.juststudykorean.pdf.ParsedDocument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** D0224: an import killed at any step, or while a PDF is read, and the numbers of the documents. Invented and golden data only. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class ImportCutShortTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val clock = FixedClock(Instant.parse("2026-11-09T12:00:00Z"), ZoneId.of("America/Mexico_City"))
    private val root = File(context.cacheDir, "cut").also { it.deleteRecursively(); it.mkdirs() }
    private val dir = File(context.filesDir, BackupFormat.FILES_DIR).also { it.deleteRecursively() }
    private val dbs = mutableListOf<JustStudyDatabase>()

    private fun open(file: File) = Room.databaseBuilder(context, JustStudyDatabase::class.java, file.path).setDriver(AndroidSQLiteDriver())
        .addCallback(FilesSwap.OnOpen(context.filesDir)).build().also { dbs += it }

    /** The app's documents over one database, as Hilt wires them. */
    private inner class App(name: String) {
        val file = File(root, name)
        val db = open(file)
        val files = DocumentFiles(context)
        var reader: () -> ParsedDocument = { goldenParsed("Korean_Notes_Example") }
        private val notes = NotesSource(context)
        private val progress = ProgressRepository(db, clock)
        private val indexer = DocumentIndexer(db, clock, progress, notes, files)
        val queue = ProcessingQueue(db, clock, progress, files, indexer) { reader() }
        val cards = FlashcardRepository(db, clock, progress, notes)
        val documents = DocumentRepository(db, clock, notes, files, indexer, cards, queue)
        val importer = BackupImporter(context, db, queue)

        suspend fun upload(tag: String) = (queue.upload("%PDF-1.4\n% $tag\n".byteInputStream(), "$tag.pdf") as UploadResult.Queued).documentId
        suspend fun ready(tag: String, golden: String): Long { reader = { goldenParsed(golden) }; return upload(tag).also { queue.runAll() } }
        suspend fun export() = File(root, "b.zip").also { assertTrue(BackupExporter(context, db).export(Uri.fromFile(it)) is ExportResult.Ok) }
    }

    @After fun close() = dbs.forEach { it.close() }

    /** A phone with "mine.pdf" that imports a backup with "saved.pdf"; both are document 1. */
    private suspend fun phoneAndBackup(): Pair<App, File> {
        val zip = App("before.db").run { ready("saved", "Vocab_cafe_y_comida"); export() }
        dir.deleteRecursively()
        return App("phone.db").also { it.ready("mine", "Korean_Notes_Example") } to zip
    }

    /** Every document has its own PDF and text, nothing else is there, and nothing of the import is left. */
    private suspend fun check(db: JustStudyDatabase, name: String, text: String) {
        val doc = db.documentsDao().all().single()
        assertEquals(name, doc.originalName)
        val files = DocumentFiles(context)
        assertEquals("%PDF-1.4\n% ${name.removeSuffix(".pdf")}\n", files.pdf(doc.storedName).readText())
        assertEquals(text, files.extracted(doc.id).readText())
        assertEquals(listOf(doc.storedName), File(dir, "pdfs").list()!!.toList())
        assertEquals(listOf(BackupFormat.FILES_DIR), context.filesDir.list()!!.filter { it.startsWith(BackupFormat.FILES_DIR) })
    }

    /** What a kill at [step] leaves on the phone, opened again: all as before, or all from the backup. */
    private fun killedAt(step: String, times: Int, name: String) = runBlocking {
        val (phone, zip) = phoneAndBackup()
        val mine = phone.files.extracted(1).readText()
        val killed = File(root, "killed").apply { mkdirs() }
        var left = times
        phone.importer.onStep = { if (it == step && --left == 0) {
            root.listFiles { f -> f.name.startsWith("phone.db") && !f.name.endsWith("-shm") }!!.forEach { f -> f.copyTo(File(killed, f.name)) }
            context.filesDir.copyRecursively(File(killed, "files"))
        } }
        assertTrue(phone.importer.import(Uri.fromFile(zip)) is ImportResult.Ok)
        val saved = phone.files.extracted(1).readText()
        check(phone.db, "saved.pdf", saved)
        assertTrue(mine != saved && left <= 0)
        phone.db.close()
        context.filesDir.listFiles()!!.filter { it.name.startsWith(BackupFormat.FILES_DIR) }.forEach { it.deleteRecursively() }
        File(killed, "files").listFiles()!!.filter { it.name.startsWith(BackupFormat.FILES_DIR) }.forEach { it.copyRecursively(File(context.filesDir, it.name)) }
        check(open(File(killed, "phone.db")), name, if (name == "mine.pdf") mine else saved)
    }

    @Test fun killedHalfWayThroughTheTablesNothingChanged() = killedAt("table", 9, "mine.pdf")
    @Test fun killedWithTheFilesMovedAndTheDatabaseNotNothingChanged() = killedAt("swapped", 1, "mine.pdf")
    @Test fun killedBeforeTheOldFilesGoTheBackupIsWhole() = killedAt("committed", 1, "saved.pdf")

    @Test
    fun anImportThatFailsAtTheEndChangesNothing() = runBlocking {
        val (phone, zip) = phoneAndBackup()
        val mine = phone.files.extracted(1).readText()
        phone.importer.onStep = { if (it == "swapped") error("the disk fails here") }
        assertTrue(phone.importer.import(Uri.fromFile(zip)) is ImportResult.Failed)
        check(phone.db, "mine.pdf", mine)
        phone.importer.onStep = {}
        assertTrue(phone.importer.import(Uri.fromFile(zip)) is ImportResult.Ok)
        assertEquals("saved.pdf", phone.db.documentsDao().all().single().originalName)
    }

    @Test
    fun aPdfBeingReadLeavesNothingInTheImportedDocument() = runBlocking {
        val zip = App("before.db").run { ready("saved", "Vocab_cafe_y_comida"); export() }
        val saved = DocumentFiles(context).extracted(1).readText()
        dir.deleteRecursively()
        val phone = App("phone.db")
        val inside = CountDownLatch(1)
        val go = CountDownLatch(1)
        phone.reader = { inside.countDown(); go.await(20, TimeUnit.SECONDS); goldenParsed("Korean_Notes_Example") }
        assertEquals("the same number as the backup's", 1L, phone.upload("mine"))
        val run = async(Dispatchers.Default) { phone.queue.runAll() }
        withContext(Dispatchers.IO) { assertTrue(inside.await(20, TimeUnit.SECONDS)) }
        val import = async(Dispatchers.Default) { phone.importer.import(Uri.fromFile(zip)) }
        withTimeoutOrNull(1_500) { import.join() } // an import that does not wait for the PDF ends here
        go.countDown()
        assertTrue(import.await() is ImportResult.Ok)
        run.await()
        check(phone.db, "saved.pdf", saved)
        assertEquals("ready", phone.db.documentsDao().all().single().status)
    }

    @Test
    fun aPdfBeingReadGoesOnIfTheImportFails() = runBlocking {
        val (phone, zip) = phoneAndBackup()
        val inside = CountDownLatch(1)
        val go = CountDownLatch(1)
        phone.reader = { inside.countDown(); go.await(20, TimeUnit.SECONDS); goldenParsed("Vocab_cafe_y_comida") }
        val id = phone.upload("other")
        val run = async(Dispatchers.Default) { phone.queue.runAll() }
        withContext(Dispatchers.IO) { assertTrue(inside.await(20, TimeUnit.SECONDS)) }
        phone.importer.onStep = { error("fails at the first table") }
        val import = async(Dispatchers.Default) { phone.importer.import(Uri.fromFile(zip)) }
        go.countDown()
        assertTrue(import.await() is ImportResult.Failed)
        run.await()
        assertEquals("ready", phone.db.documentsDao().all().single { it.id == id }.status)
        assertTrue(phone.files.extracted(id).isFile)
    }

    @Test
    fun theCardsKeptFromADeletedPdfDoNotJoinTheNextPdf() = runBlocking {
        val phone = App("phone.db")
        phone.ready("one", "Vocab_cafe_y_comida")
        val old = phone.ready("two", "Korean_Notes_Example")
        phone.cards.createCards(listOf(old))
        phone.documents.delete(old, withCards = false)
        File(dir, BackupFormat.FILES_INDEX).delete() // a phone from before D0224: only the cards remember the number
        val new = phone.upload("three")
        val cards = phone.db.flashcardsDao().all()
        assertNotNull(cards.firstOrNull { deckOf(it) == old })
        assertEquals(0, cards.count { deckOf(it) == new })
    }

    @Test
    fun aDocumentNumberIsNeverUsedAgain() = runBlocking {
        val phone = App("phone.db")
        val first = phone.ready("one", "Vocab_cafe_y_comida")
        phone.documents.delete(first, withCards = true)
        assertEquals(first + 1, phone.upload("two"))
    }
}

package com.dero.juststudykorean.data.notes

import android.content.Context
import com.dero.juststudykorean.data.db.DocumentsEntity
import com.dero.juststudykorean.data.db.FlashcardReviewsEntity
import com.dero.juststudykorean.data.db.FlashcardsEntity
import com.dero.juststudykorean.data.db.JustStudyDatabase
import com.dero.juststudykorean.data.documents.DocumentFiles
import com.dero.juststudykorean.data.documents.DocumentRepository
import com.dero.juststudykorean.data.flashcards.FlashcardRepository
import com.dero.juststudykorean.data.flashcards.deckOf
import com.dero.juststudykorean.data.prefs.UserPrefs
import com.dero.juststudykorean.data.processing.ProcessingQueue
import com.dero.juststudykorean.data.processing.UploadResult
import com.dero.juststudykorean.data.time.AppClock
import com.dero.juststudykorean.korean.extractPairs
import com.dero.juststudykorean.korean.norm
import com.dero.juststudykorean.korean.notes.NoteEntry
import com.dero.juststudykorean.korean.notes.NoteKind
import com.dero.juststudykorean.korean.notes.NoteTemplate
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** The Notes document's name: Library shows it as "Notes", and so does its deck (design/notes.md 5). */
const val NOTES_PDF = "Notes.pdf"

class NotesException(message: String) : Exception(message)

/** What Delete took, for Undo (design/notes.md 2): the note, its place and its cards with their reviews. */
data class DeletedNote(val index: Int, val entry: NoteEntry, val cards: List<Pair<FlashcardsEntity, List<FlashcardReviewsEntity>>>)

/** Where a note you are writing already is (design/notes.md 4.1): a document and its page. */
data class ExistingNote(val documentId: Long, val filename: String, val page: Int)

/**
 * Your notes (D14-1): one Notes document in Library, one note per page, read back by the reader (no table of its own,
 * D14-5). Every change writes the whole PDF once and processes it once, through the pipeline every PDF takes
 * (FASE_14_PLAN §1); calls wait for each other, so Notes is never processed twice at once. The text is never logged.
 */
@Singleton
class NotesBook @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val db: JustStudyDatabase,
    private val clock: AppClock,
    private val notes: NotesSource,
    private val files: DocumentFiles,
    private val documents: DocumentRepository,
    private val queue: ProcessingQueue,
    private val cards: FlashcardRepository,
    private val prefs: UserPrefs,
    private val writer: NotesPdfWriter,
) {
    private val lock = Mutex()
    private val _busy = MutableStateFlow(false)
    /** design/notes.md 2: "Updating your notes…" while it is written and processed. */
    val busy = _busy.asStateFlow()

    // Saving goes on after you leave the screen ("It shows up … in a moment"); its failure comes back as a message.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    /** Runs [block] beyond the screen that asked; a failure (never the notes' text) goes to [messages]. */
    fun background(block: suspend NotesBook.() -> Unit) {
        scope.launch { failure(block)?.let { _messages.emit(it) } }
    }

    /** Like [background], for a screen that waits for the end: what went wrong, or null. If it leaves before, that goes to [messages]. */
    suspend fun saved(block: suspend NotesBook.() -> Unit): String? {
        val saving = scope.async { failure(block) }
        return try {
            saving.await()
        } catch (e: CancellationException) {
            scope.launch { saving.await()?.let { _messages.emit(it) } }
            throw e
        }
    }

    private suspend fun failure(block: suspend NotesBook.() -> Unit): String? = try {
        block()
        null
    } catch (e: NotesException) {
        e.message ?: "Couldn't save your notes."
    } catch (e: Exception) {
        "Couldn't save your notes."
    }

    /** By its id and its name (a PDF uploaded after deleting Notes can get its id, A2); after a backup import (new ids), by its name. */
    suspend fun document(): DocumentsEntity? {
        val named = db.documentsDao().all().filter { it.originalName == NOTES_PDF }
        val id = prefs.notesDocumentId.first()
        return named.firstOrNull { it.id == id } ?: named.minByOrNull { it.id }?.also { prefs.setNotesDocumentId(it.id) }
    }

    /** Your notes in page order (the newest last). */
    suspend fun entries(): List<NoteEntry> = withContext(Dispatchers.Default) { document()?.let { read(it) }.orEmpty() }

    private suspend fun read(doc: DocumentsEntity): List<NoteEntry> {
        val pages = notes.chunks(doc).groupBy { it.pageNumber }
        val created = prefs.notesCreated.first()
        // Page 1 is NOTES_COVER. A page that doesn't read back stops here: writing the PDF again would lose it.
        return (2..doc.pageCount.toInt()).mapIndexed { i, n ->
            NoteTemplate.read(pages[n].orEmpty())?.copy(created = created.getOrElse(i) { doc.createdAt }) ?: throw NotesException("Page $n of Notes can't be read.")
        }
    }

    /** Adds one or several (D14-9: one write, one processing), then their cards in the Notes deck. */
    suspend fun add(entries: List<NoteEntry>) {
        val now = clock.now().toEpochMilli()
        val id = write { it + entries.map { e -> NoteTemplate.normalize(e).copy(created = now) } }
        cards.createCards(listOf(id))
    }

    /** Where the note you touched is now: a save still going when you touched it may have moved it (A3). Never another note. */
    private fun List<NoteEntry>.placeOf(index: Int, shown: NoteEntry): Int {
        fun same(e: NoteEntry?) = e?.copy(created = 0) == shown.copy(created = 0)
        return if (same(getOrNull(index))) index else indexOfFirst(::same).takeIf { it >= 0 } ?: throw NotesException("That note isn't in Notes anymore. Nothing changed.")
    }

    /** [index] and [shown]: the note as My Notes showed it. */
    suspend fun replace(index: Int, shown: NoteEntry, entry: NoteEntry) {
        write { list -> list.toMutableList().apply { val at = placeOf(index, shown); this[at] = NoteTemplate.normalize(entry).copy(created = this[at].created) } }
    }

    /** [withCard]: also that note's cards in the Notes deck (only those, with their reviews), once the note is really gone (A4). */
    suspend fun delete(index: Int, shown: NoteEntry, withCard: Boolean): DeletedNote {
        lateinit var deleted: DeletedNote
        write { list ->
            val at = list.placeOf(index, shown)
            val key = norm(list[at].korean)
            // A card is one per word in the deck: if another note has the same Korean, it keeps the card (QA round, PR 5).
            val shared = list.filterIndexed { i, _ -> i != at }.any { norm(it.korean) == key }
            val doomed = if (!withCard || shared) emptyList() else {
                val id = document()?.id
                db.flashcardsDao().all().filter { deckOf(it) == id && norm(it.koreanWord) == key }
            }
            deleted = DeletedNote(at, list[at], doomed.map { it to emptyList() })
            list.filterIndexed { i, _ -> i != at }
        }
        // null: processing Notes again already took the card (refreshCards) and left its reviews; Undo puts the card back over them.
        return deleted.copy(cards = deleted.cards.map { cards.removeCard(it.first.id) ?: it })
    }

    /** Undo: the note back in its place and its cards with their history. */
    suspend fun undo(d: DeletedNote) {
        write { list -> list.toMutableList().apply { add(d.index.coerceAtMost(size), d.entry) } }
        d.cards.forEach { (card, reviews) -> cards.restoreCard(card, reviews) }
    }

    /** Writes the PDF with [change] applied and processes it; if processing fails, the PDF before is put back. */
    private suspend fun write(change: suspend (List<NoteEntry>) -> List<NoteEntry>): Long = lock.withLock {
        withContext(Dispatchers.IO) {
            _busy.value = true
            val pdf = File(context.cacheDir, "notes-write.pdf")
            val before = File(context.cacheDir, "notes-before.pdf")
            try {
                queue.runAll() // a reprocess of Notes from Library ends first
                val doc = document()
                val after = change(doc?.let { read(it) }.orEmpty())
                if (!after.all(NoteTemplate::readsBack)) throw NotesException("A note can't be saved as written. Nothing changed.")
                writer.write(after, pdf)
                doc?.let { files.pdf(it.storedName).copyTo(before, overwrite = true) }
                val id = doc?.id?.also { documents.replacePdf(it, pdf) } ?: create(pdf)
                queue.runAll()
                if (db.documentsDao().all().firstOrNull { it.id == id }?.status != "ready") {
                    if (doc == null) documents.delete(id, withCards = true) else { documents.replacePdf(id, before); queue.runAll() }
                    throw NotesException("Couldn't save your notes. Nothing changed.")
                }
                prefs.setNotesCreated(after.map { it.created })
                id
            } finally {
                pdf.delete()
                before.delete()
                _busy.value = false
            }
        }
    }

    private suspend fun create(pdf: File): Long = when (val r = pdf.inputStream().use { queue.upload(it, NOTES_PDF) }) {
        is UploadResult.Queued -> r.documentId.also { prefs.setNotesDocumentId(it) }
        is UploadResult.Rejected -> throw NotesException(r.message)
    }

    /**
     * FASE_14_PLAN PR 2 task 8, by rules: a grammar point already in Grammar (the first stays there), or a word or
     * sentence already in your documents (Notes too). Null when it is new.
     */
    suspend fun findExisting(kind: NoteKind, korean: String): ExistingNote? = withContext(Dispatchers.Default) {
        val key = norm(korean)
        val ready = db.documentsDao().all().filter { it.status == "ready" }.sortedBy { it.id }
        if (kind == NoteKind.Grammar) {
            val point = db.grammarPointsDao().all().sortedBy { it.documentId }.firstOrNull { norm(it.pattern) == key } ?: return@withContext null
            val doc = ready.firstOrNull { it.id == point.documentId } ?: return@withContext null
            return@withContext ExistingNote(doc.id, doc.originalName, point.pageNumber.toInt())
        }
        for (doc in ready) for (chunk in notes.chunks(doc)) {
            if (extractPairs(chunk).any { p -> p.korean.split(" / ").any { norm(it) == key } }) return@withContext ExistingNote(doc.id, doc.originalName, chunk.pageNumber)
        }
        null
    }
}

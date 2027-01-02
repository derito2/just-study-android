package com.dero.juststudykorean.data.processing

import android.util.Log
import com.dero.juststudykorean.ai.GateGuard
import androidx.room3.withWriteTransaction
import com.dero.juststudykorean.data.backup.isNoSpace
import com.dero.juststudykorean.data.db.DocumentsEntity
import com.dero.juststudykorean.data.db.JustStudyDatabase
import com.dero.juststudykorean.data.db.ProcessingJobsEntity
import com.dero.juststudykorean.data.documents.DocumentFiles
import com.dero.juststudykorean.data.documents.DocumentIndexer
import com.dero.juststudykorean.data.documents.STAGE_CHUNKING
import com.dero.juststudykorean.data.documents.STAGE_EXTRACTING
import com.dero.juststudykorean.data.documents.STAGE_INDEXING
import com.dero.juststudykorean.data.progress.WordProgress
import com.dero.juststudykorean.data.documents.STAGE_PARSING
import com.dero.juststudykorean.data.documents.STAGE_PENDING
import com.dero.juststudykorean.data.progress.ProgressRepository
import com.dero.juststudykorean.data.time.AppClock
import com.dero.juststudykorean.pdf.ParsedDocument
import com.dero.juststudykorean.pdf.PdfError
import com.dero.juststudykorean.pdf.PdfParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

// Port of document_service.save_upload and _process_document, by stages: PENDING → EXTRACTING → PARSING → CHUNKING →
// INDEXING → ready | failed | unsupported_scanned. Each stage saves its result and the next stage in Room before going on,
// so a run killed half way (ColorOS) starts again at the first stage not finished, without duplicating anything.

/** Reads a PDF (MuPDF on the phone; a fake in the JVM tests). */
fun interface PdfReader {
    fun parse(file: File): ParsedDocument
}

sealed interface UploadResult {
    data class Queued(val documentId: Long) : UploadResult
    data class Rejected(val message: String) : UploadResult
}

private const val MAX_UPLOAD_BYTES = 25L * 1024 * 1024 // the web's max_upload_mb
private val CONTROL = Regex("[\\x00-\\x1f\\x7f]")
/** The document of a chunk id, "3:1:0", alone (a card) or in a JSON list (a question). */
internal val CHUNK_DOCUMENT = Regex("(?:^|\")(\\d+):")
const val ALREADY_IN_LIBRARY = "This PDF is already in your Library."
const val NOT_ENOUGH_SPACE = "Not enough space on the phone. Free up some space and try again."

/** safe_display_name: a name to show, never used for a path. */
internal fun safeDisplayName(filename: String?): String =
    CONTROL.replace((filename ?: "document.pdf").replace('\\', '/').substringAfterLast('/'), "").trim().ifEmpty { "document.pdf" }.take(255)

@Singleton
class ProcessingQueue @Inject constructor(
    private val db: JustStudyDatabase,
    private val clock: AppClock,
    private val progress: ProgressRepository,
    private val files: DocumentFiles,
    private val indexer: DocumentIndexer,
    /** H-03 B: word_state is rebuilt when a document is ready (tests that do not look at it leave it out). */
    private val words: WordProgress? = null,
    private val reader: PdfReader,
) : GateGuard {
    private val running = Mutex()
    /** Where the stages run; only the tests change it, to stop at an exact step. */
    internal var dispatcher: CoroutineDispatcher = Dispatchers.Default
    @Volatile private var current: Pair<Long, Job>? = null
    /** Held by each document while it is processed, and by an import. */
    private val replacing = Mutex()
    @Volatile private var stopped = false
    /** Being deleted: runAll does not take them. Their rows stay until the document goes, so a delete cut short loses nothing. */
    private val deleting: MutableSet<Long> = ConcurrentHashMap.newKeySet()

    /** Copies the chosen PDF to private storage and queues it (save_upload). Nothing else is read. */
    suspend fun upload(input: InputStream, filename: String?): UploadResult = withContext(Dispatchers.IO) {
        val name = safeDisplayName(filename)
        if (!name.lowercase().endsWith(".pdf")) return@withContext UploadResult.Rejected("Only .pdf files are accepted.")
        val hint = runCatching { input.available() }.getOrDefault(0).toLong() // 0 when the stream can't tell
        if (hint > 0 && !files.hasSpaceFor(hint)) return@withContext UploadResult.Rejected(NOT_ENOUGH_SPACE)
        val (tmp, sha) = try {
            files.receive(input)
        } catch (e: IOException) {
            if (e.isNoSpace()) return@withContext UploadResult.Rejected(NOT_ENOUGH_SPACE) else throw e
        }
        try {
            if (tmp.length() == 0L) return@withContext UploadResult.Rejected("The file is empty.")
            if (tmp.length() > MAX_UPLOAD_BYTES) return@withContext UploadResult.Rejected("File is larger than 25 MB.")
            val header = ByteArray(1024).let { b -> b.copyOf(tmp.inputStream().use { it.read(b).coerceAtLeast(0) }) } // the first KB (minSdk 31: no readNBytes)
            if ("%PDF-".toByteArray().let { h -> (0..header.size - h.size).none { i -> h.indices.all { header[i + it] == h[it] } } }) {
                return@withContext UploadResult.Rejected("The file is not a valid PDF.")
            }
            val queued: Long = db.withWriteTransaction<Long?> {
                if (db.documentsDao().all().any { it.sha256 == sha }) return@withWriteTransaction null
                val stored = "${UUID.randomUUID().toString().replace("-", "")}.pdf"
                val now = clock.now().toEpochMilli()
                val doc = DocumentsEntity(nextDocumentId(), name, stored, sha, 0, "uploaded", false, 0, 0, 0, null, null, now, null)
                db.documentsDao().insert(doc)
                db.processingJobsDao().upsert(ProcessingJobsEntity(doc.id, STAGE_PENDING, now))
                files.keepPdf(tmp, stored, sha, doc.id)
                doc.id
            } ?: return@withContext UploadResult.Rejected(ALREADY_IN_LIBRARY)
            Log.i("JustStudy", "document_uploaded id=$queued") // never the name or the text
            UploadResult.Queued(queued)
        } finally {
            tmp.delete() // already moved when it was kept
        }
    }

    /** D0224-3: never a number used before; the cards kept from a deleted PDF would join the deck of the new one. */
    private suspend fun nextDocumentId(): Long {
        val cards = db.flashcardsDao().all().mapNotNull { it.sourceChunkId }
        val questions = db.questionsDao().all().mapNotNull { it.sourceChunkIds }
        val used = (cards + questions).flatMap { CHUNK_DOCUMENT.findAll(it) }.mapNotNull { it.groupValues[1].toLongOrNull() } + db.deckPlacesDao().all().map { it.deckId }
        return maxOf(progress.nextId("documents"), (used.maxOrNull() ?: 0) + 1, files.lastDocumentId() + 1)
    }

    /** Processes every queued document, one at a time, starting each at its first unfinished stage. */
    suspend fun runAll(onStage: (documentId: Long, stage: String) -> Unit = { _, _ -> }) = running.withLock {
        while (replacing.withLock { processNext(onStage) }) { /* one at a time */ }
    }

    /** False when nothing is queued. */
    private suspend fun processNext(onStage: (Long, String) -> Unit): Boolean {
        val job = queued().firstOrNull() ?: return false
        coroutineScope {
            // Sets [current], then looks at [deleting] and [stopped]; whileDeleting and whileReplacing do the opposite, so one always sees the other.
            val work = launch(dispatcher, CoroutineStart.LAZY) { process(job, onStage) }
            current = job.documentId to work
            if (job.documentId in deleting || stopped) work.cancel()
            work.join()
            current = null
        }
        return true
    }

    /**
     * D0224-2: runs [replace], an import, with nothing being processed. If it changes nothing, the queue goes on from the last stage saved.
     */
    suspend fun <T> whileReplacing(replace: suspend () -> T): T {
        stopped = true
        try {
            current?.second?.cancel()
            return replacing.withLock { replace() }
        } finally {
            stopped = false
        }
    }

    /**
     * Runs [delete], which removes [documentId] and its row of the queue, with its processing stopped and not taken again
     * meanwhile. If the delete doesn't end, the document is still queued, from the start (its text may be gone).
     */
    suspend fun whileDeleting(documentId: Long, delete: suspend () -> Unit) {
        deleting += documentId
        try {
            current?.takeIf { it.first == documentId }?.second?.let { it.cancel(); it.join() }
            stage(documentId, STAGE_PENDING)
            delete()
        } finally {
            deleting -= documentId
        }
    }

    private suspend fun queued() = db.processingJobsDao().all().filter { it.documentId !in deleting }

    private suspend fun stage(documentId: Long, stage: String) =
        db.processingJobsDao().get(documentId)?.let { db.processingJobsDao().upsert(it.copy(stage = stage)) }

    private suspend fun process(job: ProcessingJobsEntity, onStage: (Long, String) -> Unit) {
        val id = job.documentId
        val start = System.nanoTime()
        val doc = db.documentsDao().all().firstOrNull { it.id == id } ?: return db.processingJobsDao().delete(id)
        var stage = if (job.stage == STAGE_PENDING) STAGE_EXTRACTING else job.stage
        // The warnings are MuPDF's: they stay if it does not read the PDF again.
        db.documentsDao().update(doc.copy(status = "processing", errorMessage = null, warnings = doc.warnings.takeIf { stage != STAGE_EXTRACTING }))
        try {
            while (true) {
                onStage(id, stage)
                Log.i("JustStudy", "document_stage id=$id stage=$stage") // ids and stage names only, never text
                when (stage) {
                    STAGE_EXTRACTING -> {
                        stage(id, STAGE_EXTRACTING)
                        indexer.saveExtracted(id, reader.parse(files.pdf(doc.storedName)))
                        stage = STAGE_PARSING
                    }
                    STAGE_PARSING -> { indexer.storeGrammar(id); stage = STAGE_CHUNKING }
                    STAGE_CHUNKING -> { indexer.index(id); stage = STAGE_INDEXING }
                    STAGE_INDEXING -> {
                        indexer.syncTopics(id)
                        indexer.refreshCards(id)
                        indexer.settleDeleted() // the same PDF again: the cards you kept go back to it (D0240-3)
                        db.withWriteTransaction {
                            db.documentsDao().all().firstOrNull { it.id == id }?.let {
                                db.documentsDao().update(it.copy(status = "ready", processedAt = clock.now().toEpochMilli()))
                            }
                            db.processingJobsDao().delete(id)
                        }
                        val pages = db.documentsDao().all().firstOrNull { it.id == id }?.pageCount ?: 0
                        // Counts only (time, pages, memory), never names or text: the phase's goals are measured from these.
                        Log.i("JustStudy", "document_processed id=$id ms=${(System.nanoTime() - start) / 1_000_000} pages=$pages pss_kb=${android.os.Debug.getPss()}")
                        words?.rebuildWordState() // reprocessing can drop cards: the cache is written again from the sources
                        return
                    }
                    else -> error("unknown stage")
                }
                stage(id, stage)
            }
        } catch (e: CancellationException) {
            throw e // deleted while it ran: the delete removes its rows
        } catch (e: PdfError) {
            withContext(NonCancellable) { finish(id, if (e is PdfError.NoDigitalText) "unsupported_scanned" else "failed", e.message, discard = true) }
            Log.w("JustStudy", "document_failed id=$id error=${e.javaClass.simpleName}")
        } catch (e: Exception) {
            // A8: read well before, and nothing says the PDF is bad (no space, a read error): what it had stays, with the pairs you added.
            val had = doc.processedAt != null && files.extracted(id).isFile
            withContext(NonCancellable) {
                if (had) keep(doc, "Unexpected error while processing the PDF. Nothing changed.")
                else finish(id, "failed", "Unexpected error while processing the PDF.", discard = true)
            }
            Log.e("JustStudy", "document_failed id=$id error=${e.javaClass.simpleName}")
        }
    }

    /** [before]: the document as it was when it was queued again. */
    private suspend fun keep(before: DocumentsEntity, message: String) = db.withWriteTransaction {
        db.documentsDao().all().firstOrNull { it.id == before.id }?.let {
            db.documentsDao().update(it.copy(status = "ready", errorMessage = message, warnings = before.warnings))
        }
        db.processingJobsDao().delete(before.id)
    }

    /** A rejected PDF leaves no chunks, grammar or topics the app could still show (nothing half done in the database). */
    private suspend fun finish(id: Long, status: String, message: String?, discard: Boolean) {
        if (discard) indexer.discard(id)
        db.withWriteTransaction {
            db.documentsDao().all().firstOrNull { it.id == id }?.let {
                db.documentsDao().update(it.copy(status = status, errorMessage = message, hasDigitalText = status != "unsupported_scanned" && it.hasDigitalText))
            }
            db.processingJobsDao().delete(id)
        }
        db.notesFtsDao().deleteOrphanTopics()
    }

    /**
     * D0236-6: after an update with a better reader, your documents are read again from the text MuPDF already took out of
     * them (the words you added are in it). They stay ready meanwhile, and the oldest goes first: it keeps the repeated grammar.
     */
    suspend fun readAgain() = db.withWriteTransaction {
        val now = clock.now().toEpochMilli()
        for (doc in db.documentsDao().all()) {
            if (doc.status == "ready" && files.extracted(doc.id).isFile && db.processingJobsDao().get(doc.id) == null) {
                db.processingJobsDao().upsert(ProcessingJobsEntity(doc.id, STAGE_PARSING, now))
            }
        }
    }

    /** True while there is something to process (the foreground service runs until this is false). */
    suspend fun hasWork() = queued().isNotEmpty()

    override suspend fun pdfsQueued() = hasWork()
}

/** MuPDF, on the phone. */
class MuPdfReader @Inject constructor() : PdfReader {
    override fun parse(file: File) = PdfParser.parse(file)
}

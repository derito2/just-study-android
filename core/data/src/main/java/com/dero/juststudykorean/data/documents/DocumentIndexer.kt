package com.dero.juststudykorean.data.documents

import androidx.room3.withWriteTransaction
import com.dero.juststudykorean.data.backup.BackupFormat
import com.dero.juststudykorean.data.db.DocumentTopicsEntity
import com.dero.juststudykorean.data.db.DocumentsEntity
import com.dero.juststudykorean.data.db.GrammarPointsEntity
import com.dero.juststudykorean.data.db.JustStudyDatabase
import com.dero.juststudykorean.data.db.NotesFtsEntity
import com.dero.juststudykorean.data.db.StudySessionTopicsEntity
import com.dero.juststudykorean.data.db.TopicsEntity
import com.dero.juststudykorean.data.notes.NotesSource
import com.dero.juststudykorean.data.processing.CHUNK_DOCUMENT
import com.dero.juststudykorean.data.progress.ProgressRepository
import com.dero.juststudykorean.data.quiz.Topics
import com.dero.juststudykorean.data.time.AppClock
import com.dero.juststudykorean.korean.GENERAL_TOPIC
import com.dero.juststudykorean.korean.cleanTopic
import com.dero.juststudykorean.korean.coach.topicName
import com.dero.juststudykorean.korean.extractGrammar
import com.dero.juststudykorean.korean.extractPairs
import com.dero.juststudykorean.korean.illustratesGrammar
import com.dero.juststudykorean.korean.norm
import com.dero.juststudykorean.korean.referencePoints
import com.dero.juststudykorean.pdf.ParsedDocument
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

// The pipeline's stages after MuPDF, ported from document_service._process_document, indexing_service.index and
// _sync_topics, and reference_service.store_document. Each stage replaces what it wrote before, so running one twice
// (the process killed half way) leaves the same rows.

private fun strings(list: List<String>) = JsonArray(list.map(::JsonPrimitive))

/** sha256 of the chunk's text, as Chunk.text_hash: the same chunk in an earlier document is not indexed again. */
internal fun textHash(text: String) = MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }

private const val GRAMMAR_CARD = 2L // FlashcardRepository.GRAMMAR_DIFFICULTY

private val PAIR_LINE = Regex("^[^=\\n]*[가-힣][^=\\n]* = [^=\\n]+$")

/** "인사말 (greetings)": a word's card does not carry the English of a grammar title. */
internal val ENGLISH_GLOSS = Regex("\\s*\\([A-Za-z][A-Za-z '.,-]*\\)$")

@Singleton
class DocumentIndexer @Inject constructor(
    private val db: JustStudyDatabase,
    private val clock: AppClock,
    private val progress: ProgressRepository,
    private val notes: NotesSource,
    private val files: DocumentFiles,
) {
    /** EXTRACTING: the parsed pages to extracted/<id>.json (the web's asdict(page)) and the document's counts. */
    /**
     * Reprocessing (phase 7): the words you added in Library up to 0.21.5 (추가, D0237-1) are "Korean = English" lines of the
     * extracted text, not of the PDF. Per page, the ones of the old text that the new one doesn't have; MuPDF gives the
     * same text for the same PDF, so these are only the added ones.
     */
    private fun addedLines(old: String, parsed: ParsedDocument): Map<Int, List<String>> =
        Json.parseToJsonElement(old).jsonObject["pages"]?.jsonArray.orEmpty().associate { p ->
            val o = p.jsonObject
            val n = o.getValue("page_number").jsonPrimitive.int
            val now = parsed.pages.firstOrNull { it.pageNumber == n }?.text.orEmpty().lines().toSet()
            n to (o["text"]?.jsonPrimitive?.contentOrNull ?: "").lines().filter { PAIR_LINE.matches(it) && it !in now }
        }

    suspend fun saveExtracted(documentId: Long, parsed: ParsedDocument) {
        val kept = files.extracted(documentId).takeIf { it.isFile }?.let { runCatching { addedLines(it.readText(), parsed) }.getOrNull() }.orEmpty()
        val pages = JsonArray(parsed.pages.map { p ->
            buildJsonObject {
                put("page_number", p.pageNumber)
                put("text", p.text + kept[p.pageNumber].orEmpty().joinToString("") { "\n$it" })
                put("headings", strings(p.headings))
                put("section", p.section?.let(::JsonPrimitive) ?: JsonNull)
                put("tables", JsonArray(p.tables.map { t ->
                    buildJsonObject {
                        put("rows", JsonArray(t.rows.map(::strings)))
                        put("text", t.text)
                        put("bbox", JsonArray(t.bbox.toList().map(::JsonPrimitive)))
                    }
                }))
                put("image_count", p.imageCount)
                put("char_count", p.charCount)
            }
        })
        currentCoroutineContext().ensureActive() // cancelled (deleted) while MuPDF read it: write nothing
        files.writeExtracted(documentId, buildJsonObject { put("document_id", documentId); put("pages", pages) }.toString())
        db.withWriteTransaction {
            val doc = db.documentsDao().all().first { it.id == documentId }
            db.documentsDao().update(
                doc.copy(
                    pageCount = parsed.pageCount.toLong(), hasDigitalText = true, imageCount = parsed.imageCount.toLong(),
                    tableCount = parsed.tableCount.toLong(), charCount = parsed.charCount.toLong(),
                    warnings = BackupFormat.pyJson(strings(parsed.warnings)),
                ),
            )
        }
    }

    /**
     * QA round 1 (R1-15, R1-16): when a document is processed again, its cards follow the reader. A card whose example
     * is now a note of its word takes the word's example; a grammar sentence that was a card goes. Coach decks and
     * examples from other documents are not touched.
     * D0236-6: a better reader cuts the text in other places, so a card is looked for in the whole document and never loses
     * its reviews: it follows its word to its new chunk, and a word that is now a grammar point becomes that point's card.
     * The example of a grammar point that was a card goes only if you never reviewed it.
     */
    suspend fun refreshCards(documentId: Long) = db.withWriteTransaction {
        val doc = db.documentsDao().all().firstOrNull { it.id == documentId } ?: return@withWriteTransaction
        val chunks = notes.chunks(doc)
        val byId = chunks.associateBy { it.chromaId }
        val words = chunks.flatMap { c -> extractPairs(c).map { c to it } }.groupBy { norm(it.second.korean) }
        val points = chunks.flatMap { c -> extractGrammar(c).map { c to it } }.groupBy { norm(it.second.pattern.replace(ENGLISH_GLOSS, "")) }
        val reviewed = db.flashcardReviewsDao().all().map { it.flashcardId }.toSet()
        for (card in db.flashcardsDao().all()) {
            if (card.customDeckId != null || card.sourceChunkId?.startsWith("$documentId:") != true) continue
            val key = norm(card.koreanWord)
            val found = words[key].takeIf { card.difficulty != GRAMMAR_CARD }?.let { all -> all.firstOrNull { it.first.chromaId == card.sourceChunkId } ?: all.first() }
            if (found != null) {
                val (chunk, pair) = found
                var now = card.copy(sourceChunkId = chunk.chromaId)
                val example = card.exampleSentence
                if (example != null && pair.examples.none { it.first == example } && pair.notes.any { example in it }) {
                    now = now.copy(exampleSentence = pair.exampleKo, exampleTranslation = pair.exampleEn)
                }
                if (now != card) db.flashcardsDao().update(now)
                continue
            }
            val point = points[norm(card.koreanWord.replace(ENGLISH_GLOSS, ""))]?.let { all -> all.firstOrNull { it.first.chromaId == card.sourceChunkId } ?: all.first() }
            if (point != null) {
                val (ko, en) = point.second.examples.firstOrNull() ?: (null to null)
                val meaning = point.second.meaning
                val title = if (card.difficulty == GRAMMAR_CARD) card.koreanWord else point.second.pattern.cut(255) // as a new card of that point
                val now = card.copy(front = if (card.difficulty == GRAMMAR_CARD) card.front else title, koreanWord = title, difficulty = GRAMMAR_CARD, sourceChunkId = point.first.chromaId, back = meaning, translation = meaning, exampleSentence = ko, exampleTranslation = en)
                if (now != card) db.flashcardsDao().update(now)
                continue
            }
            if (card.difficulty == GRAMMAR_CARD || card.id in reviewed) continue
            val own = byId[card.sourceChunkId]
            val illustrates = own != null && card.koreanWord in own.text && illustratesGrammar(own, card.koreanWord)
            val ofPoint = ' ' in card.koreanWord &&
                points.values.any { all -> all.any { (_, p) -> p.examples.any { it.first.trimEnd('.').endsWith(card.koreanWord.trimEnd('.')) } } }
            if (illustrates || ofPoint) db.flashcardsDao().delete(card)
        }
    }

    /** PARSING: the document's grammar points, without those already in an earlier document (the first stays). */
    suspend fun storeGrammar(documentId: Long) = db.withWriteTransaction {
        val doc = db.documentsDao().all().first { it.id == documentId }
        db.grammarPointsDao().all().filter { it.documentId == documentId }.forEach { db.grammarPointsDao().delete(it) }
        val earlierDocs = db.documentsDao().all().filter { it.wasRead && it.id < documentId }.map { it.id }.toSet()
        val known = db.grammarPointsDao().all().filter { it.documentId in earlierDocs }.map { norm(it.pattern) }.toSet()
        var position = 0L
        for (chunk in notes.chunks(doc)) {
            for (point in referencePoints(chunk)) {
                if (norm(point.pattern) in known) continue
                db.grammarPointsDao().insert(
                    GrammarPointsEntity(
                        id = progress.nextId("grammar_points"), documentId = documentId, pageNumber = point.pageNumber.toLong(),
                        position = position++, kind = point.kind, category = point.category, pattern = point.pattern.cut(120),
                        meaning = point.meaning, structure = BackupFormat.pyJson(strings(point.structure)),
                        examples = BackupFormat.pyJson(JsonArray(point.examples.map(::strings))),
                        explanation = BackupFormat.pyJson(strings(point.explanation)), notes = BackupFormat.pyJson(strings(point.notes)),
                    ),
                )
            }
        }
    }

    /** CHUNKING: the notes index, without chunks identical to an earlier document's (the tutor would cite them twice). */
    suspend fun index(documentId: Long): Int = db.withWriteTransaction {
        val doc = db.documentsDao().all().firstOrNull { it.id == documentId } ?: return@withWriteTransaction 0 // deleted meanwhile
        db.notesFtsDao().deleteDocument(documentId)
        val known = db.notesFtsDao().hashesBefore(documentId).toSet()
        val rows = notes.chunks(doc).map { c ->
            NotesFtsEntity(
                documentId = documentId, chromaId = c.chromaId, page = c.pageNumber.toLong(), section = c.section?.cut(255)?.ifEmpty { null },
                topic = c.topic, contentType = c.contentType, textHash = textHash(c.text), text = c.text,
            )
        }.filter { it.textHash !in known }
        db.notesFtsDao().insertAll(rows)
        rows.size
    }

    /** INDEXING: a topic per section, called as [topicName] says (found case-insensitively or created) and its pages in this document. */
    suspend fun syncTopics(documentId: Long): Unit = db.withWriteTransaction {
        val filename = db.documentsDao().all().firstOrNull { it.id == documentId }?.originalName ?: return@withWriteTransaction // deleted meanwhile
        db.documentTopicsDao().all().filter { it.documentId == documentId }.forEach { db.documentTopicsDao().delete(it) }
        val groups = LinkedHashMap<String, MutableList<NotesFtsEntity>>()
        for (row in db.notesFtsDao().forDocument(documentId).sortedBy { it.rowId }) {
            if (row.topic != GENERAL_TOPIC) groups.getOrPut(topicName(row.topic, filename).lowercase()) { mutableListOf() } += row
        }
        for (group in groups.values) {
            val name = topicName(group[0].topic, filename)
            val topic = db.topicsDao().all().firstOrNull { it.name.lowercase() == name.lowercase() } ?: run {
                val counts = LinkedHashMap<String, Int>()
                group.forEach { counts[it.contentType] = (counts[it.contentType] ?: 0) + 1 }
                val dominant = counts.entries.fold(counts.entries.first()) { best, e -> if (e.value > best.value) e else best }.key
                TopicsEntity(progress.nextId("topics"), name, if (dominant in setOf("grammar", "vocabulary")) dominant else "other", null)
                    .also { db.topicsDao().insert(it) }
            }
            val pages = group.map { it.page }
            db.documentTopicsDao().insert(DocumentTopicsEntity(documentId, topic.id, pages.min(), pages.max()))
        }
        db.notesFtsDao().deleteOrphanTopics()
    }

    /**
     * D0239-2: what you answered and reviewed under a title that says nothing ("Vocabulary") goes to the topic of the PDF it
     * came from. Once after the update and after an import; again, it changes nothing.
     */
    suspend fun topicsByDocument(): Unit = db.withWriteTransaction {
        val docs = db.documentsDao().all().associateBy { it.id }
        val topics = db.topicsDao().all().associateBy { it.id }
        val ids = Topics(db, progress)
        /** The topic [chunk]'s PDF gives instead of [topicId]; null if it stays. */
        suspend fun moved(topicId: Long?, chunk: String?): Long? {
            val topic = topics[topicId] ?: return null
            val doc = docs[CHUNK_DOCUMENT.find(chunk.orEmpty())?.groupValues?.get(1)?.toLongOrNull()] ?: return null
            // A "General" section was already called like its PDF, with the file's underscores.
            val title = if (topic.name.equals(cleanTopic(doc.originalName.substringBeforeLast(".")), ignoreCase = true)) GENERAL_TOPIC else topic.name
            return ids.idFor(topicName(title, doc.originalName), topic.category).takeIf { it != topic.id }
        }
        val old = mutableSetOf<Long>()
        val new = mutableSetOf<Long>()
        val questions = db.questionsDao().all().map { q ->
            val to = moved(q.topicId, q.sourceChunkIds) ?: return@map q
            old += q.topicId!!; new += to
            q.copy(topicId = to).also { db.questionsDao().update(it) }
        }.associate { it.id to it.topicId }
        val cards = db.flashcardsDao().all().map { c ->
            val to = moved(c.topicId, c.sourceChunkId) ?: return@map c
            old += c.topicId!!; new += to
            c.copy(topicId = to).also { db.flashcardsDao().update(it) }
        }.associate { it.id to it.topicId }
        // A session's topics: those of its answers, or of the cards reviewed while it lasted.
        val answers = db.questionAttemptsDao().all().groupBy { it.sessionId }
        val reviews = db.flashcardReviewsDao().all()
        val sessions = db.studySessionsDao().all().associateBy { it.id }
        for ((id, rows) in db.studySessionTopicsDao().all().groupBy { it.sessionId }) {
            val session = sessions[id] ?: continue
            val studied = if (session.mode == "flashcards") reviews.filter { it.reviewedAt in session.startedAt..session.startedAt + (session.durationSeconds + 1) * 1000 }.mapNotNull { cards[it.flashcardId] }
            else answers[id].orEmpty().mapNotNull { questions[it.questionId] }
            val gone = rows.filter { it.topicId in old && it.topicId !in studied }
            val come = studied.filter { it in new }.toSet() - rows.map { it.topicId }.toSet()
            if (studied.none { it in new }) continue // nothing says which PDF it was
            gone.forEach { db.studySessionTopicsDao().delete(it) }
            come.forEach { db.studySessionTopicsDao().insert(StudySessionTopicsEntity(id, it)) }
        }
        db.userTopicProgressDao().all().filter { it.topicId in old }.forEach { db.userTopicProgressDao().delete(it) }
        db.mlTopicScoresDao().all().filter { it.topicId in old }.forEach { db.mlTopicScoresDao().delete(it) }
        (old + new).forEach { progress.recomputeTopic(it) }
        for (doc in docs.values.filter { it.status == "ready" && files.extracted(it.id).isFile }) syncTopics(doc.id)
        db.notesFtsDao().deleteOrphanTopics()
    }

    /** A rejected document leaves nothing the app could still show or cite. */
    suspend fun discard(documentId: Long) {
        db.withWriteTransaction { clear(documentId) }
        files.deleteExtracted(documentId)
    }

    private suspend fun clear(documentId: Long) {
        db.grammarPointsDao().all().filter { it.documentId == documentId }.forEach { db.grammarPointsDao().delete(it) }
        db.notesFtsDao().deleteDocument(documentId)
        db.documentTopicsDao().all().filter { it.documentId == documentId }.forEach { db.documentTopicsDao().delete(it) }
    }

    private val deleted = DeletedDocuments(db, clock, progress, notes)

    /** Tests: runs after each part of [erase], where the app could be closed. */
    internal var onStep: (String) -> Unit = {}

    suspend fun whatGoes(documentId: Long): WhatGoes = deleted.whatGoes(documentId)

    /**
     * D0240: the document and everything of it out of the database, all or nothing. What other documents have too stays with
     * them, and what it hid in later ones (repeated pages and grammar) comes back. Its files go after, with [finishDeletes].
     */
    suspend fun erase(documentId: Long, keepCards: Boolean): Unit = db.withWriteTransaction {
        val doc = db.documentsDao().all().first { it.id == documentId }
        val text = notes.chunks(doc)
        val indexed = db.notesFtsDao().forDocument(documentId).map { it.textHash }.toSet()
        val topics = db.documentTopicsDao().all().filter { it.documentId == documentId }.map { it.topicId }
        val points = db.grammarPointsDao().all().filter { it.documentId == documentId }.map { it.pattern }
        if (keepCards) deleted.nameDeck(documentId)
        clear(documentId)
        db.processingJobsDao().delete(documentId)
        db.documentsDao().delete(doc)
        onStep("document")
        val others = db.documentsDao().all().filter { it.wasRead }.sortedBy { it.id }
        for (later in others.filter { d -> d.id > documentId && notes.chunks(d).any { textHash(it.text) in indexed } }) { index(later.id); syncTopics(later.id) }
        db.grammarPointsDao().all().forEach { db.grammarPointsDao().delete(it) }
        for (other in others) storeGrammar(other.id)
        onStep("others")
        deleted.settle(drop = documentId.takeIf { !keepCards }, topics = topics)
        onStep("cards")
        deleted.meaningsWithout(text)
        deleted.practice(text, points)
        onStep("practice")
    }

    /** The files of the documents that are no longer in the database: after a delete, and at the start if the app closed in between. */
    suspend fun finishDeletes() = db.withWriteTransaction {
        val ids = db.documentsDao().all().map { it.id }.toSet()
        files.finishDeletes { it in ids }
    }

    /**
     * D0240-7: the cards and answers of PDFs deleted before. What a PDF of now has goes to it; the other answers go and the
     * other cards stay in their deck. Once after the update and after an import; after reading a PDF, the cards you kept of it.
     */
    suspend fun settleDeleted(): Settled = db.withWriteTransaction { deleted.settle(topics = deleted.looseTopics()) }

    /** After the v1 → v2 migration the index is empty: it is built once from extracted/ (nothing else changes). */
    suspend fun ensureIndex() {
        if (db.notesFtsDao().count() == 0 && db.documentsDao().all().any { it.status == "ready" }) rebuildIndex()
    }

    /** After an import the index is rebuilt from extracted/ (it is not in the backup). */
    suspend fun rebuildIndex() {
        db.notesFtsDao().deleteAll()
        for (doc in db.documentsDao().all().filter { it.status == "ready" }.sortedBy { it.id }) index(doc.id)
    }

    internal fun now() = clock.now().toEpochMilli()
}

/** s[:n] by code points. */
private fun String.cut(n: Int): String = if (codePointCount(0, length) <= n) this else substring(0, offsetByCodePoints(0, n))

/** Its text is there to use, also while it is read again. */
private val DocumentsEntity.wasRead get() = status == "ready" || processedAt != null

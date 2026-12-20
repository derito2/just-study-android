package com.dero.juststudykorean.data.meaning

import android.util.Log
import androidx.room3.useReaderConnection
import com.dero.juststudykorean.data.db.JustStudyDatabase
import com.dero.juststudykorean.data.db.MeaningDatabase
import com.dero.juststudykorean.data.db.NoteVectorsEntity
import com.dero.juststudykorean.data.db.WordVectorsEntity
import com.dero.juststudykorean.data.documents.DocumentRepository
import com.dero.juststudykorean.data.documents.VocabularyWord
import com.dero.juststudykorean.korean.meaning.SIMILAR_WORDS
import com.dero.juststudykorean.korean.meaning.documentText
import com.dero.juststudykorean.korean.meaning.nearest
import com.dero.juststudykorean.korean.meaning.queryText
import com.dero.juststudykorean.korean.norm
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/** The model of the search by meaning (EmbeddingGemma 2, in the :nlp process). Lazy, like Kiwi (D021-15). */
interface MeaningEmbedder {
    /** Which model writes the vectors (a new one indexes everything again); null: this APK has no model. */
    val version: String?

    /** Loaded now: a query can use it without waiting. */
    val loaded: Boolean

    /** Starts loading in the background, if it is not loaded or loading. */
    fun warmUp()

    /** The vectors of [texts] (unit length, in order), loading the model first if needed; null if it failed. */
    suspend fun embed(texts: List<String>): List<FloatArray>?

    /** Indexing is over: the model may be freed now (D021-17: the :nlp process ends). */
    fun indexed() {}
}

/**
 * D021-17, in meaning.db (phone-only, never in the backup): one vector per fragment of your notes (notes_fts), for
 * Teacher, and one per word of All vocabulary as the short text "{korean} = {english}", for "Similar meaning". [sync]
 * embeds what has no vector of the current model and drops the rest; [near] never waits for the model (not loaded:
 * nothing, and it starts loading). The log carries counts and times only, never text.
 */
@Singleton
class MeaningIndex(
    private val db: JustStudyDatabase,
    vectors: () -> MeaningDatabase,
    private val embedder: MeaningEmbedder,
    private val vocabulary: suspend () -> List<VocabularyWord> = { emptyList() },
) {
    constructor(db: JustStudyDatabase, vectors: MeaningDatabase, embedder: MeaningEmbedder, vocabulary: suspend () -> List<VocabularyWord> = { emptyList() }) :
        this(db, { vectors }, embedder, vocabulary)

    // meaning.db opens on the first use, never with the app's start
    @Inject constructor(db: JustStudyDatabase, vectors: dagger.Lazy<MeaningDatabase>, embedder: MeaningEmbedder, documents: DocumentRepository) :
        this(db, { vectors.get() }, embedder, { documents.vocabulary() })

    private class Fragment(val id: String, val hash: String, val topic: String, val text: String)

    private val notes by lazy { vectors().noteVectorsDao() }
    private val words by lazy { vectors().wordVectorsDao() }
    private val lock = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    @Volatile private var noteCache: Map<String, FloatArray>? = null
    @Volatile private var wordCache: Map<String, FloatArray>? = null
    @Volatile private var synced = -1L // notes_fts' version at the last sync

    @Volatile private var background: Job? = null

    /** In the background: the first open of 0.21, after a backup import, after processing, a new word. */
    fun syncInBackground() {
        if (embedder.version == null || background?.isActive == true) return
        background = scope.launch { runCatching { sync() } }
    }

    /**
     * The app is hidden (D0211-3): the background sync stops, so it never binds :nlp again with nobody using the app; what
     * it embedded is kept and the rest goes on the next time the app opens. Processing a PDF (its own sync) goes on.
     */
    fun stopBackground() { background?.cancel() }

    /** Brings both tables in line with notes_fts and All vocabulary; how many texts it embedded. Frees the model after. */
    suspend fun sync(): Int = lock.withLock {
        val version = embedder.version ?: return 0
        var done = 0
        try {
            done = syncNotes(version)
            done += syncWords(version)
        } finally {
            if (done > 0) embedder.indexed()
        }
        done
    }

    private suspend fun syncNotes(version: String): Int {
        val start = System.nanoTime()
        synced = notesVersion()
        val fragments = db.useReaderConnection { c ->
            c.usePrepared("SELECT chroma_id, text_hash, topic, text FROM notes_fts ORDER BY rowid") { st ->
                buildList { while (st.step()) add(Fragment(st.getText(0), st.getText(1), st.getText(2), st.getText(3))) }
            }
        }
        val wanted = fragments.associate { it.id to it.hash }
        val keys = notes.keys()
        // a vector counts while its fragment is there with the same text (reprocessed or imported: new text, new vector)
        val current = keys.filter { it.modelVersion == version && wanted[it.chunkId] == it.textHash }.mapTo(HashSet()) { it.chunkId }
        val stale = keys.map { it.chunkId }.filter { it !in current }
        stale.chunked(500).forEach { notes.delete(it) }
        val missing = fragments.filter { it.id !in current }.distinctBy { it.id }
        var done = 0
        for (batch in missing.chunked(NOTE_BATCH)) {
            val out = embedder.embed(batch.map { documentText(it.text, it.topic) }) ?: break
            notes.upsert(batch.mapIndexed { i, f -> NoteVectorsEntity(f.id, f.hash, version, bytes(out[i])) })
            done += batch.size
        }
        if (stale.isNotEmpty() || done > 0) noteCache = null
        if (missing.isNotEmpty() || stale.isNotEmpty()) {
            Log.i("JustStudy", "meaning_index fragments=${fragments.size} embedded=$done dropped=${stale.size} ms=${(System.nanoTime() - start) / 1_000_000}")
        }
        return done
    }

    private suspend fun syncWords(version: String): Int {
        val start = System.nanoTime()
        val list = vocabulary().distinctBy { norm(it.korean) }
        val texts = list.associate { norm(it.korean) to wordText(it) }
        val keys = words.keys()
        val current = keys.filter { it.modelVersion == version && texts[it.wordKey]?.let(::hash) == it.textHash }.mapTo(HashSet()) { it.wordKey }
        val stale = keys.map { it.wordKey }.filter { it !in current }
        stale.chunked(500).forEach { words.delete(it) }
        val missing = texts.keys.filter { it !in current }
        var done = 0
        for (batch in missing.chunked(WORD_BATCH)) {
            val out = embedder.embed(batch.map { documentText(texts.getValue(it)) }) ?: break
            words.upsert(batch.mapIndexed { i, k -> WordVectorsEntity(k, hash(texts.getValue(k)), version, bytes(out[i])) })
            done += batch.size
        }
        if (stale.isNotEmpty() || done > 0) wordCache = null
        if (missing.isNotEmpty() || stale.isNotEmpty()) {
            Log.i("JustStudy", "meaning_words words=${list.size} embedded=$done dropped=${stale.size} ms=${(System.nanoTime() - start) / 1_000_000}")
        }
        return done
    }

    /** Changes whenever a fragment is added or removed (as NotesSearch.version). */
    private suspend fun notesVersion(): Long = db.useReaderConnection { c ->
        c.usePrepared("SELECT COALESCE(MAX(rowid), 0) * 100000 + COUNT(*) FROM notes_fts") { it.step(); it.getLong(0) }
    }

    /** Waits for the model for at most [ms] (loading it); false if it is not there by then. Never on a search's path. */
    suspend fun awaitModel(ms: Long): Boolean {
        if (embedder.version == null) return false
        embedder.warmUp()
        var left = ms
        while (!embedder.loaded && left > 0) { delay(100); left -= 100 }
        return embedder.loaded
    }

    /** The fragments most alike to [text] (id, similarity), at least [threshold], at most [k]; empty while the model loads. */
    suspend fun near(text: String, k: Int, threshold: Float): List<Pair<String, Float>> {
        if (embedder.version == null) return emptyList()
        if (notesVersion() != synced) syncInBackground() // a note written or a PDF processed since: its vectors, in the background
        if (!embedder.loaded) { embedder.warmUp(); return emptyList() }
        val all = noteCache ?: notes.all().associate { it.chunkId to floats(it.vector) }.also { noteCache = it }
        if (all.isEmpty()) return emptyList()
        val query = embedder.embed(listOf(queryText(text)))?.firstOrNull() ?: return emptyList()
        return nearest(query, all, threshold, k)
    }

    /** All vocabulary's "Similar meaning" for [query]: the 5 words of [vocabulary] nearest by meaning, no threshold, none of [exact]. */
    suspend fun similarVocabulary(query: String, vocabulary: List<VocabularyWord>, exact: List<VocabularyWord>): List<VocabularyWord> {
        if (embedder.version == null) return emptyList()
        if (!embedder.loaded) { embedder.warmUp(); return emptyList() }
        val all = wordCache ?: words.all().associate { it.wordKey to floats(it.vector) }.also { wordCache = it }
        if (vocabulary.any { norm(it.korean) !in all }) syncInBackground() // a new word: its vector, for the next search
        if (all.isEmpty()) return emptyList()
        val q = embedder.embed(listOf(queryText(query)))?.firstOrNull() ?: return emptyList()
        return similarFrom(nearest(q, all, -2f, exact.size + SIMILAR_WORDS).map { it.first }, vocabulary, exact)
    }

    private companion object {
        const val NOTE_BATCH = 16 // ~16 × 2 KB of text in, 16 × 3 KB of vector out: far below Binder's ~500 KB
        const val WORD_BATCH = 64

        fun wordText(w: VocabularyWord) = "${w.korean} = ${w.english}"

        fun hash(text: String) = MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).take(8).joinToString("") { "%02x".format(it) }

        fun bytes(v: FloatArray): ByteArray = ByteBuffer.allocate(v.size * 4).order(ByteOrder.LITTLE_ENDIAN).apply { asFloatBuffer().put(v) }.array()

        fun floats(b: ByteArray): FloatArray = FloatArray(b.size / 4).also { ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().get(it) }
    }
}

/** "Similar meaning": the words of [ranked] (norm(korean), nearest first) that are in [vocabulary] and not in [exact], at most [max]. */
fun similarFrom(ranked: List<String>, vocabulary: List<VocabularyWord>, exact: List<VocabularyWord>, max: Int = SIMILAR_WORDS): List<VocabularyWord> {
    val byKey = vocabulary.associateBy { norm(it.korean) }
    val skip = exact.mapTo(HashSet()) { norm(it.korean) }
    return ranked.asSequence().filter { it !in skip }.mapNotNull { byKey[it] }.take(max).toList()
}

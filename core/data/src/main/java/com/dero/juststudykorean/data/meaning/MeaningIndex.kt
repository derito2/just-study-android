package com.dero.juststudykorean.data.meaning

import android.util.Log
import androidx.room3.useReaderConnection
import com.dero.juststudykorean.data.db.JustStudyDatabase
import com.dero.juststudykorean.data.db.MeaningDatabase
import com.dero.juststudykorean.data.db.NoteVectorsEntity
import com.dero.juststudykorean.data.documents.VocabularyWord
import com.dero.juststudykorean.data.teacher.NotesSearch
import com.dero.juststudykorean.korean.Chunk
import com.dero.juststudykorean.korean.extractPairs
import com.dero.juststudykorean.korean.meaning.SIMILAR_WORDS
import com.dero.juststudykorean.korean.meaning.documentText
import com.dero.juststudykorean.korean.meaning.nearest
import com.dero.juststudykorean.korean.meaning.queryText
import com.dero.juststudykorean.korean.norm
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.inject.Inject
import javax.inject.Singleton

/** The model of the search by meaning (EmbeddingGemma 2 in :app). Lazy, like Kiwi (D021-15). */
interface MeaningEmbedder {
    /** Which model writes the vectors (a new one indexes everything again); null: this APK has no model. */
    val version: String?

    /** Loaded now: a query can use it without waiting. */
    val loaded: Boolean

    /** Starts loading in the background, if it is not loaded or loading. */
    fun warmUp()

    /** The vectors of [texts] (unit length, in order), loading the model first if needed; null if it failed. */
    suspend fun embed(texts: List<String>): List<FloatArray>?
}

/**
 * D021-17: one vector per fragment of your notes (notes_fts), in note_vectors (phone-only, not in the backup). [sync] embeds
 * the fragments without a vector of the current model and drops the rest; [near] never waits for the model (not loaded:
 * nothing, and it starts loading). The log carries counts and times only, never text.
 */
@Singleton
class MeaningIndex @Inject constructor(private val db: JustStudyDatabase, private val vectors: MeaningDatabase, private val embedder: MeaningEmbedder) {
    private class Fragment(val id: String, val hash: String, val topic: String, val text: String)

    private val dao = vectors.noteVectorsDao()
    private val lock = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    @Volatile private var cache: Map<String, FloatArray>? = null
    @Volatile private var synced = -1L // notes_fts' version at the last sync

    /** In the background: the first open of 0.21, after a backup import, after processing. */
    fun syncInBackground() { if (embedder.version != null) scope.launch { runCatching { sync() } } }

    /** Brings note_vectors in line with notes_fts; how many fragments it embedded. */
    suspend fun sync(): Int = lock.withLock {
        val version = embedder.version ?: return 0
        val start = System.nanoTime()
        val fragments = db.useReaderConnection { c ->
            c.usePrepared("SELECT chroma_id, text_hash, topic, text FROM notes_fts ORDER BY rowid") { st ->
                buildList { while (st.step()) add(Fragment(st.getText(0), st.getText(1), st.getText(2), st.getText(3))) }
            }
        }
        synced = notesVersion()
        val keys = dao.keys()
        val wanted = fragments.associate { it.id to it.hash }
        // a vector counts while its fragment is there with the same text (reprocessed or imported: new text, new vector)
        val current = keys.filter { it.modelVersion == version && wanted[it.chunkId] == it.textHash }.mapTo(HashSet()) { it.chunkId }
        val stale = keys.map { it.chunkId }.filter { it !in current }
        if (stale.isNotEmpty()) stale.chunked(500).forEach { dao.delete(it) }
        val missing = fragments.filter { it.id !in current }.distinctBy { it.id }
        var done = 0
        for (batch in missing.chunked(BATCH)) {
            val out = embedder.embed(batch.map { documentText(it.text, it.topic) }) ?: break
            dao.upsert(batch.mapIndexed { i, f -> NoteVectorsEntity(f.id, f.hash, version, bytes(out[i])) })
            done += batch.size
        }
        if (stale.isNotEmpty() || done > 0) cache = null
        if (missing.isNotEmpty() || stale.isNotEmpty()) {
            Log.i("JustStudy", "meaning_index fragments=${fragments.size} embedded=$done dropped=${stale.size} ms=${(System.nanoTime() - start) / 1_000_000}")
        }
        done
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
        while (!embedder.loaded && left > 0) { kotlinx.coroutines.delay(100); left -= 100 }
        return embedder.loaded
    }

    /** All vocabulary's "Similar meaning" for [query]: the 5 nearest words by meaning, without a threshold (D021-17). */
    suspend fun similarVocabulary(query: String, vocabulary: List<VocabularyWord>, exact: List<VocabularyWord>): List<VocabularyWord> {
        val ids = near(query, NEAR_FRAGMENTS, -1f).map { it.first }
        if (ids.isEmpty()) return emptyList()
        val chunks = kotlinx.coroutines.withContext(Dispatchers.IO) { NotesSearch(db).byIds(ids).map { it.chunk } }
        return similarWords(chunks, vocabulary, exact)
    }

    /** The fragments most alike to [text] (id, similarity), at least [threshold], at most [k]; empty while the model loads. */
    suspend fun near(text: String, k: Int, threshold: Float): List<Pair<String, Float>> {
        if (embedder.version == null) return emptyList()
        if (notesVersion() != synced) syncInBackground() // a note written or a PDF processed since: its vectors, in the background
        if (!embedder.loaded) { embedder.warmUp(); return emptyList() }
        val all = cache ?: dao.all().associate { it.chunkId to floats(it.vector) }.also { cache = it }
        if (all.isEmpty()) return emptyList()
        val query = embedder.embed(listOf(queryText(text)))?.firstOrNull() ?: return emptyList()
        return nearest(query, all, threshold, k)
    }

    private companion object {
        const val BATCH = 16
        const val NEAR_FRAGMENTS = 20

        fun bytes(v: FloatArray): ByteArray = ByteBuffer.allocate(v.size * 4).order(ByteOrder.LITTLE_ENDIAN).apply { asFloatBuffer().put(v) }.array()

        fun floats(b: ByteArray): FloatArray = FloatArray(b.size / 4).also { ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().get(it) }
    }
}

/** All vocabulary's "Similar meaning": the words of the [near] fragments, nearest first, that are in [vocabulary] and not in [exact]. */
fun similarWords(near: List<Chunk>, vocabulary: List<VocabularyWord>, exact: List<VocabularyWord>, max: Int = SIMILAR_WORDS): List<VocabularyWord> {
    val byKey = vocabulary.associateBy { norm(it.korean) }
    val skip = exact.mapTo(HashSet()) { norm(it.korean) }
    val out = LinkedHashMap<String, VocabularyWord>()
    for (chunk in near) for (pair in extractPairs(chunk)) {
        val key = norm(pair.korean)
        if (key in skip) continue
        byKey[key]?.let { out.putIfAbsent(key, it) }
        if (out.size == max) return out.values.toList()
    }
    return out.values.toList()
}

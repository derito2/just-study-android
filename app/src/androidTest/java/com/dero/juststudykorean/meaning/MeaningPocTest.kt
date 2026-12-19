package com.dero.juststudykorean.meaning

import android.os.Debug
import android.os.SystemClock
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dero.juststudykorean.data.db.JustStudyDatabase
import com.dero.juststudykorean.data.db.NotesFtsEntity
import com.dero.juststudykorean.data.teacher.NotesSearch
import com.dero.juststudykorean.korean.meaning.documentText
import com.dero.juststudykorean.korean.meaning.nearest
import com.dero.juststudykorean.korean.meaning.queryText
import com.dero.juststudykorean.korean.meaning.rrf
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.Assert.assertNull
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * 0.21.0 PR E (D021-5, docs/poc/14-embeddings.md), on the phone: search by meaning with EmbeddingGemma 2 270M on the invented
 * corpus of tools/meaning_poc (300 entries, 130 queries; never the owner's notes). Today's FTS is NotesSearch itself over an
 * in-memory database holding the corpus as notes. Compares FTS, vectors and the hybrid (RRF) at 256 and 768 dimensions; the
 * threshold is set with half of the queries and measured with the other half. Writes files/meaning-poc/ of the app under
 * test (the corpus is invented, so its results can be read); logs nothing. Skipped when the APK has no model.
 */
@RunWith(AndroidJUnit4::class)
class MeaningPocTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val context = inst.targetContext
    private val out = File(context.filesDir, "meaning-poc").apply { mkdirs() }

    private class Entry(val id: String, val topic: String, val korean: String, val text: String)
    private class Query(val kind: String, val text: String, val answers: Set<String>, val half: String)

    private fun asset(name: String) = JSONArray(inst.context.assets.open("meaning-poc/$name").bufferedReader().use { it.readText() })

    private val entries = asset("corpus.json").let { a -> (0 until a.length()).map { a.getJSONObject(it) }.map { Entry(it.getString("id"), it.getString("topic"), it.getString("korean"), it.getString("text")) } }
    private val queries = asset("queries.json").let { a ->
        (0 until a.length()).map { a.getJSONObject(it) }.map { o ->
            Query(o.getString("kind"), o.getString("query"), o.getJSONArray("answers").let { x -> (0 until x.length()).map { x.getString(it) }.toSet() }, o.getString("half"))
        }
    }
    private val korean = entries.associate { it.id to it.korean }
    private val old = queries.filter { !it.kind.startsWith("new_") }

    private fun pssMb(): Long { Runtime.getRuntime().gc(); System.runFinalization(); return Debug.getPss() / 1024 }

    private fun p(values: List<Long>, q: Double) = values.sorted()[((values.size - 1) * q).toInt()]

    @Test
    fun measure() = runBlocking {
        val queries = old
        val report = StringBuilder()
        val pss0 = pssMb()

        // Today's FTS over the corpus.
        val db = Room.inMemoryDatabaseBuilder(context, JustStudyDatabase::class.java).setDriver(BundledSQLiteDriver()).build()
        db.notesFtsDao().insertAll(entries.map { NotesFtsEntity(documentId = 1, chromaId = it.id, page = 1, section = null, topic = it.topic, contentType = "vocabulary", textHash = it.id, text = it.text) })
        val fts = NotesSearch(db)
        val ftsLists = queries.associateWith { q -> fts.retrieve(q.text, 10).hits.map { it.id }.distinct() }

        // The model: copied from the APK, then loaded (lazily, by the first vector).
        var start = SystemClock.elapsedRealtime()
        val file = MeaningModel.installedModel(context)
        assumeTrue("no model in this APK (models/ was empty when it was built)", file != null)
        val copyMs = SystemClock.elapsedRealtime() - start
        val model = MeaningModel(context)
        start = SystemClock.elapsedRealtime()
        model.embed(queryText("warm up"), 256)!!
        val loadMs = SystemClock.elapsedRealtime() - start
        val pssModel = pssMb()
        report.append("model\tfile_mb=${file!!.length() / 1_000_000}\tcopy_ms=$copyMs\tload_ms=$loadMs\tpss_before_mb=$pss0\tpss_loaded_mb=$pssModel\tmodel_ram_mb=${pssModel - pss0}\n")

        for (dims in listOf(256, 768)) {
            start = SystemClock.elapsedRealtime()
            val vectors = HashMap<String, FloatArray>()
            for (chunk in entries.chunked(20)) model.embedAll(chunk.map { documentText(it.text, it.topic) }, dims)!!.forEachIndexed { i, v -> vectors[chunk[i].id] = v }
            val indexMs = SystemClock.elapsedRealtime() - start
            val queryVectors = queries.associateWith { model.embed(queryText(it.text), dims)!! }
            val pssIndexed = pssMb()

            // Threshold: set with the "set" half, then measured with the "measure" half.
            fun results(q: Query, t: Float) = Triple(
                ftsLists.getValue(q).take(5),
                nearest(queryVectors.getValue(q), vectors, t, 10).map { it.first },
                rrf(listOf(ftsLists.getValue(q), nearest(queryVectors.getValue(q), vectors, t, 10).map { it.first })).take(5),
            )
            fun score(half: String, t: Float): Double {
                val related = queries.filter { it.half == half && it.kind != "nothing" }
                val nothing = queries.filter { it.half == half && it.kind == "nothing" }
                return related.count { q -> results(q, t).third.any { it in q.answers } }.toDouble() / related.size +
                    nothing.count { q -> results(q, t).second.isEmpty() }.toDouble() / nothing.size
            }
            val threshold = (20..80).map { it / 100f }.maxWith(compareBy<Float> { score("set", it) }.thenByDescending { it })

            for (half in listOf("measure", "all")) {
                for (kind in listOf("english", "korean", "missing", "nothing")) {
                    val qs = queries.filter { it.kind == kind && (half == "all" || it.half == half) }
                    val r = qs.map { results(it, threshold) }
                    val line = if (kind == "nothing") {
                        "fts_empty=${r.count { it.first.isEmpty() }}/${qs.size}\tvectors_none_above=${r.count { it.second.isEmpty() }}/${qs.size}\thybrid_empty=${r.count { it.third.isEmpty() }}/${qs.size}"
                    } else {
                        fun hit(i: Int) = qs.indices.count { n -> r[n].toList()[i].let { list -> (list as List<*>).take(5).any { it in qs[n].answers } } }
                        "fts=${hit(0)}/${qs.size}\tvectors=${hit(1)}/${qs.size}\thybrid=${hit(2)}/${qs.size}"
                    }
                    report.append("recall5\tdims=$dims\tthreshold=$threshold\thalf=$half\t$kind\t$line\n")
                }
            }

            // Query time: today's FTS, the query's vector, the nearest and the fusion, as a search would do it.
            val times = queries.map { q ->
                val t0 = SystemClock.elapsedRealtimeNanos()
                val f = fts.retrieve(q.text, 10).hits.map { it.id }
                val v = model.embed(queryText(q.text), dims)!!
                rrf(listOf(f, nearest(v, vectors, threshold, 10).map { it.first })).take(5)
                (SystemClock.elapsedRealtimeNanos() - t0) / 1_000_000
            }
            report.append("timing\tdims=$dims\tindex_300_ms=$indexMs\tquery_p50_ms=${p(times, .5)}\tquery_p90_ms=${p(times, .9)}\tquery_max_ms=${times.max()}\tpss_indexed_mb=$pssIndexed\n")

            // Every query with its top 5 (invented corpus), for the 10 rows to review.
            File(out, "rows-$dims.tsv").writeText(buildString {
                for (q in queries) {
                    val (f, v, h) = results(q, threshold)
                    append("${q.kind}\t${q.half}\t${q.text}\t${h.any { it in q.answers }}\thybrid=${h.joinToString(",") { korean.getValue(it) }}\tfts=${f.joinToString(",") { korean.getValue(it) }}\tvectors=${v.take(5).joinToString(",") { korean.getValue(it) }}\ttop_sim=${"%.2f".format(nearest(queryVectors.getValue(q), vectors, -1f, 1).first().second)}\n")
                }
            })
        }
        model.release()
        db.close()

        // 0 crashes: a broken model is null, and the search goes on with the FTS alone.
        val broken = File(context.cacheDir, "broken.litertlm").apply { writeBytes(ByteArray(4096) { 7 }) }
        val bad = MeaningModel({ broken }, context.cacheDir)
        assertNull(bad.embed(queryText("food"), 256))
        report.append("broken_model\tembed=null\tno_crash=true\n")
        broken.delete()

        File(out, "report.tsv").writeText(report.toString())
    }

    /**
     * Second round (the owner's decision): which rule may give Teacher passages by vector, measured on 40 NEW queries
     * committed before this ran. The fixed threshold 0.64, and the margin rule: a vector hit counts when its similarity
     * minus the mean of the rest (every entry but the first) reaches a margin set ONLY with the 130 old queries
     * (best recall with >= 90 % of the "nothing" ones empty). Teacher's bar: >= 90 % of "nothing" empty and >= 60 % recall@5.
     * Also All vocabulary's "Similar meaning": the 5 nearest, no threshold. 768 dimensions.
     */
    @Test
    fun newQueries() = runBlocking {
        val dims = 768
        val db = Room.inMemoryDatabaseBuilder(context, JustStudyDatabase::class.java).setDriver(BundledSQLiteDriver()).build()
        db.notesFtsDao().insertAll(entries.map { NotesFtsEntity(documentId = 1, chromaId = it.id, page = 1, section = null, topic = it.topic, contentType = "vocabulary", textHash = it.id, text = it.text) })
        val fts = NotesSearch(db)
        assumeTrue("no model in this APK", MeaningModel.installedModel(context) != null)
        val model = MeaningModel(context)
        val vectors = HashMap<String, FloatArray>()
        for (chunk in entries.chunked(20)) model.embedAll(chunk.map { documentText(it.text, it.topic) }, dims)!!.forEachIndexed { i, v -> vectors[chunk[i].id] = v }

        class Seen(val q: Query, val fts: List<String>, val sims: List<Pair<String, Float>>) { // sims: most alike first
            val meanRest = sims.drop(1).map { it.second }.average().toFloat()
        }
        val seen = queries.map { q -> Seen(q, fts.retrieve(q.text, 10).hits.map { it.id }.distinct(), nearest(model.embed(queryText(q.text), dims)!!, vectors, -2f, entries.size)) }
        fun fixed(s: Seen, t: Float) = s.sims.filter { it.second >= t }.take(10).map { it.first }
        fun margin(s: Seen, m: Float) = s.sims.filter { it.second - s.meanRest >= m }.take(10).map { it.first }
        fun hybrid(s: Seen, accepted: List<String>) = rrf(listOf(s.fts, accepted)).take(5)
        fun related(s: Seen) = !s.q.kind.endsWith("nothing")
        fun score(set: List<Seen>, rule: (Seen) -> List<String>): Pair<Double, Double> {
            val r = set.filter(::related); val n = set.filterNot(::related)
            return r.count { s -> hybrid(s, rule(s)).any { it in s.q.answers } }.toDouble() / r.size to n.count { rule(it).isEmpty() }.toDouble() / n.size
        }

        // The margin, from the old queries only.
        val oldSeen = seen.filter { !it.q.kind.startsWith("new_") }
        val margins = (0..80).map { it / 200f }
        val passing = margins.filter { score(oldSeen) { s -> margin(s, it) }.second >= 0.9 }
        val m = if (passing.isNotEmpty()) passing.maxWith(compareBy<Float> { score(oldSeen) { s -> margin(s, it) }.first }.thenBy { it })
            else margins.maxWith(compareBy<Float> { score(oldSeen) { s -> margin(s, it) }.let { it.first + it.second } }.thenBy { it })

        val new = seen.filter { it.q.kind.startsWith("new_") }
        val report = StringBuilder()
        for ((name, rule) in listOf<Pair<String, (Seen) -> List<String>>>("fixed_0.64" to { s -> fixed(s, 0.64f) }, "margin_${"%.3f".format(m)}" to { s -> margin(s, m) })) {
            val (oldRecall, oldEmpty) = score(oldSeen, rule)
            val (recall, empty) = score(new, rule)
            val vecOnly = new.filter(::related).count { s -> rule(s).take(5).any { it in s.q.answers } }
            val pass = empty >= 0.9 && recall >= 0.6
            report.append("rule\t$name\tnew_nothing_empty=${"%.0f".format(empty * 100)}%\tnew_recall5_hybrid=${"%.0f".format(recall * 100)}%\tnew_recall5_vectors=$vecOnly/20\told_nothing_empty=${"%.0f".format(oldEmpty * 100)}%\told_recall5=${"%.0f".format(oldRecall * 100)}%\tteacher_bar=${if (pass) "PASS" else "FAIL"}\n")
        }
        val similar = new.filter(::related).count { s -> s.sims.take(5).any { it.first in s.q.answers } }
        val ftsOnly = new.filter(::related).count { s -> s.fts.take(5).any { it in s.q.answers } }
        report.append("all_vocabulary_similar_meaning\tnearest5_no_threshold_recall=$similar/20\tfts_only=$ftsOnly/20\n")
        File(out, "report-new.tsv").writeText(report.toString())
        File(out, "rows-new.tsv").writeText(buildString {
            for (s in new) append("${s.q.kind}\t${s.q.text}\ttop=${s.sims.take(5).joinToString(",") { korean.getValue(it.first) + ":" + "%.2f".format(it.second) }}\tmean_rest=${"%.2f".format(s.meanRest)}\tfixed=${fixed(s, 0.64f).take(5).joinToString(",") { korean.getValue(it) }}\tmargin=${margin(s, m).take(5).joinToString(",") { korean.getValue(it) }}\tfts=${s.fts.take(5).joinToString(",") { korean.getValue(it) }}\n")
        })
        model.release()
        db.close()
    }
}

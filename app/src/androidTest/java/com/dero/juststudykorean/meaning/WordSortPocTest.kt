package com.dero.juststudykorean.meaning

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dero.juststudykorean.korean.coach.CATEGORIES
import com.dero.juststudykorean.korean.coach.belongs
import com.dero.juststudykorean.korean.meaning.MEANING_DIMS
import com.dero.juststudykorean.korean.meaning.cosine
import com.dero.juststudykorean.korean.meaning.documentText
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * 0.21.1 PR B (D0211-2, docs/poc/15-word-sort.md), on the phone: how alike each invented word of tools/word_sort_poc is to
 * each of the 15 categories: "centroid" (the mean of its name and list words), "text" (one text with all of them) and
 * "nearest" (its name or list word most alike, second try). `-e set words2` picks the set (default words, the first try).
 * Writes files/word-sort-poc/sims-{set}.tsv of the app under test (invented words only); the threshold and margin are
 * chosen from it with tools/word_sort_poc/tune.py. Skipped without the model.
 */
@RunWith(AndroidJUnit4::class)
class WordSortPocTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val context = inst.targetContext

    @Test
    fun measure() = runBlocking {
        assumeTrue("no model in this APK", MeaningModel.installedModel(context) != null)
        val set = androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("set") ?: "words"
        val words = JSONArray(inst.context.assets.open("word-sort-poc/$set.json").bufferedReader().use { it.readText() }).let { a -> (0 until a.length()).map { a.getJSONObject(it) } }
        val model = MeaningModel(context)
        val wordVectors = model.embedAll(words.map { documentText("${it.getString("korean")} = ${it.getString("english")}") }, MEANING_DIMS)!!
        val names = CATEGORIES.keys.toList()
        val members = names.map { n -> model.embedAll((listOf(n) + CATEGORIES.getValue(n)).map { documentText(it) }, MEANING_DIMS)!! }
        val centroids = members.map(::categoryCentroid)
        val texts = model.embedAll(names.map { n -> documentText(CATEGORIES.getValue(n).joinToString(", "), n) }, MEANING_DIMS)!!
        val methods = mapOf<String, (FloatArray) -> List<Float>>(
            "centroid" to { w -> centroids.map { cosine(w, it) } },
            "text" to { w -> texts.map { cosine(w, it) } },
            "nearest" to { w -> members.map { vs -> vs.maxOf { cosine(w, it) } } },
        )
        val out = File(context.filesDir, "word-sort-poc").apply { mkdirs() }
        File(out, "sims-$set.tsv").writeText(buildString {
            append("i\thalf\tkind\texpected\tfixed\tmethod\t").append(names.joinToString("\t")).append('\n')
            words.forEachIndexed { i, w ->
                val fixed = names.filter { belongs(it, w.getString("english")) }.joinToString(",").ifEmpty { "-" }
                for ((method, sims) in methods) {
                    append("$i\t${w.getString("half")}\t${w.getString("kind")}\t${w.getString("category")}\t$fixed\t$method\t")
                    append(sims(wordVectors[i]).joinToString("\t") { "%.4f".format(it) }).append('\n')
                }
            }
        })
    }

    private fun categoryCentroid(vs: List<FloatArray>): FloatArray = FloatArray(vs[0].size) { d -> vs.sumOf { it[d].toDouble() }.toFloat() / vs.size }
}

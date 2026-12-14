package com.dero.juststudykorean.kiwi

import android.os.Debug
import android.os.SystemClock
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import com.dero.juststudykorean.korean.reader.Gloss
import com.dero.juststudykorean.korean.reader.ReaderNotes
import com.dero.juststudykorean.korean.reader.lookup
import java.io.File
import kotlin.random.Random
import kr.pe.bab2min.Kiwi
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * 0.21.0 PR C, part 1: the Kiwi PoC on the phone (built with -Pkiwi). Each test writes its numbers to
 * files/qa/kiwi_<test>.json of the app under test; the log carries counts only. The goldens are invented sentences.
 */
class KiwiPoc {
    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext
    private val tests = InstrumentationRegistry.getInstrumentation().context
    private val option = Kiwi.AnalyzeOption(Kiwi.Match.allWithNormalizing)

    private fun save(name: String, json: JSONObject) {
        File(ctx.filesDir, "qa").apply { mkdirs() }.resolve("kiwi_$name.json").writeText(json.toString(1))
    }

    private fun ready(): Kiwi {
        KiwiHolder.warmUp(ctx)
        assertTrue("Kiwi did not load in 60 s", KiwiHolder.await(60_000))
        return KiwiHolder.kiwi ?: throw AssertionError("Kiwi failed to load", KiwiHolder.failure)
    }

    private class Case(val family: String, val sentence: String, val word: String, val lemma: String)

    private fun cases(file: String): List<Case> {
        val all = JSONObject(tests.assets.open(file).bufferedReader().readText()).getJSONArray("cases")
        return (0 until all.length()).map { all.getJSONObject(it) }.map { Case(it.optString("family", "-"), it.getString("sentence"), it.getString("word"), it.getString("lemma")) }
    }

    private fun kiwiLemma(kiwi: Kiwi, c: Case): String? {
        val start = c.sentence.indexOf(c.word)
        return KiwiLemma.of(kiwi.analyze(c.sentence, 1, option)[0].tokens, start, start + c.word.length)
    }

    /** Today's rules at their best: the Reader's lookup with every dictionary form of the golden as your notes. */
    private fun rulesLemma(word: String, notes: ReaderNotes): String? = when (val g = lookup(word, notes)) {
        is Gloss.Entry -> g.korean
        is Gloss.Inflected -> g.lemma
        else -> null
    }

    private fun pss(): Long = Debug.MemoryInfo().also { Debug.getMemoryInfo(it) }.totalPss.toLong() // KB

    @Test
    fun load() {
        ready()
        val warm = KiwiHolder.loadMs
        // RAM and a cold build of a second instance, with the first one already loaded (as the app would have it).
        Runtime.getRuntime().gc()
        val pss0 = pss(); val native0 = Debug.getNativeHeapAllocatedSize()
        val t0 = SystemClock.elapsedRealtime()
        val second = KiwiHolder.build(ctx.assets)
        val cold = SystemClock.elapsedRealtime() - t0
        val pss1 = pss(); val native1 = Debug.getNativeHeapAllocatedSize()
        second.close()
        val out = JSONObject().put("warm_up_ms", warm).put("cold_build_ms", cold)
            .put("pss_kb_before", pss0).put("pss_kb_after", pss1).put("native_heap_delta_kb", (native1 - native0) / 1024)
        save("load", out)
        Log.i("KiwiPoc", "load warm_up_ms=$warm cold_build_ms=$cold pss_delta_kb=${pss1 - pss0} native_delta_kb=${(native1 - native0) / 1024}")
    }

    /** The same model read by path from private storage (copied once from assets) instead of through streams. */
    @Test
    fun loadFromFile() {
        val dir = File(ctx.noBackupFilesDir, KiwiHolder.MODEL_DIR)
        val c0 = SystemClock.elapsedRealtime()
        if (!dir.resolve("cong.mdl").exists()) {
            dir.mkdirs()
            ctx.assets.list(KiwiHolder.MODEL_DIR)!!.forEach { n -> ctx.assets.open("${KiwiHolder.MODEL_DIR}/$n").use { i -> dir.resolve(n).outputStream().use { i.copyTo(it) } } }
        }
        val copy = SystemClock.elapsedRealtime() - c0
        Runtime.getRuntime().gc()
        val pss0 = pss()
        val t0 = SystemClock.elapsedRealtime()
        val kiwi = kr.pe.bab2min.KiwiBuilder(dir.absolutePath, 1, kr.pe.bab2min.KiwiBuilder.BuildOption.default_, kr.pe.bab2min.KiwiBuilder.ModelType.none).use { it.build() }
        val build = SystemClock.elapsedRealtime() - t0
        val pss1 = pss()
        kiwi.close()
        save("load_file", JSONObject().put("copy_ms", copy).put("build_ms", build).put("pss_delta_kb", pss1 - pss0))
        Log.i("KiwiPoc", "load_file copy_ms=$copy build_ms=$build pss_delta_kb=${pss1 - pss0}")
    }

    @Test
    fun speed() {
        val kiwi = ready()
        val sentences = (cases("kiwi_irregulars.json") + cases("kiwi_challenge.json")).map { it.sentence }
        sentences.forEach { kiwi.analyze(it, 1, option) } // warm
        val times = mutableListOf<Double>()
        repeat(3) { sentences.forEach { s -> val t = System.nanoTime(); kiwi.analyze(s, 1, option); times += (System.nanoTime() - t) / 1e6 } }
        times.sort()
        fun p(q: Double) = times[((times.size - 1) * q).toInt()]
        val out = JSONObject().put("n", times.size).put("p50_ms", p(0.5)).put("p90_ms", p(0.9)).put("p99_ms", p(0.99)).put("max_ms", times.last())
        save("speed", out)
        Log.i("KiwiPoc", "speed n=${times.size} p50=${"%.2f".format(p(0.5))} p90=${"%.2f".format(p(0.9))} p99=${"%.2f".format(p(0.99))}")
    }

    @Test
    fun goldens() {
        val kiwi = ready()
        val out = JSONObject()
        for (file in listOf("kiwi_irregulars.json", "kiwi_challenge.json")) {
            val all = cases(file)
            val notes = ReaderNotes(all.map { it.lemma }.toSet().associateWith { Gloss.Entry(it, "-", "golden", emptyList()) }, emptySet(), emptyList(), emptyList())
            val rows = JSONArray()
            val families = linkedMapOf<String, IntArray>() // n, kiwi, rules
            for (c in all) {
                val k = kiwiLemma(kiwi, c); val r = rulesLemma(c.word, notes)
                families.getOrPut(c.family) { IntArray(3) }.let { it[0]++; if (k == c.lemma) it[1]++; if (r == c.lemma) it[2]++ }
                rows.put(JSONObject().put("family", c.family).put("word", c.word).put("lemma", c.lemma).put("kiwi", k ?: JSONObject.NULL).put("rules", r ?: JSONObject.NULL))
            }
            val total = families.values.fold(IntArray(3)) { a, f -> IntArray(3) { a[it] + f[it] } }
            out.put(file, JSONObject().put("n", total[0]).put("kiwi", total[1]).put("rules", total[2]).put("cases", rows)
                .put("families", JSONObject().apply { families.forEach { (f, v) -> put(f, JSONArray(v.toList())) } }))
            Log.i("KiwiPoc", "goldens $file n=${total[0]} kiwi=${total[1]} rules=${total[2]}")
        }
        save("goldens", out)
    }

    /** 10 000 random or broken strings: no crash (a native one would end the process) and no exception. */
    @Test
    fun robustness() {
        val kiwi = ready()
        val rnd = Random(21)
        val emoji = listOf("😀", "👍🏽", "👩‍👩‍👧", "🇰🇷", "❤️", "🔥")
        fun hangul() = (0xAC00 + rnd.nextInt(11172)).toChar()
        fun jamo() = (if (rnd.nextBoolean()) 0x3131 + rnd.nextInt(51) else 0x1100 + rnd.nextInt(256)).toChar()
        fun any() = rnd.nextInt(0x10000).toChar() // lone surrogates and controls included
        fun mix(n: Int) = buildString { repeat(n) { append(when (rnd.nextInt(6)) { 0 -> hangul(); 1 -> jamo(); 2 -> ('a' + rnd.nextInt(26)); 3 -> ' '; 4 -> emoji.random(rnd); else -> any() }) } }
        val kinds = intArrayOf(0, 0, 0, 0, 0, 0, 0)
        var errors = 0; var longest = 0L
        for (i in 0 until 10_000) {
            val kind = i % 7
            val text = when (kind) {
                0 -> listOf("", " ", "\n", "\t", "\u0000", "   \n  ").random(rnd)
                1 -> buildString { repeat(1 + rnd.nextInt(10)) { append(emoji.random(rnd)) } }
                2 -> buildString { repeat(1 + rnd.nextInt(30)) { append(if (rnd.nextBoolean()) hangul() else ('a' + rnd.nextInt(26))) } }
                3 -> buildString { repeat(1 + rnd.nextInt(30)) { append(jamo()) } }
                4 -> buildString { repeat(1 + rnd.nextInt(30)) { append(any()) } }
                5 -> mix(5_000)
                else -> mix(1 + rnd.nextInt(200))
            }
            kinds[kind]++
            try {
                val t = SystemClock.elapsedRealtime()
                val tokens = kiwi.analyze(text, 1, option)[0].tokens
                KiwiLemma.of(tokens, 0, text.length)
                longest = maxOf(longest, SystemClock.elapsedRealtime() - t)
            } catch (e: Exception) { errors++ }
        }
        save("robustness", JSONObject().put("n", 10_000).put("by_kind", JSONArray(kinds.toList())).put("exceptions", errors).put("longest_ms", longest))
        Log.i("KiwiPoc", "robustness n=10000 exceptions=$errors longest_ms=$longest")
        assertTrue("exceptions: $errors", errors == 0)
    }

    /** A model that does not load is an exception the holder catches (the app goes on with the rules), not a crash. */
    @Test
    fun failedLoad() {
        try {
            KiwiHolder.build(ctx.assets, "kiwi_model_missing").close()
            fail("built without a model")
        } catch (e: Throwable) {
            if (e is AssertionError) throw e
            save("failed_load", JSONObject().put("exception", e.javaClass.simpleName))
            Log.i("KiwiPoc", "failed_load exception=${e.javaClass.simpleName}")
        }
    }
}

package com.dero.juststudykorean.kiwi

import android.os.Debug
import android.os.SystemClock
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import com.dero.juststudykorean.korean.lemmas
import com.dero.juststudykorean.korean.morph.dictionaryForm
import com.dero.juststudykorean.korean.reader.Gloss
import com.dero.juststudykorean.korean.reader.ReaderNotes
import com.dero.juststudykorean.korean.reader.lookup
import java.io.File
import kotlin.random.Random
import kr.pe.bab2min.Kiwi
import kr.pe.bab2min.KiwiBuilder
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * D021-15: Kiwi on the phone (docs/poc/12-kiwi.md). Each test writes its numbers to files/qa/kiwi_<test>.json of the
 * app under test; the log carries counts only. The goldens are invented sentences (golden/kiwi_*.json).
 */
class KiwiOnPhoneTest {
    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext
    private val tests = InstrumentationRegistry.getInstrumentation().context
    private val option = Kiwi.AnalyzeOption(Kiwi.Match.allWithNormalizing)

    private fun save(name: String, json: JSONObject) {
        File(ctx.filesDir, "qa").apply { mkdirs() }.resolve("kiwi_$name.json").writeText(json.toString(1))
    }

    private fun pss(): Long = Debug.MemoryInfo().also { Debug.getMemoryInfo(it) }.totalPss.toLong() // KB

    private fun gc() { repeat(2) { Runtime.getRuntime().gc(); SystemClock.sleep(200) } }

    /** A holder of its own (not the app's), loaded and ready. */
    private fun ready(holder: KiwiHolder = KiwiHolder(ctx)): KiwiHolder {
        holder.warmUp()
        val until = SystemClock.elapsedRealtime() + 30_000
        while (!holder.ready && SystemClock.elapsedRealtime() < until) SystemClock.sleep(20)
        assertTrue("Kiwi did not load in 30 s", holder.ready)
        return holder
    }

    private class Case(val family: String, val sentence: String, val word: String, val lemma: String) {
        val start get() = sentence.indexOf(word)
    }

    private fun json(file: String) = JSONObject(tests.assets.open(file).bufferedReader().readText())

    private fun cases(file: String): List<Case> {
        val all = json(file).getJSONArray("cases")
        return (0 until all.length()).map { all.getJSONObject(it) }.map { Case(it.optString("family", "-"), it.getString("sentence"), it.getString("word"), it.getString("lemma")) }
    }

    private fun notesOf(lemmas: Collection<String>) = ReaderNotes(lemmas.toSet().associateWith { Gloss.Entry(it, "-", "golden", emptyList()) }, emptySet(), emptyList(), emptyList())

    private fun rulesLemma(word: String, notes: ReaderNotes, morph: com.dero.juststudykorean.korean.morph.Morph = com.dero.juststudykorean.korean.morph.RulesMorph): String? =
        when (val g = lookup(word, notes, morph)) { is Gloss.Entry -> g.korean; is Gloss.Inflected -> g.lemma; else -> null }

    /** Kiwi's first reading of the word in its sentence (PoC 12's measure), with [kiwi] built with [options]. */
    private fun firstReading(kiwi: Kiwi, c: Case) = KiwiMorph.reading(kiwi.analyze(c.sentence, 1, option)[0].tokens, c.start, c.start + c.word.length)?.lemma

    /** Step 0: the same v0.26 base model with fewer dictionaries: time, RAM and the goldens. */
    @Test
    fun buildOptions() {
        val all = cases("kiwi_irregulars.json") + cases("kiwi_challenge.json")
        val out = JSONObject()
        for (options in listOf(KiwiBuilder.BuildOption.default_, 7, 3, 1)) {
            val times = mutableListOf<Long>(); var delta = 0L; var right = 0; val families = sortedMapOf<String, Int>()
            repeat(3) { run ->
                gc(); val p0 = pss()
                val t0 = SystemClock.elapsedRealtime()
                val kiwi = KiwiHolder.build(ctx.assets, options)
                times += SystemClock.elapsedRealtime() - t0
                if (run == 0) {
                    delta = pss() - p0
                    for (c in all) if (firstReading(kiwi, c) == c.lemma) { right++; families.merge(c.family, 1, Int::plus) }
                }
                kiwi.close()
            }
            out.put(options.toString(), JSONObject().put("load_ms", JSONArray(times)).put("pss_delta_kb", delta).put("right", right).put("n", all.size).put("families", JSONObject(families as Map<*, *>)))
            Log.i("KiwiTest", "options=$options load_ms=$times pss_delta_kb=$delta right=$right/${all.size}")
        }
        save("options", out)
    }

    /** The goldens: Kiwi's first reading, the rules (your notes = every form of the golden) and both (the app's lookup). */
    @Test
    fun goldens() {
        val morph = KiwiMorph.inProcess(ready())
        val out = JSONObject()
        for (file in listOf("kiwi_irregulars.json", "kiwi_challenge.json")) {
            val all = cases(file)
            val notes = notesOf(all.map { it.lemma })
            val families = linkedMapOf<String, IntArray>() // n, kiwi, rules, both
            val rows = JSONArray()
            for (c in all) {
                val k = morph.readings(c.sentence, c.start, c.start + c.word.length).firstOrNull()?.lemma
                val r = rulesLemma(c.word, notes)
                val b = rulesLemma(c.word, notes, morph)
                families.getOrPut(c.family) { IntArray(4) }.let { it[0]++; if (k == c.lemma) it[1]++; if (r == c.lemma) it[2]++; if (b == c.lemma) it[3]++ }
                rows.put(JSONObject().put("family", c.family).put("word", c.word).put("lemma", c.lemma).put("kiwi", k ?: JSONObject.NULL).put("rules", r ?: JSONObject.NULL).put("both", b ?: JSONObject.NULL))
            }
            val t = families.values.fold(IntArray(4)) { a, f -> IntArray(4) { a[it] + f[it] } }
            out.put(file, JSONObject().put("n", t[0]).put("kiwi", t[1]).put("rules", t[2]).put("both", t[3]).put("cases", rows)
                .put("families", JSONObject().apply { families.forEach { (f, v) -> put(f, JSONArray(v.toList())) } }))
            Log.i("KiwiTest", "goldens $file n=${t[0]} kiwi=${t[1]} rules=${t[2]} both=${t[3]}")
            if (file == "kiwi_irregulars.json") {
                assertTrue("Kiwi under 95 %", t[1] * 100 >= 95 * t[0])
                families.forEach { (f, v) -> assertTrue("Kiwi under the rules in $f", v[1] >= v[2]) }
            }
        }
        save("goldens", out)
    }

    /** Ambiguous words go to the reading your notes have; honorifics Kiwi does not know come from the table. */
    @Test
    fun ambiguity() {
        val morph = KiwiMorph.inProcess(ready())
        val all = json("kiwi_ambiguity.json").getJSONArray("cases")
        for (i in 0 until all.length()) {
            val c = all.getJSONObject(i)
            val sentence = c.getString("sentence"); val word = c.getString("word")
            val notes = c.getJSONArray("notes").let { a -> (0 until a.length()).map { a.getString(it) }.toSet() }
            val related = c.getJSONArray("related").let { a -> (0 until a.length()).map { a.getString(it) } }
            val start = sentence.indexOf(word)
            val form = morph.dictionaryForm(sentence, start, start + word.length) { it in notes }
            assertEquals("$word with $notes", c.getString("lemma"), form?.lemma)
            assertEquals("$word with $notes", related, form?.related.orEmpty())
        }
        Log.i("KiwiTest", "ambiguity n=${all.length()} ok")
    }

    /** golden/korean.json: where Kiwi alone and the rules differ (listed), the app's answer is the rules'. */
    @Test
    fun theRulesWinOnTheWebGoldens() {
        val morph = KiwiMorph.inProcess(ready())
        val g = JSONObject(tests.assets.open("korean.json").bufferedReader().readText())
        val verbs = g.getJSONArray("verbs").let { a -> (0 until a.length()).map { a.getString(it) }.toSet() }
        val notes = notesOf(verbs)
        val cases = g.getJSONArray("lemmas")
        val differ = JSONArray()
        var checked = 0
        for (i in 0 until cases.length()) {
            val c = cases.getJSONObject(i)
            val word = c.getString("in").trim(' ', '.', ',', '!', '?')
            val rules = lemmas(word, verbs)
            val kiwi = morph.readings(word).firstOrNull()?.lemma
            val expected = c.getJSONArray("out").let { a -> (0 until a.length()).map { a.getString(it) } }
            if (kiwi != expected.firstOrNull()) differ.put(JSONObject().put("in", word).put("rules", JSONArray(expected)).put("kiwi", kiwi ?: JSONObject.NULL))
            if (rules.isNotEmpty()) { assertEquals(word, lookup(word, notes), lookup(word, notes, morph)); checked++ }
        }
        save("korean_json", JSONObject().put("n", cases.length()).put("checked", checked).put("differ", differ))
        Log.i("KiwiTest", "korean_json n=${cases.length()} differ=${differ.length()} checked=$checked")
    }

    @Test
    fun speed() {
        val morph = KiwiMorph.inProcess(ready())
        val all = cases("kiwi_irregulars.json") + cases("kiwi_challenge.json")
        all.forEach { morph.readings(it.sentence, it.start, it.start + it.word.length) }
        val times = mutableListOf<Double>()
        repeat(3) { all.forEach { c -> val t = System.nanoTime(); morph.readings(c.sentence, c.start, c.start + c.word.length); times += (System.nanoTime() - t) / 1e6 } }
        times.sort()
        fun p(q: Double) = times[((times.size - 1) * q).toInt()]
        save("speed", JSONObject().put("n", times.size).put("p50_ms", p(0.5)).put("p90_ms", p(0.9)).put("p99_ms", p(0.99)))
        Log.i("KiwiTest", "speed n=${times.size} p50=${"%.2f".format(p(0.5))} p90=${"%.2f".format(p(0.9))} p99=${"%.2f".format(p(0.99))}")
        assertTrue(p(0.9) <= 20.0)
    }

    /** 10 000 random or broken strings through the app's path (top 3): no crash, nothing thrown. */
    @Test
    fun robustness() {
        val morph = KiwiMorph.inProcess(ready())
        val rnd = Random(21)
        val emoji = listOf("😀", "👍🏽", "👩‍👩‍👧", "🇰🇷", "❤️", "🔥")
        fun hangul() = (0xAC00 + rnd.nextInt(11172)).toChar()
        fun jamo() = (if (rnd.nextBoolean()) 0x3131 + rnd.nextInt(51) else 0x1100 + rnd.nextInt(256)).toChar()
        fun any() = rnd.nextInt(0x10000).toChar()
        fun mix(n: Int) = buildString { repeat(n) { append(when (rnd.nextInt(6)) { 0 -> hangul(); 1 -> jamo(); 2 -> ('a' + rnd.nextInt(26)); 3 -> ' '; 4 -> emoji.random(rnd); else -> any() }) } }
        var errors = 0
        for (i in 0 until 10_000) {
            val text = when (i % 7) {
                0 -> listOf("", " ", "\n", "\t", "\u0000", "   \n  ").random(rnd)
                1 -> buildString { repeat(1 + rnd.nextInt(10)) { append(emoji.random(rnd)) } }
                2 -> buildString { repeat(1 + rnd.nextInt(30)) { append(if (rnd.nextBoolean()) hangul() else ('a' + rnd.nextInt(26))) } }
                3 -> buildString { repeat(1 + rnd.nextInt(30)) { append(jamo()) } }
                4 -> buildString { repeat(1 + rnd.nextInt(30)) { append(any()) } }
                5 -> mix(5_000)
                else -> mix(1 + rnd.nextInt(200))
            }
            try { morph.readings(text); morph.dictionaryForm(text) { false } } catch (e: Exception) { errors++ }
        }
        Log.i("KiwiTest", "robustness n=10000 exceptions=$errors")
        assertEquals(0, errors)
    }

    /** No model: an exception, so the holder fails quietly and the rules answer. */
    @Test
    fun failedLoad() {
        try {
            KiwiHolder.build(ctx.assets, dir = "kiwi_model_missing").close()
            fail("built without a model")
        } catch (e: Exception) {
            Log.i("KiwiTest", "failed_load exception=${e.javaClass.simpleName}")
        }
    }

    /** Load, use and release 5 times: the RAM comes back each time, and nothing crashes. */
    @Test
    fun releaseAndReload() {
        val holder = KiwiHolder(ctx)
        val morph = KiwiMorph.inProcess(holder)
        val rows = JSONArray()
        gc(); val base = pss()
        repeat(5) { i ->
            ready(holder)
            assertTrue(morph.readings("오늘은 정말 추워요.", 5, 8).isNotEmpty())
            val loaded = pss()
            holder.release()
            assertTrue(!holder.ready)
            gc(); val freed = pss()
            rows.put(JSONObject().put("load_ms", holder.lastLoadMs).put("pss_loaded_kb", loaded).put("pss_released_kb", freed))
            Log.i("KiwiTest", "reload $i load_ms=${holder.lastLoadMs} pss_loaded_kb=$loaded pss_released_kb=$freed")
        }
        save("reload", JSONObject().put("pss_base_kb", base).put("rounds", rows))
    }
}

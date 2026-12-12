package com.dero.juststudykorean.korean.games

import com.dero.juststudykorean.korean.Golden
import com.dero.juststudykorean.korean.games.rounds.WordPathRounds
import com.dero.juststudykorean.korean.objects
import com.dero.juststudykorean.korean.norm
import org.json.JSONArray
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * D0201-7: with 4 directions the word still needs exactly one path. Every golden word of 3–5 blocks, at each level it
 * can play: how many never get a grid (5 seeds). Fillers: the golden words of 1–2 blocks (never picked themselves).
 */
class WordPathGoldenTest {
    private fun item(k: String, m: String) = GameItem("w:${norm(k)}", ItemKind.WORD, k, listOf(k), m, k.map { it.toString() }, 1, "golden.pdf", 1)

    private val words = (Golden.arr("db/library_vocabulary.json").objects().map { it.getString("korean") to it.getString("english") } +
        Golden.files("pairs").flatMap { f -> JSONArray(f.readText()).objects().flatMap { c -> c.getJSONArray("pairs").objects() } }
            .map { it.getString("korean") to it.getString("english") })
        .filter { (k, _) -> k.isNotEmpty() && k.all { it in '가'..'힣' } }.distinctBy { it.first }.map { (k, m) -> item(k, m) }

    @Test
    fun fewGoldenWordsAreLostWithFourDirections() {
        val fillers = words.filter { it.blocks.size <= 2 }
        var played = 0
        val lost = mutableListOf<String>()
        for (w in words.filter { it.blocks.size in 3..5 }) for (level in 1..3) {
            val sizes = when (level) { 1 -> 3..3; 2 -> 3..4; else -> 4..5 }
            if (w.blocks.size !in sizes) continue
            played++
            val bank = GameBank(listOf(w) + fillers, emptyList())
            if ((0 until 5).none { seed -> WordPathRounds.build(RoundContext(bank, level, Random(seed))) != null }) lost += "${w.blocks.size} blocks, level $level"
        }
        println("Word Path, 4 directions: ${lost.size} of $played (word, level) lost: ${lost.groupingBy { it }.eachCount()}")
        assertTrue("few lost (${lost.size} of $played)", lost.size * 20 <= played)
    }
}

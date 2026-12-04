package com.dero.juststudykorean.korean.games

import com.dero.juststudykorean.korean.norm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.random.Random

/** GA-16: Example in a phrase, by rules only (never Nano). Invented sentences. */
class ExampleTest {
    private fun w(k: String) = GameItem("w:${norm(k)}", ItemKind.WORD, k, listOf(k), "x", k.filter { it in '가'..'힣' }.map { it.toString() }, 1, "invented.pdf", 1)

    @Test
    fun aNounWithItsParticleHidesOnlyTheWord() {
        val e = exampleFor(w("사과"), listOf("저는 사과를 먹어요."), emptyList(), Random(0))!!
        assertEquals("저는 ＿＿를 먹어요.", e.masked)
        assertEquals(false, e.fromSong)
    }

    @Test
    fun aVerbByItsBaseFormHidesOnlyItsStem() {
        assertEquals("내일 꼭 ＿을게요.", exampleFor(w("갚다"), listOf("내일 꼭 갚을게요."), emptyList(), Random(0))!!.masked)
        assertEquals("밥을 ＿었어요.", exampleFor(w("먹다"), listOf("밥을 먹었어요."), emptyList(), Random(0))!!.masked)
    }

    @Test
    fun yourNotesFirstThenASong() {
        val notes = listOf("학교에 가요.")
        assertEquals(false, exampleFor(w("학교"), notes, listOf("학교 앞에서 만나"), Random(0))!!.fromSong)
        val e = exampleFor(w("학교"), emptyList(), listOf("학교 앞에서 만나"), Random(0))!!
        assertEquals(true, e.fromSong)
        assertEquals("＿＿ 앞에서 만나", e.masked)
    }

    @Test
    fun onlyShortPhrasesAndAmongTheFiveShortest() {
        val long = "아주 아주 아주 아주 아주 아주 아주 긴 문장 속에 사과가 하나 있어요 정말이에요."
        assertNull(exampleFor(w("사과"), listOf(long), emptyList(), Random(0))) // over 40 characters
        assertNull(exampleFor(w("사과"), listOf("사과"), emptyList(), Random(0))) // the word alone is not a phrase
        val many = (1..8).map { "사과" + "를 ".padEnd(it + 1, '가') + " 먹어" }
        repeat(20) { seed ->
            val e = exampleFor(w("사과"), many, emptyList(), Random(seed))!!
            assert(e.text in many.sortedBy { it.length }.take(5)) { e.text }
        }
    }

    @Test
    fun noSentenceNoExample() = assertNull(exampleFor(w("비행기"), listOf("저는 사과를 먹어요."), listOf("학교 앞에서 만나"), Random(0)))
}

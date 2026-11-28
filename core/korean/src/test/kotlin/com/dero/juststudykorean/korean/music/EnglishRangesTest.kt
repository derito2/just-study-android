package com.dero.juststudykorean.korean.music

import org.junit.Assert.assertEquals
import org.junit.Test

/** design/music.md 3.2: the English parts of a line go in italics. Invented text (D12-8). */
class EnglishRangesTest {
    private fun parts(t: String) = englishRanges(t).map { t.substring(it) }

    @Test
    fun runsOfEnglishBetweenKorean() {
        assertEquals(listOf("oh", "all day long"), parts("oh 비가 와요 all day long"))
        assertEquals(listOf("I'm walking"), parts("I'm walking 혼자서"))
        assertEquals(listOf("yeah, yeah!"), parts("노란 우산 yeah, yeah!"))
        assertEquals(listOf("OK"), parts("괜찮아 OK"))
    }

    @Test
    fun onlyKoreanOrOnlyEnglish() {
        assertEquals(emptyList<String>(), parts("작은 고양이가 걸어요"))
        assertEquals(listOf("on a rainy day"), parts("on a rainy day"))
        assertEquals(emptyList<String>(), parts("2024 ... !"))
    }
}

package com.dero.juststudykorean.data.music

import com.dero.juststudykorean.data.documents.goldenParsed
import com.dero.juststudykorean.korean.music.LyricsResult
import org.junit.Assert.assertEquals
import org.junit.Test

/** FASE_12_PLAN PR 1 task 3: a PDF's pages become lines, in order (golden/parser of a synthetic PDF, no lyrics). */
class LyricsPdfJvmTest {
    @Test
    fun everyTextLineOfEveryPageInOrder() {
        val doc = goldenParsed("Korean_Notes_Example")
        val expected = doc.pages.flatMap { p -> p.text.lines().map { it.trim() }.filter { it.isNotEmpty() } }
        val got = (lyricsOf(doc) as LyricsResult.Ok).lyrics
        assertEquals(51, got.lines.size)
        assertEquals(expected.map { it.replace(Regex("\\s+"), " ") }, got.lines.map { it.text })
        assertEquals("a PDF never fills the title from its first line", null, got.title)
    }
}

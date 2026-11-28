package com.dero.juststudykorean.korean.music

import org.junit.Assert.assertEquals
import org.junit.Test

/** FASE_12_PLAN PR 1 task 3. Every text here is invented, never from a real song (D12-8). */
class LyricsImportTest {
    private fun ok(r: LyricsResult) = (r as LyricsResult.Ok).lyrics

    @Test
    fun titleAndArtistFromTheFirstLine() {
        val l = ok(parseLyrics("Rain Song - Test Artist\n\n작은 고양이가 걸어요\n비가 와요", withHeader = true))
        assertEquals("Rain Song" to "Test Artist", l.title to l.artist)
        assertEquals(listOf(LyricLine("작은 고양이가 걸어요"), LyricLine("비가 와요")), l.lines)

        val noDash = ok(parseLyrics("작은 고양이가 걸어요\n비가 와요", withHeader = true))
        assertEquals(null to null, noDash.title to noDash.artist)
        assertEquals(2, noDash.lines.size)

        val pasted = ok(parseLyrics("노란 우산 - 파란 우산\n비가 와요", withHeader = false))
        assertEquals("pasted lyrics keep a dash line as lyrics", "노란 우산 - 파란 우산", pasted.lines[0].text)
        assertEquals(null, pasted.title)
    }

    @Test
    fun emptyLinesAreStanzaBreaks() {
        val l = ok(parseLyrics("\n\n하나\n둘\n\n\n\n셋\n \n넷\n\n", withHeader = false))
        assertEquals(listOf(LyricLine("하나"), LyricLine("둘"), LyricLine("셋", true), LyricLine("넷", true)), l.lines)
    }

    @Test
    fun normalizesUnicodeLineEndsAndSpaces() {
        // decomposed jamo, CRLF and CR, tabs, a no-break space, an ideographic space and a zero-width space
        val l = ok(parseLyrics("한글\r\n  비가\t\t와요  \r노란 　우산​", withHeader = false))
        assertEquals(listOf("한글", "비가 와요", "노란 우산"), l.lines.map { it.text })
    }

    @Test
    fun keepsMixedKoreanAndEnglish() {
        val l = ok(parseLyrics("oh 비가 와요 all day long\nI'm walking 혼자서, yeah", withHeader = false))
        assertEquals(listOf("oh 비가 와요 all day long", "I'm walking 혼자서, yeah"), l.lines.map { it.text })
    }

    @Test
    fun fourHundredLinesAtMost() {
        val four = (1..MAX_SONG_LINES).joinToString("\n") { "줄 $it" }
        assertEquals(MAX_SONG_LINES, ok(parseLyrics(four, withHeader = false)).lines.size)
        assertEquals("stanza gaps don't count", MAX_SONG_LINES, ok(parseLyrics(four.replace("\n", "\n\n"), withHeader = false)).lines.size)
        assertEquals(LyricsResult.Error(LyricsError.TooLong), parseLyrics("$four\n하나 더", withHeader = false))
    }

    @Test
    fun emptyOrOnlySpacesIsAnError() {
        for (t in listOf("", "   ", "\n\n\t\n", "　 ", "Rain Song - Test Artist\n\n")) {
            assertEquals(t, LyricsResult.Error(LyricsError.Empty), parseLyrics(t, withHeader = true))
        }
    }
}

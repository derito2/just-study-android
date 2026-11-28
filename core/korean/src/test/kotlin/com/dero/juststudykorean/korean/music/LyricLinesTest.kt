package com.dero.juststudykorean.korean.music

import org.junit.Assert.assertEquals
import org.junit.Test

/** The editor's line edits (design/music.md §3.2). Invented text only (D12-8). */
class LyricLinesTest {
    private val lines = listOf(LyricLine("하늘이 파래요 blue sky"), LyricLine("작은 새가 날아요"), LyricLine("비가 와요", stanzaBreak = true))

    @Test
    fun splitAtACharacterKeepsTheBreakOnTheFirstPart() {
        assertEquals(
            listOf(LyricLine("하늘이 파래요"), LyricLine("blue sky"), lines[1], lines[2]),
            splitLine(lines, 0, "하늘이 파래요 ".length),
        )
        assertEquals(listOf(LyricLine("x"), LyricLine("비가"), LyricLine("와요")), splitLine(listOf(LyricLine("x"), LyricLine("비가 와요")), 1, 2))
        val broken = splitLine(lines, 2, 2)
        assertEquals(listOf(LyricLine("비가", stanzaBreak = true), LyricLine("와요")), broken.drop(2))
        assertEquals("split at an end does nothing", lines, splitLine(lines, 1, 0))
        assertEquals(lines, splitLine(lines, 1, lines[1].text.length))
    }

    @Test
    fun mergeJoinsWithASpaceAndKeepsTheFirstBreak() {
        assertEquals(listOf(LyricLine("하늘이 파래요 blue sky 작은 새가 날아요"), lines[2]), mergeWithNext(lines, 0))
        assertEquals("the last line has nothing to merge", lines, mergeWithNext(lines, 2))
    }

    @Test
    fun deleteMovesABreakToTheNextLine() {
        assertEquals(listOf(lines[0], lines[1]), deleteLine(lines, 2))
        val withBreak = listOf(LyricLine("a"), LyricLine("b", stanzaBreak = true), LyricLine("c"))
        assertEquals(listOf(LyricLine("a"), LyricLine("c", stanzaBreak = true)), deleteLine(withBreak, 1))
        assertEquals("the first line never starts with a break", listOf(LyricLine("b")), deleteLine(listOf(LyricLine("a"), LyricLine("b", true)), 0))
    }

    @Test
    fun toggleBreakNeverOnTheFirstLine() {
        assertEquals(LyricLine("작은 새가 날아요", stanzaBreak = true), toggleBreak(lines, 1)[1])
        assertEquals(LyricLine("비가 와요"), toggleBreak(lines, 2)[2])
        assertEquals(lines, toggleBreak(lines, 0))
    }
}

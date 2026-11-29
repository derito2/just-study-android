package com.dero.juststudykorean.ui.components

import com.dero.juststudykorean.korean.compareAnswer
import org.junit.Assert.assertEquals
import org.junit.Test

/** The summary under Your answer counts only the letters that differ (beta round, 2026-11-29). */
class TypedSummaryTest {
    private fun summary(typed: String, answer: String) = typedSummary(typed, compareAnswer(typed, answer, korean = true))

    @Test
    fun aWrongAnswerOfTheSameLengthCountsOnlyTheLettersThatDiffer() {
        // Two syllables differ; the answer is all red (Wrong), but only 2 letters are wrong.
        assertEquals("2 wrong letters: 갑어 → 가워", summary("차갑어서", "차가워서"))
    }

    @Test
    fun oneLetterOffStaysOne() {
        assertEquals("1 wrong letter: 간 → 관", summary("도서간", "도서관"))
    }

    @Test
    fun anExtraLetterIsNamedAloneNotTheWholeWord() { // beta round 2, B-18
        assertEquals("1 extra letter: 으", summary("강하으거든요", "강하거든요"))
    }
}

package com.dero.juststudykorean.korean.notes

import org.junit.Assert.assertEquals
import org.junit.Test

/** FASE_14_PLAN PR 3: splitting and the kind by rules. Invented, common Korean (D14-8). */
class NoteRulesTest {
    @Test
    fun blankLinesSplitAndTrim() {
        assertEquals(listOf("사과 = apple", "비가 와요.\nit rains"), splitNotes("  사과 = apple \n\n \n비가 와요.\nit rains\n\n"))
        assertEquals(emptyList<String>(), splitNotes(" \n\n "))
    }

    @Test
    fun theKindByRules() {
        assertEquals(NoteKind.Grammar, classify("-아서/어서"))
        assertEquals(NoteKind.Grammar, classify("~고 싶다"))
        assertEquals(NoteKind.Grammar, classify("(으)면"))
        assertEquals(NoteKind.Grammar, classify("지만"))
        assertEquals(NoteKind.Word, classify("사과"))
        assertEquals(NoteKind.Sentence, classify("비가 와요."))
        assertEquals(NoteKind.Sentence, classify("어디에 가요?"))
        assertEquals(NoteKind.Sentence, classify("저는 학교에 가요"))
        assertEquals("two words, no end: undecided", null, classify("비가 와요"))
    }

    @Test
    fun yourMeaningComesFromAnySeparator() {
        assertEquals(Draft("사과", "apple", NoteKind.Word), draftOf("사과 = apple"))
        assertEquals(Draft("학교", "school", NoteKind.Word), draftOf("학교 → school"))
        assertEquals(Draft("-지만", "but", NoteKind.Grammar), draftOf("-지만: but"))
        assertEquals(Draft("우유", "", NoteKind.Word), draftOf("우유"))
        assertEquals(Draft("buy milk", "", null), draftOf("buy milk"))
    }
}

package com.dero.juststudykorean.data.ai

import com.dero.juststudykorean.korean.notes.NoteKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** FASE_14_PLAN PR 4: notes-v1 asks only for what's missing, and the validator drops each field that fails. */
class NotesAiTest {
    @Test
    fun thePromptAsksOnlyForWhatIsMissing() {
        val word = notesPrompt("기린", NoteKind.Word, "giraffe")
        assertFalse("\"meaning\"" in word || "\"kind\"" in word || "\"explanation\"" in word)
        assertTrue("\"context\"" in word && "They say it means: \"giraffe\"" in word)
        val unsure = notesPrompt("비가 와요", null, "")
        assertTrue("\"kind\"" in unsure && "\"meaning\"" in unsure)
        assertTrue("\"explanation\"" in notesPrompt("-지만", NoteKind.Grammar, ""))
        assertTrue("translation" in notesPrompt("비가 와요.", NoteKind.Sentence, ""))
    }

    @Test
    fun eachFieldIsCheckedOnItsOwn() {
        val out = "Sure! {\"kind\": \"Grammar\", \"meaning\": \"but\", \"context\": \"Used in 작지만 좋아요.\", \"explanation\": \"Maybe it joins ideas.\"} thanks"
        assertEquals(NotesSuggestion(NoteKind.Grammar, "but", null, null), parseNotesSuggestion(out, askKind = true, askMeaning = true, askExplanation = true))
        assertEquals("a key not asked for is ignored", NotesSuggestion(context = "At the zoo."), parseNotesSuggestion("{\"meaning\": \"giraffe\", \"context\": \"At the zoo.\"}", false, false, false))
        assertNull("kind outside the enum", parseNotesSuggestion("{\"kind\": \"verb\"}", true, false, false))
        assertNull("too long", parseNotesSuggestion("{\"meaning\": \"${"a".repeat(81)}\"}", false, true, false))
        assertNull("no JSON", parseNotesSuggestion("giraffe", false, true, false))
        assertNull("broken JSON", parseNotesSuggestion("{\"meaning\": \"giraffe\"", false, true, false))
        assertNull("kanji", parseNotesSuggestion("{\"meaning\": \"麒麟\"}", false, true, false))
        assertNull("I think", parseNotesSuggestion("{\"meaning\": \"I think giraffe\"}", false, true, false))
        assertEquals(NotesSuggestion(meaning = "giraffe"), parseNotesSuggestion("{\"meaning\": \"giraffe\", \"context\": \"probably at a zoo\"}", false, true, false))
    }
}

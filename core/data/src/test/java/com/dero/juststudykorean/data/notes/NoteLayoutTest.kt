package com.dero.juststudykorean.data.notes

import com.dero.juststudykorean.korean.ExtractedPage
import com.dero.juststudykorean.korean.chunkDocument
import com.dero.juststudykorean.korean.notes.NOTE_BODY_SIZE
import com.dero.juststudykorean.korean.notes.NoteEntry
import com.dero.juststudykorean.korean.notes.NoteKind
import com.dero.juststudykorean.korean.notes.NoteTemplate
import com.dero.juststudykorean.korean.notes.layoutNote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** FASE_14_PLAN PR 2 task 3: a long grammar line is split so the reader joins it; any other long line is drawn smaller. */
class NoteLayoutTest {
    private val measure = { s: String, size: Float -> s.length * size / 2 } // half an em per character
    private val width = 400f // 80 characters at the body size

    @Test
    fun aLongExplanationIsSplitAndReadBackWhole() {
        val long = NOTES_30.first { it.kind == NoteKind.Grammar && it.explanation.length > 100 }.let(NoteTemplate::normalize)
        val lines = layoutNote(long, width, measure)
        assertTrue("split in two", lines.count { it.text.startsWith("It joins") } == 1 && lines.size > NoteTemplate.render(long).size)
        assertTrue(lines.all { measure(it.text, it.size) <= width })
        val page = ExtractedPage(1, "Grammar", (listOf("## Grammar") + lines.drop(1).map { it.text }).joinToString("\n"))
        assertEquals(long, NoteTemplate.read(chunkDocument(7, "Notes.pdf", listOf(page))))
    }

    @Test
    fun aLongMeaningOfAWordIsDrawnSmallerNotSplit() {
        val word = NOTES_30.first { it.kind == NoteKind.Word && it.meaning.length > 100 }
        val lines = layoutNote(word, width, measure)
        assertEquals(NoteTemplate.render(word), lines.map { it.text })
        assertTrue(lines[1].size < NOTE_BODY_SIZE && lines[1].size >= NOTE_BODY_SIZE / 1.15f)
    }

    @Test
    fun aPieceThatWouldBeReadAsAFieldIsNotSplit() {
        val e = NoteEntry(NoteKind.Grammar, "-고", "and", explanation = "x".repeat(10) + " " + "word ".repeat(15) + "Usage: never like this one here")
        val lines = layoutNote(e, width, measure)
        assertTrue(lines.none { it.text.startsWith("Usage:") })
    }
}

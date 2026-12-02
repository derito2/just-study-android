package com.dero.juststudykorean.data.notes

import com.dero.juststudykorean.korean.notes.NoteEntry
import com.dero.juststudykorean.korean.notes.NoteKind
import com.dero.juststudykorean.korean.notes.NoteTemplate

import com.dero.juststudykorean.korean.ExtractedPage
import com.dero.juststudykorean.korean.chunkDocument
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * FASE_14_PLAN PR 2 task 2: render gives docs/NOTES_TEMPLATE.md's text, and the reader gives the same note back from
 * it (here from the extracted text; NotesPdfRoundTripTest does it through a real PDF on the phone). Invented notes (D14-8).
 */
class NoteTemplateTest {
    private fun roundTrip(entries: List<NoteEntry>): List<NoteEntry?> {
        val pages = entries.mapIndexed { i, e ->
            val lines = NoteTemplate.render(e)
            ExtractedPage(i + 1, lines[0], (listOf("## " + lines[0]) + lines.drop(1)).joinToString("\n"))
        }
        val chunks = chunkDocument(7, "Notes.pdf", pages)
        return pages.map { p -> NoteTemplate.read(chunks.filter { it.pageNumber == p.pageNumber }) }
    }

    @Test
    fun theTemplatesText() {
        val word = NoteEntry(NoteKind.Word, "사과", "apple", "a fruit at the market", examples = listOf("사과를 샀어요." to "I bought apples."), note = "sweet in autumn")
        assertEquals(listOf("Words", "1) 사과 = apple", "사과를 샀어요. = I bought apples.", "Note: Context: a fruit at the market", "Note: sweet in autumn"), NoteTemplate.render(word))
        val grammar = NoteEntry(
            NoteKind.Grammar, "-아서/어서", "so, because", "a friend's message", listOf("A/V + 아서", "A/V + 어서"), "It joins a reason.",
            listOf("비가 와서 집에 있어요." to "It rains, so I stay home."),
        )
        assertEquals(
            listOf(
                "Grammar", "1. -아서/어서", "Meaning: so, because", "Structure:", "- A/V + 아서", "- A/V + 어서", "Explanation:",
                "Context: a friend's message", "It joins a reason.", "Examples:", "비가 와서 집에 있어요. = It rains, so I stay home.",
            ),
            NoteTemplate.render(grammar),
        )
    }

    @Test
    fun thirtyNotesComeBackTheSame() {
        val entries = NOTES_30.map(NoteTemplate::normalize)
        val back = roundTrip(entries)
        val diffs = entries.zip(back).filter { (e, b) -> e != b }.map { (e, b) -> "$e\n  → $b" }
        assertEquals(diffs.joinToString("\n"), 0, diffs.size)
    }

    @Test
    fun aGrammarPointWithOnlyItsMeaningDoesNotReadBack() {
        assertEquals(true, NOTES_30.all(NoteTemplate::readsBack))
        val bare = NoteEntry(NoteKind.Grammar, "-(으)ㄹ 뻔하다", "almost did")
        assertEquals("the reader needs a structure, an explanation or an example", false, NoteTemplate.readsBack(bare))
        assertEquals(true, NoteTemplate.readsBack(bare.copy(explanation = "Something nearly happened.")))
    }

    @Test
    fun aSentenceWithALongContextReadsBack() {
        val e = NoteEntry(
            NoteKind.Sentence, "오늘 날씨가 좋네요.", "The weather is nice today.",
            "This phrase is commonly used when commenting on the current weather, often in casual conversation.", note = "heard on the bus.",
        )
        assertEquals("found in the QA round of PR 5", true, NoteTemplate.readsBack(e))
        assertEquals("heard on the bus", NoteTemplate.normalize(e).note)
    }
}

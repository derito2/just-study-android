package com.dero.juststudykorean.korean.notes

import com.dero.juststudykorean.korean.Chunk
import com.dero.juststudykorean.korean.ExtractedPage
import com.dero.juststudykorean.korean.chunkDocument
import com.dero.juststudykorean.korean.extractPairs
import com.dero.juststudykorean.korean.referencePoints

// FASE_14_PLAN PR 2: one note per page of the Notes document, written with docs/NOTES_TEMPLATE.md (§2 words and
// sentences, §3 grammar) so the reader gets it back whole. Never logged (D14-8).

/** [title]: the page's section heading, which the reader also uses to tell the kind back. */
enum class NoteKind(val title: String) { Word("Words"), Sentence("Sentences"), Grammar("Grammar") }

data class NoteEntry(
    val kind: NoteKind,
    val korean: String,
    /** Meaning (word, grammar) or Translation (sentence). */
    val meaning: String,
    val context: String = "",
    /** Grammar only, one form per line. */
    val structure: List<String> = emptyList(),
    /** Grammar only. */
    val explanation: String = "",
    val examples: List<Pair<String, String>> = emptyList(),
    val note: String = "",
    val created: Long = 0,
)

private const val NOTE = "Note: "
private const val CONTEXT = "Context: "

object NoteTemplate {
    /** The page's lines: its title (drawn larger, so the reader takes it as the section) and then the note. */
    fun render(e: NoteEntry): List<String> {
        val examples = e.examples.map { (ko, en) -> if (en.isBlank()) ko else "$ko = $en" }
        val notes = e.note.lines().filter { it.isNotBlank() }.map { NOTE + it.trim() }
        return listOf(e.kind.title) + when (e.kind) {
            NoteKind.Word, NoteKind.Sentence ->
                // "1)" (the reader takes it like "1."): a "1. " counted as a sentence end, and a page with two of them and a long
                // English context was read as an explanation, which drops a sentence's pair (QA round, PR 5).
                listOf("1) ${e.korean} = ${e.meaning}") + examples + listOfNotNull(e.context.takeIf { it.isNotBlank() }?.let { NOTE + CONTEXT + it }) + notes
            NoteKind.Grammar -> buildList {
                add("1. ${e.korean}")
                add("Meaning: ${e.meaning}")
                if (e.structure.isNotEmpty()) { add("Structure:"); e.structure.forEach { add("- $it") } }
                val explanation = listOfNotNull(e.context.takeIf { it.isNotBlank() }?.let { CONTEXT + it }) + e.explanation.lines().filter { it.isNotBlank() }
                if (explanation.isNotEmpty()) { add("Explanation:"); addAll(explanation) }
                if (examples.isNotEmpty()) { add("Examples:"); addAll(examples) }
                addAll(notes)
            }
        }
    }

    /**
     * The reader drops the final period of an English translation (as in all your notes): a note is saved that way, so
     * what you added is what comes back.
     */
    fun normalize(e: NoteEntry): NoteEntry {
        fun en(t: String) = t.trim().removeSuffix(".").trim()
        val meaning = if (e.kind == NoteKind.Sentence) en(e.meaning) else e.meaning.trim()
        // A word's or sentence's context and note go without their final period too: with it, a long one gave the page a
        // second sentence end, the reader took it for an explanation and dropped a sentence's pair (QA round, PR 5).
        fun lines(t: String) = if (e.kind == NoteKind.Grammar) t else t.lines().joinToString("\n") { en(it) }.trim()
        return e.copy(
            korean = e.korean.trim(), meaning = meaning, context = lines(e.context), note = lines(e.note),
            examples = e.examples.map { (ko, t) -> ko.trim() to en(t) },
        )
    }

    /**
     * The note of one page (its chunks), as the reader gives it back; null if the page is not a note. A grammar page's
     * section is its pattern line (the reader's rule), so its kind comes from the grammar point itself.
     */
    fun read(page: List<Chunk>): NoteEntry? {
        page.flatMap(::referencePoints).firstOrNull()?.let { p ->
            val (context, explanation) = p.explanation.partition { it.startsWith(CONTEXT) }
            return NoteEntry(
                NoteKind.Grammar, p.pattern, p.meaning, context.joinToString("\n") { it.removePrefix(CONTEXT) }, p.structure.toList(),
                explanation.joinToString("\n"), p.examples.map { it[0] to it[1] }, p.notes.joinToString("\n"),
            )
        }
        val kind = if (page.any { it.section == NoteKind.Sentence.title }) NoteKind.Sentence else NoteKind.Word
        val pair = page.flatMap(::extractPairs).firstOrNull() ?: return null
        val notes = pair.notes.map { it.removePrefix(NOTE) }
        val (context, note) = notes.partition { it.startsWith(CONTEXT) }
        return NoteEntry(kind, pair.korean, pair.english, context.joinToString("\n") { it.removePrefix(CONTEXT) }, examples = pair.examples, note = note.joinToString("\n"))
    }

    /**
     * The reader gives [e] back the same from its page's text. Not always: a grammar point needs a Structure, an
     * Explanation or an example besides its Meaning (isGrammarEntry). A note that doesn't is never written: one
     * unreadable page would make the whole Notes document unreadable.
     */
    fun readsBack(e: NoteEntry): Boolean {
        val n = normalize(e).copy(created = 0)
        val lines = render(n)
        val page = ExtractedPage(2, lines[0], (listOf("## " + lines[0]) + lines.drop(1)).joinToString("\n"))
        return read(chunkDocument(0, "Notes.pdf", listOf(page))) == n
    }
}

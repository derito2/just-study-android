package com.dero.juststudykorean.ui.notes

import com.dero.juststudykorean.data.notes.ExistingNote
import com.dero.juststudykorean.data.reader.NoteExample
import com.dero.juststudykorean.korean.notes.NoteEntry
import com.dero.juststudykorean.korean.notes.NoteKind
import com.dero.juststudykorean.korean.notes.NoteTemplate
import com.dero.juststudykorean.korean.notes.hasHangul
import javax.inject.Inject
import javax.inject.Singleton

/** design/notes.md 4.2: the fields Nano may propose (in English only, D14-4). */
enum class AiField { Meaning, Context, Explanation }

/** design/notes.md 4: Ready (Go), Needs you (muted), Already in Grammar (wrong: it won't be added). */
enum class ItemStatus(val label: String) { Ready("Ready"), NeedsYou("Needs you"), InGrammar("Already in Grammar") }

private val EXAMPLE_SEP = Regex("\\s*(?:=|→|->|=>)\\s*")

/** "한국어 = English" (or a bare Korean sentence) as an example pair. */
fun examplePair(line: String): Pair<String, String> = line.split(EXAMPLE_SEP, limit = 2).let { it[0].trim() to it.getOrElse(1) { "" }.trim() }

/**
 * One note on Where It Goes, as you edit it. [fromNotes] are the rules' sentences of your notes ([picked]: the ones
 * you ticked); [own] your examples, one "한국어 = English" per line. [existing]: where the rules found it already.
 */
data class NoteItem(
    val kind: NoteKind,
    val korean: String,
    val meaning: String = "",
    val context: String = "",
    val structure: String = "",
    val explanation: String = "",
    val note: String = "",
    val fromNotes: List<NoteExample> = emptyList(),
    val picked: Set<Int> = emptySet(),
    val own: String = "",
    val existing: ExistingNote? = null,
    val created: Long = 0,
    /** Which card this is in its batch (Nano fills them in order and finds them by it). */
    val key: Int = 0,
    /** False when the rules didn't decide the kind: Nano chooses (D14-2), and you can still change it. */
    val kindByRules: Boolean = true,
    /** The text of Write a Note it comes from (empty for a note of My Notes). */
    val piece: String = "",
    /** Nano's proposals you haven't kept, edited or cleared yet (D14-3: Add waits for them). */
    val ai: Set<AiField> = emptySet(),
    val thinking: Boolean = false,
    /** Nano couldn't help (not ready, busy, or nothing passed its check). */
    val aiOff: Boolean = false,
) {
    val status: ItemStatus get() = when {
        existing != null && kind == NoteKind.Grammar -> ItemStatus.InGrammar
        ai.isNotEmpty() || thinking -> ItemStatus.NeedsYou
        hasHangul(korean) && meaning.isNotBlank() && NoteTemplate.readsBack(entry()) -> ItemStatus.Ready
        else -> ItemStatus.NeedsYou
    }

    /** What it still needs, in words (null when Ready or when Korean or Meaning is missing: their fields say so). */
    val needs: String? get() = when {
        status != ItemStatus.NeedsYou || !hasHangul(korean) || meaning.isBlank() || ai.isNotEmpty() || thinking -> null
        kind == NoteKind.Grammar -> "Add a structure, an explanation or an example."
        else -> "Your notes can't read this as written. Try a shorter context or note."
    }

    /** What goes to the document (design/notes.md 4.2: each kind has its own fields). */
    fun entry(): NoteEntry {
        val examples = if (kind == NoteKind.Sentence) emptyList()
        else picked.sorted().mapNotNull { fromNotes.getOrNull(it)?.sentence }.map(::examplePair) + own.lines().filter { hasHangul(it) }.map(::examplePair)
        return NoteEntry(
            kind, korean.trim(), meaning.trim(),
            context = if (kind == NoteKind.Grammar) "" else context.trim(),
            structure = if (kind == NoteKind.Grammar) structure.lines().map { it.trim().removePrefix("-").trim() }.filter { it.isNotEmpty() } else emptyList(),
            explanation = if (kind == NoteKind.Grammar) explanation.trim() else "",
            examples = examples,
            note = if (kind == NoteKind.Grammar) "" else note.trim(),
            created = created,
        )
    }

    companion object {
        /** A saved note, to edit: its examples become yours. */
        fun of(e: NoteEntry) = NoteItem(
            e.kind, e.korean, e.meaning, e.context, e.structure.joinToString("\n"), e.explanation, e.note,
            own = e.examples.joinToString("\n") { (ko, en) -> if (en.isEmpty()) ko else "$ko = $en" }, created = e.created,
        )
    }
}

/** A note of My Notes as it was when you opened it, and its place in page order. */
data class EditedNote(val index: Int, val shown: NoteEntry)

/**
 * The notes on their way from Write a Note (or My Notes, to edit one) to Where It Goes, and the Snackbar My Notes
 * shows after. shortcut: in memory only, like MusicDraft; a process death on Where It Goes loses what you typed.
 */
@Singleton
class NotesDraft @Inject constructor() {
    var items: List<NoteItem> = emptyList()
    /** The note being edited; null for new notes. */
    var editing: EditedNote? = null
    var snackbar: String? = null
    /** What Write a Note opens with, once: the notes you came back with, or the ones that couldn't be saved. */
    var text: String = ""

    /** [items] go back to Write a Note: their text, and what you had filled in for the next Check. */
    fun keep(items: List<NoteItem>) {
        this.items = items
        text = items.map { it.piece }.filter { it.isNotEmpty() }.joinToString("\n\n")
    }
}

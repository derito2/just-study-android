package com.dero.juststudykorean.korean.notes

import com.dero.juststudykorean.korean.pyLen

// How NotesPdfWriter lays a note on its page so that the reader gives it back (FASE_14_PLAN PR 2 task 3).

const val NOTE_TITLE_SIZE = 16f
const val NOTE_BODY_SIZE = 10f

/** The reader's body size is the most frequent one: a shrunk line stays above body / 1.15, so no body line turns into a heading. */
private const val MIN_SIZE = 8.75f

/** The reader joins a grammar line to the one before only if that one had 70+ characters and did not end (Reference.kt). */
private const val WRAPPED_LINE = 70
private val ENDS = Regex("[.!?:)\\]\"”]$")
private val FIELD = Regex("^\\s*[●•○◦▪\\-*]?\\s*[A-Za-z][A-Za-z ]{1,30}?\\s*:")

data class NoteLine(val text: String, val size: Float)

/**
 * The page's lines and sizes within [width]. Only a grammar Meaning or Explanation line is split (the reader joins it
 * again); any other line too wide is drawn smaller, because the reader would take its second half as a new note.
 */
fun layoutNote(e: NoteEntry, width: Float, measure: (String, Float) -> Float): List<NoteLine> {
    val lines = NoteTemplate.render(e)
    val out = mutableListOf(NoteLine(lines[0], NOTE_TITLE_SIZE))
    var explanation = false
    for (line in lines.drop(1)) {
        if (line == "Examples:" || line.startsWith("Note: ")) explanation = false
        val joins = e.kind == NoteKind.Grammar && (line.startsWith("Meaning: ") || explanation)
        if (line == "Explanation:") explanation = true
        if (measure(line, NOTE_BODY_SIZE) <= width) { out += NoteLine(line, NOTE_BODY_SIZE); continue }
        val pieces = if (joins) wrap(line, width) { measure(it, NOTE_BODY_SIZE) } else null
        out += pieces?.map { NoteLine(it, NOTE_BODY_SIZE) }
            ?: listOf(NoteLine(line, (NOTE_BODY_SIZE * width / measure(line, NOTE_BODY_SIZE)).coerceAtLeast(MIN_SIZE)))
    }
    return out
}

/** Greedy at spaces; null when a piece would not be joined back (too short, ended, or looks like a "Key:" field). */
internal fun wrap(line: String, width: Float, measure: (String) -> Float): List<String>? {
    val pieces = mutableListOf<String>()
    var current = ""
    for (word in line.split(' ')) {
        val next = if (current.isEmpty()) word else "$current $word"
        if (current.isNotEmpty() && measure(next) > width) { pieces += current; current = word } else current = next
    }
    pieces += current
    val ok = pieces.dropLast(1).all { it.pyLen >= WRAPPED_LINE && ENDS.find(it) == null } &&
        pieces.drop(1).none { FIELD.containsMatchIn(it) } && pieces.all { measure(it) <= width }
    return pieces.takeIf { ok }
}

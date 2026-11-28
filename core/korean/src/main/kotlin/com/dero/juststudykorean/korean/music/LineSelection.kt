package com.dero.juststudykorean.korean.music

// design/music.md 4: the reader's selection (1 to 4 lines in a row) and its font sizes. Pure.

const val MAX_SELECTED_LINES = 4
val FONT_SIZES = listOf(16, 18, 20, 22)

/** [lines]: the selected positions, or null; [tooMany]: show "Up to 4 lines at a time.". */
data class Selection(val lines: IntRange?, val tooMany: Boolean = false)

/** A long press always starts a new selection on that line. */
fun longPress(line: Int) = Selection(line..line)

/** With a selection, a tap outside it extends it to that line (at most 4), and a tap inside it shrinks it to that line. */
fun tapLine(current: IntRange?, line: Int): Selection {
    if (current == null) return Selection(null)
    val next = when {
        line in current -> current.first..line
        line > current.last -> current.first..line
        else -> line..current.last
    }
    return if (next.last - next.first + 1 > MAX_SELECTED_LINES) Selection(current, tooMany = true) else Selection(next)
}

/** A− / A+ through 16, 18, 20 and 22 sp; anything else starts again from 16. */
fun fontStep(size: Int, step: Int): Int {
    val i = FONT_SIZES.indexOf(size).takeIf { it >= 0 } ?: return FONT_SIZES[0]
    return FONT_SIZES[(i + step).coerceIn(0, FONT_SIZES.lastIndex)]
}

package com.dero.juststudykorean.korean.notes

import com.dero.juststudykorean.korean.GRAMMAR_HEAD
import com.dero.juststudykorean.korean.grammar.endingOf
import com.dero.juststudykorean.korean.splitPair

// FASE_14_PLAN PR 3: what you wrote, split and sorted by rules (D14-2: the rules go first).

/** D14-9. */
const val MAX_NOTES = 10

private val BLANK_LINE = Regex("\\n\\s*\\n")
private val HANGUL = Regex("[가-힣ㄱ-ㅎㅏ-ㅣ]")
private val ENDS = Regex("[.?!]$")
private val VERBAL = Regex("(요|다|까|죠|네|어|아|지|자|라)[.?!]?$")

/** design/notes.md 3: a blank line separates notes; each without spaces around it. */
fun splitNotes(text: String): List<String> = text.split(BLANK_LINE).map { it.trim() }.filter { it.isNotEmpty() }

fun hasHangul(text: String) = HANGUL.containsMatchIn(text)

/**
 * The kind by the plan's rules, in order; null when they don't decide (Word is then shown, and Nano decides in PR 4).
 * Grammar: starts with -, ~, (으), (이), or is an ending on its own ("지만"). Word: one Korean word. Sentence: ends in
 * . ? ! or has 3+ Korean words and a verbal ending.
 */
fun classify(korean: String): NoteKind? {
    val t = korean.trim()
    if (GRAMMAR_HEAD.containsMatchIn(t) || t.startsWith("-") || t.startsWith("~") || (' ' !in t && endingOf(t) != null)) return NoteKind.Grammar
    val words = t.split(' ').filter(::hasHangul)
    return when {
        words.size == 1 && ENDS.find(t) == null -> NoteKind.Word
        ENDS.find(t) != null || (words.size >= 3 && VERBAL.find(t) != null) -> NoteKind.Sentence
        else -> null
    }
}

/** One piece: its Korean and, from "Korean = English" (any separator of the template, §2), your meaning. */
data class Draft(val korean: String, val meaning: String, val kind: NoteKind?)

fun draftOf(piece: String): Draft {
    val first = piece.lines().first().trim()
    val pair = splitPair(first, maxEnglish = Int.MAX_VALUE)
    val korean = pair?.first ?: first
    return Draft(korean, pair?.third.orEmpty(), classify(korean))
}

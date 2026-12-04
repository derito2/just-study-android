package com.dero.juststudykorean.korean.games

import com.dero.juststudykorean.korean.lemmas
import com.dero.juststudykorean.korean.reader.PARTICLES
import com.dero.juststudykorean.korean.reader.tokens
import kotlin.random.Random

/** GA-16: a phrase that uses the word, as [masked] shows it (each block of the word itself, a ＿); [fromSong]: a song's line. */
data class Example(val text: String, val masked: String, val fromSong: Boolean)

private const val MAX_CHARS = 40
private const val SHORTEST = 5

/**
 * Hangul Typing's Example in a phrase, by rules only (never Nano): a phrase of [notes] (your Library documents, Notes
 * included) or else of [songs] (Music Study's lines) that uses [word] by its base form (a verb conjugated, a noun with
 * its particle), at most 40 characters and two words; one at random of the 5 shortest. Null when there is none.
 */
fun exampleFor(word: GameItem, notes: List<String>, songs: List<String>, random: Random): Example? {
    for ((lines, fromSong) in listOf(notes to false, songs to true)) {
        val found = lines.asSequence().map { it.trim() }.filter { it.length <= MAX_CHARS }.distinct()
            .mapNotNull { line -> mask(line, word.korean)?.let { Example(line, it, fromSong) } }.toList()
        if (found.isNotEmpty()) return found.sortedBy { it.text.length }.take(SHORTEST).random(random)
    }
    return null
}

/** [line] with the blocks of [word] in it hidden, or null if the word is not in it (or it is the word alone). */
private fun mask(line: String, word: String): String? {
    val words = tokens(line)
    if (words.size < 2) return null
    val verb = word.length >= 2 && word.endsWith("다") && ' ' !in word
    for (t in words) {
        val hidden = when {
            verb && lemmas(t.text, setOf(word)).isNotEmpty() -> (word.length - 1).coerceIn(1, t.text.length) // its stem: 갚을게요 → ＿을게요
            !verb && (t.text == word || (t.text.startsWith(word) && t.text.drop(word.length) in PARTICLES)) -> word.length // 사과를 → ＿＿를
            else -> continue
        }
        return line.substring(0, t.start) + "＿".repeat(hidden) + line.substring(t.start + hidden)
    }
    return null
}

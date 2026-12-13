package com.dero.juststudykorean.ui.games

import androidx.compose.runtime.staticCompositionLocalOf
import com.dero.juststudykorean.korean.games.GameItem
import com.dero.juststudykorean.korean.games.ItemStats
import com.dero.juststudykorean.korean.games.Outcome
import com.dero.juststudykorean.korean.games.RoundResult
import com.dero.juststudykorean.korean.games.RoundSpec

// design/games-characters.md 6: the learning moment of each round. Pure functions (tested on the JVM); the card itself is in GamesScreen.

/** What the card teaches: a word and its meaning, or a sentence ([sentence]: shown in 20 sp) and its translation. */
data class Learn(val korean: String, val meaning: String, val sentence: Boolean = false, val key: String? = null, val mastered: Boolean = false)

private fun GameItem.word() = Learn(korean, meaning, key = key)

/**
 * The word of the round. Several words (Word Match, Memory Flip, Word Sort, Listen & Guess, Word Recall): in a lost round the first you
 * missed; in a won one, the spec asks for the word with the fewest hits so far (`game_item_progress`). That table is not read here yet,
 * so a won round teaches the first word. Sentence games teach the sentence. null: nothing to teach.
 */
fun learnOf(round: RoundSpec, result: RoundResult, progress: Map<String, ItemStats> = emptyMap()): Learn? {
    fun many(items: List<GameItem>): Learn? {
        if (items.isEmpty()) return null
        val lost = result.outcome == Outcome.LOST
        val first = if (lost) result.failedKeys.firstNotNullOfOrNull { k -> items.firstOrNull { it.key == k } } else null
        // Won: the word with the fewest hits so far (the first of them on a tie, or when nothing is known yet).
        val fewest = if (!lost) items.minByOrNull { progress[it.key]?.correct ?: 0L } else null
        return (first ?: fewest ?: items.first()).word()
    }
    val learn = when (round) {
        is RoundSpec.Hangman -> round.item.word()
        is RoundSpec.WordScramble -> round.item.word()
        is RoundSpec.HangulBuilder -> round.item.word()
        is RoundSpec.HangulTyping -> round.item.word()
        is RoundSpec.WordPath -> round.item.word()
        is RoundSpec.SentenceBuilder -> Learn(round.item.korean, round.item.meaning, sentence = true, key = round.item.key)
        is RoundSpec.GrammarFixer -> Learn(round.item.korean, round.item.meaning, sentence = true, key = round.item.key)
        is RoundSpec.WordMatch -> many(round.items)
        is RoundSpec.MemoryFlip -> many(round.items.filter { it.key in result.asked }.ifEmpty { round.items }) // D0201-11: Beom's word
        is RoundSpec.WordSort -> many(round.tiles.map { it.first })
        is RoundSpec.ListenGuess -> many(round.played.ifEmpty { round.cards })
        is RoundSpec.WordRecall -> many(round.sequence)
        is RoundSpec.SoundDetective.CameTwice -> many(round.words)
        is RoundSpec.SoundDetective.WhatOrder -> many(round.order)
        is RoundSpec.SoundDetective.SameOrDifferent -> Learn(round.first.korean, round.first.meaning, key = round.first.key)
        is RoundSpec.HangulWordle -> round.item.word()
        is RoundSpec.Crossword -> many(round.entries.map { it.item })
        is RoundSpec.ConjugationRunner -> many(round.questions.map { it.item }.distinct())
        is RoundSpec.SpeakIt -> round.item.word()
    }
    // Mastered: this round took the word's streak to 3 (the progress is already updated when the card shows).
    val streak = learn?.key?.let { progress[it]?.streak }
    return if (learn != null && result.outcome == Outcome.WON && streak == 3L) learn.copy(mastered = true) else learn
}

/**
 * D0201-2: every word of the round, for the result card (won: the ones you got; lost: the right answers, the missed ones
 * marked by [RoundResult.failedKeys]). One-word and sentence rounds give their single [learnOf] word.
 */
fun wordsOf(round: RoundSpec, result: RoundResult): List<Learn> {
    val items = when (round) {
        is RoundSpec.WordMatch -> round.koreanOrder.map { round.items[it] }
        // D0201-11: won, the words of Beom's question; lost, the ribbon lists your pick and the answer instead
        is RoundSpec.MemoryFlip -> round.items.filter { it.key in result.asked }.ifEmpty { round.items }
        is RoundSpec.WordSort -> round.tiles.map { it.first }
        is RoundSpec.ListenGuess -> round.played.ifEmpty { round.cards }
        is RoundSpec.WordRecall -> round.sequence
        is RoundSpec.SoundDetective.CameTwice -> round.words
        is RoundSpec.SoundDetective.WhatOrder -> round.order
        is RoundSpec.SoundDetective.SameOrDifferent ->
            return listOf(round.first, round.second).distinctBy { it.korean }.map { Learn(it.korean, it.meaning, key = it.key) }
        is RoundSpec.Crossword -> round.entries.sortedBy { it.number }.map { it.item }
        is RoundSpec.ConjugationRunner -> round.questions.map { it.item }
        else -> return listOfNotNull(learnOf(round, result))
    }
    return items.distinctBy { it.key }.map { it.word() }
}

/** The listening games (6 and 13): when you win you already heard the word, so it is not said again; when you lose, it is. */
fun isListening(round: RoundSpec) = round is RoundSpec.ListenGuess || round is RoundSpec.SoundDetective

/** "Say the word after each round" (D10-3): the setting and its writer, provided by the screen; the default is on and does nothing. */
class SpeakWordSetting(val on: Boolean, val set: (Boolean) -> Unit)

val LocalSpeakWord = staticCompositionLocalOf { SpeakWordSetting(true) { } }

/** Every item's progress by key, read when the card appears (after the round was recorded). */
val LocalItemProgress = staticCompositionLocalOf<suspend () -> Map<String, ItemStats>> { { emptyMap() } }

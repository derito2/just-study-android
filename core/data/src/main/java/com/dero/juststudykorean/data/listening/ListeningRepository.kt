package com.dero.juststudykorean.data.listening

import com.dero.juststudykorean.data.db.JustStudyDatabase
import com.dero.juststudykorean.data.db.FlashcardsEntity
import com.dero.juststudykorean.data.db.ListeningAttemptsEntity
import com.dero.juststudykorean.data.flashcards.FlashcardRepository
import com.dero.juststudykorean.data.flashcards.GRAMMAR_DIFFICULTY
import com.dero.juststudykorean.data.games.GameContentProvider
import com.dero.juststudykorean.data.progress.WordProgress
import com.dero.juststudykorean.data.time.AppClock
import com.dero.juststudykorean.korean.listening.LabSentence
import com.dero.juststudykorean.korean.listening.ListenMode
import com.dero.juststudykorean.korean.norm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

private const val HANDS_FREE_CARDS = 50

/** Hands-free's list, all of which it goes through; [hard]: nothing was due, so these are your hard words (H-03). */
data class HandsFreeCards(val items: List<LabSentence>, val hard: Boolean)

/**
 * F4 (FASE_11_PLAN PR 7): Listening Lab's sentences (the bank of your notes, the one Games uses), the cards of
 * hands-free (never rated here) and the attempts: only right or wrong, never the audio nor what was said (D9-1, D11-6).
 */
@Singleton
class ListeningRepository @Inject constructor(
    private val db: JustStudyDatabase,
    private val content: GameContentProvider,
    private val cards: FlashcardRepository,
    private val clock: AppClock,
    private val words: WordProgress,
) {
    suspend fun sentences(): List<LabSentence> = content.bank().sentences.map { LabSentence(it.key, it.korean, it.meaning) }

    /** Hands-free (beta round B-10): the cards due now, never new ones; if none is due, the cards of your hard words. */
    suspend fun cards(): HandsFreeCards = withContext(Dispatchers.IO) {
        val now = clock.now().toEpochMilli()
        val due = cards.dueCards(Int.MAX_VALUE).filter { (c, new) -> !new && c.dueAt <= now }.map { it.first }
        if (due.isNotEmpty()) return@withContext HandsFreeCards(lab(due), hard = false)
        val hard = words.all().filterValues { it.status.hard }.keys
        HandsFreeCards(lab(db.flashcardsDao().all().filter { norm(it.koreanWord) in hard }), hard = true)
    }

    /** Words and phrases only: a grammar card (-어서/아서) is an ending, not something to say aloud (B-11). A word in several decks sounds once. */
    private fun lab(cards: List<FlashcardsEntity>) =
        cards.filter { it.difficulty != GRAMMAR_DIFFICULTY }.distinctBy { norm(it.koreanWord) }.take(HANDS_FREE_CARDS).map { LabSentence("w:" + norm(it.koreanWord), it.koreanWord, it.translation) }

    suspend fun save(mode: ListenMode, key: String, correct: Boolean) = withContext(Dispatchers.IO) {
        db.listeningAttemptsDao().insert(ListeningAttemptsEntity(db.listeningAttemptsDao().maxId() + 1, mode.name.lowercase(), key, correct, clock.now().toEpochMilli()))
    }
}

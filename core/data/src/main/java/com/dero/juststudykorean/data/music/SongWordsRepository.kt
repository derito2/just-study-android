package com.dero.juststudykorean.data.music

import com.dero.juststudykorean.data.db.FlashcardReviewsEntity
import com.dero.juststudykorean.data.db.FlashcardsEntity
import com.dero.juststudykorean.data.db.JustStudyDatabase
import com.dero.juststudykorean.data.db.SongWord
import com.dero.juststudykorean.data.db.SongWordsEntity
import com.dero.juststudykorean.data.flashcards.FlashcardRepository
import com.dero.juststudykorean.korean.norm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** The deck your song words go to (design/music.md 6.1). */
const val SONGS_DECK = "Songs"

/** A removed song word, for Undo. */
class RemovedSongWord(val card: FlashcardsEntity, val reviews: List<FlashcardReviewsEntity>, val origin: SongWordsEntity?)

/**
 * Song Words (design/music.md 6, D12-7): a word of a song becomes your card only when you confirm it, in your deck Songs;
 * its origin (song and line) is kept apart in song_words (phone-only, D12-3).
 */
@Singleton
class SongWordsRepository @Inject constructor(private val db: JustStudyDatabase, private val cards: FlashcardRepository) {
    suspend fun all(): List<SongWord> = withContext(Dispatchers.IO) { db.songWordsDao().rows() }
    suspend fun count(): Int = withContext(Dispatchers.IO) { db.songWordsDao().count() }

    suspend fun inCards(korean: String): Boolean = withContext(Dispatchers.IO) { db.flashcardsDao().all().any { norm(it.koreanWord) == norm(korean) } }

    /** The Songs deck's id (as decks are shown: negative), or null before the first word. */
    suspend fun songsDeck(): Long? = withContext(Dispatchers.IO) { db.customDecksDao().all().firstOrNull { it.name == SONGS_DECK }?.let { -it.id } }

    /** Your confirmed word and meaning (as you left them); null when it already has a card. */
    suspend fun save(songId: Long, line: Int, korean: String, meaning: String): Long? = withContext(Dispatchers.IO) {
        cards.addOwnWord(SONGS_DECK, korean.trim(), meaning.trim())?.also { id ->
            db.songWordsDao().insert(SongWordsEntity(id, songId, line, System.currentTimeMillis()))
        }
    }

    suspend fun remove(cardId: Long): RemovedSongWord = withContext(Dispatchers.IO) {
        val origin = db.songWordsDao().all().firstOrNull { it.flashcardId == cardId }
        db.songWordsDao().delete(cardId)
        val (card, reviews) = cards.removeCard(cardId) ?: error("no card $cardId")
        RemovedSongWord(card, reviews, origin)
    }

    suspend fun undo(r: RemovedSongWord) = withContext(Dispatchers.IO) {
        cards.restoreCard(r.card, r.reviews)
        r.origin?.let { db.songWordsDao().insert(it) }
    }
}

package com.dero.juststudykorean.data.listening

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.documents.DocumentFiles
import com.dero.juststudykorean.data.flashcards.FlashcardRepository
import com.dero.juststudykorean.data.games.GameContentProvider
import com.dero.juststudykorean.data.golden.GoldenDb
import com.dero.juststudykorean.data.notes.NotesSource
import com.dero.juststudykorean.data.db.FlashcardReviewsEntity
import com.dero.juststudykorean.data.progress.TempPrefs
import com.dero.juststudykorean.data.progress.WordProgress
import com.dero.juststudykorean.korean.norm
import com.dero.juststudykorean.data.progress.ProgressRepository
import com.dero.juststudykorean.korean.listening.ListenMode
import com.dero.juststudykorean.korean.listening.dictation
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** F4 (FASE_11_PLAN PR 7): Listening Lab's data on the golden base. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class ListeningRepositoryTest : GoldenDb() {
    private val temp = TempPrefs()
    private val repo by lazy {
        val notes = NotesSource(context)
        ListeningRepository(db, GameContentProvider(db, notes, DocumentFiles(context)), FlashcardRepository(db, clock, ProgressRepository(db, clock), notes), clock, WordProgress(db, clock, temp.prefs))
    }

    @org.junit.After
    fun closePrefs() = temp.close()

    @Test
    fun sentencesCardsAndAttempts() = runBlocking {
        assertTrue("the golden notes have dictation sentences", dictation(repo.sentences()).isNotEmpty())
        assertTrue(repo.cards().items.isNotEmpty())
        val reviews = db.flashcardReviewsDao().count()
        repo.save(ListenMode.Shadowing, "s:key", correct = true)
        val saved = db.listeningAttemptsDao().all().single()
        assertEquals("shadowing" to true, saved.mode to saved.correct)
        assertEquals(reviews, db.flashcardReviewsDao().count()) // hands-free never rates a card
    }

    /** Beta round B-10: only the cards due now (no new ones), and the number shown is the list it goes through. */
    @Test
    fun handsFreeIsOnlyTheCardsDueNow() = runBlocking {
        val now = clock.now().toEpochMilli()
        val reviewed = db.flashcardReviewsDao().all().map { it.flashcardId }.toSet()
        val due = db.flashcardsDao().all().filter { it.id in reviewed && it.dueAt <= now }.map { norm(it.koreanWord) }.toSet()
        val cards = repo.cards()
        assertTrue("the golden base has due cards", due.isNotEmpty())
        assertEquals(false, cards.hard)
        assertTrue(cards.items.isNotEmpty() && cards.items.all { norm(it.korean) in due })
        assertEquals(cards.items.size, cards.items.distinctBy { it.key }.size)
    }

    /** With nothing due, your hard words (H-03: 3 Again in the last 10 reviews). */
    @Test
    fun withNothingDueItIsYourHardWords() = runBlocking {
        val later = clock.now().toEpochMilli() + 86_400_000
        val all = db.flashcardsDao().all()
        all.forEach { db.flashcardsDao().update(it.copy(dueAt = later)) }
        val card = all.first { it.id in db.flashcardReviewsDao().all().map { r -> r.flashcardId }.toSet() }
        var id = db.flashcardReviewsDao().all().maxOf { it.id }
        repeat(3) { db.flashcardReviewsDao().insert(FlashcardReviewsEntity(++id, card.id, "again", clock.now().toEpochMilli() + it, 0, 0)) }
        val cards = repo.cards()
        assertTrue(cards.hard)
        assertTrue(norm(card.koreanWord) in cards.items.map { norm(it.korean) })
    }

    /** Beta round B-11: grammar cards (-어서/아서) are endings, not something to say aloud: never in hands-free. */
    @Test
    fun neverAGrammarCard() = runBlocking {
        val now = clock.now().toEpochMilli()
        val grammar = db.flashcardsDao().all().filter { it.difficulty == 2L }
        assertTrue("the golden base has grammar cards", grammar.isNotEmpty())
        var id = db.flashcardReviewsDao().all().maxOf { it.id }
        grammar.forEach { db.flashcardsDao().update(it.copy(dueAt = now - 1)); db.flashcardReviewsDao().insert(FlashcardReviewsEntity(++id, it.id, "good", now - 2, 0, 24)) }
        val said = repo.cards().items.map { norm(it.korean) }.toSet()
        assertTrue(said.isNotEmpty())
        assertTrue(grammar.none { norm(it.koreanWord) in said })
    }
}

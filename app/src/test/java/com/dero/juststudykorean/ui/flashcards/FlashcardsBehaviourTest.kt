package com.dero.juststudykorean.ui.flashcards

import com.dero.juststudykorean.ui.components.FaceLot
import com.dero.juststudykorean.ui.components.displayName
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.korean.Rating
import com.dero.juststudykorean.data.documents.DocumentFiles
import com.dero.juststudykorean.data.games.GameContentProvider
import com.dero.juststudykorean.korean.flashcards.CardMode
import com.dero.juststudykorean.ui.testing.FakeKoreanVoice
import com.dero.juststudykorean.ui.testing.FakeKoreanVoices
import com.dero.juststudykorean.ui.testing.GoldenApp
import com.dero.juststudykorean.ui.testing.idleUntil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.util.Collections

/** Flashcards' risks, with the real repositories on the golden base (design/flashcards.md, plan task 4). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class FlashcardsBehaviourTest {
    private val app = GoldenApp()

    @After
    fun close() = app.close()

    private fun reviews() = runBlocking { app.db.flashcardReviewsDao().all().size }
    private fun cards() = runBlocking { app.db.flashcardsDao().all().size }
    private fun decks() = runBlocking { app.flashcards.decksNow() }

    private val voice = FakeKoreanVoice()
    private fun study() = StudyViewModel(
        app.flashcards, app.prefs, FakeKoreanVoices(app.context, voice), GameContentProvider(app.db, app.notes, DocumentFiles(app.context)),
    )

    /** The mode each card of the queue gets now (as StudyContent asks for it). */
    private fun modes(vm: StudyViewModel) = vm.state.value.queue.map { vm.modeOf(it) }

    @Test
    fun withBothSwitchesOffEveryCardIsAsToday() {
        val vm = study()
        vm.open(null)
        idleUntil { !vm.state.value.loading && vm.state.value.clozes != null }
        assertEquals(setOf(CardMode.Classic), modes(vm).toSet())
    }

    @Test
    fun aFillTheGapCardIsRatedOnTheSameFlashcard() {
        val cardsBefore = cards()
        runBlocking { app.prefs.setGapCards(true) }
        val vm = study()
        vm.open(null)
        idleUntil { !vm.state.value.loading && vm.state.value.clozes != null && vm.gapCards.value }
        assertTrue("some golden card has a gap in its examples", CardMode.Cloze in modes(vm))
        var rated = 0
        while (vm.modeOf(vm.state.value.card!!) != CardMode.Cloze) { // skip to the first gap card, rating the others
            vm.flip(); vm.rate(Rating.Good); rated++
            idleUntil { vm.state.value.reviewed == rated }
        }
        val card = vm.state.value.card!!.card.id
        vm.flip()
        vm.rate(Rating.Good)
        idleUntil { vm.state.value.reviewed == rated + 1 }
        val last = runBlocking { app.db.flashcardReviewsDao().all().maxBy { it.id } }
        assertEquals(card, last.flashcardId)
        assertEquals(cardsBefore, cards()) // no new card was made for the mode
    }

    @Test
    fun theSpeakerSaysTheKoreanAndAsksForVolumeWhenMuted() {
        val vm = study()
        vm.open(null)
        idleUntil { !vm.state.value.loading }
        vm.speak("가방")
        idleUntil { voice.said.isNotEmpty() }
        assertEquals(listOf("가방"), voice.said)
        voice.muted = true
        vm.speak("학교")
        idleUntil { vm.state.value.volumeHint }
        assertEquals(listOf("가방"), voice.said) // nothing sounds at volume 0: the hint shows instead
    }

    /** Rates the card on screen and waits for the next state. */
    private fun rate(vm: StudyViewModel, rating: Rating) {
        val before = vm.state.value.reviewed
        idleUntil { // after a reload a rating is not taken until the gaps are read: tried again
            (vm.state.value.reviewed == before + 1).also { if (!it) { vm.flip(); vm.rate(rating) } }
        }
    }

    @Test
    fun studyAllBringsTheDueCardsAndNoNewOne() {
        val due = runBlocking { app.flashcards.statsNow() }.dueNow
        assertTrue("the golden base has cards due and new ones", due > 0 && runBlocking { app.flashcards.statsNow() }.new > 0)
        val all = study().also { it.open(null) }
        val vm = study().also { it.open(null, onlyDue = true) }
        idleUntil { !vm.state.value.loading && !all.state.value.loading }
        assertEquals(due, vm.state.value.queue.size) // as many as the button says
        assertTrue(vm.state.value.queue.none { it.isNew })
        assertTrue("the reminder's session still has new cards", all.state.value.queue.any { it.isNew })
    }

    @Test
    fun theLineNeverGoesBackAndTheEndCountsEachCardOnce() {
        val vm = study()
        vm.open(null, onlyDue = true)
        idleUntil { !vm.state.value.loading }
        val cards = vm.state.value.queue.size
        val line = mutableListOf(vm.state.value.progress)
        assertFalse(vm.state.value.done)
        rate(vm, Rating.Again) // it comes back at the end of the session
        line += vm.state.value.progress
        while (vm.state.value.card != null) { rate(vm, Rating.Good); line += vm.state.value.progress }
        val end = vm.state.value
        assertEquals(line.sorted(), line)
        assertEquals(1f, line.last())
        assertTrue(end.done)
        assertEquals(cards, end.firstRatings.size)
        assertTrue("the Again card was rated twice", end.reviewed > cards)
        assertEquals(1, end.firstRatings.values.count { it == Rating.Again }) // its first rating, not the Good that came later
        assertEquals(null, end.back) // all of them are days away
    }

    @Test
    fun aDeckWithNothingDueIsNotASessionDone() {
        runBlocking { app.db.flashcardsDao().all().forEach { app.db.flashcardsDao().delete(it) } }
        val vm = study()
        vm.open(null)
        idleUntil { !vm.state.value.loading }
        assertFalse(vm.state.value.done)
    }

    @Test
    fun cardsThatComeBackTodayAreCountedByTheirTime() = runBlocking {
        val now = app.clock.now().toEpochMilli() // 6:30 PM
        val (a, b, c, d) = app.db.flashcardsDao().all().take(4)
        app.db.flashcardsDao().update(a.copy(dueAt = now + 10 * 60_000))
        app.db.flashcardsDao().update(b.copy(dueAt = now + 10 * 60_000 - 20_000)) // also "10 min"
        app.db.flashcardsDao().update(c.copy(dueAt = now + 40 * 60_000))
        app.db.flashcardsDao().update(d.copy(dueAt = now + 6 * 3_600_000)) // after midnight
        assertEquals(2 to "10 min", app.flashcards.backToday(setOf(a.id, b.id, c.id, d.id)))
        assertEquals(1 to "40 min", app.flashcards.backToday(setOf(c.id, d.id)))
        assertEquals(null, app.flashcards.backToday(setOf(d.id)))
    }

    @Test
    fun theOptionsStartPutAwayAndTheLockIsRemembered() {
        val vm = study()
        idleUntil { true }
        assertFalse(vm.optionsPinned.value)
        vm.setOptionsPinned(true)
        idleUntil { vm.optionsPinned.value }
        val again = study()
        idleUntil { again.optionsPinned.value }
        again.setOptionsPinned(false)
        idleUntil { !again.optionsPinned.value }
    }

    @Test
    fun aFaceNeverComesTwiceInARow() {
        val lot = FaceLot(8, kotlin.random.Random(1))
        val faces = List(400) { lot.next() }
        assertTrue(faces.zipWithNext().none { (x, y) -> x == y })
        assertEquals((0..7).toSet(), faces.toSet())
    }

    @Test
    fun doubleTapRatesOnce() {
        val vm = study()
        vm.open(null)
        idleUntil { !vm.state.value.loading }
        val first = vm.state.value.card!!.card.id
        vm.flip()
        val before = reviews()
        vm.rate(Rating.Good)
        vm.rate(Rating.Good) // the second tap of a double tap
        idleUntil { vm.state.value.reviewed == 1 }
        repeat(20) { idleUntil { true }; Thread.sleep(5) }
        assertEquals(before + 1, reviews())
        assertEquals(1, vm.state.value.reviewed)
        assert(vm.state.value.card?.card?.id != first)
    }

    @Test
    fun deleteThenUndoRestoresCards() {
        val vm = DecksViewModel(app.flashcards, app.prefs, app.words)
        val messages = Collections.synchronizedList(mutableListOf<DecksMessage>())
        val collector = CoroutineScope(Dispatchers.IO).launch { vm.events.collect { messages += it } }
        val deck = decks().first { it.total > 0 }
        val cardsBefore = cards()
        val reviewsBefore = reviews()
        vm.delete(deck)
        idleUntil { messages.isNotEmpty() }
        assertEquals(cardsBefore - deck.total, cards())
        assertEquals("Deleted ${deck.total} cards from ${displayName(deck.name, 40)}.", messages[0].text) // the snackbar shows the name without .pdf
        vm.undo(messages[0].undo!!)
        idleUntil { cards() == cardsBefore }
        assertEquals(reviewsBefore, reviews())
        assertEquals(deck, decks().first { it.id == deck.id })
        collector.cancel()
    }

    /** D0241-1: every word has its card somewhere: the notice does not say in which deck. */
    @Test
    fun creatingAgainSaysEveryWordAlreadyHasACard() {
        val vm = DecksViewModel(app.flashcards, app.prefs, app.words)
        val collector = CoroutineScope(Dispatchers.IO).launch { vm.state.collect { } }
        vm.createCards(emptyList())
        idleUntil { vm.state.value.notice != null && !vm.state.value.creating }
        vm.createCards(emptyList())
        idleUntil { vm.state.value.notice?.startsWith("No new") == true }
        assertEquals("No new cards: every word in those documents already has a card in your decks.", vm.state.value.notice)
        collector.cancel()
    }

    @Test
    fun renameEmptyKeepsOldName() {
        val vm = DecksViewModel(app.flashcards, app.prefs, app.words)
        val deck = decks().first()
        vm.rename(deck, "   ")
        repeat(20) { idleUntil { true }; Thread.sleep(5) }
        assertEquals(deck.name, decks().first { it.id == deck.id }.name)
        vm.rename(deck, "A new name")
        idleUntil { decks().first { it.id == deck.id }.name == "A new name" }
    }

    @Test
    fun mergeNeedsName() {
        val vm = DecksViewModel(app.flashcards, app.prefs, app.words)
        val before = decks()
        assertFalse(vm.merge(before.take(2).map { it.id }, "  "))
        repeat(20) { idleUntil { true }; Thread.sleep(5) }
        assertEquals(before.map { it.id }, decks().map { it.id })
    }
}

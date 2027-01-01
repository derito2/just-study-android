package com.dero.juststudykorean.ui.flashcards

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room3.useWriterConnection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.documents.DocumentFiles
import com.dero.juststudykorean.data.games.GameContentProvider
import com.dero.juststudykorean.data.prefs.CardDirection
import com.dero.juststudykorean.korean.Rating
import com.dero.juststudykorean.ui.testing.FakeKoreanVoice
import com.dero.juststudykorean.ui.testing.FakeKoreanVoices
import com.dero.juststudykorean.ui.testing.GoldenApp
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.testing.idleUntil
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** What happens to a card when it is rated (audit of Dec 28: A11, C7, S4), with one card due on the golden base. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class StudyRatingTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()
    private val app = GoldenApp()
    private val vm = StudyViewModel(app.flashcards, app.prefs, FakeKoreanVoices(app.context, FakeKoreanVoice()), GameContentProvider(app.db, app.notes, DocumentFiles(app.context)))
    private var onScreen by mutableStateOf(true)

    @After
    fun close() = app.close()

    private fun reviews() = runBlocking { app.db.flashcardReviewsDao().all().size }
    private fun button(vararg names: String): SemanticsNodeInteraction =
        compose.onNode(names.map { hasText(it, true, true) or hasContentDescription(it, true, true) }.reduce { x, y -> x or y } and hasClickAction())

    private fun sql(text: String) = runBlocking { app.db.useWriterConnection { c -> c.usePrepared(text) { it.step() } } }

    /** The deck down to its last card, turned over. */
    private fun lastCard(onRate: (Rating) -> Unit = vm::rate) {
        runBlocking {
            val all = app.db.flashcardsDao().all()
            val one = all.first { it.difficulty != 2L }
            app.db.flashcardReviewsDao().all().forEach { app.db.flashcardReviewsDao().delete(it) }
            all.filter { it.id != one.id }.forEach { app.db.flashcardsDao().delete(it) }
        }
        compose.setContent {
            JustStudyTheme(darkTheme = false) {
                val ui by vm.state.collectAsState()
                if (onScreen) StudyContent(ui, "Deck", CardDirection.KoToEn, false, 90, {}, {}, {}, vm::type, vm::flip, onRate)
            }
        }
        vm.open(null)
        idleUntil { compose.waitForIdle(); !vm.state.value.loading }
        assertEquals(1, vm.state.value.queue.size)
        turn()
    }

    private fun turn() {
        button("Show answer", "정답 보기").performClick()
        compose.waitForIdle()
    }

    @Test
    fun theLastCardRatedAgainComesBackAndCanBeRated() {
        lastCard()
        button("Again", "다시").assertIsEnabled().performClick()
        idleUntil { compose.waitForIdle(); vm.state.value.reviewed == 1 && !vm.state.value.flipped && !vm.state.value.loading }
        assertEquals(1, vm.state.value.queue.size)
        turn()
        button("Good", "알맞", "좋").assertIsEnabled()
    }

    @Test
    fun leavingRightAfterRatingStillSavesIt() {
        val rated = mutableListOf<Rating>()
        lastCard { rated += it }
        compose.mainClock.autoAdvance = false
        button("Good", "알맞", "좋").performClick()
        compose.mainClock.advanceTimeBy(48) // the card is still on its way out (150 ms)
        onScreen = false
        compose.mainClock.advanceTimeBy(500)
        assertEquals(listOf(Rating.Good), rated)
    }

    @Test
    fun aRatingThatCouldNotBeSavedSaysSoAndLeavesTheCard() {
        lastCard()
        val before = reviews()
        sql("CREATE TRIGGER full BEFORE INSERT ON flashcard_reviews BEGIN SELECT RAISE(ABORT, 'full'); END") // saving it fails now
        repeat(2) { // the second failure in a row, too
            button("Good", "알맞", "좋").assertIsEnabled().performClick()
            idleUntil { compose.waitForIdle(); vm.state.value.error != null }
            compose.waitForIdle()
            compose.onNodeWithText("Couldn't save the review.").assertExists()
        }
        assertEquals(before, reviews())
        sql("DROP TRIGGER full")
        button("Good", "알맞", "좋").assertIsEnabled().performClick()
        idleUntil { compose.waitForIdle(); vm.state.value.reviewed == 1 }
        compose.onNodeWithText("Couldn't save the review.").assertDoesNotExist()
        assertEquals(before + 1, reviews())
    }
}

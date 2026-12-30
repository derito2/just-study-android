package com.dero.juststudykorean.ui.games

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.documents.DocumentFiles
import com.dero.juststudykorean.data.games.GameContentProvider
import com.dero.juststudykorean.data.games.GameRepository
import com.dero.juststudykorean.data.games.SessionState
import com.dero.juststudykorean.korean.games.Outcome
import com.dero.juststudykorean.korean.games.RoundResult
import com.dero.juststudykorean.ui.testing.GoldenApp
import com.dero.juststudykorean.ui.testing.FakeKoreanVoices
import com.dero.juststudykorean.ui.testing.idleUntil
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Games' screen (FASE_8_PLAN task 5) with the real engine on the golden fixture's (synthetic) notes. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class GamesBehaviourTest {
    @get:Rule(order = 0)
    val activity = object : ExternalResource() {
        override fun before() {
            val context = ApplicationProvider.getApplicationContext<android.app.Application>()
            val name = ComponentName(context.packageName, ComponentActivity::class.java.name)
            shadowOf(context.packageManager).apply {
                addActivityIfNotPresent(name)
                addIntentFilterForActivity(name, IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
            }
        }
    }

    @get:Rule(order = 1)
    val compose = createComposeRule()

    private val app = GoldenApp()
    private val repository = GameRepository(app.db, app.clock)
    private val vm = GamesViewModel(GameContentProvider(app.db, app.notes, DocumentFiles(app.context)), repository, app.clock, app.prefs, SavedStateHandle(), FakeKoreanVoices(app.context))

    @After
    fun close() = app.close()

    private fun show(talkBack: Boolean = false) = compose.setContent {
        CompositionLocalProvider(LocalFrozenMotion provides true, LocalTalkBack provides talkBack) {
            JustStudyTheme(darkTheme = false) { GamesScreen(onBack = {}, onLibrary = {}, vm = vm) }
        }
    }

    /** The main looper (viewModelScope) and the compose clock both move on until [done]. */
    private fun until(done: () -> Boolean) = idleUntil { compose.waitForIdle(); done() }

    private fun playing(): SessionState.Playing {
        until { vm.state.value is SessionState.Playing }
        return vm.state.value as SessionState.Playing
    }

    private fun win(round: SessionState.Playing) {
        vm.submit(RoundResult(Outcome.WON, 0, 2000, round.round.targets))
        until { vm.state.value is SessionState.Feedback }
    }

    /** GA-03: the ribbon never moves on by itself; a tap outside it does nothing; Next does. */
    @Test
    fun theFeedbackWaitsForNext() {
        show()
        val first = playing()
        win(first)
        compose.mainClock.advanceTimeBy(6000)
        compose.onRoot().performTouchInput { click(androidx.compose.ui.geometry.Offset(centerX, height * 0.35f)) } // on the board, not the ribbon
        compose.mainClock.advanceTimeBy(1000)
        assertTrue(vm.state.value is SessionState.Feedback)
        compose.onNodeWithContentDescription("Next").performClick()
        until { (vm.state.value as? SessionState.Playing)?.ref?.roundIndex == first.ref.roundIndex + 1 }
    }

    /** D0201-2: a tap on the ribbon does nothing; only the arrow moves on. */
    @Test
    fun onlyTheArrowMovesOn() {
        show()
        val first = playing()
        win(first)
        Thread.sleep(400)
        compose.onNodeWithText("정답!").performClick()
        compose.waitForIdle()
        org.junit.Assert.assertTrue(vm.state.value is SessionState.Feedback)
        compose.onNodeWithContentDescription("Next").performClick()
        until { (vm.state.value as? SessionState.Playing)?.ref?.roundIndex == first.ref.roundIndex + 1 }
    }

    @Test
    fun backOpensThePause() {
        show()
        playing()
        Espresso.pressBack()
        until { vm.state.value is SessionState.Paused }
        compose.onNodeWithContentDescription("Resume", ignoreCase = true).assertExists()
    }

    @Test
    fun aRoundThatEndsUnderThePauseShowsItsResultOnResume() {
        show()
        val first = playing()
        vm.pause()
        vm.submit(RoundResult(Outcome.WON, 0, 2000, first.round.targets)) // the game's wait before its result went on under the sheet (A12)
        until { vm.counts.value.won == 1 && runBlocking { repository.session(1)!!.won } == 1L }
        assertTrue(vm.state.value is SessionState.Paused)
        compose.onNodeWithContentDescription("Resume", ignoreCase = true).performScrollTo().performClick()
        until { vm.state.value is SessionState.Feedback }
        compose.onNodeWithContentDescription("Next").performClick()
        until { (vm.state.value as? SessionState.Playing)?.ref?.roundIndex == first.ref.roundIndex + 1 }
        assertEquals(1, vm.counts.value.rounds)
    }

    /** The pause reads the saved figures; a round that ended meanwhile is not in them yet, and must not be taken off the score (D0226-10). */
    @Test
    fun aPauseThatReadsOldFiguresKeepsTheRound() {
        show()
        val first = playing()
        win(first)
        compose.onNodeWithContentDescription("Next").performClick()
        until { (vm.state.value as? SessionState.Playing)?.ref?.roundIndex == first.ref.roundIndex + 1 }
        val dao = app.db.gameSessionsDao()
        runBlocking { dao.update(dao.get(1)!!.copy(rounds = 0, won = 0, bestStreak = 0, durationSeconds = 0)) } // as it was before the round was saved
        vm.pause()
        repeat(20) { Thread.sleep(10); compose.waitForIdle() }
        assertEquals(1, vm.counts.value.won)
        assertEquals(1, vm.counts.value.rounds)
    }

    @Test
    fun endSessionSavesAndShowsTheSummary() {
        show()
        win(playing())
        compose.onNodeWithContentDescription("Next").performClick()
        playing()
        vm.pause()
        until { vm.counts.value.rounds == 1 } // task 10: the pause's figures are the saved session's
        assertEquals(runBlocking { repository.session(1)!!.durationSeconds }, vm.counts.value.seconds.toLong())
        compose.onNodeWithContentDescription("End session", ignoreCase = true).performScrollTo().performClick()
        until { vm.state.value is SessionState.Ended }
        compose.onNodeWithText("Nice session").assertExists()
        val ended = vm.state.value as SessionState.Ended
        assertEquals(1L, ended.summary.won)
        assertNotNull(runBlocking { repository.session(1)!!.endedAt })
    }

    @Test
    fun withTalkBackItWaitsForNext() {
        show(talkBack = true)
        val first = playing()
        win(first)
        compose.mainClock.advanceTimeBy(3000)
        assertTrue(vm.state.value is SessionState.Feedback)
        compose.onNodeWithContentDescription("Next").performClick()
        until { (vm.state.value as? SessionState.Playing)?.ref?.roundIndex == first.ref.roundIndex + 1 }
    }

    /** H-09 / P-05: a session that can't start says so with Try again, instead of a loading screen that never ends. */
    @Test
    fun aSessionThatCannotStartShowsTryAgain() {
        val broken = GoldenApp()
        broken.db.close() // every query now throws
        val failing = GamesViewModel(GameContentProvider(broken.db, broken.notes, DocumentFiles(broken.context)), GameRepository(broken.db, broken.clock), broken.clock, broken.prefs, SavedStateHandle(), FakeKoreanVoices(broken.context))
        compose.setContent {
            CompositionLocalProvider(LocalFrozenMotion provides true, LocalTalkBack provides false) {
                JustStudyTheme(darkTheme = false) { GamesScreen(onBack = {}, onLibrary = {}, vm = failing) }
            }
        }
        until { failing.state.value is SessionState.Failed }
        compose.onNodeWithText("Games couldn't start this time.").assertExists()
        compose.onNodeWithContentDescription("Try again", ignoreCase = true).assertExists()
        compose.onNodeWithContentDescription("Try again", ignoreCase = true).performClick()
        until { failing.state.value is SessionState.Failed } // still broken, but it tried again and did not hang
        compose.onNodeWithContentDescription("Try again", ignoreCase = true).assertExists()
    }
}

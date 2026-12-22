package com.dero.juststudykorean.ui.games

import android.Manifest
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.speech.SpeechEvent
import com.dero.juststudykorean.korean.games.Outcome
import com.dero.juststudykorean.korean.games.RoundResult
import com.dero.juststudykorean.korean.games.RoundSpec
import com.dero.juststudykorean.korean.games.RunnerQuestion
import com.dero.juststudykorean.korean.grammar.Ending
import com.dero.juststudykorean.ui.games.minigames.ConjugationRunnerGame
import com.dero.juststudykorean.ui.games.minigames.GamesSpeech
import com.dero.juststudykorean.ui.games.minigames.LocalGamesSpeech
import com.dero.juststudykorean.ui.games.minigames.SpeakItGame
import com.dero.juststudykorean.ui.games.stage.StageScope
import com.dero.juststudykorean.ui.testing.FakeKoreanSpeech
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** FASE_11_PLAN PR 11 (F7): Conjugation Runner wins with 4 of 5 (GA-41) and a missed form counts; Speak It is never graded (D9-6, D11-8). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class SpeakAndRunnerTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    private val eat = GameFixtures.word("먹다", "To eat")
    private val go = GameFixtures.word("가다", "To go")
    /** 5 forms of 5 options (GA-41); the right one is always "R{i}" so the test can tap it (the board shows what the factory gives). */
    private val runner = RoundSpec.ConjugationRunner(1, List(5) { i -> RunnerQuestion(if (i % 2 == 0) eat else go, Ending.PoliteAeo, listOf("W$i", "R$i", "X$i", "Y$i", "Z$i"), "R$i") }, 7000)

    private fun play(spec: RoundSpec.ConjugationRunner, onResult: (RoundResult) -> Unit) = compose.setContent {
        CompositionLocalProvider(LocalFrozenMotion provides true) { JustStudyTheme { ConjugationRunnerGame(spec, false, onResult, StageScope()) } }
    }

    private fun next() = repeat(6) { compose.mainClock.advanceTimeBy(300); compose.waitForIdle() }

    @Test
    fun fourOfFiveWinsAndTheWrongOneIsFailed() {
        compose.mainClock.autoAdvance = false
        var result: RoundResult? = null
        play(runner) { result = it }
        // GA-41: the 5 options fit in the board's 280 dp, no scrolling
        val first = compose.onNodeWithText("W0").fetchSemanticsNode().boundsInRoot
        val last = compose.onNodeWithText("Z0").fetchSemanticsNode().boundsInRoot
        assertTrue((last.bottom - first.top) / compose.density.density <= 280f)
        for (i in 0 until 5) { compose.onNodeWithText(if (i == 3) "W$i" else "R$i").performClick(); next() }
        assertEquals(Outcome.WON, result?.outcome)
        assertEquals(1, result?.mistakes)
        assertEquals(listOf(go.key), result?.failedKeys)
    }

    @Test
    fun threeOfFiveLoses() {
        compose.mainClock.autoAdvance = false
        var result: RoundResult? = null
        play(runner) { result = it }
        for (i in 0 until 5) { compose.onNodeWithText(if (i < 2) "W$i" else "R$i").performClick(); next() }
        assertEquals(Outcome.LOST, result?.outcome)
    }

    @Test
    fun withRemoveAnimationsAFormLeftSixSecondsIsMissed() {
        compose.mainClock.autoAdvance = false
        var result: RoundResult? = null
        play(runner) { result = it }
        compose.onNodeWithText("6 s").assertExists() // no fall: a counter (GA-41: 5 → 6 s)
        for (i in 0 until 3) { compose.onNodeWithText("R$i").performClick(); next() }
        repeat(2) { compose.mainClock.advanceTimeBy(6_000); compose.waitForIdle(); next() } // 2 forms run out
        assertEquals(Outcome.LOST, result?.outcome)
        assertEquals(2, result?.mistakes)
    }

    private val apple = GameFixtures.word("사과", "Apple")

    /** GA-27: the forms stay where they are and fade 1 → 0 in fallMs; at 0 the form is missed. */
    @Test
    fun theFormsStayStillAndFadeOut() {
        var result: RoundResult? = null
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalFrozenMotion provides false) { JustStudyTheme { ConjugationRunnerGame(runner.copy(questions = runner.questions.take(1)), false, { result = it }, StageScope()) } }
        }
        compose.mainClock.advanceTimeBy(100)
        val top0 = compose.onNodeWithText("R0", substring = true).fetchSemanticsNode().boundsInRoot.top
        compose.mainClock.advanceTimeBy(3_500) // half the 7 s
        val node = compose.onNodeWithText("R0", substring = true).fetchSemanticsNode()
        assertEquals(top0, node.boundsInRoot.top, 0.5f) // no fall
        compose.mainClock.advanceTimeBy(3_700) // past 7 s: gone, missed
        compose.mainClock.advanceTimeBy(1_500)
        assertEquals(Outcome.LOST, result?.outcome)
        val text = com.dero.juststudykorean.ui.games.GAME_TEXTS.getValue(com.dero.juststudykorean.korean.games.GameType.ConjugationRunner)
        assertEquals("Tap the right form before it disappears." to "사라지기 전에 맞는 형태를 누르세요.", text.instruction to text.instructionKo)
    }

    /** GA-27: after a form runs out, the next one starts whole and gets its full fallMs. */
    @Test
    fun theNextFormStartsWholeAndGetsItsFullTime() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalFrozenMotion provides false) { JustStudyTheme { ConjugationRunnerGame(runner.copy(questions = runner.questions.take(3)), false, {}, StageScope()) } }
        }
        compose.mainClock.advanceTimeBy(7_100) // the first runs out
        compose.mainClock.advanceTimeBy(1_000) // its 900 ms of feedback: the second comes
        compose.mainClock.advanceTimeBy(3_500) // half of the second's 7 s
        compose.onNodeWithContentDescription("2 of 3, 0 right").assertExists()
    }

    private fun speak(speech: FakeKoreanSpeech, onResult: (RoundResult) -> Unit) {
        shadowOf(ApplicationProvider.getApplicationContext<android.app.Application>()).grantPermissions(Manifest.permission.RECORD_AUDIO)
        compose.setContent {
            CompositionLocalProvider(LocalFrozenMotion provides true, LocalGamesSpeech provides GamesSpeech(speech)) {
                JustStudyTheme { SpeakItGame(RoundSpec.SpeakIt(1, apple), false, onResult, StageScope()) }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun saidRightIsCelebratedButNeutral() {
        var result: RoundResult? = null
        speak(FakeKoreanSpeech().apply { script(SpeechEvent.Listening, SpeechEvent.Final(listOf("사과"), null)) }) { result = it }
        compose.onNodeWithContentDescription("Practice out loud").performClick()
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
        assertEquals(Outcome.NEUTRAL, result?.outcome) // D11-8: never graded
        assertEquals(emptyList<String>(), result?.failedKeys)
        assertEquals("You said it!", neutralText(RoundSpec.SpeakIt(1, apple), result))
    }

    @Test
    fun heardSomethingElseShowsItAndSkipIsNeutral() {
        var result: RoundResult? = null
        speak(FakeKoreanSpeech().apply { script(SpeechEvent.Listening, SpeechEvent.Final(listOf("사자"), null)) }) { result = it }
        compose.onNodeWithContentDescription("Practice out loud").performClick()
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        compose.onAllNodesWithText("We heard").assertCountEquals(1)
        compose.onAllNodesWithText("Not quite", substring = true).assertCountEquals(0) // D9-6
        assertNull(result)
        compose.onNodeWithText("SKIP", ignoreCase = true).performClick()
        compose.waitForIdle()
        assertEquals(Outcome.NEUTRAL, result?.outcome)
        assertEquals(listOf(apple.key), result?.failedKeys)
        assertEquals("Here it is:", neutralText(RoundSpec.SpeakIt(1, apple), result))
        assertNull(tipOf(RoundSpec.SpeakIt(1, apple)))
        assertNull(tipOf(runner))
    }

    /** D0211-1: the app seen or not (ON_STOP), driven by the test. */
    private class Owner : LifecycleOwner {
        val registry = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
        override val lifecycle: Lifecycle get() = registry
    }

    /** As on the phone: the app stops (screen off, ColorOS), then the activity is recreated from its saved state. */
    private fun recreate(restore: StateRestorationTester, owner: Owner) {
        compose.runOnUiThread { owner.registry.currentState = Lifecycle.State.CREATED }
        compose.mainClock.autoAdvance = true // the dispose and the restore each need a frame
        restore.emulateSavedInstanceStateRestore()
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { owner.registry.currentState = Lifecycle.State.RESUMED }
        compose.waitForIdle()
    }

    private fun counter() = compose.onAllNodes(hasText(" s", substring = true)).fetchSemanticsNodes()
        .flatMap { it.config.getOrElse(SemanticsProperties.Text) { emptyList() } }.map { it.text }.single { Regex("\\d+ s").matches(it) }

    /** D0211-1: recreated (or the process killed) mid-round, the Runner is where it was, with the time it had, and reports once. */
    @Test
    fun runnerSurvivesRecreationWithItsTimeLeftAndReportsOnce() {
        compose.mainClock.autoAdvance = false
        var results = 0
        var result: RoundResult? = null
        val owner = Owner()
        val restore = StateRestorationTester(compose)
        restore.setContent { CompositionLocalProvider(LocalFrozenMotion provides true, LocalLifecycleOwner provides owner) { JustStudyTheme { ConjugationRunnerGame(runner, false, { results++; result = it }, StageScope()) } } }
        for (i in 0 until 2) { compose.onNodeWithText("R$i").performClick(); next() }
        compose.mainClock.advanceTimeBy(2_000); compose.waitForIdle()
        val left = counter()
        assertNotEquals("6 s", left)
        recreate(restore, owner)
        compose.onNodeWithContentDescription("3 of 5, 2 right").assertExists()
        assertEquals(left, counter()) // neither lost nor gained
        for (i in 2 until 5) { compose.onNodeWithText("R$i").performClick(); next() }
        assertEquals(Outcome.WON, result?.outcome)
        assertEquals(0, result?.mistakes)
        recreate(restore, owner)
        next()
        assertEquals(1, results) // a finished round restored does not report again
    }

    /** D0211-1: the fade, too, goes on from where it was after a recreation. */
    @Test
    fun runnerFadeSurvivesRecreation() {
        compose.mainClock.autoAdvance = false
        var result: RoundResult? = null
        val owner = Owner()
        val restore = StateRestorationTester(compose)
        restore.setContent { CompositionLocalProvider(LocalFrozenMotion provides false, LocalLifecycleOwner provides owner) { JustStudyTheme { ConjugationRunnerGame(runner.copy(questions = runner.questions.take(1)), false, { result = it }, StageScope()) } } }
        compose.mainClock.advanceTimeBy(3_500)
        recreate(restore, owner)
        compose.mainClock.advanceTimeBy(2_000)
        assertNull(result) // still playing: it did not run out while away
        compose.mainClock.advanceTimeBy(1_800) // the rest of the other half of the 7 s: gone, missed
        compose.mainClock.advanceTimeBy(1_500)
        assertEquals(Outcome.LOST, result?.outcome)
    }

    /** D0211-1: while the app is not seen (screen off 3 min) the Runner's clock stops; back, it goes on. */
    @Test
    fun runnerClockStopsWhileTheAppIsNotSeen() {
        compose.mainClock.autoAdvance = false
        val owner = Owner()
        compose.setContent { CompositionLocalProvider(LocalFrozenMotion provides true, LocalLifecycleOwner provides owner) { JustStudyTheme { ConjugationRunnerGame(runner, false, {}, StageScope()) } } }
        compose.mainClock.advanceTimeBy(2_000); compose.waitForIdle()
        compose.runOnUiThread { owner.registry.currentState = Lifecycle.State.CREATED }
        compose.mainClock.advanceTimeByFrame(); compose.waitForIdle() // it stops within one 100 ms tick
        val left = counter()
        assertNotEquals("6 s", left)
        compose.mainClock.advanceTimeBy(180_000); compose.waitForIdle()
        assertEquals(left, counter())
        compose.runOnUiThread { owner.registry.currentState = Lifecycle.State.RESUMED }
        compose.mainClock.advanceTimeBy(1_100); compose.waitForIdle()
        assertNotEquals(left, counter())
        compose.onNodeWithContentDescription("1 of 5, 0 right").assertExists()
    }

    /** D0211-1: Speak It keeps its tries; leaving stops the recording, and back the microphone is ready, never asked by itself. */
    @Test
    fun speakItKeepsItsTriesAndStopsTheMicWhenLeft() {
        shadowOf(ApplicationProvider.getApplicationContext<android.app.Application>()).grantPermissions(Manifest.permission.RECORD_AUDIO)
        val owner = Owner()
        val speech = FakeKoreanSpeech().apply { script(SpeechEvent.Listening, SpeechEvent.Final(listOf("사자"), null)) } // then it holds
        var results = 0
        var result: RoundResult? = null
        val restore = StateRestorationTester(compose)
        restore.setContent {
            CompositionLocalProvider(LocalFrozenMotion provides true, LocalGamesSpeech provides GamesSpeech(speech), LocalLifecycleOwner provides owner) {
                JustStudyTheme { SpeakItGame(RoundSpec.SpeakIt(1, apple), false, { results++; result = it }, StageScope()) }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Practice out loud").performClick()
        compose.mainClock.advanceTimeBy(1_000); compose.waitForIdle() // one try, heard something else
        compose.onNodeWithContentDescription("Try again", ignoreCase = true).performClick()
        compose.onNodeWithContentDescription("Practice out loud").performClick()
        compose.waitForIdle()
        assertTrue(speech.open) // recording
        compose.runOnUiThread { owner.registry.currentState = Lifecycle.State.CREATED }
        compose.waitForIdle()
        assertFalse(speech.open) // stopped on leaving
        compose.runOnUiThread { owner.registry.currentState = Lifecycle.State.RESUMED }
        restore.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertEquals(2, speech.listens) // not reopened by itself
        compose.onNodeWithContentDescription("Practice out loud").assertExists()
        compose.onNodeWithText("SKIP", ignoreCase = true).performClick()
        compose.waitForIdle()
        assertEquals(1, result?.mistakes) // the try before the recreation still counts
        restore.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertEquals(1, results)
    }
}

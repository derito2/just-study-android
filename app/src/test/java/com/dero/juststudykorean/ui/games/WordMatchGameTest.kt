package com.dero.juststudykorean.ui.games

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.korean.games.Outcome
import com.dero.juststudykorean.korean.games.RoundResult
import com.dero.juststudykorean.korean.games.RoundSpec
import com.dero.juststudykorean.ui.games.GameFixtures.WORDS
import com.dero.juststudykorean.ui.games.minigames.WordMatchGame
import com.dero.juststudykorean.ui.games.stage.StageScope
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Word Match by taps: each Korean with its meaning; a wrong pair counts against both words. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class WordMatchGameTest {
    @get:Rule(order = 0) val activity = com.dero.juststudykorean.ui.testing.RegisterComponentActivity()

    @get:Rule(order = 1) val compose = createComposeRule()

    private fun play(spec: RoundSpec.WordMatch, onResult: (RoundResult) -> Unit) =
        compose.setContent { CompositionLocalProvider(LocalFrozenMotion provides true) { JustStudyTheme { WordMatchGame(spec, false, onResult, StageScope()) } } }

    private fun join(korean: String, meaning: String) {
        compose.onNodeWithText(korean).performClick()
        compose.onNodeWithText(meaning).performClick()
        compose.mainClock.advanceTimeBy(100)
    }

    /** GA-30 / GA-31: every pair joined right wins; nothing says right or wrong before the last one. */
    @Test
    fun everyPairRightWins() {
        val items = WORDS.take(5)
        val spec = RoundSpec.WordMatch(1, items, listOf(4, 3, 2, 1, 0), listOf(0, 2, 4, 1, 3))
        var result: RoundResult? = null
        play(spec) { result = it }
        for (item in items) join(item.korean, item.meaning)
        compose.waitUntil(5_000) { result != null }
        assertEquals(Outcome.WON, result!!.outcome)
        assertEquals(0, result!!.mistakes)
        assertEquals(spec.targets, result!!.itemKeys)
    }

    /** GA-30: a pair says nothing (joined, not matched); tapping a joined tile undoes it; one wrong pair at the end loses. */
    @Test
    fun aWrongPairIsOnlyKnownAtTheEndAndLoses() {
        val items = WORDS.take(5)
        val spec = RoundSpec.WordMatch(1, items, listOf(4, 3, 2, 1, 0), listOf(0, 2, 4, 1, 3))
        var result: RoundResult? = null
        play(spec) { result = it }
        join(items[0].korean, items[1].meaning) // wrong, and nothing says so
        compose.onNodeWithContentDescription("${items[0].korean}, joined with ${items[1].meaning}").assertExists()
        compose.onNodeWithText(items[0].korean).performClick() // undo
        compose.onNodeWithContentDescription("${items[0].korean}, not joined").assertExists()
        join(items[0].korean, items[1].meaning) // wrong again
        join(items[1].korean, items[0].meaning) // and its partner
        for (item in items.drop(2)) join(item.korean, item.meaning)
        assertEquals(null, result) // the last pair checks everything, in a wave
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitUntil(5_000) { result != null }
        assertEquals(Outcome.LOST, result!!.outcome)
        assertEquals(2, result!!.mistakes)
        assertEquals(setOf(items[0].key, items[1].key), result!!.failedKeys.toSet())
    }
}

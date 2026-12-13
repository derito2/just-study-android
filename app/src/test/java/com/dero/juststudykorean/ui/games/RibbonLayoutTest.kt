package com.dero.juststudykorean.ui.games

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.games.SessionState
import com.dero.juststudykorean.korean.games.Outcome
import com.dero.juststudykorean.korean.games.RoundResult
import com.dero.juststudykorean.korean.games.RoundSpec
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.testing.FakeKoreanVoice
import com.dero.juststudykorean.ui.games.pieces.LocalKoreanVoice
import com.dero.juststudykorean.ui.games.stage.boardTop
import androidx.compose.ui.unit.dp
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** GA-23 / GA-24: the ribbon's title with its Korean on the right (8 dp), and a round arrow (40 dp, 48 dp to touch) as Next. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class RibbonLayoutTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    private fun dp(v: Float) = v / compose.density.density

    @Test
    fun titleKoreanBesideAndTheArrowInTheCorner() {
        val spec = RoundSpec.WordMatch(1, GameFixtures.WORDS.take(5), listOf(2, 0, 4, 1, 3), listOf(1, 3, 0, 4, 2))
        compose.setContent {
            CompositionLocalProvider(LocalFrozenMotion provides true) {
                JustStudyTheme { GamesContent(SessionState.Feedback(GamesScreenshotTest.REF, spec, RoundResult(Outcome.WON, 0, 900, spec.targets)), SessionCounts(), false, {}, {}, {}, {}, {}, {}, {}, {}, {}, openingAtStart = false) }
            }
        }
        val title = compose.onNodeWithText("Correct!", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val ko = compose.onNodeWithText("정답!", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertEquals(8f, dp(ko.left - title.right), 1f)
        assertTrue("same line", ko.bottom <= title.bottom + 2 && ko.top >= title.top - 2)
        // Owner, after playing it: no ✓ / ✗ icon (the title starts where it was) and only the arrow, no circle, in the top-right corner.
        val ribbon = compose.onNodeWithText("Correct!").fetchSemanticsNode().boundsInRoot // the merged ribbon
        assertEquals(16f, dp(title.left - ribbon.left), 1f) // the 16 dp padding only, no icon before it (the border takes no room)
        val next = compose.onNodeWithContentDescription("Next").fetchSemanticsNode().boundsInRoot
        assertEquals(48f, dp(next.width), 1f)
        assertEquals(48f, dp(next.height), 1f)
        assertEquals(4f, dp(ribbon.right - next.right), 1f) // the arrow's 48 dp target, 12 dp into the 16 dp padding
        assertEquals(4f, dp(next.top - ribbon.top), 1f)
    }

    /** D0201-2: no voice button in the ribbon (the setting still says the word); only the arrow, in the top-right corner. */
    @Test
    fun noVoiceButtonInTheRibbon() {
        val hangman = RoundSpec.Hangman(1, GameFixtures.library, false, GameFixtures.library.blocks, listOf("도", "서", "관"))
        compose.setContent {
            CompositionLocalProvider(LocalFrozenMotion provides true, LocalTalkBack provides false, LocalKoreanVoice provides FakeKoreanVoice()) {
                JustStudyTheme { GamesContent(SessionState.Feedback(GamesScreenshotTest.REF, hangman, RoundResult(Outcome.LOST, 3, 900, hangman.targets, hangman.targets)), SessionCounts(), false, {}, {}, {}, {}, {}, {}, {}, {}, {}, openingAtStart = false) }
            }
        }
        compose.onAllNodesWithContentDescription("Say the word again").assertCountEquals(0)
        compose.onNodeWithContentDescription("Next").assertExists()
    }

    /** GA-38: the board starts 20 dp higher under the status bar, but never closer than 6 dp to Beom's feet (y 166). */
    @Test
    fun theBoardRisesTwentyDpWithoutCoveringBeom() {
        assertEquals(192f, boardTop(40.dp).value, 0.01f)
        assertEquals(172f, boardTop(0.dp).value, 0.01f)
    }

    private fun ribbon(result: RoundResult, spec: RoundSpec) = compose.setContent {
        CompositionLocalProvider(LocalFrozenMotion provides true) {
            JustStudyTheme { GamesContent(SessionState.Feedback(GamesScreenshotTest.REF, spec, result), SessionCounts(lostInARow = 3), false, {}, {}, {}, {}, {}, {}, {}, {}, {}, openingAtStart = false) }
        }
    }

    /** D0201-2: Word Match won shows every word of the round (the board has them too). */
    @Test
    fun wordMatchWonShowsEveryWord() {
        val items = GameFixtures.WORDS.take(3)
        val spec = RoundSpec.WordMatch(1, items, listOf(2, 0, 1), listOf(1, 2, 0))
        ribbon(RoundResult(Outcome.WON, 0, 900, spec.targets), spec)
        compose.onNodeWithText("Correct!", useUnmergedTree = true).assertExists()
        for (it in items) compose.onAllNodesWithText(it.meaning, useUnmergedTree = true).assertCountEquals(2) // board and ribbon
        compose.onAllNodesWithContentDescription("missed", substring = true, useUnmergedTree = true).assertCountEquals(0)
    }

    /** GA-31 / D0201-2/3: Word Match lost, a yellow ribbon: Not quite 아쉬워요 and every word, the missed ones by colour (TalkBack: missed). */
    @Test
    fun wordMatchLostListsEveryWord() {
        val items = GameFixtures.WORDS.take(3)
        val spec = RoundSpec.WordMatch(1, items, listOf(2, 0, 1), listOf(1, 2, 0))
        ribbon(RoundResult(Outcome.LOST, 1, 900, spec.targets, listOf(items[0].key, items[2].key)), spec)
        compose.onNodeWithText("Not quite!!", useUnmergedTree = true).assertExists() // not "Almost. Keep going." in Word Match
        compose.onNodeWithText("아쉬워요", useUnmergedTree = true).assertExists()
        for (it in items) compose.onAllNodesWithText(it.meaning, useUnmergedTree = true).assertCountEquals(2)
        compose.onAllNodesWithContentDescription("missed", substring = true, useUnmergedTree = true).assertCountEquals(2)
    }

    /** D0201-13: Hangul Typing lost: the word and its meaning, and what you typed in a small red line under them. */
    @Test
    fun typingLostShowsWhatYouTyped() {
        val spec = RoundSpec.HangulTyping(1, GameFixtures.library)
        ribbon(RoundResult(Outcome.LOST, 1, 900, spec.targets, spec.targets, errors = listOf("도서간" to "도서관")), spec)
        compose.onAllNodesWithText("Library", useUnmergedTree = true).assertCountEquals(2) // the board and the ribbon
        compose.onNodeWithText("도서간", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithText("Yours:", substring = true, useUnmergedTree = true).assertCountEquals(0)
    }
}

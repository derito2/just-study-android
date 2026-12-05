package com.dero.juststudykorean.ui.games

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.games.SessionState
import com.dero.juststudykorean.korean.games.Outcome
import com.dero.juststudykorean.korean.games.RoundResult
import com.dero.juststudykorean.korean.games.RoundSpec
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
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
    fun titleKoreanBesideAndARoundArrow() {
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
        val next = compose.onNodeWithContentDescription("Next").fetchSemanticsNode().boundsInRoot
        assertEquals(48f, dp(next.width), 1f)
        assertEquals(48f, dp(next.height), 1f)
    }
}

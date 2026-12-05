package com.dero.juststudykorean.ui.games

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.games.SessionState
import com.dero.juststudykorean.korean.games.RoundSpec
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** GA-33 / GA-34: the streak is a campfire on the scene. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class CampfireTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    private val match = RoundSpec.WordMatch(1, GameFixtures.WORDS.take(5), listOf(2, 0, 4, 1, 3), listOf(1, 3, 0, 4, 2))

    private fun show(streak: Int) = compose.setContent {
        CompositionLocalProvider(LocalFrozenMotion provides true) {
            JustStudyTheme { GamesContent(SessionState.Playing(GamesScreenshotTest.REF, match), SessionCounts(streak = streak), false, {}, {}, {}, {}, {}, {}, {}, {}, {}, openingAtStart = false) }
        }
    }

    /** GA-33: no streak pill in the bar; TalkBack still says the streak, from the scene. */
    @Test
    fun theStreakIsSaidByTheSceneNotAPill() {
        show(4)
        val nodes = compose.onAllNodesWithContentDescription("Streak 4").fetchSemanticsNodes()
        assertTrue("one, the scene", nodes.size == 1)
        assertTrue("the scene, not a 28 dp pill", nodes[0].boundsInRoot.height / compose.density.density > 100f)
    }

    @Test
    fun noStreakBelowTwo() {
        show(1)
        compose.onAllNodesWithContentDescription("Streak", substring = true).assertCountEquals(0)
    }

    /** GA-34: no fire under 2; 15 and more look the same; at 15 the flame reaches y = 92 from its base at 166. */
    @Test
    fun theStatesAndTheirSizes() {
        org.junit.Assert.assertEquals(listOf(0, 0, 2, 3, 15, 15), listOf(0, 1, 2, 3, 15, 40).map { com.dero.juststudykorean.ui.games.stage.fireLevel(it) })
        org.junit.Assert.assertEquals(0f to 0f, com.dero.juststudykorean.ui.games.stage.flameSize(3))
        org.junit.Assert.assertEquals(8f to 12f, com.dero.juststudykorean.ui.games.stage.flameSize(4))
        org.junit.Assert.assertEquals(46f to 74f, com.dero.juststudykorean.ui.games.stage.flameSize(15))
        org.junit.Assert.assertEquals(92f, 166f - com.dero.juststudykorean.ui.games.stage.flameSize(15).second)
        val heights = (4..15).map { com.dero.juststudykorean.ui.games.stage.flameSize(it).second }
        assertTrue("it only grows", heights.zipWithNext().all { (a, b) -> b > a })
    }

    /** GA-34: a new state grows in 300 ms (Spring); losing the streak puts it out and keeps the old state to fade. */
    @Test
    fun itGrowsAndGoesOut() {
        val m = com.dero.juststudykorean.ui.games.stage.CampfireMotion()
        m.update(0, 0f) // entering Games: the first state is just there
        m.update(5, 1_000f)
        assertTrue(m.grow(1_000f) < 0.05f)
        org.junit.Assert.assertEquals(1f, m.grow(1_300f), 0.001f)
        org.junit.Assert.assertEquals(1f, m.gesture(1_150f), 0.001f)
        m.update(0, 2_000f)
        org.junit.Assert.assertEquals(2_000f, m.outAt)
        org.junit.Assert.assertEquals(5, m.lastLit)
    }
}

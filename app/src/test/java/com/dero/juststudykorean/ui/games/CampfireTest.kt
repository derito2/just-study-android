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
}

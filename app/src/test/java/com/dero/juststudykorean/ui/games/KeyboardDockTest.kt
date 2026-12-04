package com.dero.juststudykorean.ui.games

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.games.SessionState
import com.dero.juststudykorean.korean.games.RoundSpec
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** GA-15: the games' keyboard sits on the screen's bottom edge, full width with 4 dp at the sides, keys 52 dp tall. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class KeyboardDockTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    private fun show(round: RoundSpec) = compose.setContent {
        CompositionLocalProvider(LocalFrozenMotion provides true) {
            JustStudyTheme { GamesContent(SessionState.Playing(GamesScreenshotTest.REF, round), SessionCounts(), false, {}, {}, {}, {}, {}, {}, {}, {}, {}, openingAtStart = false) }
        }
    }

    private fun dp(v: Float) = v / compose.density.density

    @Test
    fun typingKeysAtTheBottomFullWidth() {
        show(RoundSpec.HangulTyping(1, GameFixtures.water))
        val root = compose.onRoot().fetchSemanticsNode().boundsInRoot
        val space = compose.onNodeWithContentDescription("Space").fetchSemanticsNode().boundsInRoot
        val key = compose.onNodeWithContentDescription("미음").fetchSemanticsNode().boundsInRoot
        assertEquals(52f, dp(key.height), 0.5f)
        assertEquals(4f, dp(space.left), 0.5f)
        assertEquals(dp(root.bottom), dp(space.bottom), 8f) // the last row on the bottom edge (no gesture inset in the test)
        val delete = compose.onNodeWithContentDescription("Delete").fetchSemanticsNode().boundsInRoot
        assertEquals(dp(root.right) - 4f, dp(delete.right), 6f) // the third row reaches across too
    }
}

package com.dero.juststudykorean.ui.games

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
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

    /**
     * GA-26: Hangul Wordle took the keys but drew only whole syllables, so the first consonant of every guess (ㅎ alone)
     * showed nothing and it looked as if it did not type. Each jamo now shows as soon as it is pressed.
     */
    @Test
    fun wordleShowsEachJamoAsItIsTyped() {
        val spec = RoundSpec.HangulWordle(2, GameFixtures.school, com.dero.juststudykorean.korean.games.wordleJamo("학교", 5)!!, 6, null)
        show(spec)
        fun key(name: String) = compose.onAllNodesWithContentDescription(name).onLast().performClick() // a cell is named like its key; the keys come last
        fun named(name: String) = compose.onAllNodesWithContentDescription(name)
        key("히읗")
        named("히읗").assertCountEquals(2) // the key and the first cell
        for (k in listOf("아", "기역", "기역")) key(k)
        named("기역").assertCountEquals(3) // 학 + a loose ㄱ
        key("요")
        named("요").assertCountEquals(2)
        key("Delete")
        named("요").assertCountEquals(1)
        named("기역").assertCountEquals(3)
    }

    @Test
    fun typingTypesWithTheDockedKeyboard() {
        show(RoundSpec.HangulTyping(1, GameFixtures.water))
        compose.onAllNodesWithContentDescription("미음").onLast().performClick()
        compose.onAllNodesWithContentDescription("우").onLast().performClick()
        compose.onNodeWithContentDescription("Typed: 무").assertExists()
    }
}

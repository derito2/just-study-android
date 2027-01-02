package com.dero.juststudykorean.ui.games

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.games.SessionState
import com.dero.juststudykorean.korean.games.GameItem
import com.dero.juststudykorean.korean.games.Outcome
import com.dero.juststudykorean.korean.games.RoundResult
import com.dero.juststudykorean.korean.games.RoundSpec
import com.dero.juststudykorean.ui.games.GamesScreenshotTest.Companion.REF
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/**
 * D0241-6: a Word Match that does not fit (130 %, long meanings) scrolls with a finger on its pieces, a drag towards the
 * other side still joins, and a joined pair's line goes with its pieces. Invented words.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class WordMatchScrollTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    private val items = listOf(
        "전하다" to "To pass on, to hand something over to another person",
        "고민하다" to "To think (with concern), to be worried about something",
        "큰일나다" to "To become a big problem, to be in serious trouble",
        "조심스럽다" to "To be careful about something and pay close attention",
        "교통카드" to "Transportation card for the bus and the underground",
        "우산" to "Umbrella",
    ).map { (k, m) -> GameFixtures.word(k, m) }
    private var result: RoundResult? = null
    private var brand = androidx.compose.ui.graphics.Color.Unspecified

    private fun play(items: List<GameItem>, scale: Float) {
        val n = items.size
        val spec = RoundSpec.WordMatch(3, items, List(n) { it }, List(n) { (it + 1) % n }) // the first word's meaning is the last one
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale), LocalFrozenMotion provides true, LocalTalkBack provides false) {
                JustStudyTheme {
                    brand = JustStudyTheme.colors.brand
                    GamesContent(SessionState.Playing(REF, spec), SessionCounts(), false, { result = it }, {}, {}, {}, {}, {}, {}, {}, {}, openingAtStart = false)
                }
            }
        }
    }

    private fun piece(text: String) = compose.onNode(hasContentDescription("$text, ", substring = true) and hasClickAction())
    /** Where a piece is, also when part of it (or all) is out of the board. */
    private fun place(text: String): Rect = piece(text).fetchSemanticsNode().let { Rect(it.positionInRoot, androidx.compose.ui.geometry.Size(it.size.width.toFloat(), it.size.height.toFloat())) }
    private val board get() = compose.onNodeWithTag("game-area").fetchSemanticsNode().boundsInRoot
    private fun swipe(from: Offset, to: Offset) { compose.onRoot().performTouchInput { swipe(from, to, 300) }; compose.waitForIdle() }

    /** A finger on a piece, up or down, until [text] is whole on the board. */
    private fun reach(text: String) {
        repeat(12) {
            val p = place(text); val b = board
            if (p.top >= b.top - 1 && p.bottom <= b.bottom + 1) return
            val on = items.flatMap { listOf(it.korean, it.meaning) }.map(::place).first { it.center.y in b.top + b.height * 0.3f..b.top + b.height * 0.7f }.center
            swipe(on, on + Offset(0f, if (p.bottom > b.bottom) -b.height * 0.25f else b.height * 0.25f))
        }
        throw AssertionError("$text cannot be reached: ${place(text)} in $board")
    }

    private fun joined(item: GameItem) = compose.onAllNodes(hasContentDescription("${item.korean}, joined with ${item.meaning}")).fetchSemanticsNodes().isNotEmpty()

    /** The middle of the pair's line, half way between its two pieces, in the brand colour. */
    private fun lineFollows(item: GameItem) {
        val a = place(item.korean).let { Offset(it.right, it.center.y) }
        val b = place(item.meaning).let { Offset(it.left, it.center.y) }
        val mid = (a + b) / 2f
        val px = compose.onRoot().captureToImage().toPixelMap()
        assertTrue("the line's middle is on the board", mid.y in board.top..board.bottom)
        val near = (-3..3).any { dy -> px[mid.x.toInt(), mid.y.toInt() + dy].let { abs(it.red - brand.red) + abs(it.green - brand.green) + abs(it.blue - brand.blue) < 0.1f } }
        assertTrue("no line at $mid", near)
    }

    @Test
    fun aRoundThatDoesNotFitIsPlayedToTheEnd() {
        play(items, 1.3f)
        assertTrue("it does not fit", place(items[0].meaning).bottom > board.bottom)
        // A drag towards the other side joins (the second word and the first meaning, side by side).
        swipe(place(items[1].korean).center, place(items[1].meaning).center)
        assertTrue("joined by dragging", joined(items[1]))
        lineFollows(items[1])
        // Up with a finger on a piece: the last meaning is whole on the board, and nothing else was joined.
        reach(items[0].meaning)
        assertEquals(1, items.count(::joined))
        reach(items[1].meaning)
        val b = board
        swipe(b.center, b.center - Offset(0f, place(items[1].meaning).height * 0.5f)) // its piece half out of the board
        assertTrue(place(items[1].meaning).top < b.top)
        lineFollows(items[1])
        for (item in items - items[1]) {
            reach(item.korean); piece(item.korean).performTouchInput { click() }
            reach(item.meaning); piece(item.meaning).performTouchInput { click() }
            compose.waitForIdle()
        }
        compose.waitUntil(5_000) { result != null }
        assertEquals(Outcome.WON, result!!.outcome)
    }

    /** One that fits is as before: a drag in any direction joins, and nothing moves. */
    @Test
    fun aRoundThatFitsIsAsBefore() {
        val short = items.mapIndexed { i, w -> w.copy(meaning = "Meaning $i") }
        play(short, 1f)
        val first = place(short[0].korean)
        swipe(first.center, place(short[0].meaning).center) // the last one: mostly down
        assertTrue(joined(short[0]))
        assertEquals(first, place(short[0].korean))
        assertNull(result)
    }
}

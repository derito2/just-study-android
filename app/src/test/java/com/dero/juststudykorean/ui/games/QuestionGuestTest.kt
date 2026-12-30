package com.dero.juststudykorean.ui.games

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.korean.games.RoundSpec
import com.dero.juststudykorean.data.games.SessionState
import com.dero.juststudykorean.ui.games.GameFixtures.WORDS
import com.dero.juststudykorean.ui.games.GamesScreenshotTest.Companion.Games
import com.dero.juststudykorean.ui.games.minigames.Guest
import com.dero.juststudykorean.ui.games.minigames.GuestLot
import com.dero.juststudykorean.ui.games.minigames.GuestPair
import com.dero.juststudykorean.ui.games.minigames.Spot
import com.dero.juststudykorean.ui.games.minigames.guestLot
import com.dero.juststudykorean.ui.games.minigames.placeGuest
import com.dero.juststudykorean.ui.games.minigames.rememberGuests
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.random.Random

/** D0232-3: one character per question of "Let's see if you learned", in his place and without covering a word. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class QuestionGuestTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    @After fun ownLot() { guestLot = GuestLot() }

    @Test
    fun halfAndHalfAndNeverTheOneBefore() {
        val lot = GuestLot(Random(7))
        val drawn = List(4_000) { lot.next() }
        assertEquals(0.5, drawn.count { it.first.name.startsWith("Beom") } / 4_000.0, 0.03)
        assertEquals(Guest.entries.toSet(), drawn.map { it.first }.toSet())
        drawn.zipWithNext { a, b -> assertTrue("$a $b", setOf(a.first, a.second).intersect(setOf(b.first, b.second)).isEmpty()) }
        assertTrue("the spare goes in the other place", drawn.all { (it.first.spot == Spot.Above) != (it.second.spot == Spot.Above) })
    }

    // The card at 1 px per dp: 395 wide, the first option at 178, its four lines.
    private val words = listOf(Rect(99f, 44f, 296f, 70f), Rect(130f, 70f, 265f, 93f), Rect(125f, 103f, 270f, 123f), Rect(172f, 123f, 222f, 164f))
    private fun place(pair: GuestPair, above: Float = 200f, texts: List<Rect> = words) = placeGuest(pair, 395f, above, texts, 178f, 1f)

    @Test
    fun beomOnTopShrinksToTheRoomAndThenGivesHisPlace() {
        val pair = GuestPair(Guest.BeomSonrisa, Guest.DeungQue)
        val whole = place(pair)!!.second
        assertEquals(Rect(50f, 7f - 543 / 3.5f, 50f + 407 / 3.5f, 7f), whole)
        assertEquals(125f, place(pair, above = 125f)!!.second.height, 0.01f)
        assertEquals(110f, place(pair, above = 110f)!!.second.height, 0.01f)
        assertEquals(Guest.DeungQue, place(pair, above = 109f)!!.first)
    }

    @Test
    fun theInsideOneShrinksUntilHeTouchesNoWordAndThenBeomComesOutOnTop() {
        val pair = GuestPair(Guest.BeomCurioso, Guest.BeomPerdido)
        assertEquals(389 / 4.6f, place(pair)!!.second.height, 0.01f)
        fun long(left: Float) = words.dropLast(1) + Rect(left, 123f, 395f - left, 164f)
        val small = place(pair, texts = long(70f))!!
        assertEquals(Guest.BeomCurioso, small.first)
        assertTrue("${small.second}", small.second.height in 48f..70f && small.second.right <= 70f)
        assertEquals(20f, small.second.left, 0f)
        assertEquals(172f, small.second.bottom, 0.01f)
        assertEquals(Guest.BeomPerdido, place(pair, texts = long(30f))!!.first)
        assertNull("nobody fits", place(pair, above = 60f, texts = long(30f)))
    }

    @Test
    fun theSameOneAfterTurningThePhone() {
        val restoration = StateRestorationTester(compose)
        val seen = mutableListOf<GuestPair>()
        restoration.setContent { seen += rememberGuests(1) }
        compose.waitForIdle()
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertTrue("composed again", seen.size > 1)
        assertEquals(1, seen.toSet().size)
    }

    /** The whole screen after the last pair: with the room there really is over the card. */
    private fun played(name: String, seed: Int, dark: Boolean = false) {
        guestLot = GuestLot(Random(seed))
        val items = WORDS.take(6)
        val cards = items.indices.flatMap { listOf(it to false, it to true) }
        compose.setContent {
            CompositionLocalProvider(LocalFrozenMotion provides true, LocalTalkBack provides false) {
                JustStudyTheme(darkTheme = dark) { Games(SessionState.Playing(GamesScreenshotTest.REF, RoundSpec.MemoryFlip(1, items, cards, 3, 1000))) }
            }
        }
        cards.indices.forEach { compose.onNodeWithContentDescription("Card ${it + 1}, face down").performClick() }
        compose.mainClock.advanceTimeBy(600)
        compose.onNodeWithText("Let's see if you learned").assertExists()
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test fun playedWithBeomOnTop() = played("games_beom_played", seed = 1)
    @Test fun playedWithDeungDark() = played("games_beom_played_dark", seed = 3, dark = true)
}

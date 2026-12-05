package com.dero.juststudykorean.ui.games

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import org.junit.Assert.assertTrue
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.korean.games.GameBank
import com.dero.juststudykorean.korean.games.Outcome
import com.dero.juststudykorean.korean.games.RoundResult
import com.dero.juststudykorean.korean.games.RoundSpec
import com.dero.juststudykorean.ui.games.GameFixtures.apple
import com.dero.juststudykorean.ui.games.GameFixtures.cat
import com.dero.juststudykorean.ui.games.GameFixtures.library
import com.dero.juststudykorean.ui.games.GameFixtures.milk
import com.dero.juststudykorean.ui.games.minigames.GrammarFixerGame
import com.dero.juststudykorean.ui.games.minigames.WordPathGame
import com.dero.juststudykorean.ui.games.minigames.WordSortGame
import com.dero.juststudykorean.ui.games.stage.StageScope
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** FASE_8_PLAN task 8: Word Sort, Word Path and Grammar Fixer, each by taps and (where it drags) by dragging. Invented words. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class BoardGamesTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    private var result: RoundResult? = null
    private val sort = RoundSpec.WordSort(1, listOf("food", "animals"), listOf(apple to 0, cat to 1, milk to 0))
    private val grid = listOf("도", "서", "관", "가", "나", "다", "라", "마", "바")
    private val path = RoundSpec.WordPath(1, library, 3, grid, listOf(0, 1, 2))

    private fun show(bank: GameBank = GameBank(emptyList(), emptyList()), content: @Composable (onResult: (RoundResult) -> Unit) -> Unit) = compose.setContent {
        CompositionLocalProvider(LocalFrozenMotion provides true, LocalTalkBack provides false, LocalGameBank provides bank) { JustStudyTheme { content { result = it } } }
    }

    private fun finished(): RoundResult { compose.waitForIdle(); compose.mainClock.advanceTimeBy(2500); compose.waitUntil(5_000) { result != null }; return result!! }

    private fun bin(name: String) = compose.onNodeWithContentDescription("$name,", substring = true)

    /** The English under a Korean word gave the bin away: no tile shows its meaning until it is placed and the round is over. */
    @Test
    fun wordSortNeverShowsTheMeaningUnderATile() {
        show { WordSortGame(sort, false, it, StageScope()) }
        for (item in listOf(apple, cat, milk)) compose.onAllNodesWithText(item.meaning).assertCountEquals(0)
    }

    /** GA-17: no notice on a drop (a wrong word stays where you put it); the last one checks everything; one wrong loses. */
    @Test
    fun wordSortChecksEverythingAtTheEnd() {
        show { WordSortGame(sort, false, it, StageScope()) }
        compose.onNodeWithText("사과").performClick(); bin("animals").performClick() // wrong, and nothing says so yet
        bin("animals").assertContentDescriptionContains("1 of", substring = true)
        compose.onNodeWithText("고양이").performClick(); bin("animals").performClick()
        assertEquals(null, result)
        compose.onNodeWithText("우유").performClick(); bin("food").performClick()
        val r = finished()
        assertEquals(Outcome.LOST, r.outcome)
        assertEquals(1, r.mistakes)
        assertEquals(listOf(apple.key), r.failedKeys)
        assertEquals(listOf("사과 · animals" to "사과 · food"), r.errors)
        compose.onAllNodesWithText("food").assertCountEquals(1) // under the wrong word: its right bin (the bins' titles are upper case)
    }

    /** GA-17: until the last word is placed, a placed one can go to another bin. */
    @Test
    fun wordSortAPlacedWordCanMove() {
        show { WordSortGame(sort, false, it, StageScope()) }
        compose.onNodeWithText("사과").performClick(); bin("animals").performClick()
        compose.onNodeWithText("사과").performClick(); bin("food").performClick() // the placed word, to the other bin
        compose.onNodeWithText("고양이").performClick(); bin("animals").performClick()
        compose.onNodeWithText("우유").performClick(); bin("food").performClick()
        val r = finished()
        assertEquals(Outcome.WON, r.outcome)
        assertEquals(0, r.mistakes)
    }

    /** GA-04: dropped outside a bin, the tile flies back to the tray and nothing is placed. */
    @Test
    fun wordSortADropOutsideABinGoesBack() {
        show { WordSortGame(sort.copy(tiles = listOf(cat to 1)), false, it, StageScope()) }
        val home = compose.onNodeWithText("고양이").fetchSemanticsNode().boundsInRoot.center
        compose.onNodeWithText("고양이").performTouchInput { down(center); repeat(10) { moveBy(androidx.compose.ui.geometry.Offset(30f, 0f)) }; up() }
        compose.mainClock.advanceTimeBy(1500)
        compose.onNodeWithText("고양이").assertExists()
        assertEquals(null, result)
        assertEquals(home, compose.onNodeWithText("고양이").fetchSemanticsNode().boundsInRoot.center)
    }

    @Test
    fun wordSortByDragging() {
        show { WordSortGame(sort.copy(tiles = listOf(cat to 1)), false, it, StageScope()) }
        val to = bin("animals").fetchSemanticsNode().boundsInRoot.center
        val from = compose.onNodeWithText("고양이").fetchSemanticsNode().boundsInRoot
        compose.onNodeWithText("고양이").performTouchInput {
            down(center)
            val step = (to - (from.topLeft + center)) / 10f
            repeat(10) { moveBy(step) }
            up()
        }
        assertEquals(Outcome.WON, finished().outcome)
    }

    @Test
    fun wordPathByTapsAndTheLastCellAgain() {
        show { WordPathGame(path, false, it, StageScope()) }
        for (cell in listOf("도", "서", "관", "관")) compose.onNodeWithContentDescription("$cell, row", substring = true).performClick()
        val r = finished()
        assertEquals(Outcome.WON, r.outcome)
        assertEquals(0, r.mistakes)
    }

    @Test
    fun wordPathByDragging() {
        show { WordPathGame(path, false, it, StageScope()) }
        val a = compose.onNodeWithContentDescription("도, row", substring = true).fetchSemanticsNode().boundsInRoot
        val c = compose.onNodeWithContentDescription("관, row", substring = true).fetchSemanticsNode().boundsInRoot
        compose.onNodeWithContentDescription("도, row", substring = true).performTouchInput {
            down(center)
            val step = Offset((c.center.x - a.center.x) / 12f, 0f)
            repeat(12) { moveBy(step) }
            up()
        }
        assertEquals(Outcome.WON, finished().outcome)
    }

    @Test
    fun anotherWordOfYourNotesCostsNoTry() {
        val other = GameFixtures.word("가나", "Ganache")
        show(GameBank(listOf(library, other), emptyList())) { WordPathGame(path, false, it, StageScope()) }
        for (cell in listOf("가", "나", "나")) compose.onNodeWithContentDescription("$cell, row", substring = true).performClick()
        compose.onNodeWithText("Ganache", substring = true).assertExists()
        compose.onNodeWithContentDescription("3 tries left").assertExists()
    }

    @Test
    fun grammarFixerFoundOnTheSecondTryAndFixed() {
        val item = GameFixtures.sentence("저는 학교를 가요", "I go to school")
        val spec = RoundSpec.GrammarFixer(1, item, listOf("저는", "학교을", "가요"), ".", 1, "학교", "를", listOf("은", "를"), "After a vowel: 를. After a consonant: 을.")
        show { GrammarFixerGame(spec, false, it, StageScope()) }
        compose.onNodeWithText("저는").performClick() // one miss
        compose.onNodeWithText("학교을").performClick()
        compose.onNodeWithText("를").performClick()
        val r = finished()
        assertEquals(Outcome.WON, r.outcome)
        assertEquals(1, r.mistakes)
    }

    /** GA-43: 4 fixes, even long ones, all fit on the board (they wrap instead of running off the side). */
    @Test
    fun grammarFixerFourLongFixesFit() {
        val item = GameFixtures.sentence("저는 학교로서 가요", "I go as a school")
        val options = listOf("으로서", "로서", "이라고", "으로써")
        val spec = RoundSpec.GrammarFixer(2, item, listOf("저는", "학교으로서", "가요"), ".", 1, "학교", "로서", options, "After a vowel or ㄹ: 로서. After another consonant: 으로서.")
        show { GrammarFixerGame(spec, false, it, StageScope()) }
        compose.onNodeWithText("학교으로서").performClick()
        val width = compose.onRoot().fetchSemanticsNode().boundsInRoot.right
        for (o in options) {
            val b = compose.onAllNodesWithText(o).fetchSemanticsNodes().last().boundsInRoot // the fix tile (the sentence may hold the same text)
            assertTrue("$o fits", b.left >= 0f && b.right <= width)
        }
    }
}

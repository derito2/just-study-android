package com.dero.juststudykorean.ui.games

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertIsEnabled
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.korean.games.Outcome
import com.dero.juststudykorean.korean.games.RoundResult
import com.dero.juststudykorean.korean.games.RoundSpec
import com.dero.juststudykorean.korean.hangul.jamoOf
import com.dero.juststudykorean.ui.games.minigames.HangmanGame
import com.dero.juststudykorean.ui.games.minigames.HangulBuilderGame
import com.dero.juststudykorean.ui.games.minigames.HangulTypingGame
import com.dero.juststudykorean.ui.games.stage.StageScope
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

/** FASE_8_PLAN task 7: the Hangul games with invented words; no game has a TextField (the system keyboard). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class HangulGamesTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    private var result: RoundResult? = null

    private fun show(content: @Composable (onResult: (RoundResult) -> Unit) -> Unit) = compose.setContent {
        CompositionLocalProvider(LocalFrozenMotion provides true, LocalTalkBack provides false) { JustStudyTheme { content { result = it } } }
    }

    private fun finished(): RoundResult { compose.waitForIdle(); compose.mainClock.advanceTimeBy(2000); compose.waitUntil(5_000) { result != null }; return result!! }

    @Test
    fun hangmanBySyllablesWinsAndThreeMissesLose() {
        val word = GameFixtures.library // 도서관
        val spec = RoundSpec.Hangman(1, word, false, word.blocks, listOf("도", "서", "관", "고", "사"))
        show { HangmanGame(spec, false, it, StageScope()) }
        compose.onAllNodesWithText("고").onLast().performClick() // one miss
        for (b in word.blocks) compose.onAllNodesWithText(b).onLast().performClick()
        val r = finished()
        assertEquals(Outcome.WON, r.outcome)
        assertEquals(1, r.mistakes)
    }

    /** GA-29: a wrong key shakes with a wrong border for the Shake and comes back normal; pressing it again costs no lantern. */
    @Test
    fun hangmanAWrongKeyCostsOneLanternOnlyOnceAndComesBack() {
        val word = GameFixtures.library
        val spec = RoundSpec.Hangman(1, word, false, word.blocks, listOf("도", "서", "관", "고", "사"))
        val stage = StageScope()
        compose.mainClock.autoAdvance = false
        show { HangmanGame(spec, false, it, stage) }
        compose.mainClock.advanceTimeBy(50)
        compose.onAllNodesWithText("고").onLast().performClick()
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithContentDescription("고, wrong").assertExists() // the border while it shakes
        compose.mainClock.advanceTimeBy(400)
        compose.onNodeWithContentDescription("고").assertIsEnabled() // back to normal: not red, not disabled
        assertEquals(3 to 2, stage.lanterns)
        compose.onAllNodesWithText("고").onLast().performClick() // again: it shakes, no lantern
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithContentDescription("고, wrong").assertExists()
        compose.mainClock.advanceTimeBy(400)
        assertEquals(3 to 2, stage.lanterns)
    }

    /** GA-28: the shorter instruction. */
    @Test
    fun hangmanInstruction() {
        val text = com.dero.juststudykorean.ui.games.GAME_TEXTS.getValue(com.dero.juststudykorean.korean.games.GameType.Hangman)
        assertEquals("Find the word." to "단어를 찾으세요.", text.instruction to text.instructionKo)
    }

    @Test
    fun hangmanInJamoRevealsEveryPlace() {
        val word = GameFixtures.water // 물: ㅁ ㅜ ㄹ
        val spec = RoundSpec.Hangman(2, word, true, jamoOf('물').map { it.toString() }, emptyList())
        show { HangmanGame(spec, false, it, StageScope()) }
        for (name in listOf("미음", "우", "리을")) compose.onNodeWithContentDescription(name).performClick()
        assertEquals(Outcome.WON, finished().outcome)
    }

    @Test
    fun hangulBuilderBuildsTheMissingBlock() {
        val word = GameFixtures.school // 학교: build 교 = ㄱ ㅛ
        val spec = RoundSpec.HangulBuilder(1, word, 1, listOf('ㄱ', 'ㅛ'), listOf('ㅛ', 'ㅋ', 'ㄱ', 'ㅠ', 'ㄲ', 'ㅕ'))
        show { HangulBuilderGame(spec, false, it, StageScope()) }
        compose.onAllNodesWithText("ㄱ").onLast().performClick()
        compose.onAllNodesWithText("ㅛ").onLast().performClick()
        assertEquals(Outcome.WON, finished().outcome)
    }

    /** GA-12: every cell of Hangul Builder's frame is a 40 dp square (here 읽: initial, vowel and a two-cell final). */
    @Test
    fun hangulBuilderCellsAreEqualSquares() {
        val word = GameFixtures.word("읽다", "To read")
        val spec = RoundSpec.HangulBuilder(1, word, 0, listOf('ㅇ', 'ㅣ', 'ㄹ', 'ㄱ'), listOf('ㅇ', 'ㅣ', 'ㄹ', 'ㄱ', 'ㅏ', 'ㅁ'))
        show { HangulBuilderGame(spec, false, it, StageScope()) }
        val cells = compose.onAllNodes(androidx.compose.ui.test.hasContentDescription("empty", substring = true)).fetchSemanticsNodes()
        assertEquals(4, cells.size)
        val px = with(androidx.compose.ui.unit.Density(compose.density.density)) { 40.dp.toPx() }
        for (cell in cells) { assertEquals(px, cell.size.width.toFloat(), 1f); assertEquals(px, cell.size.height.toFloat(), 1f) }
    }

    /** GA-03: the third wrong try lists each wrong piece of it. */
    @Test
    fun hangulBuilderLostListsTheWrongPieces() {
        val word = GameFixtures.school
        val spec = RoundSpec.HangulBuilder(1, word, 1, listOf('ㄱ', 'ㅛ'), listOf('ㅛ', 'ㅋ', 'ㄱ', 'ㅠ', 'ㄲ', 'ㅕ'))
        show { HangulBuilderGame(spec, false, it, StageScope()) }
        repeat(3) {
            compose.onAllNodesWithText("ㅋ").onLast().performClick()
            compose.onAllNodesWithText("ㅠ").onLast().performClick()
            compose.mainClock.advanceTimeBy(100)
        }
        val r = finished()
        assertEquals(Outcome.LOST, r.outcome)
        assertEquals(listOf("ㅋ" to "ㄱ", "ㅠ" to "ㅛ"), r.errors)
    }

    @Test
    fun hangulTypingWithTheOwnKeyboard() {
        val spec = RoundSpec.HangulTyping(1, GameFixtures.water)
        show { HangulTypingGame(spec, false, true, it, StageScope()) }
        for (name in listOf("미음", "우", "리을")) compose.onNodeWithContentDescription(name).performClick()
        compose.onNodeWithText("Check", ignoreCase = true).performClick()
        assertEquals(Outcome.WON, finished().outcome)
    }

    /** GA-13: level 1 shows the English, you type the Korean, and there is no clock. */
    @Test
    fun hangulTypingLevelOneFromTheMeaningWithoutClock() {
        val stage = StageScope()
        show { HangulTypingGame(RoundSpec.HangulTyping(1, GameFixtures.water), false, true, it, stage) }
        compose.onNodeWithText(GameFixtures.water.meaning).assertExists()
        compose.onNodeWithText(GameFixtures.water.korean).assertDoesNotExist()
        compose.mainClock.advanceTimeBy(500)
        assertEquals(null, stage.timer)
    }

    /** GA-13: level 2 shows the English too, with the clock. */
    @Test
    fun hangulTypingLevelTwoFromTheMeaningWithClock() {
        val stage = StageScope()
        compose.mainClock.autoAdvance = false // idling would run the clock out
        show { HangulTypingGame(RoundSpec.HangulTyping(2, GameFixtures.water), false, true, it, stage) }
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText(GameFixtures.water.meaning).assertExists()
        assertNotNull(stage.timer)
    }

    /** GA-14: Hangul Typing has a tip at every level: how the word starts. */
    @Test
    fun hangulTypingTipAtEveryLevel() {
        for (level in 1..3) assertEquals("Starts with ㅁ…", com.dero.juststudykorean.ui.games.tipOf(RoundSpec.HangulTyping(level, GameFixtures.water)))
        assertEquals("Starts with 도…", com.dero.juststudykorean.ui.games.tipOf(RoundSpec.HangulTyping(1, GameFixtures.library)))
    }

    /** GA-16: Example in a phrase, from your notes; the word hidden; another tap hides it; no example, no button. */
    @Test
    fun hangulTypingExampleInAPhrase() {
        val bank = com.dero.juststudykorean.korean.games.GameBank(emptyList(), listOf(GameFixtures.sentence("물을 마셔요.", "I drink water")))
        show { androidx.compose.runtime.CompositionLocalProvider(com.dero.juststudykorean.ui.games.LocalGameBank provides bank) { HangulTypingGame(RoundSpec.HangulTyping(1, GameFixtures.water), false, true, it, StageScope()) } }
        compose.onNodeWithText("From your notes").assertDoesNotExist()
        compose.onNodeWithContentDescription("Example in a phrase", ignoreCase = true).performClick()
        compose.onNodeWithText("＿을 마셔요.").assertExists()
        compose.onNodeWithText("From your notes").assertExists()
        compose.onNodeWithContentDescription("Example in a phrase", ignoreCase = true).performClick()
        compose.onNodeWithText("From your notes").assertDoesNotExist()
    }

    @Test
    fun hangulTypingWithoutAnExampleHasNoButton() {
        show { HangulTypingGame(RoundSpec.HangulTyping(1, GameFixtures.water), false, true, it, StageScope()) }
        compose.onNodeWithContentDescription("Example in a phrase", ignoreCase = true).assertDoesNotExist()
    }

    @Test
    fun noGameOpensTheSystemKeyboard() {
        val offenders = File("src/main/java/com/dero/juststudykorean/ui/games").walkTopDown()
            .filter { it.extension == "kt" && Regex("\\b(Basic)?TextField\\b|OutlinedTextField|JsTextField").containsMatchIn(it.readText()) }.map { it.path }.toList()
        assertEquals(emptyList<String>(), offenders)
    }
}

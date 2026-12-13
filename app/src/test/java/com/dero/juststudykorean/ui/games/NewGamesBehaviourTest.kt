package com.dero.juststudykorean.ui.games

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.korean.games.CrossEntry
import com.dero.juststudykorean.korean.games.RoundSpec
import com.dero.juststudykorean.korean.games.wordleJamo
import com.dero.juststudykorean.ui.games.minigames.CrosswordGame
import com.dero.juststudykorean.ui.games.minigames.HangulWordleGame
import com.dero.juststudykorean.ui.games.stage.StageScope
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** PR 10, owner's changes: a full Wordle row takes no more jamo; Crossword's keys open on a word and close with Done. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class NewGamesBehaviourTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    private fun key(name: String) = compose.onAllNodesWithContentDescription(name).onLast().performClick()

    @Test
    fun aFullWordleRowTakesNoMoreJamo() {
        val spec = RoundSpec.HangulWordle(2, GameFixtures.school, wordleJamo("학교", 5)!!, 6, null)
        compose.setContent { CompositionLocalProvider(LocalFrozenMotion provides true) { JustStudyTheme { HangulWordleGame(spec, false, {}, StageScope()) } } }
        listOf("기역", "아", "기역", "니은", "아", "미음", "우").forEach(::key) // 각나 fills the 5 cells; ㅁ and ㅜ do nothing
        compose.onNodeWithText("CHECK", substring = true, ignoreCase = true).performClick()
        compose.waitForIdle()
        val marked = compose.onAllNodesWithContentDescription("in place", substring = true).fetchSemanticsNodes().size +
            compose.onAllNodesWithContentDescription("elsewhere", substring = true).fetchSemanticsNodes().size +
            compose.onAllNodesWithContentDescription("not in the word", substring = true).fetchSemanticsNodes().size
        assertTrue("각나 was checked as a guess of 5 jamo ($marked marked)", marked == 5)
    }

    private val cross2 = RoundSpec.Crossword(2, 2, 2, listOf(CrossEntry(GameFixtures.school, 0, 0, true, 1), CrossEntry(GameFixtures.word("교실", "Classroom"), 0, 1, false, 2)), emptySet())

    /** D0201-10b: no clue list and no Check or Done: one clue bar ("Clue 1 across: School") with ‹ › for the other words. */
    @Test
    fun crosswordShowsOneClueBar() {
        compose.setContent { CompositionLocalProvider(LocalFrozenMotion provides true) { JustStudyTheme { CrosswordGame(cross2, false, {}, StageScope()) } } }
        compose.onNodeWithContentDescription("Clue 1 across: School").assertExists()
        compose.onAllNodesWithText("2. Classroom").assertCountEquals(0)
        compose.onAllNodesWithText("DONE", ignoreCase = true).assertCountEquals(0)
        compose.onAllNodesWithText("CHECK", ignoreCase = true).assertCountEquals(0)
        compose.onAllNodesWithContentDescription("Next clue").onLast().performClick()
        compose.onNodeWithContentDescription("Clue 2 down: Classroom").assertExists()
        compose.onAllNodesWithContentDescription("Previous clue").onLast().performClick()
        compose.onNodeWithContentDescription("Clue 1 across: School").assertExists()
        compose.onAllNodesWithContentDescription("Delete").assertCountEquals(1) // the keys, always
    }

    /** D0201-10b: a full word moves the bar on by itself to the next word with an empty cell. */
    @Test
    fun crosswordMovesToTheNextWordWhenOneIsFull() {
        compose.setContent { CompositionLocalProvider(LocalFrozenMotion provides true) { JustStudyTheme { CrosswordGame(cross2, false, {}, StageScope()) } } }
        listOf("히읗", "아", "기역", "기역", "요", "시옷", "이").forEach(::key) // 학교, and 시 starts the next word's cell
        compose.onNodeWithContentDescription("Clue 2 down: Classroom").assertExists()
    }

    /** GA-32: a syllable goes into its cell as it is typed and the next one moves on; full grid, 1 s with no key: checked. */
    @Test
    fun crosswordWritesAsYouTypeAndChecksWhenFull() {
        var result: com.dero.juststudykorean.korean.games.RoundResult? = null
        compose.setContent { CompositionLocalProvider(LocalFrozenMotion provides true) { JustStudyTheme { CrosswordGame(cross2, false, { result = it }, StageScope()) } } }
        listOf("히읗", "아", "기역", "기역", "요").forEach(::key) // 학교 across
        listOf("시옷", "이", "리을").forEach(::key) // 실: the grid is full
        org.junit.Assert.assertEquals(null, result) // not before a second with no key
        compose.mainClock.advanceTimeBy(1_200)
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
        org.junit.Assert.assertEquals(com.dero.juststudykorean.korean.games.Outcome.WON, result?.outcome)
    }

    /** GA-32: a wrong word in a full grid loses and the ribbon lists it with its answer. */
    @Test
    fun crosswordAWrongWordLoses() {
        var result: com.dero.juststudykorean.korean.games.RoundResult? = null
        compose.setContent { CompositionLocalProvider(LocalFrozenMotion provides true) { JustStudyTheme { CrosswordGame(cross2, false, { result = it }, StageScope()) } } }
        listOf("히읗", "아", "기역", "기역", "요").forEach(::key)
        listOf("시옷", "아").forEach(::key) // 사, not 실
        compose.mainClock.advanceTimeBy(1_200)
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
        org.junit.Assert.assertEquals(com.dero.juststudykorean.korean.games.Outcome.LOST, result?.outcome)
        org.junit.Assert.assertEquals(listOf("교사" to "교실"), result?.errors)
    }

    /** D0201-1: the letters survive the activity being recreated (screen off, ColorOS): the grid is still full and is checked. */
    @Test
    fun crosswordLettersSurviveRecreation() {
        var result: com.dero.juststudykorean.korean.games.RoundResult? = null
        val restore = androidx.compose.ui.test.junit4.StateRestorationTester(compose)
        restore.setContent { CompositionLocalProvider(LocalFrozenMotion provides true) { JustStudyTheme { CrosswordGame(cross2, false, { result = it }, StageScope()) } } }
        listOf("히읗", "아", "기역", "기역", "요").forEach(::key)
        listOf("시옷", "아", "니은").forEach(::key) // 산: the grid is full
        restore.emulateSavedInstanceStateRestore()
        compose.mainClock.advanceTimeBy(1_200)
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
        org.junit.Assert.assertEquals(listOf("교산" to "교실"), result?.errors)
    }

    /** D0201-1: a checked Wordle guess survives the activity being recreated. */
    @Test
    fun wordleGuessesSurviveRecreation() {
        val spec = RoundSpec.HangulWordle(2, GameFixtures.school, wordleJamo("학교", 5)!!, 6, null)
        val restore = androidx.compose.ui.test.junit4.StateRestorationTester(compose)
        restore.setContent { CompositionLocalProvider(LocalFrozenMotion provides true) { JustStudyTheme { HangulWordleGame(spec, false, {}, StageScope()) } } }
        listOf("기역", "아", "기역", "니은", "아").forEach(::key)
        compose.onNodeWithText("CHECK", substring = true, ignoreCase = true).performClick()
        restore.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        val marked = listOf("in place", "elsewhere", "not in the word").sumOf { compose.onAllNodesWithContentDescription(it, substring = true).fetchSemanticsNodes().size }
        org.junit.Assert.assertEquals(5, marked)
    }

    /** Owner, PR 10, point 5: the tip hides behind the lightbulb ("Show tip") and stays once shown; no tip, no button. */
    @Test
    fun theTipShowsOnlyWhenAsked() {
        compose.setContent { CompositionLocalProvider(LocalFrozenMotion provides true) { JustStudyTheme { com.dero.juststudykorean.ui.games.pieces.Instruction("Find the word.", "단어를 찾으세요.", "School", tipKey = 1) } } }
        compose.onAllNodesWithContentDescription("Hint: School").assertCountEquals(0)
        compose.onAllNodesWithContentDescription("Show tip").onLast().performClick()
        compose.onAllNodesWithContentDescription("Hint: School").assertCountEquals(1)
        compose.onAllNodesWithContentDescription("Show tip").assertCountEquals(0)
    }

    @Test
    fun whichRoundsHaveATip() {
        val wordle = RoundSpec.HangulWordle(1, GameFixtures.school, wordleJamo("학교", 5)!!, 6, "학")
        org.junit.Assert.assertEquals("Starts with 학", tipOf(wordle))
        org.junit.Assert.assertNull(tipOf(wordle.copy(level = 2, firstSyllable = null))) // no tip at this level: no button
        org.junit.Assert.assertEquals("Library", tipOf(RoundSpec.Hangman(1, GameFixtures.library, false, listOf("도", "서", "관"), emptyList())))
    }

    /** Phone test, PR 10: at level 1 a 2-syllable word can have both its cells shown (one is another word's); no crash. */
    @Test
    fun aFirstWordWithEveryCellShownDoesNotCrash() {
        val spec = RoundSpec.Crossword(1, 2, 2, listOf(CrossEntry(GameFixtures.school, 0, 0, true, 1), CrossEntry(GameFixtures.word("교실", "Classroom"), 0, 1, false, 2)), setOf(0, 1))
        var result: com.dero.juststudykorean.korean.games.RoundResult? = null
        compose.setContent { CompositionLocalProvider(LocalFrozenMotion provides true) { JustStudyTheme { CrosswordGame(spec, false, { result = it }, StageScope()) } } }
        compose.onNodeWithContentDescription("Clue 2 down: Classroom").assertExists() // word 1 is all shown: solved from the start
        // The other word only lacks 실: writing it wins the round (the cursor never sits on a shown cell).
        listOf("시옷", "이", "리을").forEach(::key)
        compose.mainClock.advanceTimeBy(1_200) // GA-32: no Check, a second with no key
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
        org.junit.Assert.assertEquals(com.dero.juststudykorean.korean.games.Outcome.WON, result?.outcome)
    }
}

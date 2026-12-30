package com.dero.juststudykorean.ui.games

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.korean.games.Outcome
import com.dero.juststudykorean.korean.games.RoundResult
import com.dero.juststudykorean.korean.games.RoundSpec
import com.dero.juststudykorean.ui.games.GameFixtures.WORDS
import com.dero.juststudykorean.ui.games.minigames.MemoryFlipGame
import com.dero.juststudykorean.ui.games.minigames.SentenceBuilderGame
import com.dero.juststudykorean.ui.games.minigames.WordRecallGame
import com.dero.juststudykorean.ui.games.minigames.WordScrambleGame
import com.dero.juststudykorean.ui.games.stage.StageScope
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** FASE_8_PLAN task 6: one behaviour test per tile game, with invented content. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class TileGamesTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    private var result: RoundResult? = null

    private fun show(content: @Composable (onResult: (RoundResult) -> Unit) -> Unit) = compose.setContent {
        CompositionLocalProvider(LocalFrozenMotion provides true, LocalTalkBack provides false) { JustStudyTheme { content { result = it } } }
    }

    private fun finished(): RoundResult { compose.waitForIdle(); compose.mainClock.advanceTimeBy(2000); compose.waitUntil(5_000) { result != null }; return result!! }

    @Test
    fun memoryFlipPairsEveryCard() {
        val items = WORDS.take(6)
        val cards = items.indices.flatMap { listOf(it to false, it to true) }.reversed()
        val spec = RoundSpec.MemoryFlip(1, items, cards, 3, 1000)
        show { MemoryFlipGame(spec, false, it, StageScope()) }
        for (item in items.indices) {
            val a = cards.indexOf(item to false)
            val b = cards.indexOf(item to true)
            compose.onNodeWithContentDescription("Card ${a + 1}, face down").performClick()
            compose.onNodeWithContentDescription("Card ${b + 1}, face down").performClick()
            compose.mainClock.advanceTimeBy(100)
        }
        compose.onAllNodesWithText("EN").assertCountEquals(0) // GA-11: no language label on a face
        compose.onAllNodesWithText("한").assertCountEquals(0) // nor the old 한 on the backs (GA-10: the logo)
        // D0201-11: the last pair opens Beom's question; the right option wins.
        val q = com.dero.juststudykorean.korean.games.beomQuestions(spec, 1, kotlin.random.Random(spec.toString().hashCode())).single()
        answerBeom(items, q, q.item)
        val r = finished()
        assertEquals(Outcome.WON, r.outcome)
        assertEquals(0, r.mistakes)
        assertEquals(listOf(items[q.item].key), r.asked)
    }

    private fun answerBeom(items: List<com.dero.juststudykorean.korean.games.GameItem>, q: com.dero.juststudykorean.korean.games.BeomQuestion, pick: Int) {
        compose.waitForIdle(); compose.mainClock.advanceTimeBy(600)
        compose.onNodeWithText("Let's see if you learned").assertExists()
        compose.onNodeWithText(if (q.koreanAsks) items[pick].meaning else items[pick].korean).performClick()
        compose.mainClock.advanceTimeBy(700)
    }

    @Test
    fun memoryFlipBeomAsksTwiceFromStreakTenAndAWrongAnswerLoses() {
        val items = WORDS.take(6)
        val cards = items.indices.flatMap { listOf(it to false, it to true) }
        val spec = RoundSpec.MemoryFlip(1, items, cards, 3, 1000)
        show { CompositionLocalProvider(LocalStreak provides 10) { MemoryFlipGame(spec, false, it, StageScope()) } }
        for (i in cards.indices step 2) {
            compose.onNodeWithContentDescription("Card ${i + 1}, face down").performClick()
            compose.onNodeWithContentDescription("Card ${i + 2}, face down").performClick()
            compose.mainClock.advanceTimeBy(100)
        }
        val qs = com.dero.juststudykorean.korean.games.beomQuestions(spec, 2, kotlin.random.Random(spec.toString().hashCode()))
        assertEquals(2, qs.size)
        answerBeom(items, qs[0], qs[0].item)
        assertEquals(null, result) // a second question
        val wrong = qs[1].options.first { it != qs[1].item }
        answerBeom(items, qs[1], wrong)
        val r = finished()
        assertEquals(Outcome.LOST, r.outcome)
        assertEquals(items[qs[1].item].key, r.failedKeys.first())
    }

    /** D0219-7: failing the first of two questions ends the round there: its card stays, the second one is never shown. */
    @Test
    fun memoryFlipStaysOnTheFirstQuestionWhenItIsFailed() {
        val items = WORDS.take(6)
        val cards = items.indices.flatMap { listOf(it to false, it to true) }
        val spec = RoundSpec.MemoryFlip(1, items, cards, 3, 1000)
        show { CompositionLocalProvider(LocalStreak provides 10) { MemoryFlipGame(spec, false, it, StageScope()) } }
        for (i in cards.indices step 2) {
            compose.onNodeWithContentDescription("Card ${i + 1}, face down").performClick()
            compose.onNodeWithContentDescription("Card ${i + 2}, face down").performClick()
            compose.mainClock.advanceTimeBy(100)
        }
        val (first, second) = com.dero.juststudykorean.korean.games.beomQuestions(spec, 2, kotlin.random.Random(spec.toString().hashCode()))
        answerBeom(items, first, first.options.first { it != first.item })
        val r = finished()
        assertEquals(Outcome.LOST, r.outcome)
        assertEquals(listOf(items[first.item].key), r.asked)
        fun shown(q: com.dero.juststudykorean.korean.games.BeomQuestion) = q.options.all { o -> compose.onAllNodesWithText(if (q.koreanAsks) items[o].meaning else items[o].korean).fetchSemanticsNodes().isNotEmpty() }
        assertTrue("the failed question stays", shown(first))
        assertTrue("the second one is not shown", !shown(second))
    }

    @Test
    fun wordScramblePlacedInOrderWins() {
        val word = GameFixtures.library // 도 서 관
        val spec = RoundSpec.WordScramble(1, word, listOf("관", "도", "서"), null)
        show { WordScrambleGame(spec, false, it, StageScope()) }
        for (b in word.blocks) compose.onAllNodesWithText(b).onLast().performClick()
        assertEquals(Outcome.WON, finished().outcome)
    }

    @Test
    fun sentenceBuilderInTheOrderOfTheNotesWins() {
        val item = GameFixtures.sentence("저는 학교에 가요.", "I go to school")
        val spec = RoundSpec.SentenceBuilder(1, item, listOf("가요", "저는", "학교에"), listOf("저는", "학교에", "가요"), ".", emptyList())
        show { SentenceBuilderGame(spec, false, it, StageScope()) }
        compose.onNodeWithText("Check", ignoreCase = true).assertDoesNotExist() // GA-22: checked when the last slot fills
        compose.onNodeWithText(".").assertDoesNotExist() // and no full stop after the slots
        for (w in spec.answer) compose.onAllNodesWithText(w).onLast().performClick()
        assertEquals(Outcome.WON, finished().outcome)
    }

    @Test
    fun wordRecallTappedInOrderWins() {
        val sequence = listOf(GameFixtures.school, GameFixtures.water, GameFixtures.friend)
        val spec = RoundSpec.WordRecall(1, sequence, sequence.reversed())
        show { WordRecallGame(spec, false, it, StageScope()) }
        compose.mainClock.advanceTimeBy(3 * 700L + 3 * 900L + 500)
        for (w in sequence) compose.onAllNodesWithText(w.korean).onLast().performClick()
        val r = finished()
        assertEquals(Outcome.WON, r.outcome)
        assertEquals(0, r.mistakes)
    }
    /** GA-39: no order numbers while memorizing or on the backs while rebuilding (TalkBack still hears the position). */
    @Test
    fun wordRecallShowsNoNumbers() {
        val sequence = listOf(GameFixtures.school, GameFixtures.water, GameFixtures.friend)
        show { WordRecallGame(RoundSpec.WordRecall(1, sequence, sequence.reversed()), false, it, StageScope()) }
        compose.mainClock.advanceTimeBy(3 * 700L + 100) // memorizing
        for (n in 1..3) compose.onAllNodesWithText("$n", useUnmergedTree = true).assertCountEquals(0)
        compose.mainClock.advanceTimeBy(3 * 900L + 500) // rebuilding: the backs
        for (n in 1..3) compose.onAllNodesWithText("$n", useUnmergedTree = true).assertCountEquals(0)
        compose.onNodeWithContentDescription("Card 1, face down").assertExists()
    }

    /** GA-03: a lost round names every wrong piece, (yours, the answer). */
    @Test
    fun sentenceBuilderLostListsEveryWrongWord() {
        val item = GameFixtures.sentence("저는 학교에 가요.", "I go to school")
        val spec = RoundSpec.SentenceBuilder(1, item, listOf("가요", "저는", "학교에"), listOf("저는", "학교에", "가요"), ".", emptyList())
        show { SentenceBuilderGame(spec, false, it, StageScope()) }
        for (w in listOf("가요", "학교에", "저는")) compose.onAllNodesWithText(w).onLast().performClick()
        val r = finished()
        assertEquals(Outcome.LOST, r.outcome)
        assertEquals(listOf("가요" to "저는", "저는" to "가요"), r.errors)
    }

    @Test
    fun wordScrambleLostListsTheLastTrysWrongBlocks() {
        val word = GameFixtures.library // 도 서 관
        val spec = RoundSpec.WordScramble(1, word, listOf("관", "도", "서"), null)
        show { WordScrambleGame(spec, false, it, StageScope()) }
        repeat(3) { // 서 관 도 each time: every block in the wrong place
            for (b in listOf("서", "관", "도")) compose.onAllNodesWithText(b).onLast().performClick()
            compose.mainClock.advanceTimeBy(100)
        }
        val r = finished()
        assertEquals(Outcome.LOST, r.outcome)
        assertEquals(listOf("서" to "도", "관" to "서", "도" to "관"), r.errors)
    }

    @Test
    fun wordRecallListsEachWrongTap() {
        val sequence = listOf(GameFixtures.school, GameFixtures.water, GameFixtures.friend)
        val spec = RoundSpec.WordRecall(1, sequence, sequence.reversed())
        show { WordRecallGame(spec, false, it, StageScope()) }
        compose.mainClock.advanceTimeBy(3 * 700L + 3 * 900L + 500)
        compose.onAllNodesWithText(GameFixtures.friend.korean).onLast().performClick()
        compose.mainClock.advanceTimeBy(600)
        compose.onAllNodesWithText(GameFixtures.water.korean).onLast().performClick()
        compose.mainClock.advanceTimeBy(600)
        compose.onAllNodesWithText(GameFixtures.friend.korean).onLast().performClick()
        val r = finished()
        assertEquals(Outcome.LOST, r.outcome)
        assertEquals(listOf(GameFixtures.friend, GameFixtures.water, GameFixtures.friend).map { it.korean to GameFixtures.school.korean }, r.errors)
    }

    /** D0221-6: three chances, lit from the start; two mistakes still win, and the word missed is kept for review. */
    @Test
    fun wordRecallTwoMistakesStillWin() {
        val sequence = listOf(GameFixtures.school, GameFixtures.water, GameFixtures.friend)
        val stage = StageScope()
        show { WordRecallGame(RoundSpec.WordRecall(1, sequence, sequence.reversed()), false, it, stage) }
        compose.mainClock.advanceTimeBy(700)
        assertEquals(3 to 3, stage.lanterns)
        compose.mainClock.advanceTimeBy(2 * 700L + 3 * 900L + 500)
        repeat(2) {
            compose.onAllNodesWithText(GameFixtures.friend.korean).onLast().performClick()
            compose.mainClock.advanceTimeBy(600)
        }
        assertEquals(3 to 1, stage.lanterns)
        for (w in sequence) compose.onAllNodesWithText(w.korean).onLast().performClick()
        val r = finished()
        assertEquals(Outcome.WON, r.outcome)
        assertEquals(3 to 1, stage.lanterns) // a right tap lights nothing
        assertEquals(listOf(GameFixtures.school.key), r.failedKeys)
    }
    /** GA-08: the blocks dragged onto the slots; one dragged between slots swaps them. */
    @Test
    fun wordScrambleByDragging() {
        val word = GameFixtures.library // 도 서 관
        val spec = RoundSpec.WordScramble(1, word, listOf("관", "도", "서"), null)
        show { WordScrambleGame(spec, false, it, StageScope()) }
        fun slot(i: Int) = compose.onNodeWithContentDescription("Empty slot ${i + 1} of 3").fetchSemanticsNode().boundsInRoot.center
        dragTo("서", slot(0)) // wrong on purpose
        dragTo("도", slot(1))
        dragTo("서", compose.onAllNodesWithText("도")[0].fetchSemanticsNode().boundsInRoot.center) // swap: 도 서 _
        dragTo("관", slot(2))
        assertEquals(Outcome.WON, finished().outcome)
    }

    /** GA-22: the words dragged onto the slots, in any order of filling; checked when the last one fills. */
    @Test
    fun sentenceBuilderByDragging() {
        val item = GameFixtures.sentence("저는 학교에 가요.", "I go to school")
        val spec = RoundSpec.SentenceBuilder(1, item, listOf("가요", "저는", "학교에"), listOf("저는", "학교에", "가요"), ".", emptyList())
        show { SentenceBuilderGame(spec, false, it, StageScope()) }
        fun slot(i: Int) = compose.onNodeWithContentDescription("Empty slot ${i + 1} of 3").fetchSemanticsNode().boundsInRoot.center
        dragTo("가요", slot(2))
        dragTo("저는", slot(0))
        dragTo("학교에", slot(1))
        assertEquals(Outcome.WON, finished().outcome)
    }

    /** GA-02 (ficha 10): Word Recall's instruction in two lines, the Korean under the English. */
    @Test
    fun wordRecallInstructionInTwoLines() {
        val sequence = listOf(GameFixtures.school, GameFixtures.water, GameFixtures.friend)
        show { WordRecallGame(RoundSpec.WordRecall(1, sequence, sequence.reversed()), false, it, StageScope()) }
        compose.mainClock.advanceTimeBy(3 * 700L + 3 * 900L + 500)
        val en = compose.onNodeWithText("Tap them in the same order.").fetchSemanticsNode().boundsInRoot
        val ko = compose.onNodeWithText("같은 순서로 누르세요").fetchSemanticsNode().boundsInRoot
        assertTrue(ko.top >= en.bottom)
        assertEquals(en.center.x, ko.center.x, 1f)
    }

    /** GA-35: a word that did not come is a mistake (shake, wrong for 500 ms, then normal); the third mistake loses. */
    @Test
    fun wordRecallAnExtraWordIsAMistake() {
        val sequence = listOf(GameFixtures.school, GameFixtures.water, GameFixtures.friend)
        val extra = listOf(GameFixtures.cat, GameFixtures.book)
        val spec = RoundSpec.WordRecall(1, sequence, listOf(GameFixtures.cat, GameFixtures.friend, GameFixtures.school, GameFixtures.book, GameFixtures.water))
        show { WordRecallGame(spec, false, it, StageScope()) }
        compose.mainClock.advanceTimeBy(3 * 700L + 3 * 900L + 500)
        compose.mainClock.autoAdvance = false // to see the 500 ms
        compose.onAllNodesWithText(extra[0].korean).onLast().performClick()
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithContentDescription("${extra[0].korean}, wrong").assertExists()
        compose.mainClock.advanceTimeBy(600)
        compose.onNodeWithContentDescription(extra[0].korean).assertExists() // normal again
        compose.onAllNodesWithText(extra[1].korean).onLast().performClick() // the second mistake
        compose.mainClock.advanceTimeBy(700)
        compose.onAllNodesWithText(extra[0].korean).onLast().performClick() // the third
        compose.mainClock.autoAdvance = true
        val r = finished()
        assertEquals(Outcome.LOST, r.outcome)
        assertEquals(listOf(extra[0], extra[1], extra[0]).map { it.korean to sequence[0].korean }, r.errors)
    }

    private fun dragTo(text: String, to: androidx.compose.ui.geometry.Offset) {
        val node = compose.onAllNodesWithText(text)[0] // a placed block's slot comes before its spent tray tile
        val from = node.fetchSemanticsNode().boundsInRoot
        node.performTouchInput { down(center); val step = (to - (from.topLeft + center)) / 10f; repeat(10) { moveBy(step) }; up() }
        compose.waitForIdle()
    }
}

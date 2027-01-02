package com.dero.juststudykorean.ui.games

import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.geometry.Offset
import com.dero.juststudykorean.ui.games.minigames.GamesSpeech
import com.dero.juststudykorean.ui.games.minigames.LocalGamesSpeech
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.dero.juststudykorean.data.games.SessionState
import com.dero.juststudykorean.data.games.SessionSummary
import com.dero.juststudykorean.korean.games.BeomQuestion
import com.dero.juststudykorean.korean.games.CrossEntry
import com.dero.juststudykorean.korean.games.GameItem
import com.dero.juststudykorean.korean.games.Outcome
import com.dero.juststudykorean.korean.games.RoundResult
import com.dero.juststudykorean.korean.games.RoundSpec
import com.dero.juststudykorean.korean.games.SoundWord
import com.dero.juststudykorean.korean.games.wordleJamo
import com.dero.juststudykorean.ui.games.GamesScreenshotTest.Companion.Games
import com.dero.juststudykorean.ui.games.GamesScreenshotTest.Companion.REF
import com.dero.juststudykorean.ui.games.minigames.BeomQuestionCard
import com.dero.juststudykorean.ui.games.minigames.SameOrDifferent
import com.dero.juststudykorean.ui.games.minigames.SpeakItGame
import com.dero.juststudykorean.ui.games.pieces.Speaker
import com.dero.juststudykorean.ui.games.stage.StageScope
import com.dero.juststudykorean.ui.testing.FakeKoreanSpeech
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** D0241-2: no game cuts a meaning, at 100 % and at 130 %. Invented words with long meanings. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class MeaningsNeverCutTest(private val scale: Float) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun scales() = listOf(1f, 1.3f)

        private val WORDS = listOf(
            "전하다" to "To pass on, to hand something over to another person",
            "고민하다" to "To think (with concern), to be worried about something",
            "큰일나다" to "To become a big problem, to be in serious trouble",
            "조심스럽다" to "To be careful about something and pay close attention",
            "교통카드" to "Transportation card for the bus and the underground",
            "우산" to "Umbrella",
        ).map { (k, m) -> GameFixtures.word(k, m) }
        /** One word alone on screen: a meaning as long as the longest of real notes. */
        private val LONG = GameFixtures.word("고민하다", "To think (with concern), to be worried about something that has not happened yet, and to keep turning it over in your mind without finding an answer")
    }

    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    private fun show(content: @Composable () -> Unit) = compose.setContent {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale), LocalFrozenMotion provides true, LocalTalkBack provides false) {
            JustStudyTheme { content() }
        }
    }

    @Composable
    private fun Board(content: @Composable () -> Unit) = Box(Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp)) { content() }

    /** Every one of [meanings] is on screen whole: no "…", no line left out. */
    private fun whole(vararg meanings: String) {
        val nodes = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true).fetchSemanticsNodes()
        for (m in meanings) {
            val mine = nodes.filter { n -> n.config[SemanticsProperties.Text].any { m in it.text } }
            assertTrue("\"$m\" is not on screen", mine.isNotEmpty())
            for (n in mine) assertEquals("\"$m\" is cut", "", cut(n))
        }
    }

    private fun cut(n: SemanticsNode): String {
        val out = mutableListOf<TextLayoutResult>()
        n.config[SemanticsActions.GetTextLayoutResult].action!!(out)
        val r = out.single()
        return listOfNotNull(
            "height".takeIf { r.didOverflowHeight }, // width tells nothing: these texts wrap
            "ellipsis".takeIf { (0 until r.lineCount).any(r::isLineEllipsized) },
        ).joinToString()
    }

    private fun picture(name: String) = compose.onRoot().captureRoboImage("src/test/screenshots/games_long_$name${if (scale > 1f) "_130" else ""}.png")

    private val meanings = WORDS.map { it.meaning }.toTypedArray()
    private val match = RoundSpec.WordMatch(3, WORDS, listOf(2, 0, 4, 1, 5, 3), listOf(1, 3, 5, 0, 4, 2))

    @Test
    fun wordMatch() {
        show { Games(SessionState.Playing(REF, match)) }
        whole(*meanings)
        picture("match")
    }

    @Test
    fun theResultCard() {
        show { Games(SessionState.Feedback(REF, match, RoundResult(Outcome.LOST, 2, 900, match.targets, listOf(WORDS[0].key)))) }
        whole(*meanings)
        picture("result")
    }

    /** What the result card covers can be scrolled up over it. */
    @Test
    fun theBoardScrollsBehindTheResultCard() {
        show { Games(SessionState.Feedback(REF, match, RoundResult(Outcome.LOST, 2, 900, match.targets, listOf(WORDS[0].key)))) }
        fun last() = compose.onNode(hasContentDescription(WORDS[2].meaning, substring = true) and hasClickAction()).getUnclippedBoundsInRoot()
        val card = compose.onNodeWithText("Not quite!!", useUnmergedTree = true).getUnclippedBoundsInRoot().top
        assertTrue("behind the card at first", last().bottom > card)
        repeat(4) { compose.onRoot().performTouchInput { swipe(Offset(centerX, height * 0.55f), Offset(centerX, height * 0.25f), 200) } }
        assertTrue("above the card: ${last().bottom} $card", last().bottom <= card)
    }

    @Test
    fun theResultCardOfOneWord() {
        val spec = RoundSpec.Hangman(1, LONG, false, LONG.blocks, LONG.blocks)
        show { Games(SessionState.Feedback(REF, spec, RoundResult(Outcome.LOST, 3, 900, spec.targets, spec.targets))) }
        whole(LONG.meaning)
    }

    @Test
    fun theResultCardOfHangulTyping() {
        val spec = RoundSpec.HangulTyping(1, LONG)
        show { Games(SessionState.Feedback(REF, spec, RoundResult(Outcome.LOST, 1, 900, spec.targets, spec.targets, errors = listOf("고민하가" to "고민하다")))) }
        whole(LONG.meaning)
    }

    @Test
    fun theSummary() {
        show { Games(SessionState.Ended(SessionSummary(9, 4, 2, 300)), SessionCounts(rounds = 9, won = 4, failed = WORDS.take(5))) }
        whole(*WORDS.take(5).map { it.meaning }.toTypedArray())
        picture("summary")
    }

    @Test
    fun wordSort() {
        val bins = listOf("Verbs", "transportation", "Nouns")
        val spec = RoundSpec.WordSort(2, bins, WORDS.mapIndexed { i, w -> w to when (i) { 4 -> 1; 5 -> 2; else -> 0 } })
        show { Games(SessionState.Playing(REF, spec)) }
        for ((word, bin) in spec.tiles) { // one word goes to the wrong bin
            val to = if (word.korean == "우산") 1 else bin
            compose.onNode(hasContentDescription(word.korean) and hasClickAction()).performClick()
            compose.onNodeWithContentDescription("${bins[to]}, ", substring = true).performClick()
        }
        whole(*meanings, "TRANSPORTATION", "Nouns")
        picture("sort")
    }

    @Test
    fun memoryFlip() {
        val spec = RoundSpec.MemoryFlip(1, WORDS, WORDS.indices.flatMap { listOf(it to false, it to true) }, 4, 1200)
        show { Games(SessionState.Playing(REF, spec)) }
        whole(*meanings)
        for (card in listOf(1, 2, 4, 6)) compose.onNodeWithContentDescription("Card $card, face down").performClick() // a pair, and two meanings
        picture("memory")
    }

    @Test
    fun beomsQuestion() {
        show { Board { BeomQuestionCard(WORDS, BeomQuestion(1, true, listOf(0, 1, 2, 3)), 0, null, {}) } }
        whole(*WORDS.take(4).map { it.meaning }.toTypedArray())
    }

    @Test
    fun listenAndGuess() {
        show { Games(SessionState.Playing(REF, RoundSpec.ListenGuess(1, WORDS, WORDS.take(3), false))) }
        whole(*meanings)
    }

    @Test
    fun soundDetectiveSameOrDifferent() {
        val spec = RoundSpec.SoundDetective.SameOrDifferent(1, SoundWord(LONG.korean, LONG.meaning, null, true), SoundWord("풀", "Grass", null, true), "the first sound", 0.85f, 700)
        show { Board { Column { SameOrDifferent(spec, Speaker(null), true, false) { _, _ -> } } } }
        whole(LONG.meaning, "Grass")
    }

    @Test
    fun soundDetectiveCameTwice() {
        show { Games(SessionState.Playing(REF, RoundSpec.SoundDetective.CameTwice(1, WORDS.take(4), listOf(0, 1, 0, 2, 3), 0, 1f, 700))) }
        whole(*WORDS.take(4).map { it.meaning }.toTypedArray())
    }

    @Test
    fun crosswordClue() {
        val spec = RoundSpec.Crossword(2, 1, 4, listOf(CrossEntry(LONG, 0, 0, true, 1)), emptySet())
        show { Games(SessionState.Playing(REF, spec)) }
        whole(LONG.meaning)
    }

    @Test
    fun hangulWordle() {
        show { Games(SessionState.Playing(REF, RoundSpec.HangulWordle(2, GameFixtures.word("학교", LONG.meaning), wordleJamo("학교", 5)!!, 6, null))) }
        whole(LONG.meaning)
    }

    @Test
    fun speakIt() {
        show { CompositionLocalProvider(LocalGamesSpeech provides GamesSpeech(FakeKoreanSpeech())) { Board { SpeakItGame(RoundSpec.SpeakIt(1, LONG), false, {}, StageScope()) } } }
        whole(LONG.meaning)
    }

    /** Hangman's tip is the meaning: whole, and the instruction keeps its place beside it. */
    @Test
    fun theTip() {
        show { Games(SessionState.Playing(REF, RoundSpec.Hangman(1, LONG, false, LONG.blocks, LONG.blocks))) }
        compose.onNodeWithContentDescription("Show tip").performClick()
        whole(LONG.meaning, GAME_TEXTS.getValue(com.dero.juststudykorean.korean.games.GameType.Hangman).instruction)
        picture("tip")
    }
}

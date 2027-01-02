package com.dero.juststudykorean.ui.games

import org.junit.Assert.assertTrue
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasClickAction
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.Density
import com.dero.juststudykorean.data.games.SessionState
import com.dero.juststudykorean.korean.games.FACTORIES
import com.dero.juststudykorean.korean.games.GameBank
import com.dero.juststudykorean.korean.games.GameType
import com.dero.juststudykorean.korean.games.RoundContext
import com.dero.juststudykorean.korean.games.RoundSpec
import com.dero.juststudykorean.ui.games.GamesScreenshotTest.Companion.Games
import com.dero.juststudykorean.ui.games.GamesScreenshotTest.Companion.REF
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.random.Random

/** D0241-6: at 130 % and with long meanings, every game can be played whole: what does not fit scrolls. Invented words. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class ReachWhilePlayingTest(private val game: GameType) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun games() = GameType.entries.toList()

        private fun words(vararg w: String) = w.map { it.split("=").let { (k, m) -> GameFixtures.word(k, m) } }
        private val WORDS = words(
            "사과=Apple", "우유=Milk", "빵=Bread", "커피=Coffee", "주스=Juice", "과자=Snack", "빨강=Red", "파랑=Blue", "노랑=Yellow", "하양=White",
            "고양이=Cat", "강아지=Puppy", "토끼=Rabbit", "호랑이=Tiger", "엄마=Mom", "아빠=Dad", "동생=Younger sibling", "가다=To go", "먹다=To eat", "읽다=To read",
            "앉다=To sit", "자다=To sleep", "마시다=To drink", "크다=To be big", "작다=To be small", "좋다=To be good", "싸다=To be cheap", "학교=School", "책=Book",
            "물=Water", "집=House", "달=Moon", "교실=Classroom", "선생님=Teacher", "친구=Friend", "도서관=Library", "병원=Hospital", "화장실=Bathroom", "자동차=Car",
            "비행기=Airplane", "지하철역=Subway station", "손=Hand", "발=Foot", "꽃=Flower", "의자=Chair", "가방=Bag", "가수=Singer", "가구=Furniture", "수박=Watermelon",
            "박수=Applause", "수영=Swimming", "영어=English", "어머니=Mother", "머리=Head", "사자=Lion", "자리=Seat", "기차=Train", "차표=Ticket", "표지=Cover", "지도=Map", "도시=City", "시계=Clock",
        ).map { it.copy(meaning = "${it.meaning} (as your notes say it, with a few more words about when people use it)") }
        private val SENTENCES = listOf(
            "선생님이 교실에서 책을 읽어요." to "The teacher reads a book in the classroom", "우리 집은 학교 옆에 있어요." to "Our house is next to the school",
            "친구와 학교에 가요." to "I go to school with a friend", "엄마는 커피를 마셔요." to "Mom drinks coffee", "저는 학교로 가요." to "I go to school",
            "동생이 우유를 마셔요." to "My younger sibling drinks milk", "저는 아침마다 친구와 도서관에서 한국어 책을 읽어요." to "Every morning I read a Korean book with a friend in the library",
        ).map { (k, m) -> GameFixtures.sentence(k, "$m, and your notes add a few more words about when people say it") }
    }

    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    private fun scroller() = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange) and hasAnyDescendant(hasTestTag("game-content"))).fetchSemanticsNode().config
    private fun at() = scroller()[SemanticsProperties.VerticalScrollAxisRange].value()

    /** If something is out of the board, a finger going up scrolls it, wherever it starts: on a piece or beside it. */
    private fun everythingIsInReach(round: RoundSpec) {
        if (scroller()[SemanticsProperties.VerticalScrollAxisRange].maxValue() == 0f) return
        val area = compose.onNodeWithTag("game-area").fetchSemanticsNode().boundsInRoot
        for (fy in 1..8) for (fx in 0..6) {
            val from = Offset(area.left + area.width * (0.02f + fx * 0.16f), area.top + area.height * (fy / 9f))
            compose.onRoot().performTouchInput { swipe(from, from - Offset(0f, 120f), 150) }
            assertTrue("$game ${round.level}: stuck at column $fx, row $fy", at() > 0f)
            compose.runOnUiThread { scroller()[SemanticsActions.ScrollBy].action!!(0f, -at() - 50f) }
            compose.mainClock.advanceTimeBy(600)
        }
    }

    @Test
    fun nothingIsOutOfReach() {
        // The biggest round of each kind and level.
        val rounds = (1..3).flatMap { level ->
            (0 until 40).mapNotNull { FACTORIES.getValue(game).build(RoundContext(GameBank(WORDS, SENTENCES), level, Random(it))) }
                .groupBy { it::class }.values.map { same -> same.maxBy { it.toString().length } }
        }
        assertTrue("no round of $game", rounds.isNotEmpty())
        var round by mutableStateOf(rounds[0])
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f), LocalFrozenMotion provides true, LocalTalkBack provides false) {
                JustStudyTheme { Games(SessionState.Playing(REF, round)) }
            }
        }
        for (r in rounds) {
            round = r
            compose.mainClock.advanceTimeBy(500)
            everythingIsInReach(r)
            if (r is RoundSpec.WordSort) { // the worst moment: every word but one in the same bin
                for ((word, _) in r.tiles.dropLast(1)) {
                    compose.onNode(hasContentDescription(word.korean) and hasClickAction()).performClick()
                    compose.onNodeWithContentDescription("${r.bins[0]}, ", substring = true).performClick()
                }
                everythingIsInReach(r)
            }
        }
    }
}

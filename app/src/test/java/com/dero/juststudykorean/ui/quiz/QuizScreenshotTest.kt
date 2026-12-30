package com.dero.juststudykorean.ui.quiz

import com.dero.juststudykorean.ui.testing.WithBar
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.unit.dp
import com.dero.juststudykorean.ui.components.QuizHistoryCard
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.db.QuestionsEntity
import com.dero.juststudykorean.data.prefs.QuizForm
import com.dero.juststudykorean.data.quiz.Grade
import com.dero.juststudykorean.data.quiz.QuizRun
import com.dero.juststudykorean.data.quiz.ResultRow
import com.dero.juststudykorean.ui.components.HistoryLine
import com.dero.juststudykorean.ui.components.JsBottomBar
import com.dero.juststudykorean.ui.components.MistakeLine
import com.dero.juststudykorean.ui.navigation.TopLevel
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Quiz with fixed fake data, at 411 dp. Compare with design/png/quiz-*.png. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class QuizScreenshotTest {
    private val mistakes = listOf(
        MistakeLine("Unit 3 · At school.pdf", "Nov 6, 9:40 PM · Multiple choice · wrong 2×"),
        MistakeLine("Lesson 5 · Verbs.pdf", "Nov 5, 7:12 PM · Write in Korean"),
        MistakeLine("Grammar week 14.pdf", "Nov 4, 8:03 PM · Grammar selection"),
    )
    private val history = listOf(
        HistoryLine("run-3", 4, 5, "Unit 3 · At school", "Today, 8:10 PM"),
        HistoryLine("run-2", 2, 5, "All documents", "Yesterday, 9:32 PM"),
        HistoryLine("run-1", 5, 5, "Lesson 5 · Verbs", "Nov 6, 7:45 PM"),
    )

    private fun q(id: Long, type: String, prompt: String, answer: String, options: List<String>? = null) = QuestionsEntity(
        id, type, prompt, options?.joinToString(",", "[", "]") { "\"$it\"" }, answer, null, 1, null, "[\"1:4:0\"]", null, "rules", 0,
    )

    private val questions = listOf(
        q(1, "ko_to_en", "근처", "near, nearby"),
        q(2, "en_to_ko", "library", "도서관", listOf("도서관", "학교", "시장", "근처")),
        q(3, "vocab_recognition", "근처", "near, nearby", listOf("near, nearby", "library", "school", "market")),
        q(4, "write_ko", "library", "도서관"),
        q(5, "en_to_ko", "school", "학교", listOf("학교", "도서관", "시장", "근처")),
    )
    private val run = QuizRun(9, questions)
    private val docs = questions.associate { it.id to "Unit 3 · At school.pdf" }
    private fun answered(vararg pairs: Pair<Long, String>) = pairs.associate { (id, given) ->
        val qq = questions.first { it.id == id }
        id to Answered(given, Grade(given == qq.correctAnswer, qq.correctAnswer, null))
    }

    private fun snap(name: String, fontScale: Float = 1f, bar: Boolean = true, dark: Boolean = false, content: @Composable () -> Unit) =
        captureRoboImage("src/test/screenshots/$name.png") {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                JustStudyTheme(darkTheme = dark) {
                    Column(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f)) { content() }
                        if (bar) JsBottomBar(current = TopLevel.Quiz, onSelect = {})
                    }
                }
            }
        }

    @Composable
    private fun Home(open: Boolean = false) = QuizHomeContent(QuizForm(), emptyList(), mistakes, history, remember { SnackbarHostState() }, {}, {}, {}, {}, {}, {}, openAtStart = open)

    // design/ajustes.md AJ-40: the Quiz Guide at the top and scrolled to Difficulty, light and dark (without the bar in the picture).
    @Composable
    private fun Guide(atDifficulty: Boolean) = QuizGuideScreen({}, androidx.compose.foundation.lazy.rememberLazyListState(if (atDifficulty) QUIZ_GUIDE.size + 1 else 0))

    @Test
    fun guideTop() = snap("quiz_guide", bar = false) { Guide(false) }

    @Test
    fun guideTopDark() = snap("quiz_guide_dark", bar = false, dark = true) { Guide(false) }

    @Test
    fun guideDifficulty() = snap("quiz_guide_difficulty", bar = false) { Guide(true) }

    @Test
    fun guideDifficultyDark() = snap("quiz_guide_difficulty_dark", bar = false, dark = true) { Guide(true) }

    @Test
    fun homeTop() = snap("quiz_home") { Home() }

    @Test
    @Config(qualifiers = "w411dp-h2300dp-420dpi")
    fun homeFull() = snap("quiz_home_full") { Home(open = true) }

    @Test
    @Config(qualifiers = "w411dp-h2300dp-420dpi")
    fun homeFullDark() = snap("quiz_home_full_dark", dark = true) { Home(open = true) } // D021-12: the round stepper in dark

    @Test
    fun homeAt130Percent() = snap("quiz_home_130", fontScale = 1.3f) { Home() }

    @Test
    fun questionChoice() = snap("quiz_question", bar = false) {
        QuestionContent(QuestionUi(loading = false, run = run, index = 2, answers = answered(1L to "near, nearby", 2L to "도서관"), documents = docs), {}, {}, {}, {})
    }

    @Test
    fun questionWrongTyped() = snap("quiz_wrong", bar = false) {
        QuestionContent(QuestionUi(loading = false, run = run, index = 3, answers = answered(1L to "near, nearby", 2L to "도서관", 3L to "school", 4L to "도서간"), documents = docs), {}, {}, {}, {})
    }

    @Test
    fun leaveDialog() = snap("quiz_leave", bar = false) {
        QuestionContent(QuestionUi(loading = false, run = run, index = 2, answers = answered(1L to "near, nearby", 2L to "도서관"), documents = docs), {}, {}, {}, {}, leaveAtStart = true)
    }

    private val answersGiven = listOf(
        ResultRow(questions[0], "near, nearby", true), ResultRow(questions[1], "도서관", true),
        ResultRow(q(6, "fill_blank", "-아서/어서: 바쁘___ 못 가요", "바빠서"), "바쁘고", false),
        ResultRow(questions[3], "도서간", false), ResultRow(questions[4], "학교", true),
    )

    @Test
    fun results() = snap("quiz_results", bar = false) { ResultsContent(answersGiven, {}, {}) }

    @Test
    fun resultsDark() = snap("quiz_results_dark", bar = false, dark = true) { ResultsContent(answersGiven, {}, {}) }

    @Test
    fun resultsAt130Percent() = snap("quiz_results_130", fontScale = 1.3f, bar = false) { ResultsContent(answersGiven, {}, {}) }

    /** D0231-1: the two you missed, again; the second time only one was right. */
    @Composable
    private fun Practice(allRight: Boolean = true) = ResultsContent(
        answersGiven, {}, {}, practiced = listOf(answersGiven[2].copy(given = "바빠서", correct = true), answersGiven[3].let { if (allRight) it.copy(given = "도서관", correct = true) else it }),
        mark = 3 to 5, stillMissed = setOf(6, 4),
    )

    @Test
    fun practice() = snap("quiz_practice", bar = false) { Practice() }

    @Test
    fun practiceDark() = snap("quiz_practice_dark", bar = false, dark = true) { Practice() }

    @Test
    fun practiceAt130Percent() = snap("quiz_practice_130", fontScale = 1.3f, bar = false) { Practice(allRight = false) }

    /** D0231-2: a narrow phone with the largest text: the title gets to Beom, so he isn't there. */
    @Test
    @Config(qualifiers = "w340dp-h905dp-420dpi")
    fun practiceAt200Percent() = snap("quiz_practice_200", fontScale = 2f, bar = false) { Practice() }

    /** D0231-3: a quiz left half way, with CONTINUE. */
    @Test
    fun historyWithOneHalfWay() {
        val lines = listOf(HistoryLine("run-3", 2, 5, "Unit 3 · At school", "Today, 8:10 PM", leftEarly = true, left = 3)) + history.drop(1)
        for (dark in listOf(false, true)) snap("quiz_history_left${if (dark) "_dark" else ""}", bar = false, dark = dark) {
            Box(Modifier.background(MaterialTheme.colorScheme.background).padding(horizontal = 16.dp, vertical = 34.dp)) { QuizHistoryCard(lines, {}, {}) }
        }
    }

    /** design/quiz.md A.2 with Gemini Nano Available: Short answer and Difficulty can be used. */
    @Test
    fun homeWithNano() = snap("quiz_home_ai") { QuizHomeContent(QuizForm(), emptyList(), mistakes, history, remember { SnackbarHostState() }, {}, {}, {}, {}, {}, {}, ai = true, openAtStart = true) }

    /** A.2: a typed answer the meaning judge accepted, and a wrong one with the model's explanation (AiMark). */
    @Test
    fun questionWithNano() = snap("quiz_question_ai", bar = false) {
        val ai = q(-1, "short_answer", "What does 근처 mean?", "near, nearby")
        val mixed = QuizRun(9, listOf(ai) + questions)
        QuestionContent(
            QuestionUi(
                loading = false, run = mixed, index = 0, documents = docs,
                answers = mapOf(-1L to Answered("close by", Grade(true, "near, nearby", null, aiAccepted = true))),
            ), {}, {}, {}, {},
        )
    }

    /** A.3: the counter already counts the model's questions; "Writing 2 more with AI…" while they come. */
    @Test
    fun writingWithAi() = snap("quiz_writing_ai", bar = false) {
        QuestionContent(QuestionUi(loading = false, run = run, index = 0, documents = docs, pendingAi = 2), {}, {}, {}, {})
    }

    @Test
    fun wrongWithExplanation() = snap("quiz_wrong_ai", bar = false) {
        QuestionContent(
            QuestionUi(
                loading = false, run = run, index = 3, documents = docs,
                answers = answered(1L to "near, nearby", 2L to "도서관", 3L to "school") + (4L to Answered(
                    "도서간", Grade(false, "도서관", null), explanation = "You wrote 도서간, but the word in your notes is 도서관: the last syllable is 관.", aiExplanation = true,
                )),
            ), {}, {}, {}, {},
        )
    }

    @Test
    fun guideWithTheBar() {
        for (dark in listOf(false, true)) snap("bar_quiz_guide${if (dark) "_dark" else ""}", bar = false, dark = dark) { WithBar { Guide(false) } }
    }
}

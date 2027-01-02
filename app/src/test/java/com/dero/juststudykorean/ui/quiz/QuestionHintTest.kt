package com.dero.juststudykorean.ui.quiz

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.db.QuestionsEntity
import com.dero.juststudykorean.data.quiz.QuizRun
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** D0241-3: the line under the question says what you pick, a word or a sentence. Invented. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class QuestionHintTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    private fun ask(answer: String) = compose.setContent {
        val q = QuestionsEntity(1, "en_to_ko", "Which one?", "[\"$answer\",\"비\"]", answer, null, 1, null, null, null, "rules", 0)
        JustStudyTheme { QuestionContent(QuestionUi(loading = false, run = QuizRun(9, listOf(q))), {}, {}, {}, {}) }
    }

    @Test
    fun aSentence() {
        ask("비가 오면 우산을 써요.")
        compose.onNodeWithText("Pick the Korean sentence.").assertExists()
    }

    @Test
    fun aWord() {
        ask("우산")
        compose.onNodeWithText("Pick the Korean word.").assertExists()
    }
}

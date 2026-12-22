package com.dero.juststudykorean.ui.mistakes

import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.korean.mistakes.Mistake
import com.dero.juststudykorean.korean.mistakes.Pattern
import com.dero.juststudykorean.korean.mistakes.PatternKind
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Beta round B-15: every button of a pattern has its Korean under it, as Practice this (연습하기). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class MistakesKoreanTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    @Test
    fun quizMeAndMakeADeckSayItInKorean() {
        val p = Pattern(PatternKind.WrongWord, PatternKind.WrongWord.label, listOf(Mistake("Quiz", "학교", "학생", null, null, 0)), 1, 0)
        compose.setContent { JustStudyTheme { MistakesContent(MistakesUi(loading = false, patterns = listOf(p)), {}, {}, {}) } }
        compose.onAllNodesWithContentDescription("Quiz me").assertCountEquals(1)
        compose.onAllNodesWithContentDescription("Make a deck").assertCountEquals(1)
    }

    /** Beta round 2, B-17: "30 wrong letters" means nothing between English answers; only Korean ones count letters. */
    @Test
    fun anEnglishAnswerHasNoWrongLettersLine() {
        val p = Pattern(PatternKind.Meaning, PatternKind.Meaning.label, listOf(Mistake("Quiz", "Shoe", "no idea", null, null, 0)), 1, 0)
        compose.setContent { JustStudyTheme { MistakesContent(MistakesUi(loading = false, patterns = listOf(p)), {}, {}, {}) } }
        compose.onAllNodesWithText("wrong letter", substring = true).assertCountEquals(0)
        compose.onAllNodesWithText("Expected: Shoe").assertCountEquals(1)
    }
}

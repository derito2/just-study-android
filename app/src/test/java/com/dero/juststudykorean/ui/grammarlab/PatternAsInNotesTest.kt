package com.dero.juststudykorean.ui.grammarlab

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.grammar.LabPoint
import com.dero.juststudykorean.korean.grammar.Drill
import com.dero.juststudykorean.korean.grammar.Ending
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Beta round B-12/B-13: the pattern as your notes write it, and no question as its meaning in the picker. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class PatternAsInNotesTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    // Invented notes: the order -어서/아서 (the app's own label is -아서/어서) and a meaning that is a question.
    private val so = LabPoint("어서아서", "-어서/아서", "so, because", Ending.SoBecause, emptyList())
    private val reason = LabPoint("거든요", "-거든요", "Which ending gives a reason the listener doesn't know?", Ending.Reason, emptyList())
    private val ui = GrammarLabUi(loading = false, points = listOf(so, reason), level = 1, drills = listOf(Drill.Produce("어서아서", "먹다", Ending.SoBecause, setOf("먹어서"))))

    private fun show(state: GrammarLabUi) = compose.setContent {
        CompositionLocalProvider(LocalFrozenMotion provides true) { JustStudyTheme { GrammarLabContent(state, systemKeyboard = false, aiReady = false, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}) } }
    }

    @Test
    fun theExerciseSaysThePatternOfYourNotes() {
        show(ui)
        compose.onAllNodesWithText("-어서/아서").assertCountEquals(1)
        compose.onAllNodesWithText("-아서/어서").assertCountEquals(0)
    }

    @Test
    fun theSummarySaysThePatternOfYourNotes() {
        show(ui.copy(index = 1, answers = listOf(ui.drills[0] to true)))
        compose.onAllNodesWithText("-어서/아서").assertCountEquals(1)
        compose.onAllNodesWithText("-아서/어서").assertCountEquals(0)
    }

    @Test
    fun aMeaningThatIsAQuestionIsLeftOut() {
        show(ui)
        compose.onNodeWithText("All grammar").performClick()
        compose.onAllNodesWithText("-어서/아서 · so, because").assertCountEquals(1)
        compose.onAllNodesWithText("-거든요").assertCountEquals(1)
        compose.onAllNodesWithText("Which ending", substring = true).assertCountEquals(0)
    }

    /** Beta round 2, B-12: the notes' questions rarely end in "?"; one that starts like a question is left out too. */
    @Test
    fun aMeaningThatStartsLikeAQuestionIsLeftOut() {
        fun label(meaning: String) = pickerLabel(LabPoint("k", "-구나", meaning, Ending.Realize, emptyList()))
        listOf("What is the ending when you realize a fact.", "which ending", "HOW do you say it", "When to use it", "Why it is used", "Who says it",
            "Where it goes", "Is it polite", "are they the same", "Does it need a stem", "Do you know it").forEach { assertEquals(it, "-구나", label(it)) }
        // A meaning is kept: "Whatever" or "Island" only start with those letters.
        assertEquals("-구나 · Whatever you realize", label("Whatever you realize"))
        assertEquals("-구나 · Island of facts", label("Island of facts"))
    }
}

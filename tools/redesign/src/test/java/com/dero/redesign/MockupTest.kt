package com.dero.redesign

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Phase 19A: renders the redesign mockups at the app's screenshot qualifiers (the repo's, not the phone's).
 *     ./gradlew -p tools/redesign recordRoborazziDebug   → build/outputs/roborazzi/<name>_{light,dark}.png
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class MockupTest {
    private fun shot(name: String, dark: Boolean, content: @Composable () -> Unit) =
        captureRoboImage("build/outputs/roborazzi/${name}_${if (dark) "dark" else "light"}.png") { RedesignTheme(dark) { content() } }

    private fun both(name: String, content: @Composable () -> Unit) { shot(name, false, content); shot(name, true, content) }

    @Test fun designSystem() = both("design_system") { DesignSystemSheet() }
    @Test fun proposals() { both("proposal_green") { GreenProposal() }; both("proposal_warm") { WarmProposal() }; both("proposal_type") { TypeProposal() } }
    @Test fun dashboard() = both("dashboard") { DashboardScreen() }
    @Test fun library() = both("library") { LibraryScreen() }
    @Test fun decks() = both("flashcards_decks") { DecksScreen() }
    @Test fun front() = both("flashcards_front") { FlashFrontScreen() }
    @Test fun back() = both("flashcards_back") { FlashBackScreen() }
    @Test fun quizHome() = both("quiz_home") { QuizHomeScreen() }
    @Test fun question() = both("quiz_question") { QuestionScreen() }
    @Test fun correct() = both("quiz_correct") { QuestionCorrectScreen() }
    @Test fun wrong() = both("quiz_wrong") { QuestionWrongScreen() }
    @Test fun results() = both("quiz_results") { QuizResultsScreen() }
    @Test fun grammar() = both("grammar") { GrammarScreen() }
    @Test fun teacher() = both("teacher") { TeacherScreen() }
    @Test fun games() = both("games_board") { GamesBoardScreen() }
    @Test fun settings() = both("settings") { SettingsScreen() }

    /** Where the motion goes: the same screens with numbered markers (list in docs/poc/10-visual.md). */
    @Test fun animationMarks() {
        shot("marks_quiz_correct", false) { QuestionCorrectScreen(marks = true) }
        shot("marks_quiz_wrong", false) { QuestionWrongScreen(marks = true) }
        shot("marks_quiz_results", false) { QuizResultsScreen(marks = true) }
        shot("marks_flashcards", false) { FlashFrontScreen(marks = true) }
        shot("marks_dashboard", false) { Box { DashboardScreen(marks = true); AnimMark(4, Alignment.BottomStart, 40.dp, (-62).dp) } }
        shot("marks_library", false) { LibraryScreen(marks = true) }
        shot("marks_teacher", false) { TeacherScreen(marks = true) }
    }

    /** AA (4.5:1) for every text pair the mockups use, in both themes (as the app's ContrastTest). */
    @Test fun textPairsMeetAa() {
        for (p in listOf(LightPalette, DarkPalette)) {
            val pairs = listOf(
                "ink/background" to (p.ink to p.background), "ink/surface" to (p.ink to p.surface), "muted/surface" to (p.muted to p.surface),
                "muted/background" to (p.muted to p.background), "ink/raised" to (p.ink to p.raised), "brandText/surface" to (p.brandText to p.surface),
                "brandText/tint" to (p.brandText to p.tint), "correctInk/correctFill" to (p.correctInk to p.correctFill),
                "wrongInk/wrongFill" to (p.wrongInk to p.wrongFill), "warnInk/warnFill" to (p.warnInk to p.warnFill),
                "correctInk/surface" to (p.correctInk to p.surface), "wrongInk/surface" to (p.wrongInk to p.surface),
            )
            pairs.forEach { (n, c) -> assertTrue("${if (p.dark) "dark" else "light"} $n ${contrast(c.first, c.second)}", contrast(c.first, c.second) >= 4.5) }
        }
        listOf(Fixed.Action, Fixed.Brand, Accent.Jade, Accent.FlagRed, Fixed.NavActive).forEach { assertTrue("white on $it", contrast(Color.White, it) >= 4.5) }
        assertTrue("ink on gold", contrast(Color(0xFF1B2333), Accent.Gold) >= 4.5)
    }
}

package com.dero.juststudykorean.ui.grammar

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.grammar.GrammarPointUi
import com.dero.juststudykorean.data.grammar.GrammarSource
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** D0202-8…10: no Meaning section, the two buttons always (no Nano), and either one shows the AI (Claude) message. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w411dp-h1500dp-420dpi")
class GrammarClaudeTest {
    @get:Rule(order = 0)
    val activity = object : org.junit.rules.ExternalResource() { // as TeacherBehaviourTest: no ui-test-manifest in this app
        override fun before() {
            val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
            val name = android.content.ComponentName(context.packageName, androidx.activity.ComponentActivity::class.java.name)
            org.robolectric.Shadows.shadowOf(context.packageManager).apply {
                addActivityIfNotPresent(name)
                addIntentFilterForActivity(name, android.content.IntentFilter(android.content.Intent.ACTION_MAIN).apply { addCategory(android.content.Intent.CATEGORY_LAUNCHER) })
            }
        }
    }

    @get:Rule(order = 1)
    val rule = createComposeRule()

    private val point = GrammarPointUi(1, "ending", "endings", "-아서/어서", "because, so (reason)", listOf("V/A + 아서/어서"), emptyList(), emptyList(), emptyList(), GrammarSource(1, "Unit 3.pdf", 4))

    private fun show() = rule.setContent {
        var ui by remember { mutableStateOf(GrammarUi(points = listOf(point), open = 1)) }
        JustStudyTheme(darkTheme = false) { GrammarContent(ui, {}, {}, {}, {}, {}, {}, {}, onClaude = { ui = ui.copy(claude = ui.claude + it) }) }
    }

    @Test
    fun bothButtonsShowWithoutNanoAndAiExplainShowsTheMessage() {
        show()
        rule.onNodeWithText("PRACTICE SENTENCE").assertIsDisplayed()
        rule.onNodeWithText("Meaning").assertDoesNotExist()
        rule.onNodeWithText("EXPLAIN IT SIMPLER").assertDoesNotExist()
        rule.onNodeWithText("AI (Claude) hasn't written this point yet.").assertDoesNotExist()
        rule.onNodeWithText("AI EXPLAIN").performClick()
        rule.onNodeWithText("AI (Claude) hasn't written this point yet.").assertIsDisplayed()
        rule.onNodeWithContentDescriptionAiClaude()
    }

    @Test
    fun practiceSentenceShowsTheSameMessage() {
        show()
        rule.onNodeWithText("PRACTICE SENTENCE").performClick()
        rule.onNodeWithText("AI (Claude) hasn't written this point yet.").assertIsDisplayed()
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onNodeWithContentDescriptionAiClaude() =
        onNode(androidx.compose.ui.test.hasContentDescription("AI (Claude)")).assertIsDisplayed()
}

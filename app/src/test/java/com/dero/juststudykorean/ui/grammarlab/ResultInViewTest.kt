package com.dero.juststudykorean.ui.grammarlab

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.grammar.LabPoint
import com.dero.juststudykorean.korean.grammar.Drill
import com.dero.juststudykorean.korean.grammar.Ending
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Beta round (2026-11-29): after Check, the result's last part (Explain more, the AI's text) was left under Next. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w411dp-h560dp-420dpi")
class ResultInViewTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    @Test
    fun theWholeResultIsAboveNext() {
        val point = LabPoint("거든요", "-거든(요)", "because", Ending.SoBecause, emptyList())
        val choose = Drill.Choose("거든요", "고치다", Ending.SoBecause, listOf("고치거든요", "고치으거든요", "고치어거든요"), "고치거든요")
        val ui = GrammarLabUi(loading = false, points = listOf(point), level = 1, drills = listOf(choose),
            result = LabResult("고치으거든요", false, "고치다 + -거든요 → 고치거든요.", ai = "The ending attaches to the stem directly."))
        compose.setContent {
            CompositionLocalProvider(LocalFrozenMotion provides true) {
                JustStudyTheme { GrammarLabContent(ui, systemKeyboard = false, aiReady = true, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}) }
            }
        }
        compose.waitForIdle()
        val ai = compose.onNodeWithText("The ending attaches to the stem directly.").fetchSemanticsNode()
        val next = compose.onNodeWithContentDescription("Next", ignoreCase = true).fetchSemanticsNode().boundsInRoot
        // boundsInRoot is clipped by the scroll: fully shown when it keeps the text's whole height.
        assertTrue("shown ${ai.boundsInRoot}, size ${ai.size}", ai.boundsInRoot.height == ai.size.height.toFloat() && ai.boundsInRoot.bottom <= next.top)
    }
}

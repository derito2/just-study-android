package com.dero.juststudykorean.ui.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.grammar.LabPoint
import com.dero.juststudykorean.korean.compareAnswer
import com.dero.juststudykorean.korean.grammar.Drill
import com.dero.juststudykorean.korean.grammar.Ending
import com.dero.juststudykorean.korean.listening.LabSentence
import com.dero.juststudykorean.ui.components.speech.SpeakingUi
import com.dero.juststudykorean.ui.grammarlab.GrammarLabContent
import com.dero.juststudykorean.ui.grammarlab.GrammarLabUi
import com.dero.juststudykorean.ui.grammarlab.LabResult
import com.dero.juststudykorean.ui.listening.DictationResult
import com.dero.juststudykorean.ui.listening.ListeningContent
import com.dero.juststudykorean.ui.listening.ListeningUi
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Beta round (2026-11-29): with a ResultBanner, the verdict is said once ("Not quite" twice, or "Not quite" then "Almost"). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class VerdictOnceTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    private fun show(content: @androidx.compose.runtime.Composable () -> Unit) = compose.setContent {
        CompositionLocalProvider(LocalFrozenMotion provides true) { JustStudyTheme { content() } }
    }

    @Test
    fun grammarLab() {
        val point = LabPoint("아서어서", "-아서/어서", "because, so", Ending.SoBecause, emptyList())
        val produce = Drill.Produce("아서어서", "먹다", Ending.SoBecause, setOf("먹어서"))
        val ui = GrammarLabUi(loading = false, points = listOf(point), level = 2, drills = listOf(produce), typed = "먹아서", result = LabResult("먹아서", false, "rule"))
        show { GrammarLabContent(ui, systemKeyboard = false, aiReady = false, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}) }
        compose.onAllNodesWithText("Not quite").assertCountEquals(1)
        compose.onAllNodesWithText("Almost").assertCountEquals(0)
    }

    @Test
    fun listeningLab() {
        val ui = ListeningUi(loading = false, items = listOf(LabSentence("s:1", "학교에 가요.", "I go to school.")), typed = "아난",
            result = DictationResult("아난", false, compareAnswer("아난", "학교에 가요.", korean = true)))
        show { ListeningContent(ui, SpeakingUi(), systemKeyboard = false, voiceReady = true, permissionNeeded = true) }
        compose.onAllNodesWithText("Not quite").assertCountEquals(1)
    }
}

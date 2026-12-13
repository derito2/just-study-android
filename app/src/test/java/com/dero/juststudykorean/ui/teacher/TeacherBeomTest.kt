package com.dero.juststudykorean.ui.teacher

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.korean.Chunk
import com.dero.juststudykorean.korean.ai.AI_MODEL
import com.dero.juststudykorean.korean.teacher.Hit
import com.dero.juststudykorean.korean.teacher.Source
import com.dero.juststudykorean.korean.teacher.TeacherAnswer
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.rules.ExternalResource
import org.robolectric.Shadows.shadowOf
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import androidx.activity.ComponentActivity
import androidx.test.core.app.ApplicationProvider
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Phase 19D (D19-11): Beom on the last answer never covers text, and its mood follows Teacher. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class TeacherBeomTest {
    @get:Rule(order = 0)
    val activity = object : ExternalResource() {
        override fun before() {
            val context = ApplicationProvider.getApplicationContext<android.app.Application>()
            val name = ComponentName(context.packageName, ComponentActivity::class.java.name)
            shadowOf(context.packageManager).apply {
                addActivityIfNotPresent(name)
                addIntentFilterForActivity(name, IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
            }
        }
    }

    @get:Rule(order = 1)
    val compose = createComposeRule()

    private val chunk = Chunk(6, "Example.pdf", 1, 1, "Vocabulary", "Vocabulary", "vocabulary", "mixed", "1. 근처 = Nearby")
    private val sources = listOf(Source(1, Hit(chunk.chromaId, chunk.text, 0.0, chunk), true))
    private val one = TeacherAnswer("answered", "근처 means nearby [1].", sources, "entry.v1", "none (your entry)")
    private val long = one.copy(answer = List(8) { "근처 is a noun: put 에 after it for where something is, and 에서 for where something happens." }.joinToString("\n"))
    private val ai = TeacherAnswer("answered", "근처 is used for places that are close by.", emptyList(), "teacher.ai.v1", AI_MODEL)

    private fun texts(): List<Pair<String, Rect>> {
        val out = mutableListOf<Pair<String, Rect>>()
        fun walk(n: SemanticsNode) {
            n.config.getOrNull(SemanticsProperties.Text)?.let { t -> out += t.joinToString() to n.boundsInRoot }
            n.config.getOrNull(SemanticsProperties.EditableText)?.let { t -> out += t.text to n.boundsInRoot }
            n.children.forEach(::walk)
        }
        walk(compose.onRoot(useUnmergedTree = true).fetchSemanticsNode())
        return out
    }

    private fun check(case: String, ui: TeacherUi, input: String = "", keyboard: Boolean = false) {
        var mood: BeomMood? = null
        compose.setContent {
            JustStudyTheme(darkTheme = true) {
                TeacherContent(
                    ui, TextFieldValue(input), {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, {}, keyboard = keyboard,
                    beom = { m, modifier -> mood = m; Box(modifier.size((BEOM_DP * 400 / 520).dp, BEOM_DP.dp).background(Color.Red)) },
                )
            }
        }
        compose.waitForIdle()
        val beom = compose.onNodeWithTag("beom", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("$case: Beom is drawn", beom.width > 0f && beom.height > 0f)
        for ((text, box) in texts()) assertTrue("$case: Beom covers \"$text\"", !box.overlaps(beom))
        assertEquals("$case: mood", if (input.isNotBlank()) BeomMood.Listen else BeomMood.Rest, mood)
    }

    @Test fun oneLine() = check("one line", TeacherUi(exchanges = listOf(Exchange(0, "What does 근처 mean?", notes = one))))

    @Test fun longAnswerAndLongQuestion() = check(
        "long", TeacherUi(exchanges = listOf(Exchange(0, "What does 근처 mean, and when do I use it instead of 옆 or 가까이 in a sentence?", notes = long))),
    )

    @Test fun aiNotFromYourNotes() = check("GNano", TeacherUi(exchanges = listOf(Exchange(0, "When do I use 근처?", notes = ai))))

    @Test fun keyboardOpenWhileTyping() = check(
        "keyboard", TeacherUi(exchanges = listOf(Exchange(0, "What does 근처 mean?", notes = one), Exchange(1, "And 근처에서?", notes = one))),
        input = "And 근처에서?", keyboard = true,
    )

    @Test fun thinkingReplacesTheLineAndTalkBackStillHearsIt() {
        compose.setContent {
            JustStudyTheme(darkTheme = true) {
                TeacherContent(
                    TeacherUi(exchanges = listOf(Exchange(0, "What does 근처 mean?")), thinkingSeconds = 2), TextFieldValue(), {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, {},
                    beom = { _, modifier -> Box(modifier.size((BEOM_DP * 400 / 520).dp, BEOM_DP.dp)) },
                )
            }
        }
        compose.onNodeWithTag("beom", useUnmergedTree = true).assertExists()
        assertTrue(texts().none { it.first.startsWith("Thinking") }) // no line on screen…
        compose.onNode(androidx.compose.ui.test.hasContentDescription("Thinking… 2 s")).assertExists() // …but it is still read
    }

    @Test fun withoutRiveTeacherIsAsBefore() {
        compose.setContent {
            JustStudyTheme { TeacherContent(TeacherUi(exchanges = listOf(Exchange(0, "What does 근처 mean?"))), TextFieldValue(), {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, {}) }
        }
        compose.onNodeWithTag("beom", useUnmergedTree = true).assertDoesNotExist()
        assertTrue(texts().any { it.first == "Thinking… 0 s" })
    }

    @Test fun moods() {
        assertEquals(BeomMood.Think, beomMood(pending = true, typing = true, justAnswered = true))
        assertEquals(BeomMood.Listen, beomMood(pending = false, typing = true, justAnswered = true))
        assertEquals(BeomMood.Answer, beomMood(pending = false, typing = false, justAnswered = true))
        assertEquals(BeomMood.Rest, beomMood(pending = false, typing = false, justAnswered = false))
    }
}

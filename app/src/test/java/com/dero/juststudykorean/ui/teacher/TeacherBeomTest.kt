package com.dero.juststudykorean.ui.teacher

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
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

/** D0220: Beom behind the last bubble never covers text, and what he does follows the answer while it is written. */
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

    private var mood: BeomMood? = null
    private val slot: @Composable (Exchange, BeomMood, Modifier) -> Unit = { _, m, modifier -> mood = m; Box(modifier.requiredSize(BEOM_W.dp, BEOM_H.dp).background(Color.Red)) }

    @Composable
    private fun Teacher(ui: TeacherUi, input: String = "", keyboard: Boolean = false) = JustStudyTheme(darkTheme = true) {
        TeacherContent(ui, TextFieldValue(input), {}, {}, {}, {}, {}, { _, _ -> }, {}, {}, keyboard = keyboard, beom = slot)
    }

    private fun check(case: String, ui: TeacherUi, input: String = "", keyboard: Boolean = false) {
        compose.setContent { Teacher(ui, input, keyboard) }
        compose.waitForIdle()
        beomCoversNothing(case)
        assertEquals("$case: mood", BeomMood.Rest, mood)
    }

    private fun beomCoversNothing(case: String) {
        val beom = compose.onNodeWithTag("beom", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("$case: Beom is drawn", beom.width > 0f && beom.height > 0f)
        for ((text, box) in texts()) assertTrue("$case: Beom covers \"$text\"", !box.overlaps(beom))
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

    @Test fun questionOfThreeLines() = check(
        "three lines", TeacherUi(exchanges = listOf(Exchange(0, "What does 근처 mean, and when do I use it instead of 옆 or 가까이 in a sentence about the place where I live or work?", notes = one))),
    )

    // ---- the answer that writes itself

    private var ui by mutableStateOf(TeacherUi())
    private val answered = one.copy(answer = "근처 means nearby. ".repeat(4).trim()) // 75 letters: 3.4 s

    /** The question is on its way: the clock is stopped and Beom has just started to think. */
    private fun ask(id: Long = 0, still: Boolean = false) {
        if (id == 0L) {
            compose.mainClock.autoAdvance = false
            compose.setContent { CompositionLocalProvider(LocalFrozenMotion provides still) { Teacher(ui) } }
        }
        ui = TeacherUi(ui.exchanges + Exchange(id, "What does 근처 mean?"), thinkingSeconds = 2)
        run(100)
    }

    private fun answer(notes: TeacherAnswer = answered) { ui = TeacherUi(ui.exchanges.dropLast(1) + ui.exchanges.last().copy(notes = notes)); run(50) }
    private fun run(ms: Long) { Snapshot.sendApplyNotifications(); compose.mainClock.advanceTimeBy(ms) } // the clock is stopped: a change is not seen by itself
    private fun sources() = texts().any { it.first == "Sources from your notes" }
    private fun height() = compose.onNodeWithTag("bubble").fetchSemanticsNode().size.height

    @Test fun theAnswerIsWrittenAndBeomFollowsIt() {
        ask()
        assertEquals(BeomMood.Think, mood)
        compose.onNodeWithContentDescription("Thinking… 2 s").assertExists() // the three dots, for TalkBack
        answer()
        assertEquals("he has not finished peeking out", BeomMood.Think, mood)
        run(1_200)
        assertEquals(BeomMood.Answer, mood)
        assertTrue("TalkBack has all the text from the start, once", texts().count { it.first == answered.answer } == 1)
        beomCoversNothing("writing")
        val early = height()
        run(2_800)
        assertTrue("the bubble grows with the text", height() > early)
        assertEquals(BeomMood.Answer, mood)
        assertTrue("the sources wait", !sources())
        run(900)
        assertEquals(BeomMood.Rest, mood)
        assertTrue(sources())
    }

    @Test fun aLongAnswerIsWrittenInNineSeconds() {
        ask(); answer(long.copy(answer = long.answer.repeat(3)))
        run(9_800); assertEquals(BeomMood.Answer, mood)
        run(900); assertEquals(BeomMood.Rest, mood)
    }

    @Test fun aTapFinishesIt() {
        ask(); answer(); run(1_800)
        assertEquals(BeomMood.Answer, mood)
        compose.onNodeWithTag("bubble").performTouchInput { click(Offset(60f, 60f)) }
        run(50)
        assertEquals(BeomMood.Rest, mood)
        assertTrue(sources())
    }

    @Test fun anotherQuestionFinishesTheOneBefore() {
        ask(); answer(); run(1_800)
        ask(id = 1)
        assertTrue("the first one is whole", sources())
        assertEquals("Beom thinks the new one", BeomMood.Think, mood)
        compose.onAllNodesWithTag("beom", useUnmergedTree = true).assertCountEquals(1)
        compose.onNodeWithContentDescription("Thinking… 2 s").assertExists()
    }

    @Test fun aFailedAnswerShowsTheErrorAndBeomStaysLooking() {
        ask(); ui = TeacherUi(listOf(ui.exchanges.single().copy(failed = true))); run(1_300)
        assertEquals(BeomMood.Rest, mood)
        assertTrue(texts().any { it.first == "Teacher couldn't answer that." })
        beomCoversNothing("error")
    }

    @Test fun removeAnimationsShowsItWholeAtOnce() {
        ask(still = true); assertEquals(BeomMood.Think, mood)
        answer()
        assertEquals(BeomMood.Rest, mood)
        assertTrue(sources())
    }

    @Test fun turningThePhoneShowsItWhole() {
        val restore = StateRestorationTester(compose)
        compose.mainClock.autoAdvance = false
        restore.setContent { Teacher(ui) }
        ui = TeacherUi(listOf(Exchange(0, "What does 근처 mean?"))); run(100)
        answer(); run(1_800)
        assertEquals(BeomMood.Answer, mood)
        compose.mainClock.autoAdvance = true
        restore.emulateSavedInstanceStateRestore()
        assertEquals(BeomMood.Rest, mood)
        assertTrue(sources())
    }

    /** The phone turned: there is no room for the question, Beom and the bubble, so the list stops at the bubble. */
    private fun turned(last: Exchange, sees: () -> Rect) {
        compose.setContent { Box(Modifier.requiredSize(411.dp, 330.dp)) { Teacher(TeacherUi(listOf(Exchange(0, "And 옆?", notes = one), last))) } }
        compose.waitForIdle()
        val list = compose.onNodeWithTag("conversation").fetchSemanticsNode().boundsInRoot
        assertTrue("$list ${sees()}", sees().height > 0f && sees().overlaps(list) && sees().top >= list.top)
    }

    @Test fun turnedTheAnswerIsInSight() = turned(Exchange(1, "What does 근처 mean?", notes = one)) { texts().last { it.first == one.answer }.second }

    @Test fun speedAndWholeLetters() {
        assertEquals(1_200, writingMs(5)); assertEquals(2_000, writingMs(44)); assertEquals(9_000, writingMs(2_000))
        assertEquals(listOf(1, 2, 4, 5), letterEnds("한글😀a").toList())
        assertEquals("a syllable written with its parts is one letter", listOf(3), letterEnds("\u1112\u1161\u11ab").toList())
    }

    @Test fun sevenFacesAndNeverTheSameTwice() {
        var before = 0
        val seen = List(500) { nextFace(before).also { now -> assertTrue(now != before); before = now } }
        assertEquals((1..7).toSet(), seen.toSet())
    }

    @Test fun withoutRiveTheBubbleIsAlone() {
        compose.setContent {
            CompositionLocalProvider(LocalFrozenMotion provides true) {
                JustStudyTheme { TeacherContent(TeacherUi(exchanges = listOf(Exchange(0, "What does 근처 mean?"))), TextFieldValue(), {}, {}, {}, {}, {}, { _, _ -> }, {}, {}) }
            }
        }
        compose.onNodeWithTag("beom", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithContentDescription("Thinking… 0 s").assertExists()
    }
}

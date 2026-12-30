package com.dero.juststudykorean.ui.teacher

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.input.TextFieldValue
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.coach.CoachEngine
import com.dero.juststudykorean.data.documents.DocumentFiles
import com.dero.juststudykorean.data.documents.DocumentIndexer
import com.dero.juststudykorean.data.teacher.TeacherService
import com.dero.juststudykorean.ui.testing.GoldenApp
import com.dero.juststudykorean.ui.testing.idleUntil
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Teacher's risks 3 and 5 (docs/FASE_5_PLAN.md) and the route of a clear question, on the golden fixture. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class TeacherBehaviourTest {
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

    private val app = GoldenApp().also { a ->
        // As the app after an import: the notes index (notes_fts) is rebuilt from extracted/.
        runBlocking { DocumentIndexer(a.db, a.clock, a.progress, a.notes, DocumentFiles(a.context)).rebuildIndex() }
    }
    private val vm = TeacherViewModel(
        TeacherService(app.db), CoachEngine(app.db, app.clock, app.progress, app.flashcards, app.notes), app.quiz, app.flashcards,
    )

    @After
    fun close() = app.close()

    private fun answered() = vm.state.value.exchanges.isNotEmpty() && !vm.state.value.busy

    @Test
    fun sendDisabledUnderTwoChars() {
        assertTrue(!canSend("") && !canSend(" a ") && canSend("ab"))
        var text by mutableStateOf("a")
        compose.setContent { JustStudyTheme(darkTheme = false) { TeacherContent(TeacherUi(), TextFieldValue(text), {}, {}, {}, {}, {}, { _, _ -> }, {}, {}) } }
        compose.onNodeWithContentDescription("Send").assertIsNotEnabled()
        text = "ab"
        compose.onNodeWithContentDescription("Send").assertIsEnabled()
        vm.send("a")
        assertTrue(vm.state.value.exchanges.isEmpty())
    }

    @Test
    fun noDocumentsLineUnderTheComposer() { // design/ajustes.md AJ-35
        compose.setContent { JustStudyTheme(darkTheme = false) { TeacherContent(TeacherUi(), TextFieldValue(), {}, {}, {}, {}, {}, { _, _ -> }, {}, {}) } }
        compose.onNodeWithText("Answers come from all your documents.").assertDoesNotExist()
    }

    @Test
    fun maxLengthCut() {
        assertEquals(500, cut("가".repeat(2000)).length)
        vm.send("What does 근처 mean? " + "x".repeat(2000))
        idleUntil { answered() }
        assertEquals(500, vm.state.value.exchanges.single().question.length)
        assertTrue(vm.state.value.exchanges.single().notes != null) // a long question is answered, nothing hangs
    }

    @Test
    fun conversationSurvivesTabSwitch() {
        vm.send("What does 근처 mean?")
        idleUntil { answered() }
        var tab by mutableIntStateOf(0)
        compose.setContent {
            val ui by vm.state.collectAsState()
            JustStudyTheme(darkTheme = false) {
                if (tab == 0) TeacherContent(ui, TextFieldValue(), {}, {}, {}, {}, {}, { _, _ -> }, {}, {}) else Text("Dashboard")
            }
        }
        compose.onAllNodesWithText("What does 근처 mean?").assertCountEquals(2) // your bubble and the card's header
        tab = 1
        compose.waitForIdle()
        compose.onNodeWithText("Dashboard").assertExists()
        tab = 0
        compose.waitForIdle()
        compose.onAllNodesWithText("What does 근처 mean?").assertCountEquals(2)
        val answer = vm.state.value.exchanges.single().notes!!.answer
        assertTrue(answer, "근처 = Nearby" in answer)
    }

    @Test
    fun clearQuestionsGoToTheirPlace() {
        assertEquals(TeacherMode.Coach, route("I have 20 minutes"))
        // D0202-6: no modes. The three templates go to your notes, the coach's questions to the coach, an unclear one to your notes.
        TEMPLATES.forEach { (_, _, t) -> assertEquals(t, TeacherMode.Notes, route(t.replace("___", "근처"))) }
        assertEquals(TeacherMode.Notes, route("How do you say store in Korean?"))
        assertEquals(TeacherMode.Coach, route("What should I study?"))
        assertEquals(TeacherMode.Coach, route("Quiz on my mistakes"))
        assertEquals(TeacherMode.Notes, route("hello"))
    }

    @Test
    fun coachDeckIsCreatedAndOpens() {
        vm.send("Deck from my mistakes", TeacherMode.Coach)
        idleUntil { answered() }
        val e = vm.state.value.exchanges.single()
        assertTrue(e.coach!!.deck != null)
        vm.createDeck(e.id)
        idleUntil { vm.state.value.exchanges.single().deck is DeckState.Created }
        compose.setContent {
            val ui by vm.state.collectAsState()
            JustStudyTheme(darkTheme = false) { TeacherContent(ui, TextFieldValue(), {}, {}, {}, {}, {}, { _, _ -> }, {}, {}) }
        }
        compose.onNodeWithText("OPEN FLASHCARDS").performScrollTo().assertExists().performClick()
    }

    /**
     * design/teacher.md 6, with the keyboard open on the OPPO (measured: 2376 x 1080 px at 420 dpi = 905 x 411 dp; Gboard
     * 873 px = 333 dp; status bar 120 px = 46 dp): what is left for the screen is 526 dp, and the conversation gets 300 dp
     * or more, with the field empty and while typing (templates hidden in both).
     */
    @Test
    @Config(qualifiers = "w411dp-h905dp-420dpi")
    fun keyboardOpenLeavesRoomForTheConversation() {
        vm.send("What does 근처 mean?")
        idleUntil { answered() }
        var text by mutableStateOf("")
        compose.setContent {
            val ui by vm.state.collectAsState()
            JustStudyTheme(darkTheme = false) {
                Box(Modifier.size(411.dp, 526.dp)) {
                    TeacherContent(ui, TextFieldValue(text), {}, {}, {}, {}, {}, { _, _ -> }, {}, {}, keyboard = true)
                }
            }
        }
        compose.onNodeWithTag("conversation").assertHeightIsAtLeast(300.dp)
                compose.onNodeWithText("Answers come from all your documents.").assertDoesNotExist()
        compose.onNodeWithText("What does … mean?").assertDoesNotExist()
        text = "What does"
        compose.waitForIdle()
        compose.onNodeWithText("What does … mean?").assertDoesNotExist()
        compose.onNodeWithTag("conversation").assertHeightIsAtLeast(300.dp)
    }

    /** design/teacher.md 6: a template is chosen before the keyboard opens; tapping one puts its text in the field and focuses it. */
    @Test
    fun templateFocusesTheField() {
        var value by mutableStateOf(TextFieldValue())
        compose.setContent { JustStudyTheme(darkTheme = false) { TeacherContent(TeacherUi(), value, { value = it }, {}, {}, {}, {}, { _, _ -> }, {}, {}) } }
        compose.onNodeWithText("What does … mean?").performClick()
        compose.onNode(hasSetTextAction()).assertIsFocused()
        assertTrue(value.text, value.text.startsWith("What does"))
    }

    /** D0229-5: what your notes don't have, whether something close was read or not, can be written at once; a real answer has no button. */
    @Test
    fun whatIsNotInYourNotesCanBeWritten() {
        fun of(status: String) = TeacherUi(listOf(Exchange(1, "How do I say spaceship?", notes = com.dero.juststudykorean.korean.teacher.TeacherAnswer(status, "…", emptyList(), "tutor.v1", "none"))))
        var ui by mutableStateOf(of("not_found"))
        var opened = 0
        compose.setContent { JustStudyTheme(darkTheme = false) { TeacherContent(ui, TextFieldValue(), {}, {}, {}, {}, {}, { _, _ -> }, {}, {}, onWriteNote = { opened++ }) } }
        compose.onNodeWithContentDescription("Write a Note").performClick()
        ui = of("no_context")
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Write a Note").performClick()
        assertEquals(2, opened)
        ui = of("answered")
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Write a Note").assertDoesNotExist()
    }

    /** D021-13: the templates stay with a conversation, no lightbulb; the field's hint is in Korean and TalkBack reads "Ask a question". */
    @Test
    fun templatesStayWithAConversationAndTheHintIsKorean() {
        val ui = TeacherUi(listOf(Exchange(1, "What does 근처 mean?", failed = true)))
        compose.setContent { JustStudyTheme(darkTheme = false) { TeacherContent(ui, TextFieldValue(), {}, {}, {}, {}, {}, { _, _ -> }, {}, {}) } }
        compose.onNodeWithText("How do I say…?").assertExists()
        compose.onNodeWithText("What does … mean?").assertExists()
        compose.onNodeWithText("Example with…").assertExists()
        compose.onNodeWithContentDescription("Show suggestions").assertDoesNotExist()
        compose.onNodeWithTag("teacherHint", useUnmergedTree = true).assertExists() // the hint 질문해 보세요, silent for TalkBack (the screenshots show it)
        compose.onNodeWithText("Ask something worth asking", substring = true, useUnmergedTree = true).assertDoesNotExist()
        compose.onNode(hasSetTextAction()).assert(androidx.compose.ui.test.hasContentDescription("Ask a question"))
    }

    /** D0232-1: with no conversation, two ways to start; the second only with something to fix. */
    @Test
    fun emptyTeacherOffersTheCoachAndTheMistakes() {
        var ui by mutableStateOf(TeacherUi())
        var mistakes by mutableStateOf(true)
        var keyboard by mutableStateOf(false)
        val tapped = mutableListOf<String>()
        compose.setContent {
            JustStudyTheme(darkTheme = false) {
                TeacherContent(
                    ui, TextFieldValue(), {}, {}, {}, {}, {}, { _, _ -> }, {}, {}, keyboard = keyboard, mistakes = mistakes,
                    onCoach = { tapped += "coach" }, onMistakes = { tapped += "mistakes" },
                )
            }
        }
        compose.onNodeWithText("What should I study?").performClick()
        compose.onNodeWithText("Quiz on my mistakes").performClick()
        assertEquals(listOf("coach", "mistakes"), tapped)
        mistakes = false
        compose.onNodeWithText("Quiz on my mistakes").assertDoesNotExist()
        keyboard = true
        compose.onNodeWithText("What should I study?").assertDoesNotExist()
        keyboard = false
        ui = TeacherUi(listOf(Exchange(1, "What does 근처 mean?", failed = true)))
        compose.onNodeWithText("What should I study?").assertDoesNotExist()
        ui = TeacherUi() // the broom
        compose.onNodeWithText("What should I study?").assertExists()
    }

    @Test
    fun quizOnMyMistakesIsFixTheseWeaknesses() {
        val wrong = runBlocking { app.quiz.mistakesNow(10) }.map { it.question.id }
        assertTrue("the golden base has mistakes", wrong.isNotEmpty())
        var opened: Long? = null
        vm.quizOnMistakes { opened = it }
        idleUntil { opened != null }
        assertEquals(wrong, runBlocking { app.quiz.run(opened!!) }!!.questions.map { it.id })
    }

    /** D0232-2: the three questions, whole at any text size, each 48 dp high or more. */
    @Test
    @Config(qualifiers = "w411dp-h905dp-420dpi")
    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE) // real letters
    fun templatesAreWholeWithLargeText() {
        var scale by androidx.compose.runtime.mutableFloatStateOf(1f)
        compose.setContent {
            val d = androidx.compose.ui.platform.LocalDensity.current
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(d.density, scale)) {
                JustStudyTheme(darkTheme = false) { TeacherContent(TeacherUi(), TextFieldValue(), {}, {}, {}, {}, {}, { _, _ -> }, {}, {}) }
            }
        }
        for (s in listOf(1f, 1.3f, 1.5f, 2f)) {
            scale = s
            TEMPLATES.forEach { (label, _, _) ->
                val node = compose.onNodeWithText(label).fetchSemanticsNode()
                assertTrue("$label at $s", node.size.height >= 48 * node.layoutInfo.density.density - 1)
                val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
                node.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action!!(layouts)
                val t = layouts.single()
                val words = (0 until t.lineCount).map { label.substring(t.getLineStart(it), t.getLineEnd(it)) }
                assertTrue("$label at $s: $words", t.lineCount <= 2 && words.dropLast(1).all { it.endsWith(" ") }) // no word split
                assertTrue("$label at $s", (0 until t.lineCount).all { t.getLineRight(it) <= node.size.width + 1 } && !t.didOverflowHeight)
            }
        }
    }
}

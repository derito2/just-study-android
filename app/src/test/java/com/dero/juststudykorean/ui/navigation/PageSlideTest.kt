package com.dero.juststudykorean.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.audio.KoreanVoice
import com.dero.juststudykorean.data.audio.VoiceState
import com.dero.juststudykorean.data.documents.DocumentFiles
import com.dero.juststudykorean.data.reader.ReaderRepository
import com.dero.juststudykorean.data.teacher.TeacherService
import com.dero.juststudykorean.ui.components.BarDestination
import com.dero.juststudykorean.ui.components.JsBottomBar
import com.dero.juststudykorean.ui.components.MoonState
import com.dero.juststudykorean.ui.grammar.GrammarContent
import com.dero.juststudykorean.ui.grammar.GrammarUi
import com.dero.juststudykorean.ui.music.MusicActions
import com.dero.juststudykorean.ui.music.MusicContent
import com.dero.juststudykorean.ui.music.MusicUi
import com.dero.juststudykorean.ui.reader.ReaderScreen
import com.dero.juststudykorean.ui.reader.ReaderViewModel
import com.dero.juststudykorean.ui.teacher.TeacherContent
import com.dero.juststudykorean.ui.teacher.TeacherUi
import com.dero.juststudykorean.ui.testing.FakeKoreanVoices
import com.dero.juststudykorean.ui.testing.GoldenApp
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.testing.finish
import com.dero.juststudykorean.ui.testing.idleUntil
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import com.dero.juststudykorean.ui.dashboard.streak.streakLot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** design/deslizar-pantallas.md: the finger goes between the bar's five, and a slide that goes back leaves no trace. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class PageSlideTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    private val nav = AppNavState(TopLevel.Dashboard, emptyMap())
    private lateinit var slide: PageSlide
    private val log = mutableListOf<String>()
    private var drawn = 0
    private var gamesStarted = 0
    private var blocked = false
    private var app: GoldenApp? = null

    @After fun close() { app?.close() }

    private fun start(first: List<BarDestination> = BarDestination.entries.take(5), real: (@Composable (TopLevel) -> Boolean) = { false }) {
        val order = first + (BarDestination.entries - first.toSet())
        compose.setContent {
            CompositionLocalProvider(LocalFrozenMotion provides true) {
                JustStudyTheme(darkTheme = false) {
                    val moon = remember { MoonState(order) }
                    val games = { nav.push(nav.current, Screen.Games) }
                    slide = remember { PageSlide(nav, { moon.slots }, games) }.also { it.blocked = { blocked } }
                    Column {
                        Box(Modifier.weight(1f)) {
                            AppNavDisplay(nav, slide) { route ->
                                if (route.screen == Screen.Games) {
                                    DisposableEffect(Unit) { gamesStarted++; onDispose {} }
                                    BackHandler { nav.back() }
                                    Text("Games on")
                                } else if (!real(route.tab)) Fake(route)
                            }
                        }
                        if (!nav.fullScreen) JsBottomBar(nav.marked, { slide.hurry(); nav.select(it) }, moon = moon, onGames = { slide.hurry(); games() }, slide = slide)
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    @Composable
    private fun Fake(route: Route) {
        val name = route.tab.name
        SideEffect { drawn++ }
        DisposableEffect(Unit) { log += "$name in"; onDispose { log += "$name out" } }
        LifecycleResumeEffect(Unit) { log += "$name resumed"; onPauseOrDispose { log += "$name paused" } }
        LazyColumn { items(60) { Text("$name ${route.section ?: ""}$it", Modifier.fillMaxWidth().height(60.dp)) } }
    }

    private val five = listOf(TopLevel.Dashboard, TopLevel.Library, TopLevel.Flashcards, TopLevel.Quiz, TopLevel.Teacher)

    /** Moves [dx], [dy] parts of the width in 10 steps; [hold]: still before going up, so without speed. */
    private fun TouchInjectionScope.go(dx: Float, dy: Float = 0f, stepMs: Long = 16) = repeat(10) { moveBy(Offset(dx * width / 10, dy * width / 10), stepMs) }
    private fun TouchInjectionScope.hold() { advanceEventTime(300); move(); advanceEventTime(100); move() }

    private fun swipe(dx: Float, dy: Float = 0f, from: Offset? = null, hold: Boolean = true) {
        compose.onRoot().performTouchInput { down(from ?: center); go(dx, dy); if (hold) hold(); up() }
        compose.waitForIdle()
    }

    private fun left() = swipe(-0.6f)
    private fun right() = swipe(0.6f)
    private fun release() { compose.onRoot().performTouchInput { up() }; compose.waitForIdle() }

    @Test
    fun eachDirectionGoesToItsNeighbourAndTheEndsStay() {
        start()
        for (tab in five.drop(1)) { left(); assertEquals(tab, nav.current) }
        left()
        assertEquals("the last one doesn't go round", TopLevel.Teacher, nav.current)
        for (tab in five.reversed().drop(1)) { right(); assertEquals(tab, nav.current) }
        right()
        assertEquals("nor the first", TopLevel.Dashboard, nav.current)
        assertEquals(0f, slide.offset)
        compose.onNodeWithContentDescription("Dashboard").assertIsSelected()
        compose.onNodeWithText("Dashboard 0").assertExists()
    }

    @Test
    fun theOrderIsTheBarsOwn() {
        start(listOf(BarDestination.Library, BarDestination.Dashboard, BarDestination.Calendar, BarDestination.Quiz, BarDestination.Grammar))
        right(); assertEquals(TopLevel.Library, nav.current)
        left(); left(); assertEquals(TopLevel.Calendar, nav.current)
        left(); left(); assertEquals(TopLevel.Grammar, nav.current)
    }

    @Test
    fun oneScreenPerGesture() {
        start()
        compose.onRoot().performTouchInput { down(centerRight - Offset(2f, 0f)); go(-0.95f); go(-0.95f); hold(); up() }
        compose.waitForIdle()
        assertEquals(TopLevel.Library, nav.current)
    }

    @Test
    fun theEndsGiveWayAtMost48dp() {
        start()
        compose.onRoot().performTouchInput { down(centerLeft + Offset(2f, 0f)); go(0.95f) }
        compose.waitForIdle()
        val max = 48 * 420 / 160f
        assertTrue("${slide.offset}", slide.offset > max / 2 && slide.offset <= max)
        assertNull(slide.peek)
        assertNull("the bubble stays", slide.bubble(0))
        release()
        assertEquals(0f, slide.offset)
        assertEquals(TopLevel.Dashboard, nav.current)
    }

    @Test
    fun itPassesOver35PercentOrWithSpeed() {
        start()
        fun at(part: Float) {
            compose.onRoot().performTouchInput { down(center); go(-0.2f) }
            compose.waitForIdle()
            val rest = -part * slide.width - slide.offset
            compose.onRoot().performTouchInput { moveBy(Offset(rest, 0f)); hold() }
            compose.waitForIdle()
            assertEquals(-part * slide.width, slide.offset, 1f)
            release()
        }
        at(0.34f); assertEquals(TopLevel.Dashboard, nav.current)
        at(0.36f); assertEquals(TopLevel.Library, nav.current)
        swipe(-0.2f, hold = false) // 82 dp in 160 ms, some 513 dp/s
        assertEquals("quick and short", TopLevel.Flashcards, nav.current)
        compose.onRoot().performTouchInput { down(center); go(-0.2f, stepMs = 40); up() } // some 205 dp/s
        compose.waitForIdle()
        assertEquals("slow and short", TopLevel.Flashcards, nav.current)
        compose.onRoot().performTouchInput { down(center); go(-0.45f); go(0.2f); up() } // turns back in time
        compose.waitForIdle()
        assertEquals("quick, the other way", TopLevel.Flashcards, nav.current)
    }

    /** What the phone may see of a quick flick: hardly any points between the finger's down and up. */
    @Test
    fun aFlickWithFewPointsPasses() {
        start()
        fun flick(vararg parts: Float) {
            compose.onRoot().performTouchInput { down(center); parts.forEach { moveBy(Offset(it * width, 0f), 25) }; up() }
            compose.waitForIdle()
        }
        flick(-0.1f, -0.1f); assertEquals(TopLevel.Library, nav.current)
        flick(-0.02f, -0.18f); assertEquals("known only at its last point", TopLevel.Flashcards, nav.current)
        flick(0.1f, 0.1f); assertEquals(TopLevel.Library, nav.current)
    }

    @Test
    fun theBubbleIsHalfWayWhenTheScreensAreWithoutRecomposing() {
        start()
        compose.onRoot().performTouchInput { down(center); go(-0.2f) }
        compose.waitForIdle()
        val before = drawn
        val rest = -0.5f * slide.width - slide.offset
        compose.onRoot().performTouchInput { repeat(10) { moveBy(Offset(rest / 10, 0f)) } }
        compose.waitForIdle()
        assertEquals(0.5f, slide.bubble(0)!!, 0.002f)
        assertEquals(-slide.width / 2f, slide.x(TopLevel.Dashboard), 1f)
        assertEquals("the neighbour is right beside it", slide.width / 2f, slide.besideX(1), 1f)
        assertEquals("no screen is composed again while it moves", before, drawn)
        compose.onNodeWithText("Library 0").assertDoesNotExist() // TalkBack reads only the current one
        assertEquals("nothing has changed yet", TopLevel.Dashboard, nav.current)
        release()
        assertEquals(TopLevel.Library, nav.current)
        assertNull("the bubble is the bar's again", slide.landed)
        compose.onNodeWithContentDescription("Library").assertIsSelected()
    }

    @Test
    fun aSlideThatGoesBackLeavesNoTrace() {
        start()
        compose.onNodeWithContentDescription("Library").performClick()
        compose.waitForIdle()
        log.clear()
        streakLot.play(scene = false)
        swipe(-0.3f)
        swipe(0.3f)
        assertEquals(TopLevel.Library, nav.current)
        assertFalse("the Dashboard wasn't entered: its streak keeps the scene", streakLot.entered)
        assertTrue("the current screen didn't notice: $log", log.none { it.startsWith("Library") })
        assertTrue("nobody resumed: $log", log.none { it.endsWith("resumed") })
        log.clear()
        left()
        assertEquals("only now one stops and the other starts", listOf("Library paused", "Flashcards resumed"), log.filter { it.endsWith("paused") || it.endsWith("resumed") })
    }

    /** Composing a screen takes several frames: at rest the two neighbours are ready, so nothing is composed under the finger. */
    @Test
    fun theNeighboursWaitReadyAndNoOthers() {
        start()
        fun rest() { compose.mainClock.advanceTimeBy(5_000); compose.waitForIdle() }
        fun alive() = TopLevel.entries.filter { t -> log.count { it == "${t.name} in" } > log.count { it == "${t.name} out" } }
        rest()
        assertEquals(listOf(TopLevel.Dashboard, TopLevel.Library), alive())
        assertEquals("nobody has come to it", listOf("Dashboard resumed"), log.filter { it.endsWith("resumed") })
        compose.onNodeWithText("Library 0").assertDoesNotExist() // nor does TalkBack read it
        log.clear()
        left()
        assertTrue("$log", log.none { it == "Library in" || it == "Dashboard out" })
        log += listOf("Dashboard in", "Library in") // still there from before
        rest()
        assertEquals(listOf(TopLevel.Dashboard, TopLevel.Library, TopLevel.Flashcards), alive())
        // A tap to one that waits, and Back, take it from there without composing it twice.
        compose.onNodeWithContentDescription("Flashcards").performClick()
        rest()
        assertEquals(TopLevel.Flashcards, nav.current)
        compose.onNodeWithText("Flashcards 0").assertExists()
        right(); rest()
        compose.runOnIdle { nav.back() }
        rest()
        assertEquals(TopLevel.Dashboard, nav.current)
        compose.onNodeWithText("Dashboard 0").assertExists()
        assertEquals(listOf(TopLevel.Dashboard, TopLevel.Library), alive())
    }

    @Test
    fun itCanBeTakenAgainHalfWay() {
        start()
        compose.mainClock.autoAdvance = false
        compose.onRoot().performTouchInput { down(center); go(-0.6f); hold(); up() }
        compose.mainClock.advanceTimeBy(64)
        val caught = slide.offset
        assertTrue("$caught", caught < -0.4f * slide.width && caught > -slide.width)
        compose.onRoot().performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(300)
        assertEquals("the finger holds it", slide.offset, slide.offset.also { compose.mainClock.advanceTimeBy(100) }, 0f)
        compose.onRoot().performTouchInput { go(0.7f); hold(); up() }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals(TopLevel.Dashboard, nav.current)
        assertEquals(0f, slide.offset)
    }

    @Test
    fun withoutAnimationsItFollowsTheFingerAndThenJumps() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        android.provider.Settings.Global.putFloat(app.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        start()
        compose.mainClock.autoAdvance = false
        compose.onRoot().performTouchInput { down(center); go(-0.6f); hold() }
        assertTrue(slide.offset < -0.4f * slide.width)
        compose.onRoot().performTouchInput { up() }
        assertEquals("at once", TopLevel.Library, nav.current)
        assertEquals(0f, slide.offset)
    }

    @Test
    fun tappingAnIconWhileItMovesGoesThere() {
        start()
        compose.mainClock.autoAdvance = false
        compose.onRoot().performTouchInput { down(center); go(-0.6f); hold(); up() }
        compose.mainClock.advanceTimeBy(48)
        compose.onNodeWithContentDescription("Teacher").performTouchInput { down(center); up() }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals(TopLevel.Teacher, nav.current)
        assertFalse(slide.moving)
        compose.onNodeWithText("Teacher 0").assertExists()
        right()
        assertEquals(TopLevel.Quiz, nav.current)
    }

    // A tap fades for 0.7 s: a finger that slides right after it isn't lost, not even towards the screen that is fading.
    @Test
    fun itWorksRightAfterATap() {
        start()
        swipe(0f, -0.8f) // Dashboard, scrolled
        fun tapAndSlide(name: String, dx: Float) {
            compose.mainClock.autoAdvance = false
            compose.onNodeWithContentDescription(name).performTouchInput { down(center); up() }
            compose.mainClock.advanceTimeBy(200)
            compose.onRoot().performTouchInput { down(center); go(dx); hold(); up() }
            compose.mainClock.autoAdvance = true
            compose.waitForIdle()
        }
        tapAndSlide("Library", 0.6f)
        assertEquals("back to the one it left", TopLevel.Dashboard, nav.current)
        compose.onNodeWithText("Dashboard 0").assertDoesNotExist() // where it was
        compose.onNodeWithText("Dashboard 18").assertExists()
        tapAndSlide("Quiz", -0.6f)
        assertEquals(TopLevel.Teacher, nav.current)
        tapAndSlide("Dashboard", -0.6f) // Dashboard comes in under the one it leaves
        assertEquals(TopLevel.Library, nav.current)
        compose.onNodeWithText("Library 0").assertExists()
    }

    @Test
    fun scrollingNeverChangesTheScreen() {
        start()
        swipe(-0.3f, -0.8f)
        assertEquals(TopLevel.Dashboard, nav.current)
        // The list already moves: the finger going sideways later is still the list's.
        compose.onRoot().performTouchInput { down(center); go(0f, -0.3f); go(-0.6f); up() }
        compose.waitForIdle()
        assertEquals(TopLevel.Dashboard, nav.current)
        compose.onNodeWithText("Dashboard 0").assertDoesNotExist()
    }

    @Test
    fun eachScreenComesBackAsYouLeftIt() {
        start()
        swipe(0f, -0.8f)
        compose.onNodeWithText("Dashboard 0").assertDoesNotExist()
        left(); left(); right(); right()
        assertEquals(TopLevel.Dashboard, nav.current)
        compose.onNodeWithText("Dashboard 0").assertDoesNotExist() // still scrolled
        left()
        compose.onNodeWithText("Library 0").assertExists()
    }

    @Test
    fun itOnlyWorksOnTheFive() {
        start()
        fun stays(why: String) {
            val at = nav.current
            for (d in listOf(-0.6f, 0.6f)) { swipe(d); assertEquals(why, at, nav.current); assertEquals(why, 0f, slide.offset) }
        }
        compose.runOnIdle { nav.select(TopLevel.Calendar) }; stays("not one of the five")
        compose.runOnIdle { nav.select(TopLevel.Library); nav.open(MoreDestination.Settings) }; stays("Settings")
        compose.runOnIdle { nav.select(TopLevel.Flashcards); nav.open(MoreDestination.QuizGuide) }; stays("Quiz Guide")
        compose.runOnIdle { nav.select(TopLevel.Library); nav.push(TopLevel.Library, Screen.Vocabulary) }; stays("without the bar")
        compose.runOnIdle { nav.back() }
        blocked = true; stays("the keyboard or the half moon"); blocked = false
        left()
        assertEquals(TopLevel.Flashcards, nav.current)
    }

    @Test
    fun backIsTheSameAfterASlide() {
        start()
        left(); left()
        compose.runOnIdle { nav.back() }
        assertEquals(TopLevel.Dashboard, nav.current)
        compose.onNodeWithText("Dashboard 0").assertExists()
    }

    private val withGames = listOf(BarDestination.Dashboard, BarDestination.Library, BarDestination.Games, BarDestination.Quiz, BarDestination.Teacher)

    @Test
    fun gamesIsEnteredFromBothSidesAndLeftOnlyByItsOwnWay() {
        start(withGames)
        left()
        swipe(-0.3f)
        assertEquals("a slide that goes back starts nothing", 0, gamesStarted)
        assertFalse(nav.fullScreen)
        var times = 0
        for ((side, tab) in listOf(-0.6f to TopLevel.Library, 0.6f to TopLevel.Quiz)) {
            compose.runOnIdle { nav.select(tab) }
            compose.waitForIdle()
            compose.onRoot().performTouchInput { down(center); go(side); hold() }
            compose.waitForIdle()
            assertEquals(BarDestination.Games, slide.peek)
            assertEquals("not yet", times, gamesStarted)
            compose.onNodeWithContentDescription("Games").assertExists() // the bar stays during the gesture
            release()
            assertEquals(++times, gamesStarted)
            assertTrue(nav.fullScreen)
            compose.onNodeWithText("Games on").assertExists()
            compose.onNodeWithContentDescription("Library").assertDoesNotExist()
            left(); right()
            assertTrue("never left sideways", nav.fullScreen)
            compose.runOnIdle { nav.back() }
            compose.waitForIdle()
            assertEquals("back to where it was opened from", tab, nav.current)
            assertFalse(nav.fullScreen)
            assertEquals(0f, slide.offset)
            compose.onNodeWithContentDescription(tab.name).assertIsSelected()
            compose.onNodeWithText("${tab.name} 0").assertExists()
        }
    }

    @Test
    fun rowsThatMoveSidewaysKeepTheirGesture() {
        start(listOf(BarDestination.Grammar, BarDestination.Music, BarDestination.Teacher, BarDestination.Dashboard, BarDestination.Library)) { tab ->
            when (tab) {
                TopLevel.Grammar -> GrammarContent(GrammarUi(), {}, {}, {}, {}, {}, {})
                TopLevel.Music -> MusicContent(MusicUi(loading = false, total = 3), MusicActions())
                TopLevel.Teacher -> TeacherContent(TeacherUi(), TextFieldValue(), {}, {}, {}, {}, {}, { _, _ -> }, {}, {})
                else -> return@start false
            }
            true
        }
        for (tab in listOf(TopLevel.Grammar, TopLevel.Music, TopLevel.Teacher)) {
            compose.runOnIdle { nav.select(tab) }
            compose.waitForIdle()
            val row = compose.onNode(hasScrollAction() and androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.HorizontalScrollAxisRange))
            val y = row.fetchSemanticsNode().boundsInRoot.center.y
            repeat(3) { swipe(-0.6f, from = Offset(700f, y)); assertEquals("$tab, also at its end", tab, nav.current) }
            repeat(3) { swipe(0.6f, from = Offset(300f, y)); assertEquals("$tab, also at its start", tab, nav.current) }
            assertEquals(0f, slide.offset)
        }
        swipe(-0.6f, from = Offset(700f, 1500f))
        assertEquals("anywhere else it does change", TopLevel.Dashboard, nav.current)
    }

    private class CountingVoice : KoreanVoice {
        override val state = MutableStateFlow(VoiceState.Ready)
        var stops = 0
        override var onInterrupted: (() -> Unit)? = null
        override suspend fun speak(text: String, rate: Float) = Unit
        override fun stop() { stops++ }
        override fun release() = Unit
    }

    @Test
    fun aSlideThatGoesBackNeitherReadsAgainNorStopsTheVoice() {
        val golden = GoldenApp().also { app = it }
        val voice = CountingVoice()
        val vm = ReaderViewModel(ReaderRepository(golden.db, DocumentFiles(golden.context), golden.flashcards, TeacherService(golden.db)), FakeKoreanVoices(golden.context, voice), ai = null)
        start(listOf(BarDestination.Dashboard, BarDestination.Reader, BarDestination.Quiz, BarDestination.Teacher, BarDestination.Library)) { tab ->
            if (tab == TopLevel.Reader) ReaderScreen(null, onBack = { nav.back() }, bar = true, vm = vm)
            tab == TopLevel.Reader
        }
        left()
        idleUntil { compose.waitForIdle(); vm.state.value.documents.isNotEmpty() }
        val documents = vm.state.value.documents
        var stops = voice.stops
        swipe(-0.3f); swipe(0.3f) // from the Reader
        vm.finish()
        assertTrue("the same list, not one read again", documents === vm.state.value.documents)
        assertEquals(stops, voice.stops)
        left() // done: now it does stop
        assertTrue(voice.stops > stops)
        stops = voice.stops
        swipe(0.3f) // towards the Reader, and back
        vm.finish()
        assertTrue(documents === vm.state.value.documents)
        assertEquals(stops, voice.stops)
        vm.finish()
    }
}

package com.dero.juststudykorean.ui.components

import android.view.ViewConfiguration
import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.ui.navigation.TopLevel
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** design/barra-media-luna.md 2 and 5: what each gesture does, and TalkBack. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class HalfMoonTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createAndroidComposeRule<ComponentActivity>()

    private val moon = MoonState()
    private var current by mutableStateOf<BarDestination?>(BarDestination.Library)
    private val opened = mutableListOf<BarDestination>()
    private val selected = mutableListOf<TopLevel>()
    private var under = 0

    private fun show() = compose.setContent {
        JustStudyTheme(darkTheme = false) {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().behind(moon)) {
                    Box(Modifier.fillMaxSize().testTag("screen").clickable { under++ })
                    JsBottomBar(current?.target, onSelect = { t -> selected += t; current = BarDestination.entries.first { it.target == t } }, Modifier.align(Alignment.BottomCenter), moon, onGames = { opened += BarDestination.Games })
                }
                HalfMoon(moon, current, leaving = false, onOpen = { opened += it; if (it.target != null) current = it })
            }
        }
    }

    private fun drag(from: Offset, to: Offset, ms: Long = 300) {
        compose.onRoot().performTouchInput { swipe(Offset(from.x.dp.toPx(), from.y.dp.toPx()), Offset(to.x.dp.toPx(), to.y.dp.toPx()), ms) }
        compose.waitForIdle()
    }

    private fun open() { drag(Offset(205f, 870f), Offset(205f, 600f)); assertTrue(moon.open) }

    @Test
    fun aSwipeUpOnTheBarOpensIt() {
        show()
        drag(Offset(205f, 845f), Offset(205f, 900f)) // down: the bar stays
        assertFalse(moon.visible)
        drag(Offset(205f, 870f), Offset(205f, 830f), ms = 2_000) // a little and slowly: back to the bar
        assertFalse(moon.visible)
        open()
        compose.onNodeWithContentDescription("Library").assertIsSelected()
    }

    @Test
    fun eachIconOpensItsScreenAndCloses() {
        show()
        for (d in BarDestination.entries) {
            open()
            // Layer 3 shows five of its six.
            repeat(3) { if (MoonPlace().also { p -> moon.place(d.ordinal, p) }.alpha < 0.9f) drag(Offset(300f, 860f), Offset(205f, 860f)) }
            compose.onNodeWithContentDescription(d.spoken).performClick()
            compose.waitForIdle()
            assertEquals(d, opened.last())
            assertFalse("${d.spoken} closes it", moon.visible)
        }
        assertEquals(BarDestination.entries, opened)
        assertEquals(0, under)
    }

    @Test
    fun outsideClosesWithoutTouchingTheScreenUnderIt() {
        show(); open()
        drag(Offset(205f, 200f), Offset(205f, 200f), ms = 50)
        assertFalse(moon.visible)
        assertEquals(0, under)
        assertEquals(emptyList<BarDestination>(), opened)
        compose.onNodeWithTag("screen").performClick() // closed, the screen has its touches back
        assertEquals(1, under)
    }

    @Test
    fun downOrBackClosesIt() {
        show(); open()
        drag(Offset(205f, 700f), Offset(205f, 890f))
        assertFalse(moon.visible)
        open()
        compose.activity.onBackPressedDispatcher.onBackPressed()
        compose.waitForIdle()
        assertFalse(moon.visible)
        assertFalse(compose.activity.isFinishing)
    }

    @Test
    fun sidewaysTurnsLayerThreeOnly() {
        show(); open()
        val before = moon.wheel
        drag(Offset(300f, 700f), Offset(120f, 700f)) // on layer 1: nothing
        assertEquals(before, moon.wheel, 0f)
        drag(Offset(300f, 860f), Offset(120f, 860f))
        assertTrue(moon.wheel > before)
        assertTrue(moon.open)
        assertEquals(emptyList<BarDestination>(), opened)
    }

    @Test
    fun talkBackOpensAndClosesIt() {
        fun action(on: String, label: String) = compose.onNodeWithContentDescription(on).fetchSemanticsNode().config
            .getOrNull(SemanticsActions.CustomActions).orEmpty().single { it.label == label }
        show()
        compose.runOnIdle { action("Quiz", "Show all screens").action() }
        compose.waitForIdle()
        assertTrue(moon.open)
        for (d in BarDestination.entries.take(5)) action(d.spoken, "Close")
        compose.onNodeWithContentDescription("Close").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertFalse(moon.visible)
        compose.runOnIdle { action("Quiz", "Show all screens").action() }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Grammar").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals(listOf(BarDestination.Grammar), opened)
        assertFalse(moon.visible)
    }

    /** Presses the icon of place [k] for [ms] and, if given, takes it to place [to]. */
    private fun hold(k: Int, ms: Long, to: Int? = null) {
        fun at(k: Int) = MoonPlace().also { moon.place(k, it) }.let { Offset(it.x, it.y) * compose.density.density }
        compose.mainClock.autoAdvance = false // the others tremble while one is held: it is never idle
        compose.onRoot().performTouchInput { down(at(k)) }
        compose.mainClock.advanceTimeBy(ms)
        if (to != null) {
            compose.onRoot().performTouchInput { for (i in 1..10) moveTo(at(k) + (at(to) - at(k)) * (i / 10f)) }
            compose.mainClock.advanceTimeBy(500)
        }
        compose.onRoot().performTouchInput { up() }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    // D022-15
    @Test
    fun heldAndTakenOverAnotherTheySwap() {
        show(); open()
        hold(5, 400, to = 2)
        assertEquals(BarDestination.Games, moon.slots[2])
        assertEquals(BarDestination.Flashcards, moon.slots[5])
        assertTrue(moon.open)
        assertEquals(emptyList<BarDestination>(), opened)
        drag(Offset(205f, 200f), Offset(205f, 200f), ms = 50)
        compose.onNodeWithContentDescription("Games").performClick() // in the closed bar
        compose.waitForIdle()
        assertEquals(listOf(BarDestination.Games), opened)
        compose.onNodeWithContentDescription("Library").assertIsSelected()
        compose.onNodeWithContentDescription("Flashcards").assertDoesNotExist()
    }

    @Test
    fun tapHoldAndTurnAreDifferent() {
        show(); open()
        hold(6, 400) // held and let go without moving: nothing
        assertTrue(moon.open)
        assertEquals(BarDestination.entries.toList(), moon.slots)
        assertEquals(emptyList<BarDestination>(), opened)
        val before = moon.wheel
        drag(Offset(300f, 860f), Offset(120f, 860f), ms = 600) // slow, but it moves before the hold: it turns
        assertTrue(moon.wheel != before)
        assertEquals(BarDestination.entries.toList(), moon.slots)
        hold(6, 100) // short: a tap
        assertEquals(listOf(BarDestination.Grammar), opened)
        assertFalse(moon.visible)
    }

    private val five = BarDestination.entries.take(BarDestination.InBar)
    private fun middle(i: Int) = Offset(411f / 5 * (i + 0.5f), 868f)

    @Test
    fun aTapSelectsOnce() {
        show()
        for ((i, d) in five.withIndex()) {
            selected.clear()
            compose.onNodeWithContentDescription(d.spoken).performTouchInput { click() }
            compose.waitForIdle()
            assertEquals("icon $i", listOf(d.target), selected)
        }
    }

    // D0213-3
    @Test
    fun slidingOnTheBarNeverSelects() {
        show()
        // Just past what the system still takes for a tap (8 dp on the phone, 16 in Robolectric).
        val short = compose.activity.run { ViewConfiguration.get(this).scaledTouchSlop / resources.displayMetrics.density } + 1f
        for (i in five.indices) for (by in listOf(Offset(0f, short), Offset(0f, 30f), Offset(0f, -short), Offset(0f, -200f), Offset(20f, 0f), Offset(-20f, 0f))) {
            drag(middle(i), middle(i) + by)
            if (by.y == -200f) { assertTrue(moon.open); compose.runOnIdle { moon.close() }; compose.waitForIdle() }
            assertFalse("icon $i, $by", moon.visible)
        }
        // Down and back to where it started: still not a tap.
        for (i in five.indices) {
            compose.onRoot().performTouchInput {
                fun at(y: Float) = Offset(middle(i).x.dp.toPx(), (middle(i).y + y).dp.toPx())
                down(at(0f)); moveTo(at(20f)); moveTo(at(0f)); up()
            }
            compose.waitForIdle()
        }
        assertEquals(emptyList<TopLevel>(), selected)
        assertEquals(BarDestination.Library, current)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun nothingIsDrawnOverAPressedIcon() {
        show()
        compose.waitForIdle()
        fun pixels() = compose.onRoot().captureToImage().toPixelMap().buffer.copyOf()
        val before = pixels()
        compose.mainClock.autoAdvance = false
        for (i in five.indices) for (ms in listOf(80L, 700L)) {
            compose.onRoot().performTouchInput { down(Offset(middle(i).x.dp.toPx(), middle(i).y.dp.toPx())) }
            compose.mainClock.advanceTimeBy(ms)
            assertArrayEquals("icon $i after $ms ms", before, pixels())
            compose.onRoot().performTouchInput { cancel() }
            compose.mainClock.advanceTimeBy(600)
        }
    }

    // At 130 % the bar is taller and the titles wider.
    @Test
    fun theClosedBarMeasuresItselfForTheMoon() {
        show(); compose.waitForIdle()
        assertEquals(68f, moon.barHeightPx / compose.activity.resources.displayMetrics.density, 1f)
        assertEquals(905f - 68f, moon.run { open(); barTop }, 1f)
    }
}

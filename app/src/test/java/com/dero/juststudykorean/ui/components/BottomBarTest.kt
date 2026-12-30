package com.dero.juststudykorean.ui.components

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.robolectric.annotation.GraphicsMode
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.ui.navigation.MoreDestination
import com.dero.juststudykorean.ui.navigation.TopLevel
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** design/ajustes.md AJ-01 and D0212-7: five destinations sharing the width; the others are in the half moon (HalfMoonTest). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class BottomBarTest {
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

    private val names = listOf("Dashboard", "Library", "Flashcards", "Quiz", "Teacher")

    @Test
    fun fiveDestinationsInOrderSharingTheWidth() {
        compose.setContent { JustStudyTheme(darkTheme = false) { JsBottomBar(current = TopLevel.Dashboard, onSelect = {}) } }
        compose.onNodeWithText("Dash", useUnmergedTree = true).assertExists() // the visible label…
        val bounds = names.map { n -> compose.onNodeWithContentDescription(n).getUnclippedBoundsInRoot() }
        val left = bounds.map { it.left.value }
        assertEquals(left.sorted(), left) // …in this order
        bounds.forEach { assertEquals(411f / 5, (it.right - it.left).value, 0.5f) } // equal parts of 411 dp, no scroll
        assertEquals(411f, bounds.last().right.value, 0.5f)
        compose.onNodeWithContentDescription("Games").assertDoesNotExist()
        compose.onNodeWithContentDescription("Grammar").assertDoesNotExist()
        compose.onNodeWithContentDescription("Dashboard").assertIsSelected()
    }

    // D0212-3: "Flash" on screen, "Flashcards" for TalkBack.
    @Test
    fun flashcardsIsShortButSpokenWhole() {
        compose.setContent { JustStudyTheme(darkTheme = false) { JsBottomBar(current = TopLevel.Flashcards, onSelect = {}) } }
        compose.onNodeWithText("Flash", useUnmergedTree = true).assertExists()
        compose.onNodeWithContentDescription("Flashcards").assertIsSelected()
    }

    // D0212-4/7: the bubble is centred on its destination, one of five equal places.
    @Test
    fun theBubbleSitsInTheMiddleOfItsPlace() {
        val width = 1000f
        assertEquals(100f, bubbleCenterX(0f, width, 5)) // Dash
        assertEquals(500f, bubbleCenterX(2f, width, 5)) // Flashcards, the middle
        assertEquals(900f, bubbleCenterX(4f, width, 5)) // Teacher
        assertEquals(400f, bubbleCenterX(1.5f, width, 5)) // half way while it slides from Library to Flashcards
    }

    // D0233-1: with the phone on its side the system's buttons take the right end; the bubble must stay on its icon.
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theBubbleStaysOnItsIconWithButtonsOnTheSide() {
        lateinit var view: View
        var active = Color.Unspecified
        compose.setContent {
            view = LocalView.current
            JustStudyTheme(darkTheme = false) {
                active = JustStudyTheme.colors.navActive
                Box(Modifier.padding(top = 40.dp)) { JsBottomBar(current = TopLevel.Quiz, onSelect = {}) }
            }
        }
        val side = 126
        compose.runOnIdle {
            ViewCompat.dispatchApplyWindowInsets(view, WindowInsetsCompat.Builder().setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, side, 0)).build())
        }
        compose.waitForIdle()
        val quiz = compose.onNodeWithContentDescription("Quiz").fetchSemanticsNode().boundsInRoot
        val pixels = compose.onRoot().captureToImage().toPixelMap()
        assertTrue("the five leave the buttons their place", compose.onNodeWithContentDescription("Teacher").fetchSemanticsNode().boundsInRoot.right <= pixels.width - side + 1f)
        val y = quiz.top.toInt() - 30 // inside the bubble, over the bar's edge and the icon
        val lit = (0 until pixels.width).filter { pixels[it, y] == active }
        assertEquals(quiz.center.x, (lit.first() + lit.last()) / 2f, 2f)
    }

    @Test
    fun tappingATabSelectsIt() {
        var current by mutableStateOf(TopLevel.Quiz)
        compose.setContent { JustStudyTheme(darkTheme = false) { JsBottomBar(current = current, onSelect = { current = it }) } }
        compose.onNodeWithContentDescription("Teacher").performClick()
        compose.waitForIdle()
        assertEquals(TopLevel.Teacher, current)
        compose.onNodeWithContentDescription("Teacher").assertIsSelected()
        compose.onNodeWithContentDescription("Quiz").assertIsNotSelected()
    }

    // D022-3: Settings or a destination outside the five leave no destination marked; coming back marks it again.
    @Test
    fun withoutOneOfTheFiveNothingIsMarked() {
        var current by mutableStateOf<TopLevel?>(TopLevel.Library)
        compose.setContent { JustStudyTheme(darkTheme = false) { JsBottomBar(current = current, onSelect = { current = it }) } }
        for (other in listOf(null, TopLevel.Reader)) {
            current = other
            compose.waitForIdle()
            names.forEach { compose.onNodeWithContentDescription(it).assertIsNotSelected() }
            compose.onNodeWithContentDescription("Quiz").performClick()
            compose.waitForIdle()
            compose.onNodeWithContentDescription("Quiz").assertIsSelected()
        }
    }

    // D0212-4: the notch is a hole of the bar's shape (the screen shows through it), not a circle drawn on top.
    @Test
    fun theNotchIsAHoleInTheBar() {
        val bar = notchedBar(w = 1000f, h = 160f, cx = 500f, cy = 5f, r = 70f, f = 20f)
        val region = android.graphics.Region().apply {
            setPath(bar.asAndroidPath(), android.graphics.Region(-200, -200, 1200, 400))
        }
        assertTrue("under the bubble there is no bar", !region.contains(500, 40))
        assertTrue("beside the notch there is bar", region.contains(200, 40))
        assertTrue("below the notch there is bar", region.contains(500, 120))
        assertTrue("nothing above the edge", !region.contains(200, -10))
    }

    // design/barra-media-luna.md 1: the other screens are in the half moon.
    @Test
    fun moreHasOnlyQuizGuideDarkModeAndSettings() {
        val opened = mutableListOf<MoreDestination>()
        compose.setContent { JustStudyTheme(darkTheme = false) { MoreSheetContent(darkMode = false, onDarkMode = {}, onOpen = { opened += it }) } }
        val top = listOf("Quiz Guide", "Dark mode", "Settings").map { compose.onNodeWithText(it).getUnclippedBoundsInRoot().top.value }
        assertEquals(top.sorted(), top)
        for (gone in listOf("Calendar", "Games", "Grammar", "Beta")) compose.onNodeWithText(gone).assertDoesNotExist()
        compose.onNodeWithText("Quiz Guide").performClick()
        compose.onNodeWithText("Settings").performClick()
        assertEquals(listOf(MoreDestination.QuizGuide, MoreDestination.Settings), opened)
    }
}

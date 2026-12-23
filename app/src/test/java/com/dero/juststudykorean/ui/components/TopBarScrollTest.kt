package com.dero.juststudykorean.ui.components

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** D0212-1: a screen whose top bar has no subtitle still scrolls (the bar must not swallow the scroll; found on the phone). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class TopBarScrollTest {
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

    private val list = LazyListState()
    private var taps = 0

    /** Forty rows of 80 dp under the header; the row that starts under it is tappable. */
    private fun show(subtitle: String? = null, fixed: Boolean = false) = compose.setContent {
        JustStudyTheme(darkTheme = false) {
            JsTopBarScreen(
                "Library", "자료실", onMore = {}, onBack = null, subtitle = subtitle,
                fixed = { if (fixed) Text("Fixed", Modifier.height(48.dp).testTag("fixed")) },
            ) { top ->
                LazyColumn(Modifier.testTag("list"), state = list, contentPadding = top) {
                    items(40) { Text("Row $it", Modifier.fillMaxWidth().height(80.dp).clickable { taps++ }) }
                }
            }
        }
    }

    private fun toTheEnd() {
        repeat(12) { compose.onNodeWithTag("list").performTouchInput { swipeUp() } }
        compose.waitForIdle()
    }

    private fun top(text: String) = compose.onNodeWithText(text).fetchSemanticsNode().boundsInRoot.top

    private fun reachesTheEnd(subtitle: String?) {
        show(subtitle)
        toTheEnd()
        assertTrue("the list got to the end: ${list.firstVisibleItemIndex}", !list.canScrollForward && list.firstVisibleItemIndex > 0)
    }

    @Test fun withoutSubtitle() = reachesTheEnd(null)
    @Test fun withSubtitle() = reachesTheEnd("Your songs, only on this phone.")

    @Test
    fun atRestTheContentStartsRightBelowTheHeader() {
        show(fixed = true)
        assertEquals(compose.onNodeWithTag("fixed").fetchSemanticsNode().boundsInRoot.bottom, top("Row 0"), 1f)
        with(compose.density) { assertEquals((64 + 48).dp.toPx(), top("Row 0"), 1f) } // no status bar in Robolectric
    }

    @Test
    fun theTitleKeepsItsSize() {
        show("Your songs, only on this phone.")
        val before = compose.onNodeWithText("Library").fetchSemanticsNode().size
        toTheEnd()
        assertEquals(before, compose.onNodeWithText("Library").fetchSemanticsNode().size)
        assertEquals("the subtitle folds", 0f, compose.onNodeWithText("Your songs, only on this phone.").fetchSemanticsNode().boundsInRoot.height, 0f)
    }

    @Test
    fun whatIsBehindTheHeaderTakesNoTouches() {
        show()
        compose.onNodeWithTag("list").performTouchInput { swipeUp() }
        compose.waitForIdle()
        compose.onRoot().performTouchInput { click(Offset(centerX, 32.dp.toPx())) }
        assertEquals("behind the header", 0, taps)
        compose.onRoot().performTouchInput { click(center) }
        assertEquals("below it", 1, taps)
    }

    @Test
    fun talkBackReadsTheHeaderFirst() {
        show()
        val header = generateSequence(compose.onNodeWithText("Library").fetchSemanticsNode()) { it.parent }
            .first { SemanticsProperties.TraversalIndex in it.config }
        assertEquals(-1f, header.config[SemanticsProperties.TraversalIndex])
    }

    /** design/cabecera-borrosa.md 3: no screen draws the bar by itself. */
    @Test
    fun everyScreenUsesTheSharedHeader() {
        val alone = File("src/main/java").walk().filter { it.extension == "kt" && it.name != "JsTopBar.kt" && "JsTopBar(" in it.readText() }
        assertEquals(emptyList<String>(), alone.map { it.name }.toList())
        assertEquals(23, File("src/main/java").walk().count { it.extension == "kt" && it.name != "JsTopBar.kt" && "JsTopBarScreen(" in it.readText() })
    }
}

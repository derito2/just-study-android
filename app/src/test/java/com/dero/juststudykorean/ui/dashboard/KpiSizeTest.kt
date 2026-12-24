package com.dero.juststudykorean.ui.dashboard

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.progress.ProgressSummary
import com.dero.juststudykorean.data.progress.Today
import com.dero.juststudykorean.data.progress.Weekly
import com.dero.juststudykorean.ui.components.KpiEntry
import com.dero.juststudykorean.ui.components.KpiTag
import com.dero.juststudykorean.ui.components.Lucide
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/** design/kpis-etiqueta.md 1: the four cards always measure the same, and no tag is wider than its card. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class KpiSizeTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    private val day = LocalDate.of(2026, 11, 8)
    private fun ui(streak: Int, seconds: Long, weekly: Weekly) =
        DashboardUi(day, ProgressSummary(0, 0, null, 0, seconds, streak, null, Today(day, 0, 0, null, 0, 0, 0)), weekly, recommended = emptyList())

    @Test
    fun theFourCardsMeasureTheSame() {
        val cases = mapOf(
            "loading" to DashboardUi(day),
            "up and down" to ui(18, 24_000, Weekly(37, 33, 0.84, 0.89, 50, 60, 6_300)),
            "the same" to ui(9, 24_000, Weekly(33, 33, 0.84, 0.84, 50, 60, 3_000)),
            "new" to ui(120, 300, Weekly(5, null, 0.2, null, 5, 0, 300)),
            "nothing" to ui(0, 0, Weekly(0, null, null, null, 0, 0, 0)),
            "long" to ui(1_234, 4_447_140, Weekly(12_345, 3, 1.0, 0.0, 50, 60, 604_740)),
        )
        var shown by mutableStateOf(DashboardUi(day))
        var fontScale by mutableStateOf(1f)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale), LocalFrozenMotion provides true) {
                JustStudyTheme(darkTheme = false) { DashboardContent(shown, onMore = {}, onUnit = {}, onPractice = {}, onAsk = {}, onRetry = {}, photo = false) }
            }
        }
        val heights = listOf(1f, 1.3f).map { scale ->
            fontScale = scale
            val sizes = cases.flatMap { (name, case) ->
                shown = case
                compose.waitForIdle()
                listOf("Study streak. ", "Study time. ", "Words learned this week. ", "Quiz accuracy this week. ").map { card ->
                    val b = compose.onNodeWithContentDescription(card, substring = true).getUnclippedBoundsInRoot()
                    "$name, $card" to (Math.round(b.width.value * 10) to Math.round(b.height.value * 10))
                }
            }
            assertEquals("at $scale: $sizes", 1, sizes.map { it.second }.distinct().size)
            sizes.first().second.second
        }
        assertEquals("80 dp at the normal font", 800, heights[0])
        assertTrue("they grow with the font: $heights", heights[1] > heights[0])
    }

    @Test
    fun studyTimeSaysTheWeekToTalkBack() {
        compose.setContent { CompositionLocalProvider(LocalFrozenMotion provides true) { JustStudyTheme(darkTheme = false) { DashboardContent(ui(2, 24_000, Weekly(0, null, null, null, 0, 0, 0)), onMore = {}, onUnit = {}, onPractice = {}, onAsk = {}, onRetry = {}, photo = false) } } }
        compose.onNodeWithContentDescription("Study time. 6 h 40 min. 0 min this week").assertExists()
        compose.onNodeWithContentDescription("Study streak. 2 days").assertExists()
        compose.onNodeWithContentDescription("Quiz accuracy this week. —. none yet this week").assertExists()
    }

    @Test
    fun noTagIsWiderThanItsCard() {
        val card: Dp = ((411 - 32 - 12) / 2).dp
        var text by mutableStateOf("")
        var fontScale by mutableStateOf(1f)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                JustStudyTheme(darkTheme = false) { Box(Modifier.width(card)) { KpiTag(Lucide.Clock, text, JustStudyTheme.colors.kpiBlue, JustStudyTheme.colors.kpiBlueInk, { KpiEntry.End }, Modifier.testTag("tag")) } }
            }
        }
        for (scale in listOf(1f, 1.3f, 2f)) for (t in listOf("none yet this week", "167 h 59 min this week")) {
            fontScale = scale; text = t
            compose.waitForIdle()
            val width = compose.onNodeWithTag("tag").getUnclippedBoundsInRoot().width
            assertTrue("$t at $scale: $width", width <= card)
            if (scale > 1.3f) continue // at 200 % even 9 sp may not fit: it ends in …
            val layouts = mutableListOf<TextLayoutResult>()
            compose.onNodeWithText(t).fetchSemanticsNode().config.getOrNull(SemanticsActions.GetTextLayoutResult)!!.action!!(layouts)
            assertFalse("$t at $scale is cut", layouts.single().hasVisualOverflow || layouts.single().isLineEllipsized(0))
        }
    }
}

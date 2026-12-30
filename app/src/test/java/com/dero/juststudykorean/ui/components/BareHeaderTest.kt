package com.dero.juststudykorean.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.ui.dashboard.streak.StreakScene
import com.dero.juststudykorean.ui.dashboard.streak.StreakShow
import com.dero.juststudykorean.ui.dashboard.streak.StreakTile
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** D0228: blurring only what sticks out over the content's top looks the same as blurring the whole strip behind the header. */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h300dp-420dpi")
class BareHeaderTest {
    @get:Rule
    val folder = TemporaryFolder()

    @get:Rule(order = 0)
    val activity = RegisterComponentActivity()

    @get:Rule(order = 1)
    val compose = createComposeRule()

    private var bare by mutableStateOf(false)
    private var dark by mutableStateOf(false)

    private fun show(content: @Composable () -> Unit) = compose.setContent {
        CompositionLocalProvider(LocalFrozenMotion provides true) {
            JustStudyTheme(darkTheme = dark) {
                JsTopBarScreen("Dashboard", "대시보드", onMore = {}, onBack = null, bare = { bare }) { top -> Box(Modifier.padding(top).padding(horizontal = 16.dp)) { content() } }
            }
        }
    }

    /** Roborazzi's capture: captureToImage leaves the blurred layer out. */
    private fun pixels(): IntArray {
        val file = folder.root.resolve("$bare.png")
        compose.onRoot().captureRoboImage(file, RoborazziOptions(taskType = RoborazziTaskType.Record))
        val b = BitmapFactory.decodeFile(file.path)
        return IntArray(b.width * b.height).also { b.getPixels(it, 0, b.width, 0, 0, b.width, b.height) }
    }

    /**
     * The most a channel changes where something is blurred, between blurring the whole strip and only what sticks out. Lower down
     * the radius is under 1 px and nothing is blurred: there Robolectric smooths a few edges otherwise with any change of the strip.
     */
    private fun change(): Int {
        bare = false
        val whole = pixels()
        bare = true
        val less = pixels()
        val blurred = (with(compose.density) { 64.dp.toPx() } * 0.93f).toInt() * compose.onRoot().fetchSemanticsNode().size.width
        return (0 until blurred).maxOf { i -> if (whole[i] == less[i]) 0 else listOf(0, 8, 16).maxOf { abs((whole[i] shr it and 255) - (less[i] shr it and 255)) } }
    }

    @Test
    fun theStreakLooksTheSame() {
        var days by mutableIntStateOf(200)
        var scene by mutableStateOf(StreakScene.Frame)
        var seconds by mutableFloatStateOf(0f)
        show { KpiGrid { StreakTile(days, StreakShow({ scene }, { seconds })) } }
        for ((d, n) in listOf(false to 200, true to 2)) for (s in StreakScene.entries) for (t in 5..25 step 10) {
            dark = d; days = n; scene = s; seconds = t / 10f
            val most = change()
            assertTrue("$n days, $s at ${t / 10f} s, dark=$d: $most", most <= 1) // 1 of 255: rounding
        }
    }

    /** What the test above would miss if nothing were blurred here: something 40 dp over the top does change. */
    @Test
    fun whatGoesHigherWouldShow() {
        show { Box(Modifier.offset(y = (-40).dp).fillMaxWidth().height(60.dp).background(Color.Red)) }
        val most = change()
        assertTrue("$most", most > 50)
    }

    /** The radius at any height is the same with less of the strip. */
    @Test
    fun theBlurIsTheSameFunctionOfTheHeight() {
        val (zone, height) = 100.dp to 116.dp
        fun radius(skipped: Int, y: Float): Float {
            val stops = headerBlur(zone, skipped.dp, height - skipped.dp).map { (at, blur) -> at * (height.value - skipped) + skipped to blur.value }
            val next = stops.indexOfFirst { it.first >= y }.takeIf { it >= 0 } ?: return stops.last().second
            if (next == 0) return stops[0].second
            val (a, b) = stops[next - 1] to stops[next]
            return a.second + (b.second - a.second) * (y - a.first) / (b.first - a.first)
        }
        assertEquals(14f, radius(0, 0f), 0.001f)
        for (skipped in listOf(30, 45, 84)) for (y in skipped..116) assertEquals("$skipped, $y", radius(0, y.toFloat()), radius(skipped, y.toFloat()), 0.001f)
    }
}

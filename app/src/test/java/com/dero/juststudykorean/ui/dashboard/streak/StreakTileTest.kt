package com.dero.juststudykorean.ui.dashboard.streak

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.ui.components.KpiGrid
import com.dero.juststudykorean.ui.components.StatTile
import com.dero.juststudykorean.ui.navigation.LocalPeeking
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.DarkJustStudyColors
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LightJustStudyColors
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.random.Random

/** The Study streak's card with Deung: design/racha-deung/RACHA_DEUNG.md. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class StreakTileTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    private val days = listOf(2, 7, 15, 30, 50, 70, 100, 150, 200)

    private fun capture(name: String, dark: Boolean, cards: List<Triple<Int, StreakScene, Float>>) = captureRoboImage("src/test/screenshots/$name.png") {
        JustStudyTheme(darkTheme = dark) {
            Box(Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp).padding(bottom = 16.dp)) {
                KpiGrid { cards.forEach { (days, scene, t) -> StreakTile(days, StreakShow({ scene }, { t })) } }
            }
        }
    }

    /** The nine levels, still, with Deung at the right; in the center: dashboard_streaks. */
    @Test fun levelsAtTheRight() = capture("streak_right", false, days.map { Triple(it, StreakScene.Frame, STREAK_END) })
    @Test fun levelsAtTheRightDark() = capture("streak_right_dark", true, days.map { Triple(it, StreakScene.ZipLine, STREAK_END) })

    private val halfway = StreakScene.entries.flatMap { listOf(Triple(50, it, .7f), Triple(200, it, 1.25f)) }
    @Test fun scenesHalfway() = capture("streak_scenes", false, halfway)
    @Test fun scenesHalfwayDark() = capture("streak_scenes_dark", true, halfway)

    /** Whatever the scene, the level and the font, the card measures the same and its two texts are in the middle. */
    @Test
    fun theTextsAreAlwaysInTheMiddle() {
        var streak by mutableIntStateOf(2)
        var scene by mutableStateOf(StreakScene.Pendulum)
        var font by mutableFloatStateOf(1f)
        var dark by mutableStateOf(false)
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, font)) {
                JustStudyTheme(darkTheme = dark) {
                    Column {
                        StreakTile(streak, StreakShow({ scene }, { STREAK_END }), modifier = Modifier.width(183.5.dp).heightIn(min = 80.dp).testTag("card"))
                        StatTile("Study time", "6 h", Modifier.width(183.5.dp).heightIn(min = 80.dp).testTag("other"), week = "5 min this week")
                    }
                }
            }
        }
        for (scale in listOf(1f, 1.1f, 1.3f)) {
            font = scale
            val heights = mutableMapOf<Int, String>()
            for (n in listOf(2, 11, 66, 99, 200, 1_111)) for (s in StreakScene.entries) {
                streak = n; scene = s; dark = n % 2 == 0
                compose.waitForIdle()
                val card = compose.onNodeWithTag("card")
                heights[Math.round(card.getUnclippedBoundsInRoot().height.value * 10)] = "$n, $s"
                val image = card.captureToImage().asAndroidBitmap()
                val density = image.width / 183.5f
                val colors = if (dark) DarkJustStudyColors else LightJustStudyColors
                val figure = (if (dark) 0xFFF8FAFC else 0xFF252B2F).toInt()
                val title = streakInk(streakLevel(n), colors, dark).ink.toArgb()
                val titleEnds = (12 + 16 * scale) * density
                fun middle(color: Int, from: Float, to: Float): Float {
                    val xs = (from.toInt() until to.toInt()).flatMap { y -> (0 until image.width).filter { x -> image.getPixel(x, y) == color && x > 14 * density && x < image.width - 14 * density } }
                    assertTrue("$n, $s at $scale: no text", xs.isNotEmpty())
                    return (xs.min() + xs.max()) / 2f / density - 183.5f / 2
                }
                assertTrue("$n, $s at $scale: the title is ${middle(title, 11 * density, titleEnds)} dp off", abs(middle(title, 11 * density, titleEnds)) < 1.5f)
                val below = middle(figure, titleEnds + density, image.height - 24 * density)
                assertTrue("$n, $s at $scale: the figure is $below dp off", abs(below) < 2.5f)
                // The biggest fire, at 200 days, reaches 26 dp over the bottom: the digits end before.
                val lowest = (0 until image.height).last { y -> (-7..7).any { image.getPixel((image.width / 2 + it * density).toInt(), y) == figure } }
                assertTrue("$n, $s at $scale: the digits end ${(image.height - lowest) / density} dp over the bottom", (image.height - lowest) / density >= 26f)
            }
            if (scale == 1f) heights[Math.round(compose.onNodeWithTag("other").getUnclippedBoundsInRoot().height.value * 10)] = "the other cards"
            assertEquals("at $scale: $heights", 1, heights.size)
        }
    }

    @Test
    fun talkBackHearsTheSame() {
        compose.setContent { JustStudyTheme(darkTheme = false) { StreakTile(1, StreakShow({ StreakScene.Eats }, { 1f })) } }
        compose.onNodeWithContentDescription("Study streak. 1 day").assertExists()
    }

    private val lot = StreakLot(Random(5))
    private var ready by mutableStateOf(false)
    private var peeking by mutableStateOf(false)
    private var frozen by mutableStateOf(false)
    private lateinit var show: StreakShow

    private fun follow() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalPeeking provides peeking, LocalFrozenMotion provides (frozen || peeking)) {
                JustStudyTheme(darkTheme = false) { show = rememberStreakShow(ready, scenes = true, lot = lot); StreakTile(50, show) }
            }
        }
        pass(100)
    }

    /** The states above are written outside any frame: waitForIdle tells them to the composition. */
    private fun pass(ms: Long) { compose.waitForIdle(); compose.mainClock.advanceTimeBy(ms); compose.waitForIdle() }

    @Test
    fun itWaitsForTheDataPlaysOnceAndStays() {
        lot.at(home = true)
        val scene = lot.next
        follow()
        pass(1_000)
        assertEquals("nothing moves without data, or under the splash", scene to 0f, show.scene to show.seconds)
        ready = true
        pass(1_000)
        assertEquals(scene, show.scene)
        assertTrue("${show.seconds}", show.seconds in .7f..1.1f)
        assertNotEquals("spent", scene, lot.next)
        pass(2_000)
        assertEquals(scene to STREAK_END, show.scene to show.seconds)
        ready = false; pass(200); ready = true; pass(500)
        assertEquals("new data plays nothing", scene to STREAK_END, show.scene to show.seconds)
        compose.mainClock.autoAdvance = true
        val before = compose.mainClock.currentTime
        compose.waitForIdle()
        assertTrue("and no more frames are asked for", compose.mainClock.currentTime - before < 100)
        lot.at(home = false); lot.at(home = true)
        compose.mainClock.autoAdvance = false
        pass(500)
        assertNotEquals("coming back plays another", scene, show.scene)
    }

    @Test
    fun theNeighbourShowsTheNextOneWithoutSpendingIt() {
        lot.at(home = false)
        ready = true; peeking = true
        val scene = lot.next
        follow()
        pass(3_000)
        assertEquals("still, on its first frame", scene to 0f, show.scene to show.seconds)
        lot.at(home = true); peeking = false // it lands
        pass(500)
        assertEquals(scene, show.scene)
        assertTrue(show.seconds > 0)
        pass(3_000)
        lot.at(home = false); peeking = true
        pass(100)
        assertEquals("leaving again: the one after, waiting", lot.next to 0f, show.scene to show.seconds)
    }

    @Test
    fun removeAnimationsShowsThePendulumStill() {
        frozen = true; ready = true
        lot.at(home = true)
        val next = lot.next
        follow()
        pass(1_000)
        assertEquals(StreakScene.Pendulum to STREAK_END, show.scene to show.seconds)
        assertEquals("no lottery", next, lot.next)
    }
}

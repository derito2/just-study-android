package com.dero.juststudykorean.ui.components

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.runAndroidComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.ui.quiz.QuizGuideScreen
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.flashcards.ChannelToleranceComparator
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** design/barra-media-luna.md: the half moon half way, clicking into place, open, without animations and at 130 %. */
/** The trembling icons are pictures turned a few degrees: Linux smooths their edges up to 21 of 255 unlike the Mac. */
@OptIn(ExperimentalRoborazziApi::class)
private val Turned = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(imageComparator = ChannelToleranceComparator(maxSteps = 24), changeThreshold = 0.0001f))

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class HalfMoonScreenshotTest {
    @get:Rule val activity = RegisterComponentActivity()

    private fun snap(name: String, fontScale: Float = 1f, current: BarDestination = BarDestination.Library, order: List<String> = emptyList(), options: RoborazziOptions = RoborazziOptions(), then: MoonState.() -> Unit = {}, set: MoonState.() -> Unit) = listOf(false, true).forEach { dark ->
        runAndroidComposeUiTest<ComponentActivity> {
            val moon = MoonState(BarDestination.order(order))
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    JustStudyTheme(darkTheme = dark) {
                        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                            QuizGuideScreen(onMore = {})
                            JsBottomBar(current.target, onSelect = {}, Modifier.align(Alignment.BottomCenter), moon)
                            HalfMoon(moon, current, leaving = false, onOpen = {})
                        }
                    }
                }
            }
            waitForIdle()
            runOnIdle { moon.set() }
            waitForIdle()
            runOnIdle { moon.then() }
            waitForIdle()
            onRoot().captureRoboImage("src/test/screenshots/moon_$name${if (dark) "_dark" else ""}.png", options)
        }
    }

    // The same picture as the bar, so nothing jumps when one takes the other's place.
    @Test fun closed() = snap("closed") { freeze(0f) }
    @Test fun half() = snap("half") { freeze(0.62f, bulge = 16f) }
    @Test fun click() = snap("click") { freeze(1f, clock = 0.05f) }
    // D022-15: Music Study held over Quiz, and the bar with the new order.
    @Test fun lifted() = snap("lifted", options = Turned, then = {
        turnBy(2); repeat(120) { advance(1 / 60f) }
        lift(12, 206f, 782f); carry(292f, 640f); repeat(30) { advance(1 / 60f) }
        hold()
    }) { freeze(1f) }
    @Test fun closedInAnotherOrder() = snap("order_130", fontScale = 1.3f, current = BarDestination.Listening, order = listOf("dash", "listening", "grammarlab", "mistakes", "games")) {}
    @Test fun open() = snap("open") { openAll() }
    @Test fun open130() = snap("open_130", fontScale = 1.3f, current = BarDestination.Mistakes) { openAll() }

    @Test
    fun openWithoutAnimations() {
        val resolver = ApplicationProvider.getApplicationContext<android.app.Application>().contentResolver
        Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        try { snap("open_reduce") { openAll() } } finally { Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) }
    }
}

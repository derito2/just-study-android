package com.dero.juststudykorean.ui.splash

import android.provider.Settings
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** design/splash.md. Rive cannot start on the JVM, so this is also the "no Rive" case: the splash still comes and goes. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class SplashOverlayTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    private fun show() {
        compose.mainClock.autoAdvance = false
        compose.setContent { SplashOverlay(dark = false) }
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
    }

    /** How long it stays from here, in the test clock. */
    private fun untilGone(): Long {
        val from = compose.mainClock.currentTime
        while (splashCovers && compose.mainClock.currentTime - from < 6_000) { compose.mainClock.advanceTimeBy(16); compose.waitForIdle() }
        return compose.mainClock.currentTime - from
    }

    @Test
    fun theSevenScenesAreInTheAssets() {
        assertEquals(SplashScenes.keys.map { "$it.riv" }, File("src/main/assets/splash").list()!!.sorted())
        assertTrue(SplashScenes.values.all { it in 2_283..2_900 })
    }

    @Test
    fun withoutRiveItIsReadAloudAndGoesByItself() {
        show()
        compose.onNodeWithContentDescription("Just Study Korean, by DERO").assertIsDisplayed()
        assertTrue(splashCovers)
        assertTrue("it never holds the app back", untilGone() < 4_000)
        assertFalse(splashCovers)
    }

    /** Seen on the OPPO: the Dashboard and the screen beside it were made behind the scene, and it jerked. */
    @Test
    fun theAppBehindWaitsForTheLastFrame() {
        show()
        assertTrue("moving", splashPlays)
        while (splashPlays && compose.mainClock.currentTime < 6_000) { compose.mainClock.advanceTimeBy(16); compose.waitForIdle() }
        assertTrue("the splash still covers what comes in", splashCovers)
        untilGone()
        assertFalse(splashPlays)
    }

    @Test
    fun aTapClosesIt() {
        show()
        compose.onNodeWithContentDescription("Just Study Korean, by DERO").performTouchInput { click() }
        assertTrue("at once: not at the end of the scene", untilGone() < 700)
    }

    @Test
    fun withRemoveAnimationsItStaysStillAndGoes() {
        Settings.Global.putFloat(ApplicationProvider.getApplicationContext<android.content.Context>().contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        show()
        assertTrue("still there after 0.5 s", splashCovers)
        assertTrue(untilGone() in 1_100L..4_000L)
    }
}

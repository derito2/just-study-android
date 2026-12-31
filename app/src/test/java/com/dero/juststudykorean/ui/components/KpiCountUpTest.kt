package com.dero.juststudykorean.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.ui.splash.SplashOverlay
import com.dero.juststudykorean.ui.splash.splashCovers
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** design/kpis-etiqueta.md 3 (M-5): the KPIs come in once, when the data arrives, only the first time after the app starts. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class KpiCountUpTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()
    private var clock: () -> Float = { -1f }
    private var compositions = 0

    @Before fun freshLaunch() { KpiCountUp.reset() }

    private fun advance(ms: Long) { compose.mainClock.advanceTimeBy(ms); compose.waitForIdle() }

    @Test
    fun itWaitsForTheDataAndRunsOnceWithoutRecomposing() {
        var ready by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setContent { JustStudyTheme(darkTheme = false) { clock = rememberKpiClock(ready); compositions++ } }
        advance(1_000)
        assertEquals("loading: it waits", 0f, clock())
        ready = true
        repeat(5) { advance(16) }
        val before = compositions
        advance(600)
        assertTrue("running: ${clock()}", clock() in 500f..750f)
        assertEquals("drawing only", before, compositions)
        advance(3_000)
        assertEquals(KpiEntry.End, clock())
        ready = false; advance(100); ready = true; advance(100)
        assertEquals("the data again: nothing repeats", KpiEntry.End, clock())
    }

    @Test
    fun afterTheDashboardHasShownItItIsThereAtOnce() {
        KpiCountUp.consume()
        compose.mainClock.autoAdvance = false
        compose.setContent { JustStudyTheme(darkTheme = false) { clock = rememberKpiClock(true) } }
        advance(16)
        assertEquals(KpiEntry.End, clock())
    }

    /** Seen on the OPPO: the data arrives before the splash goes, and the whole entry ran behind it. */
    @Test
    fun itWaitsForTheSplashToGo() {
        compose.mainClock.autoAdvance = false
        compose.setContent { JustStudyTheme(darkTheme = false) { clock = rememberKpiClock(ready = !splashCovers); SplashOverlay(dark = false) } }
        advance(1_500)
        assertTrue("the splash is there", splashCovers)
        repeat(60) { if (splashCovers) { assertEquals("behind the splash: it waits", 0f, clock()); advance(50) } }
        advance(100)
        assertTrue("gone: ${clock()}", !splashCovers && clock() in 1f..200f)
    }

    @Test
    fun theTimesOfTheSheet() {
        assertEquals("second digit, 90 ms later", 0f, KpiEntry.roll(90f, 1))
        assertEquals(1f, KpiEntry.roll(1_090f, 1))
        assertEquals("the tag waits 500 ms", 0f, KpiEntry.tag(500f))
        assertTrue("and goes a little over 1", KpiEntry.tag(750f) > 1f)
        assertEquals(1f, KpiEntry.tag(950f))
        assertEquals(listOf(0f, 1f, 0f, 1f, 0f), listOf(1_000f, 1_350f, 1_700f, 2_050f, KpiEntry.End).map { Math.round(KpiEntry.arrow(it) * 1_000) / 1_000f })
        // At the end every digit of a five-digit figure, the tag and the arrow are in place.
        assertEquals(listOf(1f, 1f), listOf(KpiEntry.roll(KpiEntry.End, 4), KpiEntry.tag(KpiEntry.End)))
    }
}

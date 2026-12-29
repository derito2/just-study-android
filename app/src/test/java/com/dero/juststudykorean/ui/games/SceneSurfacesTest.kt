package com.dero.juststudykorean.ui.games

import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.games.stage.Surfaces
import com.dero.juststudykorean.ui.games.stage.rememberSurfaces
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** D0225-1: the scene is never without a surface, and only one of the two plays, also when the change turns back half way. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class SceneSurfacesTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    private var full by mutableFloatStateOf(1f)
    private val seen = mutableListOf<Surfaces>()
    private var ready = 0

    private fun start(at: Float) {
        full = at
        compose.mainClock.autoAdvance = false
        compose.setContent { val s = rememberSurfaces({ full }) { ready++ }; SideEffect { seen += s } }
        compose.mainClock.advanceTimeByFrame()
    }

    private fun to(value: Float, frames: Int) { full = value; repeat(frames) { compose.mainClock.advanceTimeByFrame(); compose.waitForIdle() } }

    private val strip = Surfaces(strip = true, whole = false, stripPlays = true)
    private val whole = Surfaces(strip = false, whole = true, stripPlays = false)

    @Test
    fun eachSizeHasItsOwnSurface() {
        start(1f)
        assertEquals(listOf(whole), seen)
        to(0.5f, 10)
        assertEquals("still the whole screen while it shrinks", whole, seen.last())
        to(0f, 10)
        assertEquals(listOf(whole, whole.copy(strip = true), strip), seen.distinct())
        to(0.1f, 10)
        assertEquals("the strip plays until the other one is ready", strip.copy(whole = true), seen.distinct()[3])
        assertEquals(whole, seen.last())
        assertEquals(2, ready)
    }

    @Test
    fun turningBackHalfWayKeepsTheOneThatPlayed() {
        start(0f)
        to(0.2f, 2)
        assertEquals(strip.copy(whole = true), seen.last())
        to(0f, 10)
        assertEquals(strip, seen.last())
        assertTrue("the strip never stopped", seen.all { it.stripPlays && it.strip })
    }
}

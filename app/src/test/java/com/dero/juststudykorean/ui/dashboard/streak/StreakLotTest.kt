package com.dero.juststudykorean.ui.dashboard.streak

import com.dero.juststudykorean.ui.navigation.AppNavState
import com.dero.juststudykorean.ui.navigation.MoreDestination
import com.dero.juststudykorean.ui.navigation.Screen
import com.dero.juststudykorean.ui.navigation.TopLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** design/racha-deung/RACHA_DEUNG.md 1 and 4: the levels, the lottery and what counts as entering the Dashboard. */
class StreakLotTest {
    @Test
    fun everyStreakIsInItsLevel() {
        val days = listOf(0, 1, 6, 7, 14, 15, 29, 30, 49, 50, 69, 70, 99, 100, 149, 150, 199, 200, 1_234)
        assertEquals(listOf(0, 0, 0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 7, 7, 8, 8), days.map(::streakLevel))
    }

    @Test
    fun theSevenComeOutBeforeAnyRepeats() {
        val lot = StreakLot(Random(1))
        val seen = List(7_000) { lot.play(scene = true); lot.current }
        for ((a, b) in seen.zipWithNext()) assertNotEquals(a, b)
        for (round in seen.chunked(7)) assertEquals(StreakScene.entries.toSet(), round.toSet())
        assertTrue("the order changes", seen.chunked(7).distinct().size > 100)
    }

    @Test
    fun underSevenDaysNoSceneIsSpent() {
        val lot = StreakLot(Random(1))
        val next = lot.next
        lot.at(home = true)
        lot.play(scene = false)
        assertEquals(next, lot.next)
        assertFalse(lot.entered)
    }

    /** [streakLot] is the app's: each step says whether the Dashboard was entered. */
    private fun entered(step: () -> Unit): Boolean {
        step()
        return streakLot.entered.also { streakLot.play(scene = false) }
    }

    @Test
    fun whatCountsAsEntering() {
        streakLot.at(home = false)
        lateinit var nav: AppNavState
        assertTrue("opening the app", entered { nav = AppNavState(TopLevel.Dashboard, emptyMap()) })
        assertFalse("the activity made again (rotation, theme)", entered { nav = AppNavState(TopLevel.Dashboard, emptyMap()) })
        assertFalse("tapping Dash on the Dashboard", entered { nav.select(TopLevel.Dashboard) })
        assertFalse("leaving", entered { nav.select(TopLevel.Library) })
        assertTrue("tapping Dash, or a slide that lands", entered { nav.select(TopLevel.Dashboard) })
        nav.select(TopLevel.Quiz)
        assertTrue("Back from a tab", entered { nav.back() })
        assertFalse("Settings over the Dashboard", entered { nav.open(MoreDestination.Settings) })
        assertTrue("Back from Settings", entered { nav.back() })
        assertFalse("a study session", entered { nav.push(TopLevel.Flashcards, Screen.Study(1, "Deck")) })
        assertFalse("Back to its tab", entered { nav.back() })
        assertTrue(entered { nav.back() })
    }
}

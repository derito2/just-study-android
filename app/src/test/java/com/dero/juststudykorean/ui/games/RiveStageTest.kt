package com.dero.juststudykorean.ui.games

import com.dero.juststudykorean.ui.games.stage.BeomPose
import com.dero.juststudykorean.ui.games.stage.RiveInput.Fire
import com.dero.juststudykorean.ui.games.stage.RiveInput.Flag
import com.dero.juststudykorean.ui.games.stage.RiveInput.Num
import com.dero.juststudykorean.ui.games.stage.StageDirector
import com.dero.juststudykorean.ui.games.stage.StageEvent
import com.dero.juststudykorean.ui.games.stage.riveInputs
import com.dero.juststudykorean.ui.games.stage.riveLanterns
import com.dero.juststudykorean.ui.games.stage.riveStreak
import com.dero.juststudykorean.ui.games.stage.streakEvents
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Phase 19C (D19-24): the 16's events in the director, and what the Rive scene receives. */
class RiveStageTest {
    private fun numbers(n: Float) = listOf(Num("beom/fire", n), Num("deung/fire", n), Num("dal/fire", n), Num("fire/streak", n))

    @Test
    fun theStreakWritesTheSameNumberToTheWholeCast() {
        for (n in listOf(2, 3, 15, 16, 17)) {
            val inputs = riveStreak(n - 1, n, lost = false)
            assertEquals(numbers(n.toFloat()) + Flag("deung/streakFlame", n >= 3), inputs)
        }
    }

    @Test
    fun losingDousesFirstThenTheStreakIsZero() {
        assertEquals(listOf(Fire("fire/lost")) + numbers(0f) + Flag("deung/streakFlame", false), riveStreak(5, 0, lost = true))
        assertEquals(
            listOf(Fire("fire/lostBig"), Fire("deung/lostBig"), Fire("beom/lost")) + numbers(0f) + Flag("deung/streakFlame", false),
            riveStreak(16, 0, lost = true),
        )
        assertEquals(numbers(0f) + Flag("deung/streakFlame", false), riveStreak(1, 0, lost = true)) // nothing burning
        assertEquals(numbers(0f) + Flag("deung/streakFlame", false), riveStreak(9, 0, lost = false)) // a new session
    }

    @Test
    fun sixteenRunsAndLosingThereLeavesItWetUntilThree() {
        val d = StageDirector()
        val send = { prev: Int, n: Int, lost: Boolean -> streakEvents(prev, n, lost).forEach { d.handle(it, 0f, BeomPose.Rest) } }
        assertEquals(listOf<StageEvent>(StageEvent.Stage16), streakEvents(15, 16, lost = false))
        assertTrue(streakEvents(16, 17, lost = false).isEmpty())
        send(15, 16, false); assertTrue(d.run16)
        send(16, 17, false); assertTrue(d.run16)
        assertTrue(StageEvent.StreakLostBig in streakEvents(17, 0, lost = true))
        assertFalse(StageEvent.StreakLostBig in streakEvents(5, 0, lost = true))
        send(17, 0, true); assertFalse(d.run16); assertTrue(d.wet)
        send(0, 1, false); send(1, 2, false); assertTrue(d.wet) // still wet at 0–2
        send(2, 3, false); assertFalse(d.wet) // the flame lights at 3
        send(3, 0, true); assertFalse(d.wet) // losing before 16: as today
    }

    @Test
    fun dalLaughsWithBeomAndDeungAndMotionOffKeepsTheStillLaugh() {
        assertTrue(StageEvent.DalLaughs in streakEvents(5, 0, lost = true))
        assertEquals(listOf(Fire("dal/laugh"), Fire("beom/glance"), Fire("deung/defend")), riveInputs(StageEvent.DalLaughs, still = false))
        assertEquals(listOf(Fire("dal/laugh")), riveInputs(StageEvent.DalLaughs, still = true))
        assertEquals(listOf(Fire("dal/settle")), riveInputs(StageEvent.NextRound, still = true)) // LaughStill goes with the card
        assertEquals(listOf(Fire("beom/next")), riveInputs(StageEvent.NextRound, still = false)) // the tail goes on (dal-risa.md)
    }

    @Test
    fun aFingerLooksAndMotionOffHasNoGestures() {
        assertEquals(listOf(Flag("beom/attention", true), Flag("deung/attention", true), Num("beom/look", 8f)), riveInputs(StageEvent.Touch(1f), still = false))
        for (e in listOf(StageEvent.Touch(0f), StageEvent.RoundWon, StageEvent.RoundLost, StageEvent.PieceCorrect, StageEvent.Streak(5))) {
            assertTrue(e.toString(), riveInputs(e, still = true).isEmpty())
        }
        assertEquals(listOf(Fire("beom/streak"), Fire("dal/settle")), riveInputs(StageEvent.Streak(10), still = false))
        assertTrue(riveInputs(StageEvent.Streak(3), still = false).isEmpty()) // 3 only lights Deung's flame
    }

    @Test
    fun lanternsShowThreeToFiveAndTheLastOneTrembles() {
        val hangman = riveLanterns(3 to 1)
        assertTrue(Num("lanterns", 3f) in hangman)
        assertTrue(Flag("l1/lit", true) in hangman && Flag("l2/lit", false) in hangman)
        assertTrue(Flag("l1/last", true) in hangman && Flag("deung/nervous", true) in hangman)
        val recall = riveLanterns(5 to 5)
        assertTrue(Num("lanterns", 5f) in recall && Flag("l5/lit", true) in recall && Flag("l1/last", false) in recall)
        assertTrue(Num("lanterns", 0f) in riveLanterns(null))
    }
}

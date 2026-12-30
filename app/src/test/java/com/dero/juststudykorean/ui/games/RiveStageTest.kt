package com.dero.juststudykorean.ui.games

import com.dero.juststudykorean.ui.games.stage.BeomPose
import com.dero.juststudykorean.ui.games.stage.RiveInput
import com.dero.juststudykorean.ui.games.stage.RiveInput.Fire
import com.dero.juststudykorean.ui.games.stage.RiveInput.Flag
import com.dero.juststudykorean.ui.games.stage.RiveInput.Num
import com.dero.juststudykorean.ui.games.stage.RiveSink
import com.dero.juststudykorean.ui.games.stage.StageDirector
import com.dero.juststudykorean.ui.games.stage.StageEvent
import com.dero.juststudykorean.ui.games.stage.riveInputs
import com.dero.juststudykorean.ui.games.stage.riveLanterns
import com.dero.juststudykorean.ui.games.stage.riveStreak
import com.dero.juststudykorean.ui.games.stage.Opening
import com.dero.juststudykorean.ui.games.stage.ending
import com.dero.juststudykorean.ui.games.stage.opening
import com.dero.juststudykorean.ui.games.stage.riveCast
import com.dero.juststudykorean.ui.games.stage.riveFull
import com.dero.juststudykorean.ui.games.stage.streakEvents
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Phase 19C (D19-24): the 16's events in the director, and what the Rive scene receives. */
class RiveStageTest {
    private fun numbers(n: Float) = listOf(Num("beom/fire", n), Num("deung/fire", n), Num("dal/fire", n), Num("fire/streak", n))

    @Test
    fun theStreakWritesTheSameNumberToTheWholeCast() {
        for (n in 1..17) {
            val inputs = riveStreak(n - 1, n, lost = false)
            assertEquals(numbers(n.toFloat()) + Flag("deung/streakFlame", n >= 3), inputs)
        }
    }

    @Test
    fun losingDousesFirstThenTheStreakIsZero() {
        val out = numbers(0f) + Flag("deung/streakFlame", false)
        assertEquals(listOf(Fire("fire/lost")) + out, riveStreak(2, 0, lost = true))
        for (n in listOf(3, 5, 15)) assertEquals(listOf(Fire("fire/lost"), Fire("deung/lost")) + out, riveStreak(n, 0, lost = true)) // he shouts
        assertEquals(
            listOf(Fire("fire/lostBig"), Fire("deung/lostBig"), Fire("beom/lost")) + numbers(0f) + Flag("deung/streakFlame", false),
            riveStreak(16, 0, lost = true),
        )
        assertEquals(numbers(3f) + Flag("deung/streakFlame", true), riveStreak(0, 3, lost = false)) // relit after the big douse: no trigger
        assertEquals(numbers(0f) + Flag("deung/streakFlame", false), riveStreak(1, 0, lost = true)) // nothing burning
        assertEquals(numbers(0f) + Flag("deung/streakFlame", false), riveStreak(9, 0, lost = false)) // a new session
    }

    /** D0218-4: in the big douse Beom hears it 300 ms later, `lost` first (or the .riv soaks him at once); otherwise, and with motion off, all at once. */
    @OptIn(ExperimentalCoroutinesApi::class) // currentTime
    @Test
    fun beomGetsWetWhenTheWaterFalls() = runTest {
        val got = mutableListOf<Pair<Long, List<RiveInput>>>()
        fun sink(still: Boolean) = RiveSink(still) { got += currentTime to it }
        sink(still = false).streak(16, 0, lost = true)
        assertEquals(listOf(0L, 300L), got.map { it.first })
        assertEquals(listOf(Fire("beom/lost"), Num("beom/fire", 0f)), got[1].second)
        assertEquals(riveStreak(16, 0, lost = true).toSet(), (got[0].second + got[1].second).toSet())
        got.clear(); sink(still = true).streak(16, 0, lost = true); sink(still = true).streak(9, 0, lost = true); sink(still = false).streak(16, 17, lost = false)
        assertEquals(listOf(riveStreak(16, 0, lost = true), riveStreak(9, 0, lost = true), riveStreak(16, 17, lost = false)), got.map { it.second })
    }

    /** He glances at Dal's laugh, but not soaked (the glance hides his wet face), nor at a new session. */
    @Test
    fun beomGlancesAtDalUnlessHeIsSoaked() = runTest {
        suspend fun glances(prev: Int, lost: Boolean): Int {
            val got = mutableListOf<RiveInput>(); RiveSink(still = false) { got += it }.streak(prev, 0, lost); return got.count { it == Fire("beom/glance") }
        }
        assertEquals(listOf(0, 1, 1, 0, 0), listOf(glances(1, true), glances(2, true), glances(15, true), glances(16, true), glances(9, false)))
    }

    /** D0218-3: four right pieces in a row are one round: Deung only holds his laugh when it is won. */
    @Test
    fun deungLaughsWhenTheRoundIsWon() {
        assertEquals(listOf(Fire("dal/settle")), riveInputs(StageEvent.PieceCorrect, still = false))
        assertTrue(Fire("deung/correct") in riveInputs(StageEvent.RoundWon, still = false))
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
        assertEquals(listOf(Fire("dal/laugh"), Fire("deung/defend")), riveInputs(StageEvent.DalLaughs, still = false))
        assertEquals(listOf(Fire("dal/laugh")), riveInputs(StageEvent.DalLaughs, still = true))
        assertEquals(listOf(Fire("dal/settle")), riveInputs(StageEvent.NextRound, still = true)) // LaughStill goes with the card
        assertEquals(listOf(Fire("beom/next")), riveInputs(StageEvent.NextRound, still = false)) // the tail goes on (dal-risa.md)
    }

    @Test
    fun aFingerLooksAndMotionOffHasNoGestures() {
        assertEquals(listOf(Flag("beom/attention", true), Flag("deung/attention", true), Num("beom/look", 8f), Num("deung/mirada", 1f)), riveInputs(StageEvent.Touch(1f), still = false))
        for (e in listOf(StageEvent.Touch(0f), StageEvent.RoundWon, StageEvent.RoundLost, StageEvent.PieceCorrect, StageEvent.Streak(5))) {
            assertTrue(e.toString(), riveInputs(e, still = true).isEmpty())
        }
        assertEquals(listOf(Fire("beom/streak"), Fire("dal/settle")), riveInputs(StageEvent.Streak(10), still = false))
        assertTrue(riveInputs(StageEvent.Streak(3), still = false).isEmpty()) // 3 only lights Deung's flame
    }

    @Test
    fun theChancesAreThreeBuildings() {
        val hangman = riveLanterns(3 to 1, before = 0, still = false)
        assertTrue(Num("lanterns", 3f) in hangman)
        assertTrue(Flag("l1/lit", true) in hangman && Flag("l2/lit", false) in hangman)
        assertTrue(Flag("deung/nervous", true) in hangman && Flag("l1/still", false) in hangman)
        // D0221: without chances they go as they are: switching them off would play the lost chance on the way out.
        val none = riveLanterns(null, before = 3, still = false)
        assertTrue(Num("lanterns", 0f) in none && none.none { it.path.endsWith("/lit") })
        // Motion off: straight to the last frame, told before what changes.
        val frozen = riveLanterns(3 to 2, before = 3, still = true)
        assertTrue(frozen.indexOf(Flag("l3/still", true)) < frozen.indexOf(Flag("l3/lit", false)))
        // D0219-4: Beom worries when they go out down to one; not with motion off.
        fun worries(before: Int, now: Int, still: Boolean = false) = Fire("beom/lastLife") in riveLanterns(3 to now, before, still)
        assertTrue(worries(2, 1))
        assertFalse(worries(0, 1)); assertFalse(worries(3, 2)); assertFalse(worries(1, 0)); assertFalse(worries(2, 1, still = true))
    }

    /** D19-20: ready within ~300 ms → A8; later (or not yet at 300 ms) → asleep, then awake. Never both. */
    @Test
    fun theOpeningDecidesAtThreeHundredMilliseconds() {
        assertEquals(null, opening(readyMs = null, nowMs = 120)) // too soon to say
        assertEquals(Opening.Enter, opening(readyMs = 80, nowMs = 80))
        assertEquals(Opening.Enter, opening(readyMs = 300, nowMs = 300))
        assertEquals(Opening.Asleep, opening(readyMs = null, nowMs = 300))
        assertEquals(Opening.Asleep, opening(readyMs = 301, nowMs = 301))
        assertEquals(Opening.Asleep, opening(readyMs = 2_000, nowMs = 2_000))

        fun flags(cast: Opening?, entering: Boolean, ready: Boolean) = riveCast(cast, entering, ready).associate { (it as Flag).path to it.value }
        val away = flags(Opening.Enter, entering = true, ready = true)
        assertEquals(false, away["beom/present"]); assertEquals(true, away["beom/awake"]) // off stage until A8, never asleep
        val a8 = flags(Opening.Enter, entering = false, ready = true)
        assertEquals(true, a8["beom/present"]); assertEquals(true, a8["deung/present"])
        val asleep = flags(Opening.Asleep, entering = true, ready = false)
        assertEquals(true, asleep["beom/present"]); assertEquals(false, asleep["beom/awake"]); assertEquals(false, asleep["dal/awake"])
        val awake = flags(Opening.Asleep, entering = false, ready = true) // present all along: A8 never plays
        assertEquals(true, awake["beom/present"]); assertEquals(true, awake["deung/awake"]); assertEquals(true, awake["dal/awake"])
        val undecided = flags(null, entering = true, ready = false) // not shown yet: on stage, so going asleep never plays A8
        assertTrue(undecided.values.all { it })
        val noOpening = flags(Opening.Enter, entering = false, ready = false)
        assertTrue(noOpening.values.all { it })
    }

    /** D19-16: ≥ 60 % won, fewer, and no rounds each get their own A10; motion off only keeps Dal's face. */
    @Test
    fun theEndPicksOneOfThreeEndings() {
        assertEquals(1, ending(rounds = 10, won = 6))
        assertEquals(1, ending(rounds = 5, won = 5))
        assertEquals(2, ending(rounds = 10, won = 5))
        assertEquals(2, ending(rounds = 1, won = 0))
        assertEquals(3, ending(rounds = 0, won = 0))
        // State, not an event: a scene that loads with the summary open plays it too.
        assertTrue(riveInputs(StageEvent.SessionEnded(10, 7), still = false).isEmpty())
        assertEquals(
            listOf(Num("full", 2f), Num("beom/ending", 1f), Fire("beom/sessionEnd"), Num("deung/ending", 1f), Fire("deung/sessionEnd"), Num("dal/mood", 3f)),
            riveFull(2, ending(10, 7)),
        )
        assertTrue(Num("beom/ending", 2f) in riveFull(2, ending(10, 2)))
        val zero = riveFull(2, ending(0, 0))
        assertTrue(Num("beom/ending", 3f) in zero && Fire("dal/bye") in zero && Num("dal/mood", 3f) !in zero)
        assertEquals(listOf(Num("full", 2f), Num("dal/mood", 3f)), riveFull(2, ending(10, 7), still = true))
        assertEquals(listOf(Num("full", 2f)), riveFull(2, ending(0, 0), still = true))
        assertEquals(listOf(Num("full", 2f)), riveFull(2))
        assertTrue(Num("beom/ending", 0f) in riveFull(0) && Num("deung/ending", 0f) in riveFull(0)) // the tails rest after Play again
    }
}

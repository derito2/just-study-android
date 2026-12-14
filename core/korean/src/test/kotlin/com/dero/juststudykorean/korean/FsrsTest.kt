package com.dero.juststudykorean.korean

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** D021-14: FSRS-6 against py-fsrs 6.3.0 (golden/fsrs.json) and its rules at each state. */
class FsrsTest {
    private val t0 = 1_767_258_000_000L // 2026-01-01 09:00 UTC, as the golden's START
    private val min = 60_000L
    private val day = 1_440 * min
    private fun rating(s: String) = Rating.valueOf(s.replaceFirstChar(Char::uppercase))

    @Test
    fun everyGoldenSequenceMatches() {
        val golden = Golden.obj("fsrs.json")
        val sequences = golden.getJSONArray("sequences").objects()
        assertEquals(360, sequences.size)
        var steps = 0
        sequences.forEachIndexed { i, seq ->
            val cfg = FsrsConfig(retention = seq.getDouble("retention"))
            var card = FsrsCard()
            var at = t0
            seq.getJSONArray("steps").objects().forEachIndexed { j, st ->
                val where = "sequence $i step $j"
                at += st.getLong("gap_minutes") * min
                val next = fsrsReview(card, rating(st.getString("rating")), at, cfg)
                assertEquals("$where state", st.getInt("state"), next.card.phase.code)
                assertEquals("$where step", if (st.isNull("step")) null else st.getInt("step"), next.card.step)
                assertEquals("$where stability", st.getDouble("stability"), next.card.stability!!, 1e-9)
                assertEquals("$where difficulty", st.getDouble("difficulty"), next.card.difficulty!!, 1e-9)
                assertEquals("$where interval", st.getLong("interval_minutes").toDouble(), next.intervalMinutes.toDouble(), 1.0) // ±1 min
                card = next.card
                steps++
            }
        }
        assertEquals(2642, steps)
    }

    @Test
    fun newCardEachRating() {
        val again = fsrsReview(FsrsCard(), Rating.Again, t0)
        assertEquals(FsrsPhase.Learning, again.card.phase); assertEquals(10L, again.intervalMinutes) // the Again of today
        val hard = fsrsReview(FsrsCard(), Rating.Hard, t0)
        assertEquals(FsrsPhase.Learning, hard.card.phase); assertEquals(15L, hard.intervalMinutes) // one step × 1.5
        val good = fsrsReview(FsrsCard(), Rating.Good, t0)
        assertEquals(FsrsPhase.Review, good.card.phase); assertNull(good.card.step); assertEquals(2 * 1440L, good.intervalMinutes)
        val easy = fsrsReview(FsrsCard(), Rating.Easy, t0)
        assertEquals(FsrsPhase.Review, easy.card.phase); assertTrue(easy.intervalMinutes > good.intervalMinutes)
    }

    @Test
    fun learningCardEachRating() {
        val learning = fsrsReview(FsrsCard(), Rating.Again, t0).card
        val at = t0 + 10 * min
        assertEquals(10L, fsrsReview(learning, Rating.Again, at).intervalMinutes)
        assertEquals(15L, fsrsReview(learning, Rating.Hard, at).intervalMinutes)
        assertEquals(FsrsPhase.Review, fsrsReview(learning, Rating.Good, at).card.phase)
        assertEquals(FsrsPhase.Review, fsrsReview(learning, Rating.Easy, at).card.phase)
    }

    @Test
    fun reviewCardEachRating() {
        val review = fsrsReview(FsrsCard(), Rating.Good, t0).card
        val at = t0 + 2 * day
        val again = fsrsReview(review, Rating.Again, at)
        assertEquals(FsrsPhase.Relearning, again.card.phase); assertEquals(10L, again.intervalMinutes)
        val (h, g, e) = listOf(Rating.Hard, Rating.Good, Rating.Easy).map { fsrsReview(review, it, at).intervalMinutes }
        assertTrue("$h $g $e", h < g && g < e)
    }

    @Test
    fun relearningCardEachRating() {
        val relearning = fsrsReview(fsrsReview(FsrsCard(), Rating.Good, t0).card, Rating.Again, t0 + 2 * day).card
        val at = t0 + 2 * day + 10 * min
        assertEquals(FsrsPhase.Relearning, fsrsReview(relearning, Rating.Again, at).card.phase)
        assertEquals(15L, fsrsReview(relearning, Rating.Hard, at).intervalMinutes)
        assertEquals(FsrsPhase.Review, fsrsReview(relearning, Rating.Good, at).card.phase)
        assertEquals(FsrsPhase.Review, fsrsReview(relearning, Rating.Easy, at).card.phase)
    }

    @Test
    fun neverMoreThan365Days() {
        var card = FsrsCard()
        var at = t0
        repeat(30) {
            val next = fsrsReview(card, Rating.Easy, at, FsrsConfig(fuzz = Random(1)))
            assertTrue(next.intervalMinutes <= 365 * 1440L)
            card = next.card; at += next.intervalMinutes * min
        }
        assertEquals(365 * 1440L, fsrsReview(card, Rating.Easy, at).intervalMinutes)
    }

    @Test
    fun higherRetentionMeansShorterIntervals() {
        val review = fsrsReview(FsrsCard(), Rating.Good, t0).card
        for (r in listOf(Rating.Hard, Rating.Good, Rating.Easy)) {
            val low = fsrsReview(review, r, t0 + 3 * day, FsrsConfig(retention = 0.80)).intervalMinutes
            val high = fsrsReview(review, r, t0 + 3 * day, FsrsConfig(retention = 0.95)).intervalMinutes
            assertTrue("$r: $low vs $high", high < low)
        }
    }

    @Test
    fun fuzzIsSeededAndStaysNearTheInterval() {
        val review = fsrsReview(FsrsCard(), Rating.Easy, t0).card
        val plain = fsrsReview(review, Rating.Good, t0 + 8 * day).intervalMinutes / 1440
        val a = fsrsReview(review, Rating.Good, t0 + 8 * day, FsrsConfig(fuzz = Random(7))).intervalMinutes / 1440
        val b = fsrsReview(review, Rating.Good, t0 + 8 * day, FsrsConfig(fuzz = Random(7))).intervalMinutes / 1440
        assertEquals(a, b)
        assertTrue("$plain vs $a", kotlin.math.abs(a - plain) <= 6) // py-fsrs range at 39 d: ±3.9 d, +1 by its rounding
    }

    @Test
    fun replayIsTheSameAsReviewingOneByOne() {
        val history = listOf(Rating.Good to t0, Rating.Again to t0 + 2 * day, Rating.Good to t0 + 2 * day + 10 * min, Rating.Easy to t0 + 9 * day)
        val oneByOne = history.fold(FsrsCard()) { c, (r, at) -> fsrsReview(c, r, at).card }
        assertEquals(oneByOne, fsrsReplay(history))
        assertEquals(FsrsCard(), fsrsReplay(emptyList()))
    }
}

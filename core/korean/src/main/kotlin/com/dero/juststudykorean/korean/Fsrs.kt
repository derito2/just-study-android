package com.dero.juststudykorean.korean

import kotlin.math.E
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random

// FSRS-6 (D021-14), ported from py-fsrs 6.3.0 (MIT, github.com/open-spaced-repetition/py-fsrs, fsrs/scheduler.py)
// with its default parameters; checked against golden/fsrs.json (tools/golden/export_fsrs_golden.py).

/** py-fsrs's DEFAULT_PARAMETERS (FSRS-6, 21 weights; the last is the decay). */
val FSRS_PARAMETERS = doubleArrayOf(
    0.212, 1.2931, 2.3065, 8.2956, 6.4133, 0.8334, 3.0194, 0.001, 1.8722, 0.1666, 0.796,
    1.4835, 0.0614, 0.2629, 1.6483, 0.6014, 1.8729, 0.5425, 0.0912, 0.0658, 0.1542,
)

private const val STABILITY_MIN = 0.001
private const val MIN_DIFFICULTY = 1.0
private const val MAX_DIFFICULTY = 10.0
private const val DAY_MS = 86_400_000L
private const val DAY_MIN = 1_440L

/** FSRS's card state; [code] is py-fsrs's value, as stored in fsrs_state.state. */
enum class FsrsPhase(val code: Int) {
    Learning(1), Review(2), Relearning(3);

    companion object { fun of(code: Int) = entries.first { it.code == code } }
}

/** A card as FSRS sees it. New: Learning, step 0, no stability nor difficulty yet. [lastReview] in epoch millis. */
data class FsrsCard(
    val phase: FsrsPhase = FsrsPhase.Learning,
    val step: Int? = 0,
    val stability: Double? = null,
    val difficulty: Double? = null,
    val lastReview: Long? = null,
)

/**
 * D021-14: 90 % retention by default, one 10 min learning and relearning step, at most 365 days.
 * [fuzz]: null for none (tests, and the replay of the history, which only needs the state).
 */
data class FsrsConfig(
    val retention: Double = 0.90,
    val learningStepsMinutes: List<Long> = listOf(10),
    val relearningStepsMinutes: List<Long> = listOf(10),
    val maximumIntervalDays: Int = 365,
    val fuzz: Random? = null,
)

data class FsrsNext(val card: FsrsCard, val intervalMinutes: Long)

private val Rating.value get() = ordinal + 1 // Again 1, Hard 2, Good 3, Easy 4

private object Fsrs {
    val w = FSRS_PARAMETERS
    val decay = -w[20]
    val factor = 0.9.pow(1 / decay) - 1

    fun clampS(s: Double) = max(s, STABILITY_MIN)
    fun clampD(d: Double) = min(max(d, MIN_DIFFICULTY), MAX_DIFFICULTY)
    fun initialS(r: Rating) = clampS(w[r.value - 1])
    fun initialD(r: Rating, clamp: Boolean) = (w[4] - E.pow(w[5] * (r.value - 1)) + 1).let { if (clamp) clampD(it) else it }

    fun retrievability(card: FsrsCard, at: Long): Double {
        val last = card.lastReview ?: return 0.0
        val days = max(0L, Math.floorDiv(at - last, DAY_MS))
        return (1 + factor * days / card.stability!!).pow(decay)
    }

    fun shortTermS(s: Double, r: Rating): Double {
        var inc = E.pow(w[17] * (r.value - 3 + w[18])) * s.pow(-w[19])
        if (r == Rating.Good || r == Rating.Easy) inc = max(inc, 1.0)
        return clampS(s * inc)
    }

    fun nextD(d: Double, r: Rating): Double {
        val delta = -(w[6] * (r.value - 3))
        val damped = d + (10.0 - d) * delta / 9.0
        return clampD(w[7] * initialD(Rating.Easy, clamp = false) + (1 - w[7]) * damped)
    }

    fun nextS(d: Double, s: Double, ret: Double, r: Rating): Double = clampS(
        if (r == Rating.Again) {
            min(w[11] * d.pow(-w[12]) * ((s + 1).pow(w[13]) - 1) * E.pow((1 - ret) * w[14]), s / E.pow(w[17] * w[18]))
        } else {
            val hard = if (r == Rating.Hard) w[15] else 1.0
            val easy = if (r == Rating.Easy) w[16] else 1.0
            s * (1 + E.pow(w[8]) * (11 - d) * s.pow(-w[9]) * (E.pow((1 - ret) * w[10]) - 1) * hard * easy)
        },
    )

    fun intervalDays(s: Double, cfg: FsrsConfig): Long {
        val days = Math.rint(s / factor * (cfg.retention.pow(1 / decay) - 1)).toLong() // Python's round: half to even
        return min(max(days, 1L), cfg.maximumIntervalDays.toLong())
    }

    fun fuzzed(days: Long, cfg: FsrsConfig): Long {
        val random = cfg.fuzz ?: return days
        if (days < 2.5) return days
        var delta = 1.0
        for ((start, end, f) in listOf(Triple(2.5, 7.0, 0.15), Triple(7.0, 20.0, 0.1), Triple(20.0, Double.POSITIVE_INFINITY, 0.05))) {
            delta += f * max(min(days.toDouble(), end) - start, 0.0)
        }
        val hi = min(Math.rint(days + delta).toLong(), cfg.maximumIntervalDays.toLong())
        val lo = min(max(2L, Math.rint(days - delta).toLong()), hi)
        return min(Math.rint(random.nextDouble() * (hi - lo + 1) + lo).toLong(), cfg.maximumIntervalDays.toLong())
    }
}

/** One review: [rating] at [at] (epoch millis). The interval is in minutes; Review intervals are whole days. */
fun fsrsReview(card: FsrsCard, rating: Rating, at: Long, cfg: FsrsConfig = FsrsConfig()): FsrsNext {
    val sameDay = card.lastReview?.let { Math.floorDiv(at - it, DAY_MS) < 1 } ?: false
    var s = card.stability
    var d = card.difficulty
    var phase = card.phase
    var step = card.step
    var days: Long? = null // a Review interval, else [minutes]
    var minutes = 0L

    fun update(touchD: Boolean = true) {
        if (sameDay) s = Fsrs.shortTermS(s!!, rating) else s = Fsrs.nextS(d!!, s!!, Fsrs.retrievability(card, at), rating)
        if (touchD) d = Fsrs.nextD(d!!, rating)
    }

    fun steps(list: List<Long>) {
        val i = step!!
        if (list.isEmpty() || (i >= list.size && rating != Rating.Again)) { phase = FsrsPhase.Review; step = null; days = Fsrs.intervalDays(s!!, cfg); return }
        when (rating) {
            Rating.Again -> { step = 0; minutes = list[0] }
            Rating.Hard -> minutes = when {
                i == 0 && list.size == 1 -> list[0] * 3 / 2 // py-fsrs: step × 1.5
                i == 0 -> (list[0] + list[1]) / 2
                else -> list[i]
            }
            Rating.Good -> if (i + 1 == list.size) { phase = FsrsPhase.Review; step = null; days = Fsrs.intervalDays(s!!, cfg) } else { step = i + 1; minutes = list[i + 1] }
            Rating.Easy -> { phase = FsrsPhase.Review; step = null; days = Fsrs.intervalDays(s!!, cfg) }
        }
    }

    when (card.phase) {
        FsrsPhase.Learning -> {
            if (s == null || d == null) { s = Fsrs.initialS(rating); d = Fsrs.initialD(rating, clamp = true) } else update()
            steps(cfg.learningStepsMinutes)
        }
        FsrsPhase.Review -> {
            update()
            if (rating == Rating.Again && cfg.relearningStepsMinutes.isNotEmpty()) {
                phase = FsrsPhase.Relearning; step = 0; minutes = cfg.relearningStepsMinutes[0]
            } else days = Fsrs.intervalDays(s!!, cfg)
        }
        FsrsPhase.Relearning -> { update(); steps(cfg.relearningStepsMinutes) }
    }
    if (phase == FsrsPhase.Review) days = Fsrs.fuzzed(days!!, cfg)
    val interval = days?.let { it * DAY_MIN } ?: minutes
    return FsrsNext(FsrsCard(phase, step, s, d, at), interval)
}

/** The state after a card's whole history, oldest review first (no fuzz: only the state is kept). */
fun fsrsReplay(history: List<Pair<Rating, Long>>, cfg: FsrsConfig = FsrsConfig()): FsrsCard =
    history.fold(FsrsCard()) { card, (rating, at) -> fsrsReview(card, rating, at, cfg.copy(fuzz = null)).card }

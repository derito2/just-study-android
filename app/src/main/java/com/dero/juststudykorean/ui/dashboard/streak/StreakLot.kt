package com.dero.juststudykorean.ui.dashboard.streak

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.random.Random

/** The seven scenes (design/racha-deung/RACHA_DEUNG.md 2). [side]: Deung ends at the right and the tag has its flame; the others end with him in the center. */
enum class StreakScene(val side: Boolean = false) { Frame(true), ZipLine(true), Pendulum, Eats, Tantrum, Sneeze, Top }

/** The seconds a scene lasts; from here on it is the still drawing. */
const val STREAK_END = 2.5f

/** 0: under 7 days (Deung sleeps); then from 7, 15, 30, 50, 70, 100, 150 and 200. */
fun streakLevel(days: Int): Int = intArrayOf(7, 15, 30, 50, 70, 100, 150, 200).count { days >= it }

/**
 * Which scene each entry to the Dashboard plays (design/racha-deung/RACHA_DEUNG.md 4). The seven come out in a random order,
 * none twice until all have; a round never starts with the last of the one before. It lives in memory, as long as the process.
 */
class StreakLot(private val random: Random = Random.Default) {
    private val round = ArrayDeque(StreakScene.entries.shuffled(random))

    /** The one the next entry plays: a neighbour in a slide already shows it, still on its first frame. */
    var next by mutableStateOf(round.removeFirst()); private set

    /** The last one that played: its still drawing stays. */
    var current by mutableStateOf(StreakScene.Pendulum); private set

    /** The Dashboard has been entered and nothing has moved yet. */
    var entered by mutableStateOf(false); private set

    /** Whether the Dashboard is the screen we are on; null before there is any navigation. */
    var home: Boolean? = null; private set

    /** The app has gone to a screen, the Dashboard's root ([home]) or another. Staying on it is not entering. */
    fun at(home: Boolean) {
        if (home && this.home != true) entered = true
        this.home = home
    }

    /** The entry plays; [scene] false: under 7 days there is no scene to spend. */
    fun play(scene: Boolean) {
        entered = false
        if (!scene) return
        current = next
        if (round.isEmpty()) {
            round += StreakScene.entries.shuffled(random)
            if (round.first() == current) round += round.removeFirst()
        }
        next = round.removeFirst()
    }
}

/** The app's. */
val streakLot = StreakLot()

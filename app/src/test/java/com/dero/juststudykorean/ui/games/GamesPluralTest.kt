package com.dero.juststudykorean.ui.games

import com.dero.juststudykorean.ui.components.plural
import org.junit.Assert.assertEquals
import org.junit.Test

/** Games' counters read by TalkBack say one in the singular (QA round 0.14.0: "1 rounds won"). */
class GamesPluralTest {
    @Test
    fun oneRoundWonIsSingular() {
        assertEquals("0 rounds won", roundsWon(0))
        assertEquals("1 round won", roundsWon(1))
        assertEquals("2 rounds won", roundsWon(2))
    }

    @Test
    fun triesLanternsPlacesAndWords() {
        assertEquals("1 try", plural(1, "try", "tries"))
        assertEquals("3 tries", plural(3, "try", "tries"))
        assertEquals("1 lantern", plural(1, "lantern"))
        assertEquals("1 place", plural(1, "place"))
        assertEquals("4 words", plural(4, "word"))
    }
}

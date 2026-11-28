package com.dero.juststudykorean.korean.music

import org.junit.Assert.assertEquals
import org.junit.Test

/** design/music.md 4: choosing 1 to 4 lines in a row. */
class LineSelectionTest {
    @Test
    fun aLongPressSelectsOneLine() {
        assertEquals(Selection(3..3), longPress(3))
    }

    @Test
    fun aTapExtendsUpOrDownUpToFourLines() {
        assertEquals(Selection(3..5), tapLine(3..3, 5))
        assertEquals(Selection(1..3), tapLine(3..3, 1))
        assertEquals(Selection(3..6), tapLine(3..5, 6))
        assertEquals("five lines: stays, with the warning", Selection(3..6, tooMany = true), tapLine(3..6, 7))
        assertEquals(Selection(3..3, tooMany = true), tapLine(3..3, 9))
    }

    @Test
    fun aTapInsideShrinksToThatLine() {
        assertEquals(Selection(2..3), tapLine(2..5, 3))
        assertEquals(Selection(2..2), tapLine(2..5, 2))
        assertEquals(Selection(2..5), tapLine(2..5, 5))
    }

    @Test
    fun withoutASelectionATapSelectsNothing() {
        assertEquals(Selection(null), tapLine(null, 4))
    }

    @Test
    fun fontSizesStepAndStop() {
        assertEquals(18, fontStep(16, +1))
        assertEquals(22, fontStep(22, +1))
        assertEquals(16, fontStep(16, -1))
        assertEquals("an odd stored value goes back to 16", 16, fontStep(17, +1))
    }
}

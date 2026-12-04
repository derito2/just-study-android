package com.dero.juststudykorean.korean.games

import com.dero.juststudykorean.korean.norm
import org.junit.Assert.assertEquals
import org.junit.Test

/** GA-14: Hangul Typing's tip, the first 30 % of the blocks (rounded up, at least one, never all). Invented words. */
class TypingTipTest {
    private fun w(k: String) = GameItem("w:${norm(k)}", ItemKind.WORD, k, listOf(k), "x", k.filter { it in '가'..'힣' }.map { it.toString() }, 1, "invented.pdf", 1)

    @Test
    fun theFirstThirtyPercentOfTheBlocks() {
        assertEquals("사", typingStart(w("사과"))) // 2 × 0.3 = 0.6 → 1
        assertEquals("도", typingStart(w("도서관"))) // 0.9 → 1
        assertEquals("화장", typingStart(w("화장실이야"))) // 1.5 → 2
        assertEquals("가나다", typingStart(w("가나다라마바사아자차"))) // exactly 3 of 10, not 4
        assertEquals("우리 집은", typingStart(w("우리 집은 학교 옆에 있어요"))) // a sentence: 11 blocks, 3.3 → 4, with its spaces
    }

    @Test
    fun aSingleBlockGivesItsInitialConsonant() {
        assertEquals("ㄲ", typingStart(w("꽃")))
        assertEquals("ㅁ", typingStart(w("물")))
    }
}

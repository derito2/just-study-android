package com.dero.juststudykorean.korean.games

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** D0201-11: Beom's question after Memory Flip's last pair. Invented notes only. */
class BeomQuizTest {
    private fun word(k: String, m: String) = GameItem("w:$k", ItemKind.WORD, k, listOf(k), m, k.map { it.toString() }, 1, "d.pdf", 1)
    private val items = listOf(word("학교", "School"), word("책", "Book"), word("물", "Water"), word("집", "House"), word("아이", "Child"), word("가다", "To go"))
    private val spec = RoundSpec.MemoryFlip(1, items, items.indices.flatMap { listOf(it to false, it to true) }, columns = 3, shownMs = 1000)

    @Test fun oneQuestionUnderStreakTenTwoFromTen() {
        assertEquals(1, beomQuestionCount(0))
        assertEquals(1, beomQuestionCount(9))
        assertEquals(2, beomQuestionCount(10))
        assertEquals(2, beomQuestionCount(25))
        val two = beomQuestions(spec, 2, Random(1))
        assertEquals(2, two.size)
        assertTrue("two different words", two[0].item != two[1].item)
    }

    @Test fun optionsComeFromTheRoundWithoutRepeatedSense() {
        repeat(200) { seed ->
            beomQuestions(spec, 2, Random(seed)).forEach { q ->
                assertEquals(3, q.options.size)
                assertTrue(q.item in q.options)
                assertTrue(q.options.all { it in items.indices })
                val shown = q.options.map { if (q.koreanAsks) items[it].meaning else items[it].korean }
                assertEquals(3, shown.distinct().size)
            }
        }
    }

    @Test fun bothDirectionsHappen() {
        val directions = (0 until 50).flatMap { s -> beomQuestions(spec, 1, Random(s)).map { it.koreanAsks } }.toSet()
        assertEquals(setOf(true, false), directions)
    }

    @Test fun aWrongAnswerLosesTheRoundAndFailsThatWord() {
        val qs = beomQuestions(spec, 2, Random(3))
        val wrong = qs[0].options.first { it != qs[0].item }
        val r = beomResult(spec, attempts = 2, failed = listOf("w:책"), questions = qs, picks = listOf(wrong))
        assertEquals(Outcome.LOST, r.outcome)
        assertEquals(items[qs[0].item].key, r.failedKeys.first())
        assertTrue("w:책" in r.failedKeys)
        assertEquals(spec.targets, r.itemKeys)
        val (yours, answer) = r.errors.single()
        assertEquals(if (qs[0].koreanAsks) items[wrong].meaning else items[wrong].korean, yours)
        assertEquals("${items[qs[0].item].korean} — ${items[qs[0].item].meaning}", answer)
    }

    @Test fun allRightWinsWithTheAskedWords() {
        val qs = beomQuestions(spec, 2, Random(4))
        val r = beomResult(spec, attempts = 1, failed = emptyList(), questions = qs, picks = qs.map { it.item })
        assertEquals(Outcome.WON, r.outcome)
        assertEquals(qs.map { items[it.item].key }, r.asked)
        assertTrue(r.failedKeys.isEmpty() && r.errors.isEmpty())
    }
}

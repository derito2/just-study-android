package com.dero.juststudykorean.korean.meaning

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MeaningTest {
    @Test
    fun textsFollowTheModelCard() {
        assertEquals("task: search result | query: things you ride", queryText(" things you ride "))
        assertEquals("title: none | text: 기차 = train", documentText("기차 = train"))
        assertEquals("title: Transport | text: 기차 = train", documentText("기차 = train", "Transport"))
    }

    @Test
    fun cosineAndNearest() {
        assertEquals(1f, cosine(floatArrayOf(1f, 0f), floatArrayOf(2f, 0f)), 1e-6f)
        assertEquals(0f, cosine(floatArrayOf(1f, 0f), floatArrayOf(0f, 3f)), 1e-6f)
        assertEquals(0f, cosine(floatArrayOf(0f, 0f), floatArrayOf(1f, 1f)), 0f)
        val vectors = mapOf("a" to floatArrayOf(1f, 0f), "b" to floatArrayOf(1f, 1f), "c" to floatArrayOf(0f, 1f))
        assertEquals(listOf("a", "b"), nearest(floatArrayOf(1f, 0f), vectors, 0.5f, 5).map { it.first })
        assertTrue(nearest(floatArrayOf(1f, 0f), vectors, 1.1f, 5).isEmpty())
    }

    @Test
    fun rrfRewardsWhatBothRankingsHave() {
        assertEquals(listOf("b", "a", "c", "d"), rrf(listOf(listOf("a", "b"), listOf("b", "c", "d"))))
        assertEquals(listOf("x", "y"), rrf(listOf(listOf("x", "y"), emptyList()))) // the model off: today's FTS order
        assertTrue(rrf(listOf(emptyList(), emptyList())).isEmpty())
    }
}

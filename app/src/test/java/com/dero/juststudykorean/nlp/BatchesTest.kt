package com.dero.juststudykorean.nlp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** D021-17: what crosses to the :nlp process stays far below Binder's ~500 KB a transaction, both ways. Invented texts. */
class BatchesTest {
    @Test
    fun everyBatchFitsAndNothingIsLostOrReordered() {
        val texts = (0 until 500).map { i -> "가".repeat(if (i % 7 == 0) 4000 else 300) + i }
        val batches = RemoteMeaning.batches(texts)
        assertEquals(texts, batches.flatten())
        for (b in batches) {
            assertTrue(b.size * 768 * 4 <= RemoteMeaning.MAX_BYTES)
            assertTrue(b.size == 1 || b.sumOf { it.length } * 2 <= RemoteMeaning.MAX_BYTES)
        }
    }

    @Test
    fun aTextLongerThanTheLimitGoesAlone() {
        val big = "가".repeat(RemoteMeaning.MAX_BYTES)
        assertEquals(listOf(listOf("a"), listOf(big), listOf("b")), RemoteMeaning.batches(listOf("a", big, "b")))
    }
}

package com.dero.juststudykorean.data.meaning

import com.dero.juststudykorean.data.documents.VocabularyWord
import org.junit.Assert.assertEquals
import org.junit.Test

/** D021-17, All vocabulary's "Similar meaning": the nearest words of the list, in order, without the exact ones, at most 5. Invented. */
class SimilarWordsTest {
    private val vocabulary = listOf("밥", "빵", "국수", "비", "우산", "눈", "구름").map { VocabularyWord(it, "x") }

    @Test
    fun theNearestWordsFirstWithoutTheExactOnesAtMostFive() {
        val ranked = listOf("밥", "빵", "국수", "비", "우산", "눈", "구름")
        assertEquals(listOf("빵", "국수", "비", "우산", "눈"), similarFrom(ranked, vocabulary, listOf(VocabularyWord("밥", "x"))).map { it.korean })
    }

    @Test
    fun aKeyOutsideAllVocabularyIsLeftOut() {
        assertEquals(listOf("구름"), similarFrom(listOf("하늘", "구름"), vocabulary, emptyList()).map { it.korean })
    }
}

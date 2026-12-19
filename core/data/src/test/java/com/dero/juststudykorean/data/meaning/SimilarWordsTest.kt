package com.dero.juststudykorean.data.meaning

import com.dero.juststudykorean.data.documents.VocabularyWord
import com.dero.juststudykorean.korean.Chunk
import org.junit.Assert.assertEquals
import org.junit.Test

/** D021-17, All vocabulary's "Similar meaning": the words of the nearest fragments, in their order, without the exact ones. Invented. */
class SimilarWordsTest {
    private fun chunk(i: Int, text: String) = Chunk(1, "Test.pdf", 1, i, null, "General", "vocabulary", "ko", text)
    private val vocabulary = listOf("밥", "빵", "국수", "비", "우산", "눈", "구름").map { VocabularyWord(it, "x") }

    @Test
    fun theNearestFragmentsWordsFirstWithoutTheExactOnesAtMostFive() {
        val near = listOf(chunk(0, "빵 = bread\n밥 = rice"), chunk(1, "국수 = noodles"), chunk(2, "비 = rain\n우산 = umbrella\n눈 = snow"))
        val exact = listOf(VocabularyWord("밥", "x"))
        assertEquals(listOf("빵", "국수", "비", "우산", "눈"), similarWords(near, vocabulary, exact).map { it.korean })
    }

    @Test
    fun aWordOutsideAllVocabularyIsLeftOut() {
        assertEquals(listOf("구름"), similarWords(listOf(chunk(0, "하늘 = sky\n구름 = cloud")), vocabulary, emptyList()).map { it.korean })
    }
}

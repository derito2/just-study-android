package com.dero.juststudykorean.korean

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** D0238-3, D0238-4: what the quiz asks with sentences and with very long meanings. Invented notes only. */
class QuizSentencesTest {
    private val long = "To describe " + "a very long explanation that nobody can read as one option, ".repeat(3)
    private val pairs = listOf(
        VocabPair("어제 비가 왔어요", "It rained yesterday"), VocabPair("책을 읽었습니다.", "I read a book"), VocabPair("문을 닫아 주세요", "Please close the door"),
        VocabPair("같이 갈까요?", "Shall we go together?"), VocabPair("창문", "Window"), VocabPair("버스 정류장", "Bus stop"), VocabPair("손을 씻다", "To wash your hands"),
        VocabPair("우유", "Milk"), VocabPair("의자", "Chair"),
    )
    private val chunk = Chunk(1, "notes.pdf", 1, 0, "Words", "Words", "vocabulary", "mixed", pairs.joinToString("\n") { "${it.korean} = ${it.english}" })

    private fun ask(kind: String, pair: VocabPair, pool: List<VocabPair> = pairs, seed: Long = 1) =
        buildFromPair(kind, pair, chunk.copy(text = pool.joinToString("\n") { "${it.korean} = ${it.english}" }), pool, pool.joinToString("\n") { "${it.korean} = ${it.english}" }, PyRandom(seed))

    @Test
    fun aSentenceIsAskedAsASentence() {
        for (p in pairs.take(4)) assertEquals("Which Korean sentence means \"${p.english}\"?", ask("en_to_ko", p).candidate!!.prompt)
        for (p in pairs.drop(4)) assertEquals("Which Korean word means \"${p.english}\"?", ask("en_to_ko", p).candidate!!.prompt)
    }

    @Test
    fun aVeryLongMeaningIsNeverAnOption() {
        val pool = pairs + VocabPair("묘사하다", long) + VocabPair("설명하다", "To explain")
        for (seed in 1L..40L) assertTrue(ask("vocab_recognition", pool[4], pool, seed).candidate!!.options!!.all { it.length <= 160 })
        assertNull(ask("vocab_recognition", pool[9], pool).candidate) // nor the right one
        assertNotNull(ask("en_to_ko", pool[9], pool).candidate) // the word is still asked the other way
    }

    @Test
    fun aVeryLongGrammarMeaningIsNeverAnOption() {
        val points = listOf("-거든" to long, "-네요" to "Surprise", "-지만" to "But", "-니까" to "Since", "-려고" to "In order to").map { (p, m) -> GrammarPoint("ending", p, m) }
        val text = points.joinToString("\n") { it.pattern }
        fun ask(p: GrammarPoint, seed: Long) = buildGrammar("multiple_choice", "pick_meaning", p, chunk.copy(text = text), points, text, PyRandom(seed)).candidate
        for (seed in 1L..40L) assertTrue(ask(points[1], seed)!!.options!!.all { it.length <= 160 })
        assertNull(ask(points[0], 1))
    }
}

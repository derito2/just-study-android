package com.dero.juststudykorean.korean.ai

import com.dero.juststudykorean.korean.VocabPair
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** Use 7 with fake outputs, and the coach's fact check. */
class GrammarPromptsTest {
    private val point = "-아서/어서 = because, so\n밥을 먹어서 배불러요. = I ate, so I'm full."
    private val notes = "먹다 = to eat\n배부르다 = to be full\n밥 = rice, meal\n가다 = to go\n학교 = school"

    // GS-2/GS-3 (grammar.simpler.v3), with a made-up point: labelled lines that say what the Meaning doesn't.
    private val meaning = "because, so"
    private fun simpler(out: String, watch: Boolean = true) = validSimpler(out, point, meaning, watch)
    private val good = "When: to give the reason that leads to what you say next.\nHow: add 어서 after the stem, as in 먹어서.\nWatch out: no commands after it."

    @Test
    fun simplerNeedsWhenAndHow() {
        assertNotNull(simpler(good))
        assertNotNull(simpler(good.lines().take(2).joinToString("\n")))
        assertNull(simpler("How: add 어서 after the stem, as in 먹어서.")) // no When:
        assertNull(simpler("Use -어서 to say why something happens, like 먹어서 in your example.")) // no labels
        assertTrue(simplerPrompt(point, meaning).let { "When:" in it && "How:" in it && "Watch out:" in it && meaning in it })
    }

    @Test
    fun simplerThatRepeatsTheMeaningIsRejected() {
        assertNull(simpler("When: because, so.\nHow: add 어서 after the stem, as in 먹어서."))
    }

    @Test
    fun watchOutOnlyWhenThePointHasExplanationOrNotes() {
        assertNull(simpler(good, watch = false))
        assertNotNull(simpler(good.lines().take(2).joinToString("\n"), watch = false))
    }

    @Test
    fun simplerQuotesOnlyThePointAndNeverHedges() {
        assertNull(simpler("When: to give the reason that leads to what you say next.\nHow: add 어서, like 자서 or 학교에 가서."))
        assertNull(simpler("When: maybe to give the reason that leads to the next part.\nHow: add 어서 after the stem."))
        assertNull(simpler("When: " + "a reason that leads to the next thing ".repeat(5) + "\nHow: add 어서 after the stem.")) // a line over 160
    }

    @Test
    fun practiceUsesOnlyYourWordsAndThePattern() {
        assertEquals("학교에 가서 밥을 먹어요.", validPractice("KOREAN: 학교에 가서 밥을 먹어요.\nENGLISH: I go to school and eat.", "-아서/어서", notes))
        assertNull(validPractice("KOREAN: 커피를 마셔서 좋아요.\nENGLISH: I drank coffee, so it's good.", "-아서/어서", notes)) // 커피, 마시다: not in your notes
        assertNull(validPractice("KOREAN: 학교에 가요.\nENGLISH: I go to school.", "-아서/어서", notes)) // no -어서
        assertNull(validPractice("학교에 가서 밥을 먹어요.", "-아서/어서", notes))
    }

    // D0202-10: Practice sentence v3, with made-up points and words.
    private val pairs = listOf(VocabPair("먹다", "to eat"), VocabPair("배부르다", "to be full"), VocabPair("밥", "rice, meal"), VocabPair("가다", "to go"), VocabPair("학교", "school"), VocabPair("자다", "to sleep"))
    private val allowed = point + "\n" + notes + "\n자다 = to sleep"
    private fun v3(out: String, watchOut: String? = null) = practiceSentence(out, "-아서/어서", "because, so", allowed, pairs, watchOut)

    @Test
    fun v3ReadsKoreanAndEnglish() {
        val p = v3("KOREAN: 학교에 가서 밥을 먹어요.\nENGLISH: I go to school and eat rice.")!!
        assertEquals("학교에 가서 밥을 먹어요.", p.korean)
        assertEquals("I go to school and eat rice.", p.english)
        assertTrue(practicePrompt("-아서/어서", listOf("학교")).contains("ENGLISH:"))
    }

    @Test
    fun badEnglishKeepsTheSentence() {
        assertNull(v3("KOREAN: 학교에 가서 밥을 먹어요.\nENGLISH: 학교 go.")!!.english) // hangul
        assertNull(v3("KOREAN: 학교에 가서 밥을 먹어요.\nENGLISH: Go.")!!.english) // under 3 words
        assertNull(v3("KOREAN: 학교에 가서 밥을 먹어요.\nENGLISH: Maybe I go to school and eat rice.")!!.english)
        assertNull(v3("KOREAN: 학교에 가서 밥을 먹어요.")!!.english) // no ENGLISH line
    }

    @Test
    fun r118GuardRejectsAVerbTheSentenceDoesNotHave() {
        assertNull(v3("KOREAN: 학교에 가서 밥을 먹어요.\nENGLISH: I go to school, eat rice and sleep.")!!.english) // 자다: not in the sentence
        assertNull(v3("KOREAN: 학교에 가서 밥을 먹어요.\nENGLISH: I study at school and have rice.")!!.english) // no "go", no "eat"
        assertEquals("I went to school and ate a meal.", v3("KOREAN: 학교에 가서 밥을 먹었어요.\nENGLISH: I went to school and ate a meal.")!!.english)
    }

    @Test
    fun builtHasGrammarVerbWordAndParticle() {
        val lines = v3("KOREAN: 학교에 가서 밥을 먹어요.\nENGLISH: I go to school and eat rice.")!!.built.map { "${it.label}: ${it.bold}${it.rest}" }
        assertEquals(
            listOf(
                "Grammar: 가서 (-아서/어서) → because, so",
                "Word: 학교에 ← 학교 · school", "Particle: 에 → time/place",
                "Verb: 가서 ← 가다 · to go",
                "Word: 밥을 ← 밥 · rice, meal", "Particle: 을 → object",
                "Verb: 먹어요 ← 먹다 · to eat",
            ),
            lines,
        )
    }

    @Test
    fun aVerbWithAnEndingTheRulesDontListIsStillItsVerb() { // measured on the OPPO: 마시러 was not 마시다, so "drink" looked like a verb too many
        val mine = pairs + VocabPair("마시다", "to drink") + VocabPair("커피", "coffee")
        val p = practiceSentence("KOREAN: 커피를 마시러 가요.\nENGLISH: I go to drink coffee.", "-(으)러 가다", "to go in order to", allowed + "\n마시다 = to drink\n커피 = coffee", mine, null)!!
        assertTrue(p.built.any { it.label == "Verb" && it.bold == "마시러" })
        assertEquals("I go to drink coffee.", p.english)
        assertFalse(practicePrompt("-아서/어서", listOf("학교")).contains("word for word"))
    }

    @Test
    fun aVerbIsNeverSplitIntoAParticle() { // 가다: 가 is not "가 = subject" here
        val built = v3("KOREAN: 가서 자요.\nENGLISH: I go and then I sleep.")!!.built
        assertFalse(built.any { it.label == "Particle" })
        assertEquals(listOf("Verb", "Verb"), built.filter { it.label != "Grammar" }.map { it.label })
    }

    @Test
    fun particleMeaningComesFromYourNotesFirst() {
        val mine = pairs + VocabPair("을/를", "object marker (made up)")
        val built = practiceSentence("KOREAN: 밥을 먹어서 배불러요.\nENGLISH: I eat rice, so I am full.", "-아서/어서", "because, so", allowed + "\n을/를 = object marker", mine, null)!!.built
        assertEquals(" → object marker (made up)", built.first { it.label == "Particle" }.rest)
    }

    @Test
    fun watchOutOnlyWithNotesOrExplanation() {
        assertEquals("Not with past tense before it.", v3("KOREAN: 학교에 가서 밥을 먹어요.\nENGLISH: I go to school and eat rice.", "Not with past tense before it.")!!.built.last().let { it.bold + it.rest })
        assertFalse(v3("KOREAN: 학교에 가서 밥을 먹어요.\nENGLISH: I go to school and eat rice.")!!.built.any { it.label == "Watch out" })
        assertEquals("Not with past tense.", watchOut(listOf("Not with past tense.", "second"), listOf("Explanation first line")))
        assertEquals("Explanation first line", watchOut(emptyList(), listOf("Explanation first line", "x")))
        assertNull(watchOut(emptyList(), emptyList()))
    }

    @Test
    fun foreignKoreanIsRejected() {
        assertNull(v3("KOREAN: 커피를 마셔서 좋아요.\nENGLISH: I drank coffee, so it is good."))
        assertNull(v3("KOREAN: 학교에 가요.\nENGLISH: I go to school."))
    }

    @Test
    fun validFromFactsKeepsOnlyTheFacts() { // the coach's check (the Dashboard's week is gone: AJ-10)
        val facts = "Words learned this week: 4\nQuiz answers this week: 10\nQuiz accuracy this week: 80%\nWeakest topic: Particles"
        assertNotNull(validFromFacts("You learned 4 words and got 80% right this week. Keep going with Particles.", facts, listOf("Particles", "Food")))
        assertNull(validFromFacts("You learned 6 words this week, great work on Food!", facts, listOf("Particles", "Food")))
    }
}

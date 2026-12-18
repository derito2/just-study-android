package com.dero.juststudykorean.korean.morph

import com.dero.juststudykorean.korean.Golden
import com.dero.juststudykorean.korean.grammar.WordKind
import com.dero.juststudykorean.korean.grammar.kindOf
import com.dero.juststudykorean.korean.lemmas
import com.dero.juststudykorean.korean.mistakes.Mistake
import com.dero.juststudykorean.korean.mistakes.PatternKind
import com.dero.juststudykorean.korean.mistakes.classify
import com.dero.juststudykorean.korean.objects
import com.dero.juststudykorean.korean.reader.Gloss
import com.dero.juststudykorean.korean.reader.ReaderNotes
import com.dero.juststudykorean.korean.reader.lookup
import com.dero.juststudykorean.korean.strings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** D021-15: what Kiwi adds to the rules, with a fake analyzer (the real one is tested on the phone). Invented words. */
class MorphTest {
    /** An analyzer that always gives the same readings. */
    private class Fake(vararg val lemmas: String) : Morph {
        override fun readings(text: String, start: Int, end: Int) = lemmas.map { Reading(it, if (it.endsWith("다")) WordKind.Verb else null, false) }
    }

    private fun notes(vararg korean: String) = ReaderNotes(korean.associateWith { Gloss.Entry(it, "-", "test", emptyList()) }, emptySet(), emptyList(), emptyList())

    @Test
    fun theFirstReadingInYourNotesWins() {
        val kiwi = Fake("사다", "살다")
        assertEquals("살다", kiwi.dictionaryForm("어디에 사세요?", 4, 7) { it == "살다" }?.lemma)
        assertEquals("사다", kiwi.dictionaryForm("어디에 사세요?", 4, 7) { it == "사다" }?.lemma)
        val sell = Fake("파다", "팔다")
        assertEquals("팔다", sell.dictionaryForm("과일을 파는 사람", 4, 6) { it == "팔다" }?.lemma)
        assertEquals("파다", sell.dictionaryForm("과일을 파는 사람", 4, 6) { it == "파다" }?.lemma)
    }

    @Test
    fun withNoneInYourNotesKiwisFirst() {
        assertEquals("사다", Fake("사다", "살다").dictionaryForm("사세요") { false }?.lemma)
        assertNull(RulesMorph.dictionaryForm("사세요") { true })
    }

    @Test
    fun anHonorificKiwiDoesNotKnowComesFromTheTable() {
        val form = Fake("계세").dictionaryForm("계세요") { false }!!
        assertEquals("계시다", form.lemma)
        assertEquals(listOf("있다"), form.related)
        assertEquals("주무시다", Fake("주무").dictionaryForm("주무셨어요") { false }?.lemma)
        assertEquals("말씀하시다", RulesMorph.dictionaryForm("말씀하십니다") { false }?.lemma) // the table needs no Kiwi
        // Kiwi reads 드세요 as 들다; with 먹다 in your notes, the honorific of 먹다 is the reading.
        val eat = Fake("들다").dictionaryForm("드세요") { it == "먹다" }!!
        assertEquals("드시다" to listOf("먹다", "마시다"), eat.lemma to eat.related)
        assertEquals("들다", Fake("들다").dictionaryForm("드세요") { false }?.lemma)
    }

    @Test
    fun theTableHasTheUsualForms() {
        for (w in listOf("계세요", "계십니다", "계셨어요", "계시고", "계신", "계셔서", "드셨어요", "주무세요", "잡수세요", "말씀하셨어요")) {
            assertEquals(w, true, honorific(w) != null)
        }
        assertNull(honorific("계단"))
    }

    @Test
    fun theReaderAsksKiwiOnlyWhenTheRulesFindNothing() {
        // The rules find 살다 of your notes; Kiwi's 사다 does not change it.
        assertEquals("살다", (lookup("사세요", notes("살다"), Fake("사다")) as Gloss.Inflected).lemma)
        // 만날 (-(으)ㄹ) is beyond the rules: Kiwi's 만나다 of your notes.
        val g = lookup("만날", notes("만나다"), Fake("만나다")) as Gloss.Inflected
        assertEquals("만나다" to "-", g.lemma to g.entry?.english)
        // Not in your notes: the dictionary form all the same, with no entry.
        val n = lookup("들었어요", notes("학교"), Fake("듣다")) as Gloss.Inflected
        assertEquals("듣다", n.lemma); assertNull(n.entry)
        // A noun with a particle the rules don't strip: 아버지께서 -> 아버지 + 께서.
        val p = lookup("아버지께서", notes("아버지"), Fake("아버지")) as Gloss.Inflected
        assertEquals("아버지" to "께서", p.lemma to p.particle)
        // 계세요 -> 계시다; with only 있다 in your notes, its entry.
        val h = lookup("계세요", notes("있다"), Fake("계세")) as Gloss.Inflected
        assertEquals("계시다" to "있다", h.lemma to h.entry?.korean)
        // Without Kiwi, as today.
        assert(lookup("만날", notes("만나다")) is Gloss.NotFound)
    }

    /** The safety rule: on golden/korean.json the rules' answer stands whatever Kiwi says. */
    @Test
    fun theRulesWinOnTheWebGoldens() {
        val g = Golden.obj("korean.json")
        val verbs = g.getJSONArray("verbs").strings().toSet()
        val notes = ReaderNotes(verbs.associateWith { Gloss.Entry(it, "-", "golden", emptyList()) }, emptySet(), emptyList(), emptyList())
        val wrong = Fake("틀리다")
        for (c in g.getJSONArray("lemmas").objects()) {
            val word = c.getString("in")
            val rules = lemmas(word, verbs)
            if (rules.isEmpty()) continue
            val surface = word.trim(' ', '.', ',', '!', '?')
            val got = lookup(surface, notes, wrong)
            val expected = lookup(surface, notes)
            assertEquals(word, expected, got)
        }
    }

    private class One(val reading: Reading) : Morph {
        override fun readings(text: String, start: Int, end: Int) = listOf(reading)
    }

    @Test
    fun grammarLabTakesTheTypeFromKiwiOnlyWhenTheMeaningDoesNotSayIt() {
        val adjective = One(Reading("춥다", WordKind.Adjective))
        assertEquals(WordKind.Adjective, kindOf("춥다", "cold", adjective)) // "cold": the rules are not sure
        assertNull(kindOf("춥다", "cold", RulesMorph))
        assertEquals(WordKind.Verb, kindOf("춥다", "To shiver", adjective)) // the rules said it: they win
        assertNull(kindOf("있다", "to be, to have", One(Reading("있다", WordKind.Adjective)))) // never typed, as today
    }

    @Test
    fun mistakesSeeAnIrregularDoneAsARegularWithKiwi() {
        val m = Mistake("Quiz", "빨개요", "빨갛아요", null, null, 0)
        assertEquals(PatternKind.WrongWord, classify(m))
        assertEquals(PatternKind.Irregular, classify(m, One(Reading("빨갛다", WordKind.Adjective, irregular = true))))
        // A regular stem is not an irregular mistake; and what the rules already name stays.
        assertEquals(PatternKind.WrongWord, classify(m, One(Reading("빨갛다", WordKind.Adjective, irregular = false))))
        val extra = Mistake("Quiz", "가면", "가으면", null, null, 0)
        assertEquals(PatternKind.ExtraEu, classify(extra, One(Reading("가다", WordKind.Verb, irregular = true))))
    }
}

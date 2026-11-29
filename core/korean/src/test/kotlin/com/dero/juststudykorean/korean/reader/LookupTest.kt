package com.dero.juststudykorean.korean.reader

import com.dero.juststudykorean.korean.Golden
import com.dero.juststudykorean.korean.aeoForms
import com.dero.juststudykorean.korean.objects
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** F8 (FASE_11_PLAN PR 8): what tapping a word of the Reader finds in your notes, in Lookup's order. */
class LookupTest {
    private fun entry(korean: String, english: String) = Gloss.Entry(korean, english, "notes.pdf", emptyList())

    private val notes = ReaderNotes(
        words = listOf(entry("학교", "School"), entry("먹다", "To eat"), entry("아이", "Child")).associateBy { it.korean },
        verbs = setOf("먹다", "연락하다"),
        grammar = listOf("-거든(요)" to "Because (giving a reason)", "-(으)ㄹ게요" to "I will"),
        sentences = listOf("비행기가 늦었어요. = The plane was late.", "학교에 가요. = I go to school."),
        examples = mapOf("-거든(요)" to setOf("바쁘거든요")), // 바쁘다 is not a verb of these notes: its example gives the point
    )

    @Test
    fun aWordThatIsAPointsOwnFormIsThatPoint() {
        // Beta round (2026-11-29): 거예요 of "책 읽는 거예요" said Not in your notes with -거야, -거예요 in them.
        val mine = ReaderNotes(emptyMap(), emptySet(), listOf("-거야, -거예요" to "It is (casual, polite)", "-기로 하다" to "To decide to"), emptyList())
        assertEquals(Gloss.Grammar("-거야, -거예요", "It is (casual, polite)"), lookup("거예요", mine))
        assertEquals(Gloss.Grammar("-거야, -거예요", "It is (casual, polite)"), lookup("거야", mine))
        // Only the point's whole forms: 하다 alone is not -기로 하다.
        assertTrue(lookup("하다", mine) is Gloss.NotFound)
    }

    @Test
    fun hearSentenceSaysOnlyTheKoreanOfALine() {
        // Beta round (2026-11-29): the voice read the list number and the English after "=".
        assertEquals("저는 학교에 가요", spokenPart("2. 저는 학교에 가요 = I go to school"))
        assertEquals("비가 와요.", spokenPart("- 비가 와요."))
        assertEquals("학교에 가요. (I go)", spokenPart("학교에 가요. (I go)"))
        assertEquals("Translation: = only English", spokenPart("Translation: = only English"))
    }

    @Test
    fun theTappableWordsOfALineAreItsHangulWords() {
        val line = "저는 학교에서 공부해요. (I study)"
        val tokens = tokens(line)
        assertEquals(listOf("저는", "학교에서", "공부해요"), tokens.map { it.text })
        tokens.forEach { assertEquals(it.text, line.substring(it.start, it.end)) }
        assertTrue(tokens("Only English here.").isEmpty())
    }

    @Test
    fun anExactWordIsItsEntry() {
        assertEquals(notes.words["학교"], lookup("학교", notes))
        assertEquals(notes.words["아이"], lookup("아이", notes)) // ends in 이, but the word itself comes first
    }

    @Test
    fun aParticleIsTakenOff() {
        val g = lookup("학교에서", notes) as Gloss.Inflected
        assertEquals("학교", g.lemma)
        assertEquals("에서", g.particle)
        assertEquals(notes.words["학교"], g.entry)
    }

    @Test
    fun aConjugatedVerbGoesToItsDictionaryForm() {
        val g = lookup("먹었어요", notes) as Gloss.Inflected
        assertEquals("먹다", g.lemma)
        assertNull(g.particle)
        assertEquals(notes.words["먹다"], g.entry)
    }

    @Test
    fun aGrammarPointThatEndsTheWord() {
        assertEquals(Gloss.Grammar("-거든(요)", "Because (giving a reason)"), lookup("바쁘거든요", notes))
        assertEquals(Gloss.Grammar("-(으)ㄹ게요", "I will"), lookup("연락할게요", notes))
    }

    /** fix/lookup-grammar: a point only if a verb of your notes + its ending rebuilds the word, or the word is in its examples. */
    @Test
    fun noGrammarPointWithoutAStemOfYourNotes() {
        val noVerb = ReaderNotes(notes.words, emptySet(), notes.grammar, emptyList())
        assertTrue(lookup("바쁘거든요", noVerb) is Gloss.NotFound)
        val fromExample = ReaderNotes(notes.words, emptySet(), notes.grammar, emptyList(), examples = mapOf("-거든(요)" to setOf("바쁘거든요")))
        assertEquals(Gloss.Grammar("-거든(요)", "Because (giving a reason)"), lookup("바쁘거든요", fromExample))
    }

    /** PoC 7 with the golden notes: these words ended in a point's letters but are not that point (간달까 is not -(으)ㄹ까 봐…). */
    @Test
    fun thePocFalsePointsAreGone() {
        val docs = Golden.files("extracted").map { org.json.JSONObject(it.readText()) }
        val words = docs.flatMap { d -> d.getJSONArray("words").objects().map { entry(it.getString("korean"), it.getString("english")) } }.associateBy { it.korean }
        val points = docs.flatMap { it.getJSONArray("grammar").objects() }
        val golden = ReaderNotes(
            words, emptySet(), points.map { it.getString("pattern") to it.getString("meaning") }, emptyList(),
            examples = points.associate { p -> p.getString("pattern") to p.getJSONArray("examples").objects().flatMap { tokens(it.getString("korean")) }.map { it.text }.toSet() },
        )
        for (w in listOf("간달까", "보던", "보고싶어", "거야", "해")) assertTrue("$w → ${lookup(w, golden)}", lookup(w, golden) !is Gloss.Grammar)
    }

    @Test
    fun notInYourNotesShowsTheSentencesWhereItIs() {
        assertEquals(Gloss.NotFound("비행기가", listOf("비행기가 늦었어요. = The plane was late.")), lookup("비행기가", notes))
        assertEquals(Gloss.NotFound("우산", emptyList()), lookup("우산", notes))
    }

    /** The 6 golden documents: every one-word entry is found as itself, with a particle, and every verb conjugated. */
    @Test
    fun theGoldenDocuments() {
        for (file in Golden.files("extracted")) {
            val json = org.json.JSONObject(file.readText())
            val words = json.getJSONArray("words").objects().map { entry(it.getString("korean"), it.getString("english")) }
            val grammar = json.getJSONArray("grammar").objects().map { it.getString("pattern") to it.getString("meaning") }
            // As the Reader builds it: each point with the words of its examples (a point needs your stem or your example).
            val examples = json.getJSONArray("grammar").objects().associate { p -> p.getString("pattern") to p.getJSONArray("examples").objects().flatMap { tokens(it.getString("korean")) }.map { it.text }.toSet() }
            val mine = ReaderNotes(words.associateBy { it.korean }, emptySet(), grammar, emptyList(), examples)
            for (w in words.filter { ' ' !in it.korean && tokens(it.korean).size == 1 }) {
                assertEquals(file.name, w, lookup(w.korean, mine))
                val withParticle = lookup(w.korean + "에서", mine)
                assertTrue("${file.name} ${w.korean}에서 → $withParticle", withParticle is Gloss.Inflected && withParticle.particle == "에서")
                if (w.korean.endsWith("다")) for (form in aeoForms(w.korean)) {
                    val g = lookup(form + "요", mine)
                    assertTrue("${file.name} ${form}요 → $g", g is Gloss.Inflected && g.lemma == w.korean || g is Gloss.Entry)
                }
            }
            // Each grammar pattern (particles are taken off before, not looked up) is found by tapping a word of its examples.
            for (point in json.getJSONArray("grammar").objects().filter { it.getString("kind") == "pattern" }) {
                val wanted = Gloss.Grammar(point.getString("pattern"), point.getString("meaning"))
                val words = point.getJSONArray("examples").objects().flatMap { tokens(it.getString("korean")) }
                assertTrue("${file.name} ${wanted.pattern}", words.any { lookup(it.text, mine) == wanted })
            }
        }
    }

    /** Beta round B-16: lines the PDF cut are shown as one (the notes reader's rule); headings and ended lines stay. */
    @Test
    fun theReaderJoinsTheLinesThePdfCut() {
        val full = "When you practise every day with short sentences, your speaking becomes native-" // ≥ 70 and not ended
        val lines = listOf(
            "Speaking practice" to true,
            full to false, "like and natural." to false,
            "A short line" to false, "stays alone." to false,
            "This one is long enough to fill the width of the page, and it ends here." to false, "Next sentence." to false,
        )
        assertEquals(
            listOf(
                "Speaking practice" to true,
                "When you practise every day with short sentences, your speaking becomes native-like and natural." to false,
                "A short line" to false, "stays alone." to false,
                "This one is long enough to fill the width of the page, and it ends here." to false, "Next sentence." to false,
            ),
            joinWrapped(lines),
        )
        // Only the line as the PDF gave it counts: a joined line is long but the short one after it stays apart.
        assertEquals(
            listOf(full.dropLast(1) + "-like" to false, "A short line" to false),
            joinWrapped(listOf(full to false, "like" to false, "A short line" to false)),
        )
        // A list item is never the rest of the line before: "2. …" or "- …" starts a new one.
        val item = "1. 저는 학교에 가요 = I go to school every morning with my friends and my sister" // ≥ 70, no period
        assertEquals(listOf(item to false, "2. 집에 가요" to false, "- 밥" to false), joinWrapped(listOf(item to false, "2. 집에 가요" to false, "- 밥" to false)))
        // A heading never takes the next line, nor goes into the line before.
        assertEquals(listOf(full to false, "Heading" to true), joinWrapped(listOf(full to false, "Heading" to true)))
    }

    /** Beta round B-14: the points of a sentence, also one of two words (읽는 것을 is -는 것), for Explain this sentence. */
    @Test
    fun thePointsOfASentence() {
        val mine = ReaderNotes(emptyMap(), emptySet(), listOf("-는 것" to "Turns a verb into a noun", "-거든(요)" to "Because"), emptyList())
        assertEquals(listOf("-는 것" to "Turns a verb into a noun"), pointsIn("저는 책 읽는 것을 좋아해요.", mine))
        assertEquals(listOf("-는 것" to "Turns a verb into a noun"), pointsIn("요리하는 것 재미있어요.", mine))
        // A comparison point counts by each of its sides (as Teacher splits them).
        val vs = ReaderNotes(emptyMap(), emptySet(), listOf("-는 것 vs -기" to "Two ways to make a noun"), emptyList())
        assertEquals(listOf("-는 것 vs -기" to "Two ways to make a noun"), pointsIn("저는 책 읽는 것을 좋아해요.", vs))
        val past = ReaderNotes(emptyMap(), emptySet(), listOf("-(으)ㄴ 것" to "What was done"), emptyList())
        assertEquals(listOf("-(으)ㄴ 것" to "What was done"), pointsIn("어제 간 것을 기억해요.", past))
        assertEquals(listOf("-(으)ㄴ 것" to "What was done"), pointsIn("먹은 것이 맛있었어요.", past))
        // 것 alone, or a word that is only 는 before it, is not the point.
        assertEquals(emptyList<Pair<String, String>>(), pointsIn("이것은 제 것이에요.", mine))
        assertEquals(emptyList<Pair<String, String>>(), pointsIn("는 것", mine))
        // A word's own point (Lookup) counts too.
        assertEquals(listOf("-거든(요)" to "Because"), pointsIn("바쁘거든요.", ReaderNotes(emptyMap(), emptySet(), listOf("-거든(요)" to "Because"), emptyList(), mapOf("-거든(요)" to setOf("바쁘거든요")))))
    }
}

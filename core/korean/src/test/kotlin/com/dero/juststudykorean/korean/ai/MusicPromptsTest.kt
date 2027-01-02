package com.dero.juststudykorean.korean.ai

import com.dero.juststudykorean.korean.reader.Gloss
import com.dero.juststudykorean.korean.reader.ReaderNotes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** FASE_12_PLAN PR 4: PoC 7's v3 prompts (music-3), Explain without examples (music-3e) and the validators. Invented lyrics (D12-8). */
class MusicPromptsTest {
    private val song = listOf("작은 고양이가 걸어요", "on a rainy day 비가 와요", "노란 우산을 들고 가요", "창문 밖을 바라보며 노래해요")
    private val one = MusicSelection("on a rainy day 비가 와요", before = null, after = null, facts = listOf("비가: base form 비; particle 가", "와요: base form 오다"))
    private val ctx = one.copy(before = song[0], after = song[2])

    @Test
    fun versions() {
        assertEquals("music-3", MusicAction.Meaning.version)
        assertEquals("music-3e", MusicAction.Explain.version)
        assertEquals(listOf("music-3"), (MusicAction.entries - MusicAction.Explain).map { it.version }.distinct())
    }

    @Test
    fun thePromptQuotesTheTextSeparatesTheContextAndListsTheParts() {
        val p = musicPrompt(MusicAction.Translation, ctx)
        assertTrue(p.startsWith("You explain song lyrics to a beginner learner of Korean."))
        assertTrue(" Start directly with the answer: no greeting, no repeating the song text." in p)
        assertTrue("Song text to explain:\n\"on a rainy day 비가 와요\"\n" in p)
        assertTrue("Nearby lines, only to understand it (do not translate or explain them):\nbefore: \"작은 고양이가 걸어요\"\nafter: \"노란 우산을 들고 가요\"\n" in p)
        assertTrue("Korean parts: 비가 와요\nEnglish parts: on a rainy day\n" in p)
        assertTrue("Facts about its words (from a dictionary, trust them):\n- 비가: base form 비; particle 가\n- 와요: base form 오다\n" in p)
        assertTrue(p.endsWith("Translate the song text. Reply with exactly:\nLiteral: (word by word, in English)\nNatural: (in natural English)\nAdd 'Note:' with one short sentence only if the literal sounds odd."))
        assertFalse("without context, no nearby lines", "Nearby lines" in musicPrompt(MusicAction.Translation, one))
    }

    @Test
    fun meaningAsksHowTheLanguagesCombineOnlyWhenMixed() {
        assertTrue("How Korean and English combine:" in musicPrompt(MusicAction.Meaning, one))
        assertFalse("How Korean and English combine:" in musicPrompt(MusicAction.Meaning, MusicSelection(song[0], null, null, emptyList())))
        assertTrue("Other readings: (only if it is ambiguous, else None)" in musicPrompt(MusicAction.Meaning, one))
    }

    @Test
    fun explainHasNoExamplesAnyMore() {
        val p = musicPrompt(MusicAction.Explain, one)
        assertTrue(p.endsWith("Explain it to a beginner in at most 2 sentences after 'Explanation:'."))
        assertFalse("Example" in p)
    }

    @Test
    fun goodAnswersPass() {
        val good = mapOf(
            MusicAction.Translation to "Literal: on a rainy day, rain comes\nNatural: On a rainy day, it is raining.",
            MusicAction.Meaning to "Meaning: The singer describes a rainy day.\nTone: Calm and a little sad.\nHow Korean and English combine: The English sets the scene and 비가 와요 says it rains.\nOther readings: None\nCertainty: The words say it rains; the mood is my reading.",
            MusicAction.Grammar to "- 비가: 비 with the subject particle 가.\n- 와요: the polite present of 오다, used for rain falling.",
            MusicAction.Words to "- 비 (비): rain — the subject of the line\n- rainy day (rainy day): a day with rain — sets the time",
            MusicAction.Explain to "Explanation: In Korean, rain \"comes\": 비가 와요 means it is raining. The English part sets the scene.",
        )
        for ((a, out) in good) assertEquals(a.name, emptyList<String>(), musicProblems(a, out, one, song))
    }

    @Test
    fun badAnswersAreRejected() {
        assertTrue("invented Korean" , "korean-outside" in musicProblems(MusicAction.Grammar, "- 비가: the subject. Also 눈이 내려요 means it snows here today.", one, song))
        assertTrue("the song continued", "continues" in musicProblems(MusicAction.Meaning, "Meaning: Then 노란우산을들고가요 follows.\nTone: calm and quiet\nHow Korean and English combine: both say rain\nCertainty: sure about rain", one, song))
        assertTrue("no headings", "headings" in musicProblems(MusicAction.Translation, "It is raining on a rainy day, the singer says.", one, song))
        assertTrue("no headings", "headings" in musicProblems(MusicAction.Meaning, "Meaning: rain falls on a rainy day here.\nTone: calm", one, song))
        assertTrue("other language", "not-english" in musicProblems(MusicAction.Explain, "Explanation: 비가 와요는 비가 온다는 뜻이에요 비가 와요", one, song))
        assertTrue("Explain's format", "format" in musicProblems(MusicAction.Explain, "In Korean the rain comes, so this means it is raining today.", one, song))
        assertTrue("too short", "short" in musicProblems(MusicAction.Words, "- 비", one, song))
    }

    /** D0241-4: one word gets a short answer, and that is right: what counts is that it says its meaning in English. */
    @Test
    fun wordsOfOneWordMayBeShort() {
        val umbrella = MusicSelection("우산", before = null, after = null, facts = emptyList())
        assertTrue(musicPrompt(MusicAction.Words, umbrella).endsWith("\n우산: (meaning)"))
        assertTrue("List at most 5" in musicPrompt(MusicAction.Words, one))
        for (good in listOf("- 우산: umbrella", "우산 (우산): umbrella", "- 우산 (우산): umbrella — the thing carried in the rain"))
            assertEquals(good, emptyList<String>(), musicProblems(MusicAction.Words, good, umbrella, song))
        for (bad in listOf("- 우산", "- 우산:", "umbrella", "- 우산: 우산", "- 우산: 傘 umbrella", "- 우산: umbrella, as in 눈사람"))
            assertTrue(bad, musicProblems(MusicAction.Words, bad, umbrella, song).isNotEmpty())
    }

    @Test
    fun theAnswersSections() {
        val out = "Meaning: It rains.\nTone: Calm.\nOther readings: None\nCertainty: Sure."
        assertEquals(listOf("Meaning" to "It rains.", "Tone" to "Calm.", "Certainty" to "Sure."), meaningSections(out))
        assertEquals(Triple("on a rainy day, rain comes", "It is raining.", null as String?), translationParts("Literal: on a rainy day, rain comes\nNatural: It is raining."))
        assertEquals("In Korean, rain comes.", explanation("Explanation: In Korean, rain comes."))
        assertEquals(listOf("비가: the subject.", "와요: polite."), bullets("- 비가: the subject.\n- 와요: polite."))
    }

    /** On the phone the gate's plainText takes the "- " marks off (QA, PR 6): the lines still come through. */
    @Test
    fun linesWithoutListMarks() {
        val grammar = "\"비가 와요\"\nHere is the grammar:\n비가: the subject.\n\n와요: polite."
        assertEquals(listOf("비가: the subject.", "와요: polite."), bullets(grammar))
        val words = "\"on a rainy day 비가 와요\"\n\nUseful words or expressions:\n비 (비): rain — the subject\nrainy day: a day of rain — when\n\"비가\" means rain."
        assertEquals(listOf("비 (비)" to "rain — the subject", "rainy day" to "a day of rain — when"), wordRows(words))
        assertEquals("a dash instead of the colon", listOf("rain" to "water from the sky", "와요" to "comes"), wordRows("Useful words:\nrain - water from the sky\n와요 - comes"))
        assertEquals("quotes inside a row", listOf("비가 와요" to "This means \"It rains.\""), wordRows("\"비가 와요\" - This means \"It rains.\""))
        assertEquals("the song line itself is not a point", listOf("비가: the subject."), bullets("on a rainy day\n비가 와요\n비가: the subject.", except = one.text))
    }

    @Test
    fun factsBySpansAndRules() {
        val notes = ReaderNotes(mapOf("비" to Gloss.Entry("비", "rain", "notes.pdf", emptyList())), setOf("오다"), listOf("-아/어요" to "polite"), emptyList())
        assertEquals(listOf("ko" to "비가 와요", "en" to "on a rainy day", "ko" to "우산"), segments("비가 와요 on a rainy day, 우산"))
        val f = musicFacts("비가 와요", notes)
        assertEquals("비가: base form 비; particle 가; in the learner's notes: rain", f[0])
        assertTrue(f[1], f[1].startsWith("와요: base form 오다"))
        assertTrue("no grammar point facts in v3", f.none { "grammar point" in it })
    }
}

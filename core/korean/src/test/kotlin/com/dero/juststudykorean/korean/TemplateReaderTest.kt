package com.dero.juststudykorean.korean

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** D0236: the reader understands the whole template. Invented notes only. */
class TemplateReaderTest {
    private fun read(text: String) = chunkDocument(1, "t.pdf", text.trim().split("\n\u000c\n").mapIndexed { i, t -> ExtractedPage(i + 1, null, t) })
    private fun words(text: String) = read(text).flatMap(::extractPairs)
    private fun grammar(text: String) = read(text).flatMap(::extractGrammar)
    private fun particles(rows: String) = grammar("## Particles\n" + rows.trim()).map { listOf(it.pattern, it.meaning, it.examples.single().first, it.examples.single().second) }

    // 1 · Particle rows

    private val to = "에\nPlace\n서랍 속에 있어요. — It is in the drawer."
    private val only = "만\nOnly\n우유만 마셔요. — I only drink milk."
    private val toRow = listOf("에", "Place", "서랍 속에 있어요.", "It is in the drawer.")
    private val onlyRow = listOf("만", "Only", "우유만 마셔요.", "I only drink milk.")

    @Test
    fun aColonInTheFunctionDoesNotEndTheGroup() {
        val row = "요\nPoliteness: added at the end\n저는요? — And me?"
        assertEquals(listOf(toRow, listOf("요", "Politeness: added at the end", "저는요?", "And me?"), onlyRow), particles("$to\n$row\n$only"))
    }

    @Test
    fun longParticlesWithParenthesesOrSpaces() {
        val rows = listOf("에서부터", "에다(가)", "을/를 통해(서)", "(이)고 뭐고").map { listOf(it, "Some function", "공원에서 놀아요.", "I play in the park.") }
        assertEquals(rows, particles(rows.joinToString("\n") { "${it[0]}\n${it[1]}\n${it[2]} — ${it[3]}" }))
    }

    @Test
    fun koreanInTheFunctionStaysInTheFunction() {
        val row = "도\nAlso, too (replaces 은/는, 이/가)\n저도 차를 좋아해요. — I like tea too."
        assertEquals(listOf(toRow, listOf("도", "Also, too (replaces 은/는, 이/가)", "저도 차를 좋아해요.", "I like tea too."), onlyRow), particles("$to\n$row\n$only"))
    }

    @Test
    fun anExampleThatStartsWithANumberIsWhole() {
        val row = "당\nPer, for each\n1인당 두 개 주세요. — Two for each person, please."
        assertEquals(listOf(toRow, listOf("당", "Per, for each", "1인당 두 개 주세요.", "Two for each person, please."), onlyRow), particles("$to\n$row\n$only"))
    }

    @Test
    fun wrappedLinesStayInTheirCell() {
        val row = "처럼\nLike, as: used after the noun you compare with,\nnever after a verb\n제 동생은 아침마다 새처럼\n노래해요. — My little brother sings like a bird\nevery morning."
        assertEquals(
            listOf(toRow, listOf("처럼", "Like, as: used after the noun you compare with, never after a verb", "제 동생은 아침마다 새처럼 노래해요.", "My little brother sings like a bird every morning."), onlyRow),
            particles("$to\n$row\n$only"),
        )
    }

    @Test
    fun theTableHeaderAndAStudyTipAreNotPartOfAnyRow() {
        val third = "도\nAlso\n저도 가요. — I go too."
        val got = particles("Particle\nMain function\nExample\n$to\n$only\n$third\nStudy tip: say each one aloud.\nThen write it.")
        assertEquals(listOf(toRow, onlyRow, listOf("도", "Also", "저도 가요.", "I go too.")), got)
    }

    @Test
    fun aParticleExampleIsNeverAWord() = assertTrue(words("## Particles\n" + List(3) { "에다(가)\nOnto: adds to a place\n책상에다가 놓으세요. — Put it on the desk." }.joinToString("\n")).isEmpty())

    // 2 · Numbered sentences

    private val sentences = "1. 친구가 노래하는 걸 들었어요 = I heard my friend singing\n" +
        "This sentence focuses on the action of singing, and not on the person who sings it at that moment.\n" +
        "2. 10시에 공원에서 만나요 = Let's meet in the park at ten\nIt is a polite way to make a plan with someone you know well."

    @Test
    fun everyNumberedEntryUnderAListTitleIsACard() {
        for (title in listOf("Sentences", "Sentences 26–50", "Words", "Vocabulary 3")) {
            val chunks = read("## $title\n$sentences")
            assertEquals("explanation", chunks.single().contentType)
            assertEquals(title, listOf("친구가 노래하는 걸 들었어요", "10시에 공원에서 만나요"), chunks.flatMap(::extractPairs).map { it.korean })
        }
    }

    @Test
    fun underOtherTitlesASentenceStillIllustratesGrammar() {
        for (title in listOf("Same sentence different meaning", "Word order", "Sentence endings")) assertEquals(title, emptyList<VocabPair>(), words("## $title\n$sentences"))
    }

    // 3 · Grammar titles without a dash

    @Test
    fun aTitleWithoutADashIsGrammarWithStructureOrExplanation() {
        val text = "## Grammar\n6. -네요\nMeaning: surprise\nExamples:\n좋네요. = Nice.\n" +
            "7. 경우\nMeaning: case, in the event of\nStructure:\n- V + 는 경우에\nExamples:\n1. 비가 오는 경우에 집에 있어요. = If it rains, I stay home.\n2. 늦는 경우에 전화하세요. = If you are late, call.\n" +
            "8. 얼마나 자주\nMeaning: how often\nExamples:\n1. 얼마나 자주 가요? = How often do you go?\nExplanation:\nIt asks about frequency."
        val points = grammar(text)
        assertEquals(listOf("-네요", "경우", "얼마나 자주"), points.map { it.pattern })
        assertEquals("case, in the event of", points[1].meaning)
        assertEquals(listOf("V + 는 경우에"), points[1].forms)
        assertEquals(2, points[1].examples.size)
        assertEquals("It asks about frequency.", points[2].explanation)
        assertEquals(emptyList<VocabPair>(), words(text))
        assertEquals(listOf("-네요", "경우", "얼마나 자주"), read(text).flatMap(::referencePoints).map { it.pattern })
    }

    @Test
    fun aWordWithMeaningAndNoGrammarPartsIsStillAWord() {
        val text = "## Vocabulary\n7. 지갑\nMeaning: Wallet\nExamples:\n지갑을 잃어버렸어요. = I lost my wallet.\n8. 경우\nMeaning: case\nExplanation:\nUsed for conditions.\n9. 우산\nMeaning: Umbrella"
        assertEquals(listOf("지갑" to "Wallet", "우산" to "Umbrella"), words(text).map { it.korean to it.english })
        assertEquals(listOf("경우"), grammar(text).map { it.pattern })
    }

    // 4 · Korean in parentheses in the meaning

    @Test
    fun koreanInParenthesesInTheMeaning() {
        val w = words("## Vocabulary\n1. 미소짓다 = To smile (미소를 짓다)\n저는 매일 미소짓고 살아요. = I smile every day.\n2. 지갑 = Wallet").first()
        assertEquals("미소짓다" to "To smile", w.korean to w.english) // the English side never shows the answer
        assertEquals(listOf("미소를 짓다"), w.notes)
        assertEquals("I smile every day", w.exampleEn)
        val below = words("## Vocabulary\n1. 미소짓다\nMeaning: To smile (미소를 짓다)\n2. 지갑 = Wallet").first()
        assertEquals("To smile" to listOf("미소를 짓다"), below.english to below.notes)
    }

    @Test
    fun koreanOutsideParenthesesIsStillNotAMeaning() = assertEquals(listOf("지갑"), words("## Vocabulary\n1. 미소짓다 = 미소를 짓다 to smile\n2. 지갑 = Wallet").map { it.korean })

    // 5 · Acronyms in a Korean sentence

    @Test
    fun acronymsAreStillKorean() {
        val w = words("## Sentences\n1. TV를 보고 잤어요 = I watched TV and slept\n2. 내일 KTX로 가요 = I am going by KTX tomorrow\n3. 시험\nMeaning: Exam\nTOPIK 시험을 봤어요.\nTranslation: I took the TOPIK exam.\n어제 TOPIK 시험이 끝났어요. = The TOPIK exam ended yesterday.")
        assertEquals(listOf("TV를 보고 잤어요", "내일 KTX로 가요", "시험"), w.map { it.korean })
        assertEquals(listOf("TOPIK 시험을 봤어요." to "I took the TOPIK exam.", "어제 TOPIK 시험이 끝났어요." to "The TOPIK exam ended yesterday"), w[2].examples)
    }

    @Test
    fun acronymsInGrammarExamples() {
        val text = "## Grammar\n1. -(으)면서\nMeaning: while\nExamples:\n밥을 먹으면서 이야기해요. = We talk while eating\nTV를 보면서 쉬어요.\nTranslation: I rest while watching TV."
        val expected = listOf("밥을 먹으면서 이야기해요." to "We talk while eating", "TV를 보면서 쉬어요." to "I rest while watching TV.")
        assertEquals(expected, grammar(text).single().examples)
        assertEquals(expected, read(text).flatMap(::referencePoints).single().examples.map { it[0] to it[1] })
    }

    /** D0236-8: what the Quiz and the cards read, and what the Grammar screen shows, for the same examples. */
    private fun bothRead(examples: String, vararg expected: Pair<String, String>) {
        val text = "## Grammar\n1. -(으)면서\nMeaning: while\nExamples:\n$examples"
        assertEquals("Quiz", expected.toList(), grammar(text).single().examples)
        assertEquals("Grammar", expected.toList(), read(text).flatMap(::referencePoints).single().examples.map { it[0] to it[1] })
    }

    private val talk = "밥을 먹으면서 이야기해요." to "We talk while eating."
    private val walk = "노래를 들으면서 걸어요." to "I walk while listening to music."
    private val rest = "TV를 보면서 쉬어요." to "I rest while watching TV."
    private fun lines(vararg examples: Pair<String, String>) = examples.joinToString("\n") { "${it.first}\nTranslation: ${it.second}" }

    @Test
    fun twoExamplesWithTheirTranslationBelow() = bothRead(lines(talk, walk), talk, walk)

    @Test
    fun threeExamplesWithTheirTranslationBelow() = bothRead(lines(talk, walk, "웃으면서 인사해요." to "I greet people with a smile."), talk, walk, "웃으면서 인사해요." to "I greet people with a smile.")

    @Test
    fun anExampleWithAnAcronymAfterATranslation() = bothRead(lines(talk, rest, walk), talk, rest, walk)

    @Test
    fun aTranslationInTwoLinesStaysWhole() = bothRead(
        lines(talk.first to "We talk while eating, and then\nwe go back to work.", walk), talk.first to "We talk while eating, and then we go back to work.", walk,
    )

    @Test
    fun aTranslationWhoseSecondLineNamesKoreanStaysWhole() = bothRead(
        lines(talk.first to "We talk while eating (the verb here\nis 먹다, to eat).", walk), talk.first to "We talk while eating (the verb here is 먹다, to eat).", walk,
    )

    /** A translation that fills its line without a full stop, and a Korean sentence that the PDF cut in two. */
    @Test
    fun longLinesDoNotMixTwoExamples() {
        val english = "My friend and I always talk for a very long time while we are eating dinner together at the small restaurant near my house"
        val one = "저는 주말마다 친구하고 같이 공원에서 음악을 들으면서 천천히 걷는 것을 정말 좋아하고 가끔은 벤치에 앉아서 커피도 마시면서 이런저런 이야기를"
        bothRead("${lines(talk.first to english)}\n$one\n오래 해요.\nTranslation: I like walking slowly.", talk.first to english, "$one 오래 해요." to "I like walking slowly.")
    }

    private val thanks = "고마워요! — 뭘요." to "Thanks! — It's nothing"

    /** D0236-9: a dialogue in one line, "A — B = X — Y": its translation starts at the "=". */
    @Test
    fun aDialogueInOneLine() {
        bothRead("${thanks.first} = ${thanks.second}.\n${talk.first} = We talk while eating.", thanks, talk.first to "We talk while eating")
        bothRead("1. ${thanks.first} = ${thanks.second}.\n2. TV 봐요? — 아니요, 자요. = Watching TV? — No, sleeping.", thanks, "TV 봐요? — 아니요, 자요." to "Watching TV? — No, sleeping")
    }

    @Test
    fun aDialogueUnderAWordAndAsANumberedSentence() {
        assertEquals(listOf(thanks), words("## Vocabulary\n1. 뭘요 = It's nothing\n${thanks.first} = ${thanks.second}.").single().examples)
        assertEquals(thanks, words("## Sentences\n1. ${thanks.first} = ${thanks.second}\n2. 지갑 = Wallet").first().let { it.korean to it.english })
    }

    /** With a dash alone, with English before the "=" and in the particles, the dash goes on separating. */
    @Test
    fun theOtherDashesAreReadAsBefore() {
        bothRead("${talk.first} — We talk while eating.", talk.first to "We talk while eating")
        bothRead("${walk.first} — I walk, x = y.", walk.first to "I walk, x = y")
        val rows = "## Particles\n도\nAlso\n저도 차를 좋아해요. — I like tea too.\n만\nOnly\n물만 마셔요. — I only drink water (only = just).\n에\nPlace\n서랍 속에 있어요. — It is in the drawer."
        assertEquals(listOf("저도 차를 좋아해요." to "I like tea too.", "물만 마셔요." to "I only drink water (only = just).", "서랍 속에 있어요." to "It is in the drawer."), grammar(rows).map { it.examples.single() })
    }

    @Test
    fun englishFirstIsStillNotAKoreanEntry() = assertEquals(emptyList<VocabPair>(), words("## Vocabulary\n1. TV = 텔레비전\n2. To watch TV = 텔레비전을 보다"))
}

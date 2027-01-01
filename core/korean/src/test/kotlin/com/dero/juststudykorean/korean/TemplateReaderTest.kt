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

    @Test
    fun englishFirstIsStillNotAKoreanEntry() = assertEquals(emptyList<VocabPair>(), words("## Vocabulary\n1. TV = 텔레비전\n2. To watch TV = 텔레비전을 보다"))
}

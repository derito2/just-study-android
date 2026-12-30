package com.dero.juststudykorean.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * design/botones.md 2: every button of the app has the look and the language of the table. It reads the sources, so a
 * button added without a row in the table fails here (the owner decides its look).
 */
class ButtonTableTest {
    private enum class Says { En, Ko, Both, Icon, Chance }
    private data class Row(val look: String, val says: Says, val ko: String? = null)
    private data class Call(val file: String, val title: String, val row: Row)

    private val table = buildMap {
        fun rows(look: String, says: Says, vararg titles: String) = titles.forEach { val (t, ko) = it.split("|").let { p -> p[0] to p.getOrNull(1) }; put(t, Row(look, says, ko)) }
        rows("Jelly", Says.Ko, "Start a quiz|퀴즈 시작", "Practice this|연습하기", "Start quiz|퀴즈 시작")
        rows("Jelly", Says.Both, "Go to Library|자료실로", "All vocabulary|모든 단어", "Fix these weaknesses|약점 고치기")
        rows("Jelly", Says.En, "Ask what to do", "Practice saved questions")
        rows(
            "Soft", Says.En, "Combine", "Leave", "Stay", "Explain more", "Hear sentence", "Copy", "Pick a .txt File", "Pick a PDF",
            "Discard", "Keep Editing", "Remove", "Retry", "Open", "Close", "Download", "Replace", "Ready", "Back",
        )
        rows(
            "Soft", Says.Ko, "Delete|삭제", "Cancel|취소", "Skip|건너뛰기", "Skip all|모두 건너뛰기", "Settings|설정", "Yes, delete|삭제",
            "Try again|다시 시도", "Example in a phrase|예문",
        )
        rows("Soft", Says.Icon, "Replay", "Slower", "Keep", "Edit", "Clear")
        rows(
            "JellyRound", Says.Ko, "Create cards|카드 만들기", "Back to decks|덱으로 돌아가기", "Generate quiz|퀴즈 만들기", "Next question|다음 문제", "See results|결과 보기",
            "New quiz|새 퀴즈", "Create deck|덱 만들기", "Resume|계속하기", "End session|끝내기", "Done|완료", "Next|다음", "Quiz me|퀴즈 하기",
            "Make a deck|덱 만들기", "Add a Song|노래 추가", "Continue|계속", "Save|저장", "Analyze|분석", "Write a Note|노트 쓰기", "Add|추가", "Add all|모두 추가",
        )
        rows(
            "JellyRound", Says.En, "Check", "Open flashcards", "AI Explain", "Practice sentence", "Open Library", "Practice the ones I missed", "Add to deck",
            "Explain this sentence", "Paste Lyrics", "Analyze this Word", "Save Word", "Open Settings", "Study Song Words", "Study all",
        )
        rows("JellyRound", Says.Both, "What should I study?|뭘 공부할까요?", "Quiz on my mistakes|틀린 것으로 퀴즈") // Teacher with no conversation (D0232-1)
        rows("JellyRound", Says.Both, "Show answer") // in the Quiz; a card's is in exceptions
    }

    /** A title with another language in one place: in the study session, one language per card (design 4). */
    private val exceptions = mapOf(
        ("StudyScreen.kt" to "Show answer") to Row("JellyRound", Says.Chance),
        ("QuizHistoryCard.kt" to "Continue") to Row("JellyRound", Says.En), // a quiz left half way (D0231-3)
    )

    /** The buttons whose title is made on the fly, by a piece of it: their look and all they can say in Korean. */
    private val made = listOf(
        "Choose files" to Row("JellyRound", Says.Ko, "올리는 중… 파일 선택"), "Create cards" to Row("JellyRound", Says.Ko, "카드 만드는 중… 카드 만들기"),
        "See results" to Row("JellyRound", Says.Ko, "다음 문제 결과 보기"), "Pause" to Row("JellyRound", Says.Ko, "일시정지 계속하기 시작"),
        "Play again" to Row("JellyRound", Says.Ko, "시작 다시 하기"), "Checking…" to Row("JellyRound", Says.En),
        "label" to Row("JellyRound", Says.Ko, "저장 추가 \$ready/\${ui.items.size} 그래도 추가 추가"),
        "you missed" to Row("JellyRound", Says.Ko, "틀린 문제 \${missed.size}개 다시 풀기"),
        "retryLabel" to Row("Soft", Says.Ko, "다시 시도 Try again"), "rating.name" to Row("Jelly", Says.Chance),
    )

    private val calls: List<Call> by lazy {
        File("src/main/java").walk().filter { it.extension == "kt" && it.name != "StickerButton.kt" }.flatMap { f ->
            val s = f.readText()
            Regex("""(?<![\w.])StickerButton\(""").findAll(s).map { m ->
                val args = s.substring(m.range.last + 1, close(s, m.range.last))
                val look = Regex("""look = ButtonLook\.(\w+)""").find(args)!!.groupValues[1]
                val ko = Regex("""\bko = (.*?)(?=, \w+ = |,?\s*$)""", RegexOption.DOT_MATCHES_ALL).find(args)?.groupValues?.get(1)?.let { e -> Regex("\"([^\"]*)\"").findAll(e).joinToString(" ") { it.groupValues[1] } }
                val says = when { "icon = " in args -> Says.Icon; ko == null && "ko = " !in args -> Says.En; "koreanOnly = true" in args -> Says.Ko; "koreanOnly = korean" in args -> Says.Chance; else -> Says.Both }
                Call(f.name, args.trim().let { a -> if (a.startsWith("\"")) a.drop(1).substringBefore("\"") else a.substringBefore(", ") }, Row(look, says, ko))
            }
        }.toList()
    }

    private fun close(s: String, open: Int): Int {
        var depth = 0
        for (i in open until s.length) { if (s[i] == '(') depth++; if (s[i] == ')' && --depth == 0) return i }
        error("no end")
    }

    @Test
    fun everyButtonIsAsTheTableSays() {
        assertTrue("${calls.size} calls", calls.size > 100)
        val wrong = calls.mapNotNull { c ->
            val expected = exceptions[c.file to c.title] ?: table[c.title] ?: made.firstOrNull { it.first in c.title }?.second
            when {
                expected == null -> "${c.file}: \"${c.title}\" is not in the table"
                expected.look != c.row.look || expected.says != c.row.says -> "${c.file}: \"${c.title}\" is ${c.row}, not $expected"
                expected.ko != null && c.title != "Show answer" && expected.ko != c.row.ko -> "${c.file}: \"${c.title}\" says ${c.row.ko}, not ${expected.ko}"
                else -> null
            }
        }
        assertEquals("", wrong.joinToString("\n"))
    }

    @Test
    fun theSameTitleHasTheSameLookAndLanguage() {
        val different = calls.filter { (it.file to it.title) !in exceptions && it.title in table }.groupBy { it.title }.filterValues { all -> all.map { it.row.look to it.row.says }.toSet().size > 1 }
        assertEquals(emptyMap<String, List<Call>>(), different)
    }
}

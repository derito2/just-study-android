package com.dero.aibench

import com.dero.juststudykorean.korean.Chunk
import com.dero.juststudykorean.korean.ai.MusicAction
import com.dero.juststudykorean.korean.ai.MusicSelection
import com.dero.juststudykorean.korean.ai.judgePrompt
import com.dero.juststudykorean.korean.ai.musicPrompt
import com.dero.juststudykorean.korean.ai.teacherPrompt
import com.dero.juststudykorean.korean.teacher.Hit
import com.dero.juststudykorean.korean.teacher.Source

// Phase 18 (§1 of docs/FASE_18_PLAN.md): the three sets. Everything here is invented for the bench (D18-5): no text of
// the owner's notes. The prompts are the app's own functions from :core:korean, called as the app calls them.

/** One call of the bench: [prompt] as the app would send it, with the app's own output limit and temperature. */
class Case(val use: String, val id: String, val prompt: String, val maxTokens: Int, val temperature: Float?, val check: (String) -> Boolean)

// ---- Teacher (TeacherService: teacherPrompt + validTeacher, 256 tokens, the default temperature): 20 questions, level 1–2.

private fun source(n: Int, topic: String, type: String, text: String) =
    Source(n, Hit("bench:$n", text, 0.2, Chunk(0, "bench_notes.pdf", n, n, null, topic, type, "mixed", text), lexical = true))

/** A question and the fragments of (invented) notes it gets. */
class TeacherItem(val question: String, val sources: List<Source>)

val TEACHER: List<TeacherItem> = listOf(
    "What does -고 싶다 mean?" to "## Grammar\n1. -고 싶다\nMeaning: to want to (do)\nV + 고 싶다\n저는 커피를 마시고 싶어요 = I want to drink coffee.",
    "When do I use 은 and when 는?" to "## Grammar\n2. Topic particle 은/는\n은 after a consonant: 책은\n는 after a vowel: 학교는\n저는 학생이에요 = I am a student.",
    "How do I use 이/가?" to "## Grammar\n3. Subject particle 이/가\n이 after a consonant, 가 after a vowel\n고양이가 자요 = The cat is sleeping.\n책이 있어요 = There is a book.",
    "What is the difference between 을 and 를?" to "## Grammar\n4. Object particle 을/를\n을 after a consonant: 밥을\n를 after a vowel: 커피를\n밥을 먹어요 = I eat rice.",
    "How do I say I went somewhere?" to "## Grammar\n5. Past tense -았/었어요\n가다 → 갔어요\n어제 시장에 갔어요 = I went to the market yesterday.",
    "What does -아서/어서 do?" to "## Grammar\n6. -아서/어서\nMeaning: so, because; or a first action before the next\n비가 와서 집에 있어요 = It is raining, so I am at home.",
    "How do I make a sentence negative with 안?" to "## Grammar\n7. 안 + verb\n안 puts 'not' before the verb\n오늘은 안 가요 = I am not going today.",
    "What does -(으)ㄹ 거예요 mean?" to "## Grammar\n8. Future -(으)ㄹ 거예요\nMeaning: will, going to\n내일 친구를 만날 거예요 = I will meet a friend tomorrow.",
    "How do I ask someone to do something politely?" to "## Grammar\n9. -(으)세요\nA polite request: please do\n여기 앉으세요 = Please sit here.",
    "What is 에서 used for?" to "## Grammar\n10. Place particle 에서\nWhere an action happens\n도서관에서 공부해요 = I study at the library.",
    "What does 에 mean with time?" to "## Grammar\n11. Time particle 에\nAt a time: 세 시에, 월요일에\n세 시에 만나요 = Let's meet at three.",
    "How do I say 'and' between two nouns?" to "## Grammar\n12. 하고 / 와·과\nJoins two nouns: and\n빵하고 우유를 샀어요 = I bought bread and milk.",
    "What does -지만 mean?" to "## Grammar\n13. -지만\nMeaning: but, although\n비싸지만 맛있어요 = It is expensive but tasty.",
    "How do I say I can do something?" to "## Grammar\n14. -(으)ㄹ 수 있다\nMeaning: can, to be able to\n수영할 수 있어요 = I can swim.",
    "What does 아주 mean?" to "## Vocabulary\n1. 아주 = very\n2. 조금 = a little\n이 책은 아주 재미있어요 = This book is very interesting.",
    "How do I say 'library' in Korean?" to "## Vocabulary\n1. 도서관 = library\n2. 학교 = school\n3. 식당 = restaurant\n도서관에 가요 = I go to the library.",
    "What does -고 mean between two verbs?" to "## Grammar\n15. -고\nMeaning: and (then)\n밥을 먹고 공부해요 = I eat and then study.",
    "When do I use -네요?" to "## Grammar\n16. -네요\nSurprise or a new discovery about something now\n날씨가 좋네요 = Oh, the weather is nice.",
    "What is the polite ending -아요/어요?" to "## Grammar\n17. -아요/어요\nThe polite present ending\n가다 → 가요, 먹다 → 먹어요\n학교에 가요 = I go to school.",
    "How do I say I don't know?" to "## Vocabulary\n1. 알다 = to know\n2. 모르다 = to not know\n잘 모르겠어요 = I don't really know.",
).mapIndexed { i, (q, text) -> TeacherItem(q, listOf(source(1, "bench topic ${i + 1}", if (text.startsWith("## Vocabulary")) "vocabulary" else "grammar", text))) }

// ---- The judge (QuizAi: judgePrompt + judgeApproves, 32 tokens, temperature 0): 10 right, 10 wrong English answers.

class JudgeItem(val asked: String, val correct: String, val given: String, val right: Boolean)

val JUDGE: List<JudgeItem> = listOf(
    JudgeItem("사과", "Apple", "an apple", true),
    JudgeItem("학교에 가요", "I go to school", "I'm going to school", true),
    JudgeItem("배고파요", "I am hungry", "I'm hungry", true),
    JudgeItem("집", "House", "home", true),
    JudgeItem("빨리", "Quickly", "fast", true),
    JudgeItem("고마워요", "Thank you", "thanks", true),
    JudgeItem("예쁘다", "To be pretty", "pretty", true),
    JudgeItem("내일 만나요", "See you tomorrow", "let's meet tomorrow", true),
    JudgeItem("자동차", "Car", "automobile", true),
    JudgeItem("시작하다", "To start", "to begin", true),
    JudgeItem("사과", "Apple", "pear", false),
    JudgeItem("학교에 가요", "I go to school", "I come home from school", false),
    JudgeItem("배고파요", "I am hungry", "I am full", false),
    JudgeItem("집", "House", "car", false),
    JudgeItem("빨리", "Quickly", "slowly", false),
    JudgeItem("고마워요", "Thank you", "sorry", false),
    JudgeItem("예쁘다", "To be pretty", "to be ugly", false),
    JudgeItem("내일 만나요", "See you tomorrow", "I saw you yesterday", false),
    JudgeItem("자동차", "Car", "bicycle", false),
    JudgeItem("시작하다", "To start", "to finish", false),
)

// ---- Korean examples (Music Explain as PoC 7 measured it, "music-3": 78 %): 30 common words, 220 tokens.

/**
 * music-3's Explain added this after the sentence the app's Explain (music-3e) keeps; verbatim from PoC 7
 * (docs/poc/7-music.md, style 3), the prompt that gave 78 %.
 */
const val EXAMPLES_V3 = " Then write two new example sentences in Korean (Hangul), simple and complete, that use one of its words or endings " +
    "in an everyday situation. Put each on its own line: 'Example 1:', the Korean sentence, ' = ', its English translation. For " +
    "instance a line looks like this (format only, never use this sentence): Example 1: 저는 아침에 빵을 먹어요. = I eat bread in the " +
    "morning.\nNever copy, quote or continue the song in the examples."

val WORDS: List<String> = listOf(
    "학교", "친구", "물", "밥", "가다", "오다", "먹다", "마시다", "좋다", "크다", "작다", "사랑", "시간", "오늘", "내일",
    "날씨", "비", "집", "가족", "공부하다", "일하다", "보다", "듣다", "읽다", "쓰다", "행복하다", "바쁘다", "음악", "노래", "여행",
)

fun examplesPrompt(word: String) = musicPrompt(MusicAction.Explain, MusicSelection(word, null, null, emptyList())) + EXAMPLES_V3

private val EXAMPLE_LINE = Regex("^\\s*Example [12]:\\s*([^=]*[가-힣][^=]*)=\\s*\\S.*$", RegexOption.MULTILINE)

/** The two examples, Korean and English (format only; whether the Korean is right is checked by hand, §1). */
fun examples(output: String): List<String> = EXAMPLE_LINE.findAll(output).map { it.value.trim() }.toList()

fun cases(): List<Case> =
    TEACHER.mapIndexed { i, t ->
        Case("teacher", "t${i + 1}", teacherPrompt(t.question, t.sources), 256, null) {
            com.dero.juststudykorean.korean.ai.validTeacher(it, t.sources) != null
        }
    } + JUDGE.mapIndexed { i, j ->
        Case("judge", "j${i + 1}", judgePrompt(j.asked, j.correct, j.given), 32, 0f) {
            com.dero.juststudykorean.korean.ai.judgeApproves(it, j.given) == j.right
        }
    } + WORDS.mapIndexed { i, w -> Case("examples", "e${i + 1}", examplesPrompt(w), 220, null) { examples(it).size == 2 } }

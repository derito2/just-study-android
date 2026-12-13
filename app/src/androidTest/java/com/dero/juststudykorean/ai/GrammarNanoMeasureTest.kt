package com.dero.juststudykorean.ai

import android.os.SystemClock
import android.view.WindowManager
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dero.juststudykorean.MainActivity
import com.dero.juststudykorean.korean.VocabPair
import com.dero.juststudykorean.korean.ai.practicePrompt
import com.dero.juststudykorean.korean.ai.practiceSentence
import com.dero.juststudykorean.korean.ai.simplerPrompt
import com.dero.juststudykorean.korean.ai.validPractice
import com.dero.juststudykorean.korean.ai.validSimpler
import com.dero.juststudykorean.korean.ai.watchOut
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * 0.20.2 PR C (D0202-10) and PR D (GS-4) on the OPPO: Practice sentence and AI Explain, v2 against v3, on 20 grammar
 * points and 30 words written for this test (level 1–2), never the owner's notes. Writes files/ai-check/grammar.tsv
 * (the outputs for these made-up points, and the times) and grammar.txt (the figures). Run by hand; skipped without Nano.
 */
@RunWith(AndroidJUnit4::class)
class GrammarNanoMeasureTest {
    private class Point(val pattern: String, val meaning: String, val structure: List<String>, val explanation: List<String>, val examples: List<Pair<String, String>>, val notes: List<String>) {
        fun text() = (listOf("$pattern = $meaning") + structure + explanation + examples.map { (k, e) -> "$k = $e" } + notes).joinToString("\n")
    }

    private val words = listOf(
        "가다" to "to go", "오다" to "to come", "먹다" to "to eat", "마시다" to "to drink", "보다" to "to see, to watch", "읽다" to "to read",
        "자다" to "to sleep", "공부하다" to "to study", "일하다" to "to work", "만나다" to "to meet", "사다" to "to buy", "좋다" to "to be good",
        "바쁘다" to "to be busy", "춥다" to "to be cold", "크다" to "to be big", "학교" to "school", "집" to "house, home", "친구" to "friend",
        "커피" to "coffee", "물" to "water", "책" to "book", "영화" to "movie", "밥" to "rice, meal", "도서관" to "library", "회사" to "company, office",
        "오늘" to "today", "내일" to "tomorrow", "주말" to "weekend", "날씨" to "weather", "시간" to "time",
    ).map { (k, e) -> VocabPair(k, e) }

    private val points = listOf(
        Point("-아서/어서", "because, so (reason)", listOf("V/A + 아서/어서"), listOf("The first clause gives the reason for the second."), listOf("바빠서 못 가요" to "I can't go because I'm busy"), listOf("No commands or suggestions after it.")),
        Point("-고 싶다", "to want to", listOf("V + 고 싶다"), listOf("Says what the speaker wants to do."), listOf("영화를 보고 싶어요" to "I want to watch a movie"), listOf("For a third person use -고 싶어하다.")),
        Point("-(으)ㄹ 거예요", "will (future, plan)", listOf("V + (으)ㄹ 거예요"), listOf("A plan or a guess about the future."), listOf("내일 친구를 만날 거예요" to "I will meet a friend tomorrow"), emptyList()),
        Point("-았/었어요", "past tense (polite)", listOf("V/A + 았/었어요"), listOf("Something that already happened."), listOf("밥을 먹었어요" to "I ate"), emptyList()),
        Point("-고", "and (linking actions)", listOf("V/A + 고"), listOf("Links two actions or states."), listOf("책을 읽고 자요" to "I read a book and sleep"), emptyList()),
        Point("-지만", "but", listOf("V/A + 지만"), listOf("Contrasts two clauses."), listOf("날씨가 춥지만 좋아요" to "It's cold but nice"), emptyList()),
        Point("-(으)면", "if, when", listOf("V/A + (으)면"), listOf("A condition for the second clause."), listOf("시간이 있으면 와요" to "Come if you have time"), emptyList()),
        Point("-(으)러 가다", "to go in order to", listOf("V + (으)러 가다/오다"), listOf("The purpose of going or coming."), listOf("커피를 마시러 가요" to "I go to drink coffee"), listOf("Only with 가다, 오다 and similar verbs.")),
        Point("-(으)ㄹ 수 있다", "can, to be able to", listOf("V + (으)ㄹ 수 있다"), listOf("Ability or possibility."), listOf("내일 갈 수 있어요" to "I can go tomorrow"), emptyList()),
        Point("-지 않다", "not (long negation)", listOf("V/A + 지 않다"), listOf("Makes the verb negative."), listOf("오늘은 바쁘지 않아요" to "I'm not busy today"), emptyList()),
        Point("-(으)세요", "please (polite request)", listOf("V + (으)세요"), listOf("Asks someone politely to do something."), listOf("여기 앉으세요" to "Please sit here"), emptyList()),
        Point("-는데", "and, but (background)", listOf("V + 는데, A + (으)ㄴ데"), listOf("Gives background for what comes next."), listOf("비가 오는데 우산이 없어요" to "It's raining and I have no umbrella"), emptyList()),
        Point("-기 전에", "before doing", listOf("V + 기 전에"), listOf("Something happens before the action."), listOf("자기 전에 책을 읽어요" to "I read before sleeping"), emptyList()),
        Point("-(으)ㄴ 후에", "after doing", listOf("V + (으)ㄴ 후에"), listOf("Something happens after the action."), listOf("밥을 먹은 후에 공부해요" to "I study after eating"), emptyList()),
        Point("-고 있다", "to be doing (progressive)", listOf("V + 고 있다"), listOf("An action in progress."), listOf("지금 일하고 있어요" to "I'm working now"), emptyList()),
        Point("-아야/어야 하다", "to have to, must", listOf("V/A + 아야/어야 하다"), listOf("Obligation."), listOf("오늘 공부해야 해요" to "I have to study today"), emptyList()),
        Point("-(으)니까", "because, since", listOf("V/A + (으)니까"), listOf("A reason; it can come before a command or suggestion."), listOf("추우니까 집에 가요" to "Since it's cold, let's go home"), listOf("Unlike -아서/어서, a command can follow.")),
        Point("-(으)ㄹ까요?", "shall we? (suggestion)", listOf("V + (으)ㄹ까요?"), listOf("Suggests doing something together or asks an opinion."), listOf("같이 갈까요?" to "Shall we go together?"), emptyList()),
        Point("-보다", "than (comparison)", listOf("N + 보다"), listOf("Compares two things; the thing after 보다 is the base."), listOf("커피보다 물이 좋아요" to "I like water more than coffee"), emptyList()),
        Point("-에서", "at, in (place of an action)", listOf("N + 에서"), listOf("The place where an action happens."), listOf("도서관에서 공부해요" to "I study at the library"), listOf("For where something is, use 에.")),
    )

    // v2 as it was (grammar.simpler.v2, grammar.practice.v2), to compare against.
    private fun simplerV2(point: String) =
        "Explain this Korean grammar point from the learner's notes to a beginner, more simply, in 2 or 3 short English " +
            "sentences. Keep the rule as the point gives it and every use it lists (if it has two uses, explain both). " +
            "Quote Korean only from the point below; write no other Korean.\n\nGrammar point:\n$point"
    private fun practiceV2(pattern: String, ws: List<String>) =
        "Write ONE short Korean sentence for a beginner that uses the grammar pattern $pattern and only these Korean words " +
            "(you may conjugate them): ${ws.joinToString(", ")}. Answer in exactly this format and nothing else:\nKOREAN: <sentence>"

    private fun clean(s: String?) = s.orEmpty().replace("\t", " ").replace("\n", " ⏎ ")

    @Test
    fun grammarV2AgainstV3() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = File(context.filesDir, "ai-check").apply { mkdirs() }
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { it.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
            val model = MlKitNano()
            val state = NanoState(model).also { it.refresh() }
            val until = SystemClock.elapsedRealtime() + 10_000
            while (state.status.value != NanoStatus.Available && SystemClock.elapsedRealtime() < until) delay(200)
            assumeTrue("Nano is not Available", state.status.value == NanoStatus.Available)
            val gate = NanoGate(model, state) { false }
            val rows = StringBuilder("use\tversion\tpattern\tms\tgate\tvalid\tkorean\tenglish\tbuilt_or_text\n")
            val allowed = { p: Point -> p.text() + "\n" + words.joinToString("\n") { "${it.korean} = ${it.english}" } }
            suspend fun timed(block: suspend () -> Any?): Pair<Long, Any?> { val t0 = SystemClock.elapsedRealtime(); val r = block(); return (SystemClock.elapsedRealtime() - t0) to r }
            for (p in points) {
                val point = p.text()
                val watch = p.explanation.isNotEmpty() || p.notes.isNotEmpty()
                var raw = ""
                // AI Explain (no cache here, so both versions really run).
                for (v in listOf("v2", "v3")) {
                    val prompt = if (v == "v2") simplerV2(point) else simplerPrompt(point, p.meaning)
                    val (ms, out) = timed { gate.ask(AiRequest(AiUse.Grammar, "measure.simpler.$v", prompt, point, 200)) { raw = it; if (v == "v2") it.trim() else validSimpler(it, point, p.meaning, watch) } }
                    rows.append("simpler\t$v\t${p.pattern}\t$ms\t${gate.lastResult}\t${out != null}\t\t\t${clean(raw)}\n")
                }
                // Practice sentence.
                for (v in listOf("v2", "v3")) {
                    val prompt = if (v == "v2") practiceV2(p.pattern, words.map { it.korean }) else practicePrompt(p.pattern, words.map { it.korean })
                    val (ms, out) = timed {
                        gate.ask(AiRequest(AiUse.Grammar, "measure.practice.$v", prompt, allowed(p), if (v == "v2") 96 else 160, 0.7f)) {
                            raw = it
                            if (v == "v2") validPractice(it, p.pattern, allowed(p)) else practiceSentence(it, p.pattern, p.meaning, allowed(p), words, watchOut(p.notes, p.explanation))
                        }
                    }
                    val s = out as? com.dero.juststudykorean.korean.ai.PracticeSentence
                    val ko = s?.korean ?: (out as? String).orEmpty()
                    val rawEn = raw.lines().firstOrNull { it.trim().startsWith("ENGLISH:", true) }?.substringAfter(":")?.trim()
                    rows.append("practice\t$v\t${p.pattern}\t$ms\t${gate.lastResult}\t${out != null}\t${clean(ko)}\t${clean(s?.english ?: if (s != null) "(rejected: $rawEn)" else "")}\t${clean(s?.built?.joinToString(" | ") { "${it.label}: ${it.bold}${it.rest}" } ?: raw)}\n")
                }
            }
            File(dir, "grammar.tsv").writeText(rows.toString())
        }
    }
}

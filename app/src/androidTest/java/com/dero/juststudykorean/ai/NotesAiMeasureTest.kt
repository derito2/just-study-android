package com.dero.juststudykorean.ai

import android.os.SystemClock
import android.view.WindowManager
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dero.juststudykorean.MainActivity
import com.dero.juststudykorean.data.ai.NotesAi
import com.dero.juststudykorean.korean.notes.NoteKind
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * FASE_14_PLAN PR 4 task 4 (docs/poc/8-notes.md), on the OPPO: notes-v1 on 30 invented entries (10 of each kind; common
 * level 1–2 Korean, never the owner's notes, D14-8), without your meaning so Nano proposes it. Writes the figures and
 * the proposals to files/notes-measure/ of the app under test (to read the usefulness by hand); logs nothing.
 */
@RunWith(AndroidJUnit4::class)
class NotesAiMeasureTest {
    private val entries: List<Pair<NoteKind?, String>> =
        listOf("사과", "학교", "우유", "친구", "시장", "버스", "의자", "날씨", "가방", "기린").map { NoteKind.Word to it } +
            listOf(
                "비가 와요.", "배가 고파요.", "어디에 가요?", "같이 먹을까요?", "내일 시간 있어요?",
                "이거 얼마예요?", "천천히 말해 주세요.", "오늘 정말 추워요!", "저는 학생이에요.", "주말에 영화를 봤어요.",
            ).map { NoteKind.Sentence to it } +
            listOf("-아서/어서", "-고", "-지만", "-(으)니까", "-(으)면", "-고 싶다", "-(으)ㄹ 수 있다", "-아야/어야 하다", "-는 것", "-(으)러 가다")
                .map { NoteKind.Grammar to it }

    @Test
    fun thirtyInventedNotes() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = File(context.filesDir, "notes-measure").apply { mkdirs() }
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { it.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
            val model = MlKitNano()
            val state = NanoState(model).also { it.refresh() }
            val until = SystemClock.elapsedRealtime() + 10_000
            while (state.status.value != NanoStatus.Available && SystemClock.elapsedRealtime() < until) delay(200)
            assumeTrue("Nano is not Available", state.status.value == NanoStatus.Available)
            val ai = NotesAi(NanoGate(model, state) { false })
            val rows = mutableListOf<String>()
            val times = mutableListOf<Long>()
            val results = linkedMapOf<String, Int>()
            for ((kind, korean) in entries) {
                delay(2_100) // past the gate's 2 s between calls: the time is the model's
                val t0 = SystemClock.elapsedRealtime()
                val s = ai.suggest(korean, kind, "")
                val ms = SystemClock.elapsedRealtime() - t0
                times += ms
                results.merge(ai.lastResult, 1, Int::plus)
                rows += listOf(kind?.name ?: "?", korean, ms.toString(), ai.lastResult, s?.kind?.name.orEmpty(), s?.meaning.orEmpty(), s?.context.orEmpty(), s?.explanation.orEmpty())
                    .joinToString("\t") { it.replace('\t', ' ').replace('\n', ' ') }
            }
            val sorted = times.sorted()
            File(dir, "outputs.tsv").writeText((listOf("kind\tkorean\tms\tresult\tkind_ai\tmeaning\tcontext\texplanation") + rows).joinToString("\n"))
            File(dir, "result.txt").writeText(
                "calls=${times.size} p50=${sorted[sorted.size / 2]} p90=${sorted[(sorted.size - 1) * 90 / 100]} max=${sorted.last()} results=$results\n",
            )
        }
    }
}

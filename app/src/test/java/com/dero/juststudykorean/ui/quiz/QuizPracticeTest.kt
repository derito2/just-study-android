package com.dero.juststudykorean.ui.quiz

import androidx.room3.useReaderConnection
import androidx.sqlite.SQLiteStatement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.db.QuestionsEntity
import com.dero.juststudykorean.data.quiz.QuizRepository
import com.dero.juststudykorean.data.quiz.QuizRun
import com.dero.juststudykorean.data.quiz.options
import com.dero.juststudykorean.korean.Candidate
import com.dero.juststudykorean.ui.components.HistoryLine
import com.dero.juststudykorean.ui.testing.GoldenApp
import com.dero.juststudykorean.ui.testing.finish
import com.dero.juststudykorean.ui.testing.idleUntil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** D0231: practicing the ones you missed saves nothing, and a quiz left half way goes on from Quiz history. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class QuizPracticeTest {
    private val app = GoldenApp()

    @After
    fun close() = app.close()

    /** Every row of every table, as text. */
    private fun everything(): Map<String, List<String>> = runBlocking {
        fun SQLiteStatement.rows() = buildList { while (step()) add((0 until getColumnCount()).joinToString("|") { if (isNull(it)) "null" else getText(it) }) }
        app.db.useReaderConnection { c ->
            c.usePrepared("SELECT name FROM sqlite_master WHERE type = 'table'") { it.rows() }.associateWith { t -> c.usePrepared("SELECT * FROM `$t`") { it.rows() } }
        }
    }

    private fun wrongFor(q: QuestionsEntity) = if (answerMode(q.type) == "choice") q.options().first { it != q.correctAnswer } else "틀림"

    private fun QuestionViewModel.reply(right: Boolean) {
        val q = state.value.question!!
        answer(if (right) q.correctAnswer else wrongFor(q))
        idleUntil { q.id in state.value.answers }
        next()
    }

    private fun fiveQuestions(): QuizRun = runBlocking { app.quiz.createRun(app.db.questionsDao().all().take(5).map { it.id }) }
    private fun opened(run: Long) = QuestionViewModel(app.quiz, app.prefs).also { vm -> vm.open(run); idleUntil { !vm.state.value.loading } }
    /** The quiz's line in Quiz history, as the Quiz tab shows it. */
    private fun line(run: Long): HistoryLine {
        val home = QuizHomeViewModel(app.quiz, app.prefs, app.clock)
        var found: HistoryLine? = null
        val looking = CoroutineScope(Dispatchers.Main).launch { home.history.collect { all -> all.firstOrNull { it.key == "run-$run" }?.let { found = it } } }
        idleUntil { found != null }
        looking.cancel()
        return found!!
    }

    @Test
    fun practicingTheMissedOnesLeavesTheDatabaseAsItWas() {
        val run = fiveQuestions()
        val quiz = opened(run.id)
        listOf(true, true, false, false, true).forEach { quiz.reply(it) }
        val results = ResultsViewModel(app.quiz).also { it.open("run-${run.id}"); idleUntil { it.mark.value != null } }
        assertEquals(3 to 5, results.mark.value)
        val missed = results.rows.value!!.filter { !it.correct }.map { it.question }
        assertEquals(run.questions.slice(2..3).map { it.id }, missed.map { it.id })
        assertTrue(results.missed.value.containsAll(missed.map { it.id }))

        val before = everything()
        assertTrue("the dump sees the answers", before.getValue("question_attempts").size >= 5)
        val again = QuestionViewModel(app.quiz, app.prefs).also { it.practice(missed) }
        again.reply(true); again.reply(false)
        val first = again.state.value
        assertTrue(first.finished && first.practice)
        assertEquals(1, first.correct)
        again.practice(first.run!!.questions.filter { !first.answers.getValue(it.id).grade.correct }) // the green button again
        assertEquals(1, again.state.value.run!!.questions.size)
        again.reply(true)
        assertTrue(again.state.value.finished)
        again.finish()
        assertEquals(before, everything())
        assertEquals(3, runBlocking { app.quiz.historyNow(20) }.first { it.key == "run-${run.id}" }.items.count { it.result == "correct" })
        results.finish(); quiz.finish()
    }

    @Test
    fun leavingAPracticeHalfWayGoesBackToItsResults() {
        val vm = QuestionViewModel(app.quiz, app.prefs).also { it.practice(fiveQuestions().questions) }
        vm.reply(true)
        assertEquals("nothing of it can be finished later", 0, vm.state.value.leftForLater)
        vm.leavePractice()
        assertEquals(false, vm.state.value.practice)
        vm.finish()
    }

    @Test
    fun aQuizLeftHalfWayGoesOnAtTheFirstWithoutAnAnswer() {
        val run = fiveQuestions()
        val quiz = opened(run.id)
        assertEquals("nothing answered: nothing promised", 0, quiz.state.value.leftForLater)
        quiz.reply(true); quiz.reply(false)
        assertEquals(3, quiz.state.value.leftForLater)
        quiz.finish()
        line(run.id).let { assertEquals(listOf(1, 5, 3), listOf(it.correct, it.total, it.left)) }
        val back = opened(run.id)
        assertEquals(2, back.state.value.index)
        repeat(3) { back.reply(true) }
        assertTrue(back.state.value.finished)
        back.finish()
        line(run.id).let { assertEquals(0, it.left); assertEquals(false, it.leftEarly) }
    }

    @Test
    fun whatWasToBeSaidOutLoudIsNotLeft() {
        val run = fiveQuestions()
        val ids = run.questions.map { it.id }
        runBlocking { app.prefs.addQuizSpoken(run.id, setOf(ids[1], ids[4])) }
        val quiz = opened(run.id)
        quiz.reply(true)
        assertEquals(2, quiz.state.value.leftForLater)
        quiz.finish()
        assertEquals(2, line(run.id).left)
    }

    @Test
    fun gnanoQuestionsCountOnlyWhileTheyAreInMemory() {
        val run = fiveQuestions()
        val chunk = app.notes.chunks(runBlocking { app.quiz.readyDocuments() }.first()).first()
        app.quiz.addAi(run.id, Candidate("short_answer", "What does 근처 mean?", "near", null, "", chunk))
        val quiz = opened(run.id)
        repeat(5) { quiz.reply(true) }
        assertEquals(1, quiz.state.value.leftForLater)
        quiz.finish()
        fun left(repo: QuizRepository) = runBlocking { repo.historyNow(20) }.first { it.key == "run-${run.id}" }.aiLeft
        assertEquals(1, left(app.quiz))
        assertEquals("another process", 0, left(QuizRepository(app.db, app.clock, app.progress, app.notes)))
    }
}

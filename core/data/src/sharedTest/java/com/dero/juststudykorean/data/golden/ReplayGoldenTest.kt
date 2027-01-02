package com.dero.juststudykorean.data.golden

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.backup.BackupExporter
import com.dero.juststudykorean.data.backup.SCHEMA
import com.dero.juststudykorean.data.flashcards.FlashcardRepository
import com.dero.juststudykorean.data.notes.NotesSource
import com.dero.juststudykorean.data.progress.ProgressRepository
import com.dero.juststudykorean.data.quiz.QuizRepository
import com.dero.juststudykorean.data.quiz.QuizRequest
import com.dero.juststudykorean.korean.PyRandom
import com.dero.juststudykorean.korean.Rating
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File
import java.time.Instant
import java.util.zip.ZipFile

/**
 * The writes: base.jsbackup.zip (after processing) + every operation of ops.json at its time, through the
 * repositories, gives the same 18 tables as fixture.jsbackup.zip (the web did the same through its services), but for
 * the scheduling columns (FSRS since 0.21, D021-14; SM-2 keeps its own golden test, Sm2GoldenTest).
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class ReplayGoldenTest : GoldenDb(zip = "base") {
    /** D021-14: the app schedules with FSRS-6, the web did with SM-2; everything but these columns must still match. */
    private val scheduling = mapOf("flashcards" to setOf("ease", "interval_hours", "repetitions", "due_at"), "flashcard_reviews" to setOf("previous_interval", "new_interval"))

    private fun unscheduled(table: String, lines: List<String>): List<String> = scheduling[table]?.let { keys ->
        lines.map { l -> if (l.isBlank()) l else JsonObject(Json.parseToJsonElement(l).jsonObject.filterKeys { it !in keys }).toString() }
    } ?: lines

    @Test
    fun replayGivesTheFixture() = runBlocking {
        val progress = ProgressRepository(db, clock)
        val notes = NotesSource(context)
        val cards = FlashcardRepository(db, clock, progress, notes)
        val quiz = QuizRepository(db, clock, progress, notes)
        val ops = golden("ops").jsonArray
        for (element in ops) {
            val op = element.jsonObject
            fun long(k: String) = op.getValue(k).jsonPrimitive.long
            clock.instant = Instant.parse(op.getValue("at").jsonPrimitive.content + "Z")
            when (op.getValue("op").jsonPrimitive.content) {
                "create_cards" -> cards.createCards(emptyList())
                "generate_quiz" -> quiz.generateQuestions(
                    QuizRequest(count = op.getValue("count").jsonPrimitive.int, types = op.getValue("types").jsonArray.map { it.jsonPrimitive.content }),
                    PyRandom(long("seed")),
                )
                "create_run" -> quiz.createRun(op.getValue("question_ids").jsonArray.map { it.jsonPrimitive.long })
                "answer" -> quiz.answer(op.getValue("run_id").takeUnless { it is JsonNull }?.jsonPrimitive?.long, long("question_id"), op.getValue("given").jsonPrimitive.content, long("ms"))
                "review" -> cards.review(long("card_id"), Rating.valueOf(op.getValue("rating").jsonPrimitive.content.replaceFirstChar(Char::uppercase)), long("ms"))
                "rename_deck" -> cards.rename(long("deck_id"), op.getValue("name").jsonPrimitive.content)
                "reorder_decks" -> cards.reorder(op.getValue("deck_ids").jsonArray.map { it.jsonPrimitive.long })
                "merge_decks" -> cards.merge(op.getValue("deck_ids").jsonArray.map { it.jsonPrimitive.long }, op.getValue("name").jsonPrimitive.content)
                else -> error("unknown op $op")
            }
        }
        clock.instant = NOW
        quiz.historyNow(20) // the web's history() deletes quizzes older than 15 days, as the golden run did
        val out = File(context.cacheDir, "replay.jsbackup.zip")
        BackupExporter(context, db).export(Uri.fromFile(out))
        ZipFile(file("fixture.jsbackup.zip")).use { want ->
            ZipFile(out).use { got ->
                for (table in SCHEMA.keys) {
                    val name = "tables/$table.jsonl"
                    val w = unscheduled(table, String(want.getInputStream(want.getEntry(name)).readBytes()).lines())
                    // D0238-3: the app says "sentence" where the web said "word" for a sentence.
                    val g = unscheduled(table, String(got.getInputStream(got.getEntry(name)).readBytes()).lines()).map { it.replace("Which Korean sentence means", "Which Korean word means") }
                    val first = w.indices.firstOrNull { it >= g.size || w[it] != g[it] }
                    assertEquals("$table: ${w.size} vs ${g.size} lines; first difference at line $first:\n  want ${first?.let { w.getOrNull(it) }}\n  got  ${first?.let { g.getOrNull(it) }}", w, g)
                }
            }
        }
        println("replayed ${ops.size} operations")
    }
}

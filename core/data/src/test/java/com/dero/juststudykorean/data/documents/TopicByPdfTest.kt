package com.dero.juststudykorean.data.documents

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.backup.BackupFormat
import com.dero.juststudykorean.data.db.DocumentTopicsEntity
import com.dero.juststudykorean.data.db.DocumentsEntity
import com.dero.juststudykorean.data.db.FlashcardReviewsEntity
import com.dero.juststudykorean.data.db.FlashcardsEntity
import com.dero.juststudykorean.data.db.JustStudyDatabase
import com.dero.juststudykorean.data.db.QuestionAttemptsEntity
import com.dero.juststudykorean.data.db.QuestionsEntity
import com.dero.juststudykorean.data.db.StudySessionTopicsEntity
import com.dero.juststudykorean.data.db.StudySessionsEntity
import com.dero.juststudykorean.data.db.TopicsEntity
import com.dero.juststudykorean.data.db.UserTopicProgressEntity
import com.dero.juststudykorean.data.notes.NotesSource
import com.dero.juststudykorean.data.progress.ProgressRepository
import com.dero.juststudykorean.data.quiz.QuizRepository
import com.dero.juststudykorean.data.quiz.QuizRequest
import com.dero.juststudykorean.data.time.FixedClock
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File
import java.time.Instant
import java.time.ZoneId

/** D0239: the topic of a word is its PDF, and what you answered under "Vocabulary" goes to the PDF it came from. Invented notes only. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class TopicByPdfTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val clock = FixedClock(Instant.parse("2026-11-10T18:00:00Z"), ZoneId.of("America/Mexico_City"))
    private val db = Room.inMemoryDatabaseBuilder(context, JustStudyDatabase::class.java).setDriver(AndroidSQLiteDriver()).build()
    private val notes = NotesSource(context)
    private val progress = ProgressRepository(db, clock)
    private val indexer = DocumentIndexer(db, clock, progress, notes, DocumentFiles(context))
    private val quiz = QuizRepository(db, clock, progress, notes)
    private val now = clock.now().toEpochMilli()
    private val first = listOf("우유 = Milk", "의자 = Chair", "창문 = Window", "바다 = Sea", "가방 = Bag")
    private val second = listOf("구름 = Cloud", "연필 = Pencil", "사과 = Apple", "겨울 = Winter", "시장 = Market")

    private fun add(id: Long, name: String, words: List<String>) = runBlocking {
        val page = org.json.JSONObject().put("page_number", 1).put("section", "Vocabulary").put("tables", org.json.JSONArray())
            .put("text", "Vocabulary\n" + words.mapIndexed { i, w -> "${i + 1}. $w" }.joinToString("\n"))
        File(context.filesDir, "${BackupFormat.FILES_DIR}/${BackupFormat.extractedEntry("$id")}").apply { parentFile!!.mkdirs() }
            .writeText(org.json.JSONObject().put("document_id", id).put("pages", org.json.JSONArray().put(page)).toString())
        db.documentsDao().insert(DocumentsEntity(id, name, name, "sha$id", 1, "ready", true, 0, 0, 0, "[]", null, 0, 0))
        indexer.index(id)
    }

    init {
        add(1, "My_Words_1.pdf", first)
        add(2, "My_Words_2.pdf", second)
    }

    @After
    fun close() = db.close()

    private suspend fun topicOf(id: Long?) = db.topicsDao().all().firstOrNull { it.id == id }?.name

    @Test
    fun eachPdfIsItsOwnTopicAndItsQuizAsksOnlyFromIt() = runBlocking {
        indexer.syncTopics(1); indexer.syncTopics(2)
        assertEquals(setOf("My Words 1", "My Words 2"), progress.recommended(5).map { it.name }.toSet())
        val run = quiz.generate(QuizRequest(topic = "My Words 2", count = 5, seed = 1))!!
        assertTrue(run.questions.isNotEmpty())
        for (q in run.questions) { assertTrue(q.sourceChunkIds!!, "\"2:" in q.sourceChunkIds!!); assertEquals("My Words 2", topicOf(q.topicId)) }
    }

    /** The database of the version before: everything under one "Vocabulary". */
    private suspend fun before() {
        db.topicsDao().insert(TopicsEntity(1, "Vocabulary", "vocabulary", null))
        for (d in 1L..2L) db.documentTopicsDao().insert(DocumentTopicsEntity(d, 1, 1, 1))
        suspend fun question(id: Long, chunk: String) = db.questionsDao().insert(QuestionsEntity(id, "ko_to_en", "Question $id", null, "Answer $id", null, 1, 1, "[\"$chunk\"]", "rules.v1", "rules", 0))
        question(1, "1:1:0"); question(2, "1:1:0"); question(3, "2:1:0"); question(4, "9:1:0") // the PDF 9 was deleted
        db.studySessionsDao().insert(StudySessionsEntity(1, now - 600_000, null, 600, "quiz"))
        db.studySessionsDao().insert(StudySessionsEntity(2, now - 60_000, null, 60, "flashcards"))
        for (s in 1L..2L) db.studySessionTopicsDao().insert(StudySessionTopicsEntity(s, 1))
        listOf(1L to true, 2L to false, 3L to true, 3L to true, 4L to false).forEachIndexed { i, (q, ok) ->
            db.questionAttemptsDao().insert(QuestionAttemptsEntity(i + 1L, q, 1, null, "x", ok, 1000, now - 500_000 + i))
        }
        db.userTopicProgressDao().insert(UserTopicProgressEntity(1, 5, 3, 0.6, 0.3, now, now))
        suspend fun card(id: Long, word: String, chunk: String?, deck: Long? = null) = db.flashcardsDao().insert(
            FlashcardsEntity(id, null, word, "x", word, "x", null, null, if (chunk == null) null else 1, 1, 2.5, 24, 1, now - 1, chunk, null, 0, deck),
        )
        card(1, "우유", "1:1:0"); card(2, "구름", "2:1:0"); card(3, "구름", "2:1:0", deck = 5); card(4, "노래", null, deck = 5); card(5, "길", "9:1:0")
        db.flashcardReviewsDao().insert(FlashcardReviewsEntity(1, 2, "good", now - 30_000, 0, 24))
    }

    @Test
    fun whatYouAnsweredGoesToItsPdf() = runBlocking {
        before()
        val summary = progress.summary()
        indexer.topicsByDocument()

        assertEquals(listOf("My Words 1", "My Words 1", "My Words 2", "Vocabulary"), db.questionsDao().all().sortedBy { it.id }.map { topicOf(it.topicId) })
        assertEquals(listOf("My Words 1", "My Words 2", "My Words 2", null, "Vocabulary"), db.flashcardsDao().all().sortedBy { it.id }.map { topicOf(it.topicId) })
        val all = progress.topics(9).all.associate { it.name to (it.attempts to it.correct) }
        assertEquals(mapOf("My Words 1" to (2 to 1), "My Words 2" to (2 to 2), "Vocabulary" to (1 to 0)), all)
        assertEquals(summary, progress.summary()) // answers, streak and time: the same
        assertEquals(1, db.flashcardReviewsDao().all().size)
        assertEquals(setOf("My Words 1", "My Words 2", "Vocabulary"), db.studySessionTopicsDao().all().filter { it.sessionId == 1L }.map { topicOf(it.topicId) }.toSet())
        assertEquals(setOf("My Words 2"), db.studySessionTopicsDao().all().filter { it.sessionId == 2L }.map { topicOf(it.topicId) }.toSet())
        assertEquals(listOf("My Words 1", "My Words 2", "Vocabulary"), progress.calendarNow(2026, 11).days.first { it.questions > 0 }.topics)
    }

    @Test
    fun onceIsEnoughAndNothingIsLeftOfTheOldTopic() = runBlocking {
        before()
        db.questionAttemptsDao().all().filter { it.questionId == 4L }.forEach { db.questionAttemptsDao().delete(it) }
        db.questionsDao().all().filter { it.id == 4L }.forEach { db.questionsDao().delete(it) }
        db.flashcardsDao().all().filter { it.id == 5L }.forEach { db.flashcardsDao().delete(it) }
        indexer.topicsByDocument()
        suspend fun state() = listOf(db.topicsDao().all(), db.questionsDao().all(), db.flashcardsDao().all(), db.studySessionTopicsDao().all(), db.documentTopicsDao().all(), db.userTopicProgressDao().all())
        val once = state()
        assertEquals(listOf("My Words 1", "My Words 2"), db.topicsDao().all().map { it.name }.sorted())
        indexer.topicsByDocument()
        assertEquals(once, state())
    }

    @Test
    fun aTitleOfYoursIsNotTouched() = runBlocking {
        db.topicsDao().insert(TopicsEntity(1, "Food", "vocabulary", null))
        db.questionsDao().insert(QuestionsEntity(1, "ko_to_en", "Question", null, "Answer", null, 1, 1, "[\"1:1:0\"]", "rules.v1", "rules", 0))
        indexer.topicsByDocument()
        assertEquals("Food", topicOf(db.questionsDao().all().single().topicId))
    }
}

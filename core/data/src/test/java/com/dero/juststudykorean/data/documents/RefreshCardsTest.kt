package com.dero.juststudykorean.data.documents

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.backup.BackupFormat
import com.dero.juststudykorean.data.db.DocumentsEntity
import com.dero.juststudykorean.data.db.FlashcardReviewsEntity
import com.dero.juststudykorean.data.db.FlashcardsEntity
import com.dero.juststudykorean.data.db.JustStudyDatabase
import com.dero.juststudykorean.data.flashcards.FlashcardRepository
import com.dero.juststudykorean.data.notes.NotesSource
import com.dero.juststudykorean.data.progress.ProgressRepository
import com.dero.juststudykorean.data.time.SystemClock
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

/** QA round 1: R1-15 and R1-16 reach the cards when the document is reprocessed. Invented notes only. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class RefreshCardsTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val db = Room.inMemoryDatabaseBuilder(context, JustStudyDatabase::class.java).setDriver(AndroidSQLiteDriver()).build()
    private val notes = NotesSource(context)
    private val indexer = SystemClock().let { DocumentIndexer(db, it, ProgressRepository(db, it), notes, DocumentFiles(context)) }
    private val words = "17. 놓다 = To put\n책을 여기 놓으세요\n-아/어 주세요 -> please do\n18. 사과 = Apple\n사과가 맛있어요"
    private val explanation = "1. 친구가 웃는 걸 봤어요 = I saw my friend laughing\n" +
        "Here, 웃는 걸 is a noun phrase that focuses on the action of laughing, not on the person who does it.\n" +
        "2. 웃는 친구를 봤어요 = I saw the laughing friend\n" +
        "In this case, 웃는 친구를 is a noun phrase that emphasizes the friend as the one who is laughing."
    private val doc = DocumentsEntity(1, "notes.pdf", "notes.pdf", "sha", 2, "ready", true, 0, 0, 0, "[]", null, 0, 0)

    init {
        val pages = org.json.JSONArray()
            .put(org.json.JSONObject().put("page_number", 1).put("section", "Words 1–25").put("text", words).put("tables", org.json.JSONArray()))
            .put(org.json.JSONObject().put("page_number", 2).put("section", "Same sentence different meaning").put("text", explanation).put("tables", org.json.JSONArray()))
        File(context.filesDir, "${BackupFormat.FILES_DIR}/${BackupFormat.extractedEntry("1")}").apply { parentFile!!.mkdirs() }
            .writeText(org.json.JSONObject().put("document_id", 1).put("pages", pages).toString())
        runBlocking { db.documentsDao().insert(doc) }
    }

    @After
    fun close() = db.close()

    private fun card(id: Long, word: String, chunk: String, example: String?, translation: String?, deck: Long? = null) = FlashcardsEntity(
        id = id, vocabularyId = null, front = word, back = "x", koreanWord = word, translation = "x", romanization = null, exampleSentence = example,
        topicId = null, difficulty = 1, ease = 2.5, intervalHours = 0, repetitions = 0, dueAt = 0, sourceChunkId = chunk,
        exampleTranslation = translation, createdAt = 0, customDeckId = deck,
    )

    @Test
    fun reprocessingFixesTheExamplesAndDropsGrammarSentences() = runBlocking {
        val chunks = notes.chunks(doc)
        val wordChunk = chunks.first { "놓다" in it.text }.chromaId
        val sentenceChunk = chunks.first { "웃는 친구를" in it.text }
        assertEquals("explanation", sentenceChunk.contentType)
        db.flashcardsDao().insert(card(1, "놓다", wordChunk, "-아/어 주세요", "please do"))
        db.flashcardsDao().insert(card(2, "사과", wordChunk, "사과가 맛있어요", null))
        db.flashcardsDao().insert(card(3, "웃는 친구를 봤어요", sentenceChunk.chromaId, null, null))
        db.flashcardsDao().insert(card(4, "놓다", wordChunk, "-아/어 주세요", "please do", deck = 9)) // a copy in a coach deck: yours
        db.flashcardsDao().insert(card(5, "사과", wordChunk, "빨간 사과", null)) // an example from another document: kept
        db.flashcardsDao().insert(card(6, "웃는 친구를 봤어요", sentenceChunk.chromaId, null, null)) // you reviewed it: kept (D0236-7)
        db.flashcardReviewsDao().insert(FlashcardReviewsEntity(1, 6, "good", 0, 24, 0))

        indexer.refreshCards(1)

        val cards = db.flashcardsDao().all().associateBy { it.id }
        assertEquals("책을 여기 놓으세요", cards.getValue(1).exampleSentence)
        assertNull(cards.getValue(1).exampleTranslation)
        assertEquals("사과가 맛있어요", cards.getValue(2).exampleSentence)
        assertNull(cards[3])
        assertEquals("웃는 친구를 봤어요", cards.getValue(6).koreanWord)
        assertEquals("-아/어 주세요", cards.getValue(4).exampleSentence)
        assertEquals("빨간 사과", cards.getValue(5).exampleSentence)
        assertEquals(1, db.flashcardReviewsDao().all().size) // your history stays
    }

    /** D0236-6: the reader now cuts the text in other places. No card that goes on existing loses its reviews. */
    @Test
    fun aBetterReaderNeverLosesTheProgress() = runBlocking {
        val particles = "에서부터\nFrom: a starting point\n집에서부터 걸었어요. — I walked from home.\n에다(가)\nOnto\n책상에다가 놓으세요. — Put it on the desk.\n" +
            "도\nAlso (replaces 은/는)\n저도 차를 좋아해요. — I like tea too."
        val grammar = "1. -네요\nMeaning: surprise\nExamples:\n좋네요. = Nice.\n7. 경우\nMeaning: case\nStructure:\n- V + 는 경우에\nExamples:\n늦는 경우에 전화하세요. = If you are late, call.\n" +
            "8. 인사말 (greetings)\nMeaning: greeting words\nStructure:\n- said when you meet\nExamples:\n이웃에게 먼저 인사해요. = I greet my neighbor first."
        val pages = org.json.JSONArray()
            .put(org.json.JSONObject().put("page_number", 1).put("section", "Vocabulary").put("text", "1. 우산 = Umbrella"))
            .put(org.json.JSONObject().put("page_number", 2).put("section", "Particles").put("text", particles))
            .put(org.json.JSONObject().put("page_number", 3).put("section", "Grammar").put("text", grammar))
        File(context.filesDir, "${BackupFormat.FILES_DIR}/${BackupFormat.extractedEntry("1")}").writeText(org.json.JSONObject().put("pages", pages).toString())
        val studied = { c: FlashcardsEntity -> c.copy(repetitions = 4, intervalHours = 240, dueAt = 99, ease = 2.1) }
        db.flashcardsDao().insert(studied(card(1, "우산", "1:1:7", null, null))) // its chunk had another number
        db.flashcardsDao().insert(studied(card(2, "경우", "1:3:0", null, null))) // it was read as a word
        db.flashcardsDao().insert(card(3, "집에서부터 걸었어요", "1:2:0", null, null)) // never reviewed
        db.flashcardsDao().insert(studied(card(4, "책상에다가 놓으세요", "1:2:0", null, null))) // reviewed
        db.flashcardsDao().insert(studied(card(5, "도", "1:2:0", "은/는) 저도 차를 좋아해요.", "I like tea too.").copy(difficulty = 2, back = "Also (replaces", translation = "Also (replaces")))
        db.flashcardsDao().insert(studied(card(6, "인사말", "1:3:0", null, null)))
        db.flashcardsDao().insert(card(7, "이웃에게 먼저 인사해요", "1:3:0", null, null)) // never reviewed
        db.flashcardsDao().insert(studied(card(8, "이웃에게 먼저 인사해요", "1:3:9", null, null))) // reviewed
        for (id in listOf(1L, 2L, 4L, 5L, 6L, 8L)) db.flashcardReviewsDao().insert(FlashcardReviewsEntity(id, id, "good", 0, 24, 0))

        indexer.refreshCards(1)

        val cards = db.flashcardsDao().all().associateBy { it.id }
        assertEquals(setOf(1L, 2L, 4L, 5L, 6L, 8L), cards.keys)
        assertEquals(6, db.flashcardReviewsDao().all().size)
        for (c in cards.values) assertEquals(listOf<Any>(4L, 240L, 99L, 2.1), listOf<Any>(c.repetitions, c.intervalHours, c.dueAt, c.ease))
        assertEquals("1:1:0", cards.getValue(1).sourceChunkId)
        assertEquals(listOf(2L, "case", "늦는 경우에 전화하세요."), cards.getValue(2).let { listOf(it.difficulty, it.back, it.exampleSentence) })
        assertEquals(card(4, "책상에다가 놓으세요", "1:2:0", null, null).let(studied), cards.getValue(4)) // as it was: the owner decides
        assertEquals(listOf("Also (replaces 은/는)", "저도 차를 좋아해요."), cards.getValue(5).let { listOf(it.back, it.exampleSentence) })
        assertEquals(listOf(2L, "인사말 (greetings)", "greeting words"), cards.getValue(6).let { listOf(it.difficulty, it.koreanWord, it.back) })
        val once = db.flashcardsDao().all()
        indexer.refreshCards(1)
        assertEquals(once, db.flashcardsDao().all())
    }

    @Test
    fun aLongMeaningIsWholeOnTheCard() = runBlocking { // D0238-4: it was cut at 255
        val long = "To describe " + "something with many words that go on and on, ".repeat(8) + "the end"
        val text = "1. 묘사하다 = $long\n2. 우유 = Milk"
        val point = "1. -거든요\nMeaning: $long\nExamples:\n바쁘거든요 = Because I am busy"
        val pages = org.json.JSONArray()
            .put(org.json.JSONObject().put("page_number", 1).put("section", "Words 1–25").put("text", text).put("tables", org.json.JSONArray()))
            .put(org.json.JSONObject().put("page_number", 2).put("section", "1. -거든요").put("text", point).put("tables", org.json.JSONArray()))
        File(context.filesDir, "${BackupFormat.FILES_DIR}/${BackupFormat.extractedEntry("2")}").writeText(org.json.JSONObject().put("document_id", 2).put("pages", pages).toString())
        db.documentsDao().insert(doc.copy(id = 2, sha256 = "sha2"))
        val repo = SystemClock().let { FlashcardRepository(db, it, ProgressRepository(db, it), notes) }
        repo.createCards(listOf(2))
        suspend fun card(word: String) = db.flashcardsDao().all().first { it.koreanWord == word }
        assertEquals(listOf(long, long), card("묘사하다").let { listOf(it.back, it.translation) })
        val grammar = card("-거든요")
        assertEquals(listOf(long, long), listOf(grammar.back, grammar.translation))

        db.flashcardsDao().update(grammar.copy(back = long.take(255), translation = long.take(255))) // a card of before
        indexer.refreshCards(2)
        assertEquals(listOf(long, long), card("-거든요").let { listOf(it.back, it.translation) })
    }
}

package com.dero.juststudykorean.data.meaning

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.db.JustStudyDatabase
import com.dero.juststudykorean.data.db.MeaningDatabase
import com.dero.juststudykorean.data.db.NotesFtsEntity
import com.dero.juststudykorean.data.documents.VocabularyWord
import com.dero.juststudykorean.data.teacher.NotesSearch
import com.dero.juststudykorean.data.teacher.TeacherService
import com.dero.juststudykorean.korean.meaning.TEACHER_MIN_SIMILARITY
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** D021-17: the phone-only vectors of your notes. Invented fragments; the model is a fake that counts what it embeds. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class MeaningIndexTest {
    private val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), JustStudyDatabase::class.java)
        .setDriver(AndroidSQLiteDriver()).build()
    private val vectors = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), MeaningDatabase::class.java)
        .setDriver(AndroidSQLiteDriver()).build()

    /** One dimension per word of a tiny vocabulary: "food" texts point one way, "weather" texts another. */
    private class Fake(override var version: String?) : MeaningEmbedder {
        var embedded = 0
        override var loaded = true
        var warmUps = 0
        override fun warmUp() { warmUps++ }
        var indexed = 0
        override fun indexed() { indexed++ }
        override suspend fun embed(texts: List<String>): List<FloatArray>? = texts.map { t ->
            embedded++
            floatArrayOf(if ("밥" in t || "food" in t) 1f else 0f, if ("비" in t || "rain" in t) 1f else 0f, 0.1f)
        }
    }

    private fun note(id: String, text: String) = NotesFtsEntity(documentId = 1, chromaId = id, page = 1, section = null, topic = "General", contentType = "vocabulary", textHash = id, text = text)

    init {
        runBlocking { db.notesFtsDao().insertAll(listOf(note("1:1:0", "밥 = rice, a meal"), note("1:1:1", "비 = rain"))) }
    }

    @After fun close() { db.close(); vectors.close() }

    private fun count() = runBlocking { vectors.noteVectorsDao().count() }

    @Test
    fun withoutTheModelThereIsNoIndexAndTheSearchIsTodays() = runBlocking {
        val fake = Fake(null)
        val index = MeaningIndex(db, vectors, fake)
        assertEquals(0, index.sync())
        assertEquals(0, count())
        assertTrue(index.near("something to eat", 5, -1f).isEmpty())
        val today = NotesSearch(db).retrieve("What does 비 mean?", 4)
        val hybrid = NotesSearch(db, meaning = { q -> runBlocking { index.near(q, 5, TEACHER_MIN_SIMILARITY) } }).retrieve("What does 비 mean?", 4)
        assertEquals(today, hybrid)
    }

    @Test
    fun aNewModelVersionIndexesEverythingAgain() = runBlocking {
        val fake = Fake("a")
        val index = MeaningIndex(db, vectors, fake)
        assertEquals(2, index.sync())
        assertEquals(0, index.sync()) // nothing new
        fake.version = "b"
        assertEquals(2, index.sync())
        assertEquals(listOf("b", "b"), vectors.noteVectorsDao().all().map { it.modelVersion })
        assertEquals(4, fake.embedded)
    }

    @Test
    fun aFragmentWithNewTextGetsANewVector() = runBlocking {
        val index = MeaningIndex(db, vectors, Fake("a"))
        index.sync()
        db.notesFtsDao().deleteDocument(1)
        db.notesFtsDao().insertAll(listOf(note("1:1:0", "밥 = rice, a meal").copy(textHash = "changed"), note("1:1:1", "비 = rain")))
        assertEquals(1, index.sync())
    }

    @Test
    fun aRemovedFragmentLosesItsVectorAndANewOneGetsOne() = runBlocking {
        val index = MeaningIndex(db, vectors, Fake("a"))
        index.sync()
        db.notesFtsDao().deleteDocument(1)
        db.notesFtsDao().insertAll(listOf(note("2:1:0", "비 = rain")))
        assertEquals(1, index.sync())
        assertEquals(listOf("2:1:0"), vectors.noteVectorsDao().all().map { it.chunkId })
    }

    /** All vocabulary: one vector per word ("{korean} = {english}"); a new meaning, a new vector; the nearest words, not the exact one. */
    @Test
    fun similarMeaningSearchesTheWordsOfAllVocabulary() = runBlocking {
        var list = listOf(VocabularyWord("밥", "rice, food"), VocabularyWord("비", "rain"), VocabularyWord("우유", "milk"))
        val fake = Fake("a")
        val index = MeaningIndex(db, vectors, fake) { list }
        assertEquals(2 + 3, index.sync())
        assertEquals(3, vectors.wordVectorsDao().count())
        list = list.map { if (it.korean == "우유") VocabularyWord("우유", "milk, food") else it }
        assertEquals(1, index.sync())
        val exact = listOf(VocabularyWord("밥", "rice, food"))
        assertEquals(listOf("우유", "비"), index.similarVocabulary("food", list, exact).map { it.korean })
    }

    @Test
    fun theModelIsFreedOnlyAfterIndexingSomething() = runBlocking {
        val fake = Fake("a")
        val index = MeaningIndex(db, vectors, fake)
        index.sync()
        index.sync()
        assertEquals(1, fake.indexed)
    }

    @Test
    fun aQueryNeverWaitsForTheModel() = runBlocking {
        val fake = Fake("a")
        val index = MeaningIndex(db, vectors, fake)
        index.sync()
        fake.loaded = false
        assertTrue(index.near("food", 5, -1f).isEmpty())
        assertEquals(1, fake.warmUps)
        fake.loaded = true
        assertEquals("1:1:0", index.near("food", 5, -1f).first().first)
    }

    /** Teacher: a fragment by meaning only enters at TEACHER_MIN_SIMILARITY or more; below, today's search as it was. */
    @Test
    fun teacherTakesAFragmentByMeaningOnlyAboveTheThreshold() = runBlocking {
        val index = MeaningIndex(db, vectors, Fake("a"))
        index.sync()
        val hybrid = NotesSearch(db, meaning = { q -> runBlocking { index.near(q, 5, TEACHER_MIN_SIMILARITY) } })
        val found = hybrid.retrieve("something to eat, food", 4)
        assertEquals(listOf("1:1:0"), found.hits.map { it.id })
        assertTrue(found.enoughContext)
        assertEquals(NotesSearch(db).retrieve("a sunny day", 4), hybrid.retrieve("a sunny day", 4))
    }

    /** Teacher: what the words answer from your notes stays as today (the vector is dropped); the rest gets the fused fragment. */
    @Test
    fun teacherUsesTheVectorOnlyWhenTheWordsDoNotAnswer() = runBlocking {
        val index = MeaningIndex(db, vectors, Fake("a"))
        index.sync()
        val hybrid = TeacherService(db, meaning = index)
        val today = TeacherService(db)
        val byWords = hybrid.ask("What does 비 mean?")
        assertEquals(today.ask("What does 비 mean?"), byWords)
        val byMeaning = hybrid.ask("something to eat, food")
        assertTrue(today.ask("something to eat, food").sources.none { it.hit.id == "1:1:0" })
        assertTrue(byMeaning.sources.any { it.hit.id == "1:1:0" })
    }

    /** D0211-3: hidden, the background sync stops (it binds :nlp no more); the next open goes on from what was kept. */
    @Test
    fun theBackgroundSyncStopsWhenAskedAndGoesOnLater() = runBlocking {
        val started = kotlinx.coroutines.CompletableDeferred<Unit>()
        var calls = 0
        val slow = object : MeaningEmbedder {
            override val version = "a"
            override val loaded = true
            override fun warmUp() = Unit
            override suspend fun embed(texts: List<String>): List<FloatArray>? {
                calls++
                if (calls == 1) { started.complete(Unit); kotlinx.coroutines.awaitCancellation() } // the model is busy when the app hides
                return texts.map { floatArrayOf(1f, 0f, 0f) }
            }
        }
        val index = MeaningIndex(db, vectors, slow)
        index.syncInBackground()
        kotlinx.coroutines.withTimeout(5_000) { started.await() }
        index.stopBackground()
        kotlinx.coroutines.delay(200)
        assertEquals(1, calls) // no other batch after it stopped
        assertEquals(0, count())
        index.syncInBackground() // the next open
        kotlinx.coroutines.withTimeout(5_000) { while (count() < 2) kotlinx.coroutines.delay(20) }
        assertEquals(2, count())
    }
}

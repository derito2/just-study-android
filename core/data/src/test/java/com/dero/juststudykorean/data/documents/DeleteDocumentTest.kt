package com.dero.juststudykorean.data.documents

import android.content.Context
import android.net.Uri
import androidx.room3.Room
import androidx.room3.useReaderConnection
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.backup.BackupExporter
import com.dero.juststudykorean.data.backup.BackupFormat
import com.dero.juststudykorean.data.backup.BackupImporter
import com.dero.juststudykorean.data.backup.ExportResult
import com.dero.juststudykorean.data.backup.ImportResult
import com.dero.juststudykorean.data.db.FlashcardsEntity
import com.dero.juststudykorean.data.db.JustStudyDatabase
import com.dero.juststudykorean.data.flashcards.FlashcardRepository
import com.dero.juststudykorean.data.flashcards.deckOf
import com.dero.juststudykorean.data.games.GameRepository
import com.dero.juststudykorean.data.notes.NotesSource
import com.dero.juststudykorean.data.processing.ProcessingQueue
import com.dero.juststudykorean.data.processing.UploadResult
import com.dero.juststudykorean.data.progress.ProgressRepository
import com.dero.juststudykorean.data.quiz.QuizRepository
import com.dero.juststudykorean.data.quiz.QuizRequest
import com.dero.juststudykorean.data.time.FixedClock
import com.dero.juststudykorean.korean.Rating
import com.dero.juststudykorean.korean.games.GameType
import com.dero.juststudykorean.korean.games.Outcome
import com.dero.juststudykorean.korean.games.RoundResult
import com.dero.juststudykorean.pdf.PageContent
import com.dero.juststudykorean.pdf.ParsedDocument
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/** D0240: deleting a PDF takes everything of it and nothing of the others. The real database and pipeline; invented notes only. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class DeleteDocumentTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val clock = FixedClock(Instant.parse("2026-11-10T18:00:00Z"), ZoneId.of("America/Mexico_City"))

    init { File(context.filesDir, BackupFormat.FILES_DIR).deleteRecursively() }

    private val db = Room.inMemoryDatabaseBuilder(context, JustStudyDatabase::class.java).setDriver(AndroidSQLiteDriver()).build()
    private val files = DocumentFiles(context)
    private val notes = NotesSource(context)
    private val progress = ProgressRepository(db, clock)
    private val indexer = DocumentIndexer(db, clock, progress, notes, files)
    private val pages = HashMap<String, List<String>>()
    private val queue = ProcessingQueue(db, clock, progress, files, indexer) { f -> parsed(pages.getValue(f.readLines()[1].removePrefix("% "))) }
    private val cards = FlashcardRepository(db, clock, progress, notes)
    private val quiz = QuizRepository(db, clock, progress, notes)
    private val games = GameRepository(db, clock)
    private val repo = DocumentRepository(db, clock, notes, files, indexer, queue)

    @After
    fun close() = db.close()

    private fun parsed(texts: List<String>) = ParsedDocument(
        texts.size, texts.mapIndexed { i, t -> PageContent(i + 1, t, listOf(t.lines()[0]), t.lines()[0], emptyList(), 0, t.length) }, texts.sumOf { it.length }, 0, 0, emptyList(),
    )

    private val milk = "우유 = Milk\n우유를 마셔요 = I drink milk"
    private val a = listOf("Vocabulary\n1. $milk\n2. 자리 = Seat\n자리에 앉아요 = I sit down\n3. 창문 = Window\n4. 바다 = Sea\n5. 가방 = Bag", grammar("-고", "and", "먹고 가요 = I eat and go"))
    private val b = listOf("Vocabulary\n1. 자리 = Spot\n좋은 자리예요 = It is a good spot\n2. 구름 = Cloud\n3. 연필 = Pencil\n4. 사과 = Apple\n5. 겨울 = Winter", grammar("-고", "and then", "씻고 자요 = I wash and then sleep"), grammar("-지만", "but", "작지만 좋아요 = It is small but good"))

    private fun grammar(pattern: String, meaning: String, example: String) = "Grammar\n1. $pattern\nMeaning: $meaning\nExamples:\n$example"

    /** Uploads and processes a PDF, and makes its cards. */
    private suspend fun add(name: String, text: List<String>, withCards: Boolean = true): Long {
        pages[name] = text
        val id = (queue.upload("%PDF-1.4\n% $name\n".byteInputStream(), "$name.pdf") as UploadResult.Queued).documentId
        queue.runAll()
        if (withCards) cards.createCards(listOf(id))
        return id
    }

    private suspend fun all() = db.flashcardsDao().all()
    private suspend fun card(word: String): FlashcardsEntity = all().single { it.koreanWord == word && it.customDeckId == null }
    private suspend fun reviewsOf(c: FlashcardsEntity) = db.flashcardReviewsDao().all().count { it.flashcardId == c.id }
    private suspend fun study(word: String, rating: Rating = Rating.Good) = cards.review(card(word).id, rating, 4000, activeMs = 4000)
    private fun later(d: Duration) { clock.instant += d }

    /** Answers every question a quiz about [docs] gives. */
    private suspend fun quizOn(vararg docs: Long, seed: Long = 3): List<Long> {
        val run = quiz.generate(QuizRequest(documentIds = docs.toList(), count = 20, seed = seed))!!
        for (q in run.questions) quiz.answer(run.id, q.id, q.correctAnswer.split(" / ")[0], 3000)
        return run.questions.map { it.id }
    }

    // ---------- what goes and what stays

    @Test
    fun byDefaultNothingOfThePdfStays() = runBlocking {
        add("My_Notes_2", b)
        val id = add("My_Notes_1", a)
        cards.createCustomDeck("Mine", listOf("우유", "구름"))
        cards.addOwnWord("Songs", "노래", "Song")
        study("우유"); study("바다"); quizOn(id)
        val session = games.startSession(1)
        games.saveRound(session, 0, GameType.WordMatch, 1, RoundResult(Outcome.LOST, 1, 900, listOf("w:바다", "w:구름")))
        repo.delete(id, withCards = true)

        assertEquals(emptyList<String>(), all().filter { it.koreanWord in setOf("우유", "창문", "바다", "가방") }.map { it.koreanWord })
        assertEquals(listOf("구름"), all().filter { it.customDeckId != null && it.sourceChunkId != null }.map { it.koreanWord })
        assertNotNull(card0("노래"))
        assertEquals(emptyList<String>(), db.questionsDao().all().filter { "\"$id:" in it.sourceChunkIds!! }.map { it.prompt })
        assertEquals(emptyList<String>(), db.topicsDao().all().map { it.name }.filter { it == "My Notes 1" })
        assertNull(db.gameItemProgressDao().get("w:바다"))
        assertNotNull(db.gameItemProgressDao().get("w:구름"))
        assertEquals(listOf("[\"w:구름\"]"), db.gameRoundsDao().ofSession(session).map { it.itemKeys })
        nothingLoose()
    }

    private suspend fun card0(word: String) = all().firstOrNull { it.koreanWord == word }

    @Test
    fun theKeptDeckHasThePdfsNameAndCanBeStudied() = runBlocking {
        val id = add("My_Notes_1", a)
        study("우유"); quizOn(id)
        val due = card("우유").dueAt
        repo.delete(id, withCards = false)

        val deck = cards.decksNow().single()
        assertEquals("My Notes 1", deck.name)
        assertEquals(6, deck.total)
        assertEquals(due, card("우유").dueAt)
        assertEquals(1, reviewsOf(card("우유")))
        cards.review(card("바다").id, Rating.Good, 1000, activeMs = 1000)
        assertEquals(0, db.questionAttemptsDao().all().size)
        assertEquals(0, db.topicsDao().all().size)
        nothingLoose()
    }

    @Test
    fun theNameYouGaveTheDeckStays() = runBlocking {
        val id = add("My_Notes_1", a)
        cards.rename(id, "Kitchen")
        repo.delete(id, withCards = false)
        assertEquals("Kitchen", cards.decksNow().single().name)
    }

    @Test
    fun aCombinedDeckLosesOnlyThatPdfAndGoesWhenEmpty() = runBlocking {
        val one = add("One", a)
        val two = add("Two", listOf(b[0].replace("자리 = Spot\n좋은 자리예요 = It is a good spot", "시장 = Market")))
        cards.merge(listOf(one, two), "Both")
        repo.delete(one, withCards = true)
        assertEquals(listOf("Both" to 5), cards.decksNow().map { it.name to it.total })
        repo.delete(two, withCards = true)
        assertEquals(emptyList<String>(), cards.decksNow().map { it.name })
        assertEquals(0, db.deckGroupsDao().count())
        assertEquals(0, db.deckPlacesDao().count())
    }

    // ---------- 1: what another PDF has too

    private fun sharedStays(withCards: Boolean) = runBlocking {
        val id = add("My_Notes_1", a)
        val other = add("My_Notes_2", b)
        study("자리"); study("-고")
        val (seat, and) = card("자리") to card("-고")
        assertEquals("Seat; Spot", seat.back)
        repo.delete(id, withCards)

        for ((word, before) in listOf("자리" to seat, "-고" to and)) {
            val now = card(word)
            assertEquals(other, deckOf(now))
            assertEquals(listOf(before.id, before.dueAt, before.intervalHours, before.repetitions), listOf(now.id, now.dueAt, now.intervalHours, now.repetitions))
            assertEquals(1, reviewsOf(now))
        }
        assertEquals("Spot" to "좋은 자리예요", card("자리").let { it.back to it.exampleSentence })
        assertEquals("and then" to "씻고 자요", card("-고").let { it.back to it.exampleSentence })
        nothingLoose()
    }

    @Test fun aWordOfAnotherPdfStaysWithItsReviews() = sharedStays(withCards = true)
    @Test fun aWordOfAnotherPdfStaysAlsoWhenTheDeckIsKept() = sharedStays(withCards = false)

    /** "별" (star) and "-별" (by) are written alike, and so are "-는 (topic)" and "-는 (that)": each is its own card. */
    @Test
    fun aWordIsNotTheGrammarPointWrittenLikeIt() = runBlocking {
        add("Points", listOf(grammar("-별", "by, per", "나이별 반 = class by age"), grammar("-는 (topic)", "as for", "저는 가요 = I go")))
        val id = add("My_Notes_1", listOf("Vocabulary\n1. 별 = Star\n2. 창문 = Window\n3. 바다 = Sea\n4. 가방 = Bag\n5. 연필 = Pencil", grammar("-는 (that)", "that, which", "가는 사람 = the person that goes")))
        study("별"); study("-별"); study("-는 (that)")
        val asked = quizOn(id)
        val before = listOf("-별", "-는 (topic)").map { card(it) }
        val kept = listOf("별", "-는 (that)").map { card(it) }
        assertEquals(WhatGoes(6, 2, asked.size, 0), repo.whatGoes(id))
        repo.delete(id, withCards = false)
        assertEquals(before, listOf("-별", "-는 (topic)").map { card(it) })
        assertEquals(kept.map { it.id to it.dueAt }, listOf("별", "-는 (that)").map { card(it) }.map { it.id to it.dueAt })
        assertEquals(1, reviewsOf(card("-별")))
        assertEquals(0, db.questionsDao().all().size)
    }

    @Test
    fun theMeaningOfADeletedPdfLeavesTheCardOfTheOther() = runBlocking {
        add("My_Notes_2", b)
        val id = add("My_Notes_1", a)
        assertEquals("Spot; Seat", card("자리").back)
        repo.delete(id, withCards = true)
        assertEquals("Spot", card("자리").back)
    }

    @Test
    fun theAnswersOfAWordOfAnotherPdfStay() = runBlocking {
        val id = add("My_Notes_1", a)
        val other = add("My_Notes_2", b)
        val asked = quizOn(id)
        val about = db.questionsDao().all().filter { it.id in asked && ("자리" in it.prompt || "자리" == it.correctAnswer) }.map { it.id }.toSet()
        assertTrue(about.isNotEmpty())
        repo.delete(id, withCards = true)
        val left = db.questionsDao().all()
        assertTrue(left.map { it.id }.containsAll(about))
        assertTrue(left.all { "\"$other:" in it.sourceChunkIds!! })
        assertEquals(left.map { it.id }.toSet(), db.questionAttemptsDao().all().map { it.questionId }.toSet())
        assertEquals(left.size, progress.topics(9).all.sumOf { it.attempts })
        assertEquals(listOf("My Notes 2"), progress.topics(9).all.map { it.name })
        nothingLoose()
    }

    // ---------- 2: the same PDF again

    private fun again(rename: String?) = runBlocking {
        val id = add("My_Notes_1", a)
        rename?.let { cards.rename(id, it) }
        for (w in listOf("우유", "바다", "-고")) study(w)
        val before = all().associate { it.koreanWord to listOf(it.id, it.dueAt, it.intervalHours, it.repetitions) }
        repo.delete(id, withCards = false)
        val new = add("My_Notes_1", a)
        assertEquals(before, all().associate { it.koreanWord to listOf(it.id, it.dueAt, it.intervalHours, it.repetitions) })
        assertEquals(setOf(new), all().map(::deckOf).toSet())
        assertEquals(3, db.flashcardReviewsDao().count())
        assertEquals(listOf(rename ?: "My_Notes_1.pdf"), cards.decksNow().map { it.name })
        assertEquals(db.documentTopicsDao().all().map { it.topicId }.toSet(), all().map { it.topicId }.toSet())
        nothingLoose()
    }

    @Test fun theKeptCardsGoBackToTheirPdf() = again(rename = null)
    @Test fun theKeptCardsGoBackToTheirPdfWithTheDecksName() = again(rename = "Kitchen")

    @Test
    fun whenTwoCardsJoinTheLastReviewDecides() = runBlocking {
        val id = add("My_Notes_2", b)
        study("자리", Rating.Again)
        repo.delete(id, withCards = false)
        val one = add("My_Notes_1", a, withCards = false)
        // Two cards of one word, as a database of before can have.
        val kept = card("자리")
        db.flashcardsDao().insert(kept.copy(id = 900, sourceChunkId = "77:1:0", dueAt = clock.instant.toEpochMilli() + 999_000_000, intervalHours = 277, repetitions = 3))
        later(Duration.ofHours(1))
        db.flashcardReviewsDao().insert(com.dero.juststudykorean.data.db.FlashcardReviewsEntity(900, 900, "good", clock.instant.toEpochMilli(), 0, 277))
        cards.createCards(listOf(one))
        val now = card("자리")
        assertEquals(listOf(277L, 3L), listOf(now.intervalHours, now.repetitions))
        assertEquals(2, reviewsOf(now))
    }

    // ---------- one card of each word and point (D0241-1)

    private val one = listOf("Vocabulary\n1. 우산 = Umbrella\n우산을 샀어요 = I bought an umbrella\n2. 창문 = Window\n3. 바다 = Sea\n4. 가방 = Bag\n5. 구름 = Cloud", grammar("-거든요", "because", "바쁘거든요 = Because I am busy"))
    private val two = listOf("Vocabulary\n1. 우산 = Umbrella\n우산이 커요 = The umbrella is big\n2. 연필 = Pencil\n3. 사과 = Apple\n4. 겨울 = Winter\n5. 모자 = Hat", grammar("-거든요 (reason)", "you see", "좋거든요 = It is good, you see"))

    private suspend fun both() = add("My_Notes_1", one, withCards = false) to add("My_Notes_2", two, withCards = false)
    private suspend fun umbrella() = all().single { it.koreanWord == "우산" }
    private suspend fun point() = all().single { it.koreanWord.startsWith("-거든요") }

    /** The card is made in the PDF you choose and stays there; deleting either PDF leaves one card, with its review. */
    private fun oneCardOfEach(secondFirst: Boolean, deleteFirst: Boolean) = runBlocking {
        val (x, y) = both()
        val (chosen, other) = if (secondFirst) y to x else x to y
        assertEquals(6 to 0, cards.createCards(listOf(chosen)).let { it.created to it.skipped })
        assertEquals(listOf(chosen, chosen), listOf(umbrella(), point()).map(::deckOf))
        study("우산"); cards.review(point().id, Rating.Good, 4000, activeMs = 4000)
        val before = listOf(umbrella(), point()).map { it.id to it.dueAt }

        assertEquals("우산 and -거든요 are skipped", 4 to 2, cards.createCards(listOf(other)).let { it.created to it.skipped })
        assertEquals("they stay where they were made", listOf(chosen, chosen), listOf(umbrella(), point()).map(::deckOf))
        assertEquals(0 to 6, cards.createCards(listOf(chosen)).let { it.created to it.skipped })
        assertEquals("each word once, in two PDFs", 0 to 10, cards.createCards(emptyList()).let { it.created to it.skipped })

        val gone = if (deleteFirst) chosen else other
        assertEquals(if (deleteFirst) 2 else 0, repo.whatGoes(gone).shared)
        repo.delete(gone, withCards = true)
        val left = if (deleteFirst) other else chosen
        assertEquals(listOf(left, left), listOf(umbrella(), point()).map(::deckOf))
        assertEquals(before, listOf(umbrella(), point()).map { it.id to it.dueAt })
        assertEquals(listOf(1, 1), listOf(reviewsOf(umbrella()), reviewsOf(point())))
        assertEquals(6, all().size)
        nothingLoose()
    }

    @Test fun theFirstPdfThenTheSecondDeletingTheFirst() = oneCardOfEach(secondFirst = false, deleteFirst = true)
    @Test fun theFirstPdfThenTheSecondDeletingTheSecond() = oneCardOfEach(secondFirst = false, deleteFirst = false)
    @Test fun theSecondPdfThenTheFirstDeletingTheSecond() = oneCardOfEach(secondFirst = true, deleteFirst = true)
    @Test fun theSecondPdfThenTheFirstDeletingTheFirst() = oneCardOfEach(secondFirst = true, deleteFirst = false)

    @Test
    fun allThePdfsGiveEachWordToTheFirst() = runBlocking {
        val (x, y) = both()
        assertEquals(10 to 0, cards.createCards(emptyList()).let { it.created to it.skipped })
        assertEquals(mapOf(x to listOf("-거든요", "가방", "구름", "바다", "우산", "창문"), y to listOf("겨울", "모자", "사과", "연필")), all().groupBy(::deckOf) { it.koreanWord }.mapValues { it.value.sorted() })
    }

    @Test
    fun theOrderYouChooseThemInDoesNotMatter() = runBlocking {
        val (x, y) = both()
        cards.createCards(listOf(y, x))
        assertEquals(listOf(x, x), listOf(umbrella(), point()).map(::deckOf))
    }

    /** A deck that was left without its PDF is not a PDF you have: uploading it again gives it its cards back (D0240-3). */
    @Test
    fun aKeptDeckIsStillTakenBackByItsPdf() = runBlocking {
        val x = add("My_Notes_1", one)
        study("우산")
        val before = umbrella()
        repo.delete(x, withCards = false)
        val again = add("My_Notes_1", one, withCards = false)
        assertEquals(0 to 6, cards.createCards(listOf(again)).let { it.created to it.skipped })
        assertEquals(before.id to before.dueAt, umbrella().let { it.id to it.dueAt })
        assertEquals(again, deckOf(umbrella()))
        assertEquals(6, all().size)
    }

    // ---------- 3: streak, days and minutes

    private suspend fun days() = progress.calendarNow(2026, 11).days.associate { it.date to (it.studied to it.minutes) }

    private fun nothingOfTheTimeChanges(between: suspend (Long) -> Unit) = runBlocking {
        add("My_Notes_2", b)
        val id = add("My_Notes_1", a)
        between(id)
        val before = Triple(progress.summary().let { listOf(it.streakDays, it.totalStudySeconds, it.today.studySeconds) }, days(), progress.weekly().studySecondsThisWeek)
        repo.delete(id, withCards = true)
        assertEquals(before, Triple(progress.summary().let { listOf(it.streakDays, it.totalStudySeconds, it.today.studySeconds) }, days(), progress.weekly().studySecondsThisWeek))
        nothingLoose()
    }

    @Test
    fun theStreakSurvivesASessionOverMidnight() = nothingOfTheTimeChanges {
        clock.instant = Instant.parse("2026-11-11T05:55:00Z") // 23:55 in Mexico City
        study("우유")
        later(Duration.ofMinutes(10)) // 00:05, the same session
        study("바다")
        later(Duration.ofMinutes(1))
    }

    @Test
    fun theStreakSurvivesADayWithOnlyAnswersOfThePdf() = nothingOfTheTimeChanges { id ->
        clock.instant = Instant.parse("2026-11-11T05:55:00Z")
        val run = quiz.generate(QuizRequest(documentIds = listOf(id), count = 4, seed = 3))!!
        for (q in run.questions) { quiz.answer(run.id, q.id, q.correctAnswer.split(" / ")[0], 3000); later(Duration.ofMinutes(4)) }
    }

    // ---------- 4: the Dashboard

    @Test
    fun aDeletedPdfDoesNotComeBackToFixThisNext() = runBlocking {
        val id = add("My_Notes_1", a)
        study("우유"); quizOn(id)
        repo.delete(id, withCards = false)
        later(Duration.ofDays(60)) // its reviews are due
        assertEquals(emptyList<String>(), progress.recommended(5).map { it.name })
    }

    @Test
    fun aTopicWithoutMaterialIsNeverOffered() = runBlocking {
        add("My_Notes_2", b)
        // A card of before, under a topic no PDF has.
        db.topicsDao().insert(com.dero.juststudykorean.data.db.TopicsEntity(70, "Old topic", "vocabulary", null))
        study("구름")
        db.flashcardsDao().update(card("구름").copy(topicId = 70, sourceChunkId = "88:1:0"))
        later(Duration.ofDays(60))
        assertFalse("Old topic" in progress.recommended(9).map { it.name })
        assertNotNull(quiz.generate(QuizRequest(topic = progress.recommended(9).first { it.name == "My Notes 2" }.name, count = 5, seed = 1)))
    }

    // ---------- 5: nothing loose

    /** No row points at something that is not there, and no empty deck, group or quiz is left. */
    private suspend fun nothingLoose() {
        val sql = mapOf(
            "reviews without card" to "SELECT COUNT(*) FROM flashcard_reviews WHERE flashcard_id NOT IN (SELECT id FROM flashcards)",
            "fsrs without card" to "SELECT COUNT(*) FROM fsrs_state WHERE card_id NOT IN (SELECT id FROM flashcards)",
            "attempts without question" to "SELECT COUNT(*) FROM question_attempts WHERE question_id NOT IN (SELECT id FROM questions)",
            "attempts without quiz" to "SELECT COUNT(*) FROM question_attempts WHERE quiz_run_id IS NOT NULL AND quiz_run_id NOT IN (SELECT id FROM quiz_runs)",
            "words of a question" to "SELECT COUNT(*) FROM question_words WHERE question_id NOT IN (SELECT id FROM questions)",
            "cards without topic" to "SELECT COUNT(*) FROM flashcards WHERE topic_id IS NOT NULL AND topic_id NOT IN (SELECT id FROM topics)",
            "questions without topic" to "SELECT COUNT(*) FROM questions WHERE topic_id IS NOT NULL AND topic_id NOT IN (SELECT id FROM topics)",
            "progress without topic" to "SELECT COUNT(*) FROM user_topic_progress WHERE topic_id NOT IN (SELECT id FROM topics)",
            "progress without answers" to "SELECT COUNT(*) FROM user_topic_progress WHERE topic_id NOT IN (SELECT topic_id FROM questions WHERE id IN (SELECT question_id FROM question_attempts))",
            "sessions without topic" to "SELECT COUNT(*) FROM study_session_topics WHERE topic_id NOT IN (SELECT id FROM topics)",
            "topics without material" to "SELECT COUNT(*) FROM topics WHERE id NOT IN (SELECT topic_id FROM document_topics)",
            "places without cards" to "SELECT COUNT(*) FROM deck_places WHERE deck_id > 0 AND NOT EXISTS (SELECT 1 FROM flashcards WHERE custom_deck_id IS NULL AND source_chunk_id LIKE deck_id || ':%')",
            "groups without decks" to "SELECT COUNT(*) FROM deck_groups WHERE id NOT IN (SELECT group_id FROM deck_places WHERE group_id IS NOT NULL)",
            "own decks without cards" to "SELECT COUNT(*) FROM custom_decks WHERE id NOT IN (SELECT custom_deck_id FROM flashcards WHERE custom_deck_id IS NOT NULL)",
        )
        val loose = db.useReaderConnection { c -> sql.mapValues { (_, q) -> c.usePrepared(q) { it.step(); it.getLong(0).toInt() } } }.filterValues { it > 0 }
        assertEquals(emptyMap<String, Int>(), loose)
        val questions = db.questionsDao().all().map { it.id }.toSet()
        for (run in db.quizRunsDao().all()) {
            val ids = org.json.JSONArray(run.questionIds).let { j -> List(j.length()) { j.getLong(it) } }
            assertTrue("quiz ${run.id} has questions", ids.isNotEmpty() && questions.containsAll(ids))
        }
        val docs = db.documentsDao().all()
        val dir = File(context.filesDir, BackupFormat.FILES_DIR)
        assertEquals(docs.map { it.storedName }.toSet(), File(dir, "pdfs").list().orEmpty().toSet())
        assertEquals(docs.map { "${it.id}.json" }.toSet(), File(dir, "extracted").list().orEmpty().toSet())
    }

    @Test
    fun theNumbersOfWhatWentAreNotUsedAgain() = runBlocking {
        val id = add("My_Notes_1", a)
        study("우유"); quizOn(id)
        val card = all().maxOf { it.id }
        val question = db.questionsDao().all().maxOf { it.id }
        val run = db.quizRunsDao().all().maxOf { it.id }
        repo.delete(id, withCards = true)
        val other = add("My_Notes_2", b)
        assertTrue(all().minOf { it.id } > card)
        assertTrue(quizOn(other).min() > question)
        assertTrue(db.quizRunsDao().all().minOf { it.id } > run)
    }

    @Test
    fun aQuizWithOtherPdfsKeepsTheirQuestions() = runBlocking {
        val id = add("My_Notes_1", a)
        val other = add("My_Notes_2", b)
        quizOn(id, other)
        quizOn(id, seed = 9)
        repo.delete(id, withCards = true)
        nothingLoose()
        for (h in quiz.historyNow(20)) { assertTrue(h.items.isNotEmpty()); assertEquals("My_Notes_2", h.title) }
    }

    /** A page two PDFs share is only in the index of the first: when that one goes, it is the other's. */
    @Test
    fun thePageAnotherPdfHidIsBackInTheOther() = runBlocking {
        val id = add("My_Notes_1", a)
        val other = add("My_Notes_2", listOf(a[0], b[1]))
        assertEquals(0, db.notesFtsDao().forDocument(other).count { "우유" in it.text })
        repo.delete(id, withCards = true)
        assertEquals(1, db.notesFtsDao().forDocument(other).count { "우유" in it.text })
        assertEquals(6, all().size)
        nothingLoose()
    }

    // ---------- 6: all or nothing

    /** The app closes at each step of the delete: afterwards the PDF is whole or it is gone. */
    @Test
    fun aDeleteCutShortLeavesThePdfWholeOrGone() = runBlocking {
        for (withCards in listOf(true, false)) {
            val id = add("Cut_$withCards", a)
            study("우유"); quizOn(id)
            suspend fun state() = listOf(db.documentsDao().all(), all(), db.flashcardReviewsDao().all(), db.questionsDao().all(), db.questionAttemptsDao().all(), db.quizRunsDao().all(), db.topicsDao().all(), db.userTopicProgressDao().all(), db.grammarPointsDao().all().map { it.pattern }, db.deckPlacesDao().all())
            val whole = state()
            var step = 0
            var cut = true
            while (cut) {
                val at = step++
                var n = 0
                cut = false
                indexer.onStep = { if (n++ == at) { cut = true; error("the app closes here") } }
                runCatching { repo.delete(id, withCards) }
                indexer.onStep = {}
                if (!cut) break
                if (db.documentsDao().all().any { it.id == id }) {
                    assertEquals("step $at", whole, state())
                    assertTrue(files.extracted(id).isFile)
                } else {
                    indexer.finishDeletes() // the next start
                    nothingLoose()
                    break
                }
            }
            assertTrue("it was cut at least three times", step >= 3)
            if (db.documentsDao().all().any { it.id == id }) repo.delete(id, withCards)
            db.flashcardsDao().all().forEach { db.flashcardsDao().delete(it) }
            db.flashcardReviewsDao().all().forEach { db.flashcardReviewsDao().delete(it) }
            db.deckPlacesDao().all().forEach { db.deckPlacesDao().delete(it) }
            db.fsrsStateDao().deleteAll()
        }
    }

    // ---------- what you deleted before

    @Test
    fun whatWasDeletedBeforeIsSettledOnce() = runBlocking {
        val id = add("My_Notes_1", a)
        val other = add("My_Notes_2", b)
        study("자리"); study("우유"); val asked = quizOn(id)
        // As 0.21 left it: the document is gone; its cards and answers still point at it.
        db.documentsDao().delete(db.documentsDao().all().single { it.id == id })
        db.documentTopicsDao().all().filter { it.documentId == id }.forEach { db.documentTopicsDao().delete(it) }
        files.deleteExtracted(id); files.deletePdf(db.documentsDao().all().single().storedName.let { s -> File(context.filesDir, "${BackupFormat.FILES_DIR}/pdfs").list()!!.single { it != s } })
        val days = days()
        val settled = indexer.settleDeleted()

        assertEquals(other, deckOf(card("자리")))
        assertEquals(1, reviewsOf(card("자리")))
        assertEquals(id, deckOf(card("우유"))) // in no PDF: it stays in its deck
        assertEquals(1, reviewsOf(card("우유")))
        assertTrue(db.questionsDao().all().all { "\"$other:" in it.sourceChunkIds!! })
        assertEquals(asked.size, settled.answersMoved + settled.answersDeleted)
        assertEquals(2 to 4, settled.cardsMoved to settled.cardsKept)
        assertEquals(days, days())
        assertEquals(Settled(0, 4, 0, 0), indexer.settleDeleted())
        assertEquals(db.documentTopicsDao().all().map { it.topicId }.toSet(), db.topicsDao().all().map { it.id }.toSet())
        assertEquals(db.questionAttemptsDao().all().map { it.questionId }.toSet(), db.questionsDao().all().map { it.id }.toSet())
    }

    @Test
    fun aBackupAfterDeletingBringsTheSameBack() = runBlocking {
        val id = add("My_Notes_1", a)
        add("My_Notes_2", b)
        study("자리"); study("우유"); quizOn(id)
        repo.delete(id, withCards = false)
        suspend fun state() = listOf(all(), db.flashcardReviewsDao().all(), db.questionsDao().all(), db.questionAttemptsDao().all(), db.topicsDao().all(), db.deckPlacesDao().all(), db.studySessionsDao().all(), db.documentsDao().all())
        val before = state()
        val file = Uri.fromFile(File(context.cacheDir, "after.zip"))
        assertTrue(BackupExporter(context, db).export(file) is ExportResult.Ok)
        val imported = BackupImporter(context, db, queue).import(file)
        assertTrue("$imported", imported is ImportResult.Ok)
        indexer.rebuildIndex(); indexer.settleDeleted(); indexer.topicsByDocument()
        assertEquals(before, state())
    }

    // ---------- the dialog's numbers

    @Test
    fun theDialogSaysExactlyWhatGoes() = runBlocking {
        val id = add("My_Notes_1", a)
        add("My_Notes_2", b)
        cards.createCustomDeck("Mine", listOf("우유"))
        study("우유"); study("자리"); quizOn(id)
        val says = repo.whatGoes(id)
        val (cardsBefore, reviewsBefore, answersBefore) = Triple(all().size, db.flashcardReviewsDao().count(), db.questionAttemptsDao().count())
        repo.delete(id, withCards = true)
        assertEquals(WhatGoes(cardsBefore - all().size, reviewsBefore - db.flashcardReviewsDao().count(), answersBefore - db.questionAttemptsDao().count(), 2), says)
        assertEquals(5, says.cards) // 우유 twice, 창문, 바다, 가방
        assertTrue(says.answers > 0)
    }

    // ---------- at a bad moment

    @Test
    fun theOnlyPdfGoesAndTheAppStartsAgain() = runBlocking {
        val id = add("My_Notes_1", a)
        study("우유"); quizOn(id)
        repo.delete(id, withCards = true)
        assertEquals(listOf(0, 0, 0), listOf(all().size, db.questionsDao().count(), db.topicsDao().count()))
        assertEquals(emptyList<String>(), progress.recommended(3).map { it.name })
        assertEquals(1, progress.summary().streakDays)
        nothingLoose()
        add("My_Notes_1", a)
        assertEquals(6, all().size)
    }

    @Test
    fun aPdfBeingReadGoesWhole() = runBlocking {
        add("My_Notes_2", b)
        pages["Half"] = a
        val id = (queue.upload("%PDF-1.4\n% Half\n".byteInputStream(), "Half.pdf") as UploadResult.Queued).documentId
        runCatching { queue.runAll { _, stage -> if (stage == STAGE_INDEXING) error("closed") } }
        repo.delete(id, withCards = true)
        nothingLoose()
        assertFalse(queue.hasWork())
    }
}

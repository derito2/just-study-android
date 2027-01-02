package com.dero.juststudykorean.data.documents

import com.dero.juststudykorean.data.backup.BackupFormat
import com.dero.juststudykorean.data.db.DeckPlacesEntity
import com.dero.juststudykorean.data.db.FlashcardsEntity
import com.dero.juststudykorean.data.db.JustStudyDatabase
import com.dero.juststudykorean.data.db.QuestionsEntity
import com.dero.juststudykorean.data.db.StudySessionTopicsEntity
import com.dero.juststudykorean.data.db.StudySessionsEntity
import com.dero.juststudykorean.data.flashcards.GRAMMAR_DIFFICULTY
import com.dero.juststudykorean.data.flashcards.Word
import com.dero.juststudykorean.data.flashcards.cut
import com.dero.juststudykorean.data.flashcards.deckOf
import com.dero.juststudykorean.data.flashcards.groupDeckId
import com.dero.juststudykorean.data.flashcards.isGroup
import com.dero.juststudykorean.data.flashcards.joinCards
import com.dero.juststudykorean.data.flashcards.joinedMeaning
import com.dero.juststudykorean.data.flashcards.mergedWords
import com.dero.juststudykorean.data.notes.NotesSource
import com.dero.juststudykorean.data.processing.CHUNK_DOCUMENT
import com.dero.juststudykorean.data.progress.ProgressRepository
import com.dero.juststudykorean.data.quiz.Topics
import com.dero.juststudykorean.data.time.AppClock
import com.dero.juststudykorean.korean.Chunk
import com.dero.juststudykorean.korean.GENERAL_TOPIC
import com.dero.juststudykorean.korean.GRAMMAR_VERSION
import com.dero.juststudykorean.korean.KOREAN_ALTERNATIVES
import com.dero.juststudykorean.korean.RULES_VERSION
import com.dero.juststudykorean.korean.coach.topicName
import com.dero.juststudykorean.korean.extractGrammar
import com.dero.juststudykorean.korean.extractPairs
import com.dero.juststudykorean.korean.norm
import com.dero.juststudykorean.korean.referencePoints
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import java.time.Instant
import java.time.LocalDate

/** What deleting a PDF takes (the dialog's numbers); [shared]: its cards that other PDFs have too, which stay. */
data class WhatGoes(val cards: Int, val reviews: Int, val answers: Int, val shared: Int)

/** What [DeletedDocuments.settle] did with the cards and the answers of PDFs that are gone. */
data class Settled(val cardsMoved: Int, val cardsKept: Int, val answersMoved: Int, val answersDeleted: Int)

/** A study session of 0 seconds: a day you studied whose only answers or reviews went with a PDF (D0240-4). */
internal const val KEPT_DAY = "kept-day"

private val HANGUL = Regex("[가-힣ㄱ-ㆎ]")
private val QUOTED = Regex("[\"'“‘]([^\"”]+?)[\"'”’](?=[^가-힣A-Za-z]|$)")
private val KOREAN_RUN = Regex("[~\\-]?[가-힣ㄱ-ㆎ][가-힣ㄱ-ㆎ0-9 /~()-]*")
private val BLANK = Regex("_{3,}")

/**
 * D0240: what happens to the cards, answers and progress of a PDF that is gone. What another PDF has too moves to it with
 * its history; the rest goes, or stays as a deck of its own. Everything here runs inside the caller's transaction.
 */
internal class DeletedDocuments(
    private val db: JustStudyDatabase,
    private val clock: AppClock,
    private val progress: ProgressRepository,
    private val notes: NotesSource,
) {
    /** A word or a grammar point in the PDFs you have: where it is first, and what they say of it. */
    private class Home(val chunk: Chunk, val grammar: Boolean, val korean: String, val meaning: String, val romanization: String?, val examples: List<Pair<String, String>>)

    /** The words, points and sentences of the PDFs you have, all but [without]. */
    private suspend fun living(without: Long? = null) =
        db.documentsDao().all().filter { it.id != without }.sortedBy { it.id }.let { docs -> Living(docs.flatMap(notes::chunks), mergedWords(notes, docs)) }

    private class Living(private val chunks: List<Chunk>, merged: Map<String, Word>) {
        private val words = HashMap<String, Home>()
        private val points = HashMap<String, Home>()
        private val glossless = HashMap<String, Home>() // "~고 (and)" in one PDF is "~고" in another
        private val bare = HashMap<String, Home>() // "-고" is asked as "고" when the other options have no dash

        init {
            for (chunk in chunks) {
                for (pair in extractPairs(chunk)) merged[norm(pair.korean)]?.let { w ->
                    words.getOrPut(norm(pair.korean)) { Home(chunk, false, pair.korean, joinedMeaning(w), pair.romanization, w.examples) }
                }
                for (p in extractGrammar(chunk)) points.getOrPut(norm(p.pattern)) {
                    Home(chunk, true, p.pattern, p.meaning, null, p.examples).also { glossless.putIfAbsent(pointKey(p.pattern), it); bare.putIfAbsent(undashed(p.pattern), it) }
                }
            }
        }

        /** A word is only the same word, and a point the same point: "별" (star) is not "-별" (by). */
        fun of(card: FlashcardsEntity): Home? = if (card.difficulty == GRAMMAR_DIFFICULTY) point(card.koreanWord) else words[norm(card.koreanWord)]

        /** The same point, or the one without an English name if only one of the two has it: "-는 (topic)" is not "-는 (that)". */
        private fun point(pattern: String): Home? = points[norm(pattern)]
            ?: glossless[pointKey(pattern)]?.takeIf { pointKey(pattern) in setOf(norm(pattern), norm(it.korean)) }

        /** Where the word, point or sentence [q] asks about is. */
        fun of(q: QuestionsEntity): Chunk? {
            val asked = (if (HANGUL.containsMatchIn(q.correctAnswer)) q.correctAnswer.split(KOREAN_ALTERNATIVES) + q.correctAnswer else emptyList()) +
                QUOTED.findAll(q.prompt).map { it.groupValues[1] } + KOREAN_RUN.findAll(q.prompt).map { it.value.trim() } + q.prompt
            val korean = asked.filter { HANGUL.containsMatchIn(it) }
            val by = q.promptVersion.orEmpty() // the rules say if it asks for a word or a point; an old model question, either
            korean.firstNotNullOfOrNull { k ->
                words[norm(k)]?.takeIf { !by.startsWith(GRAMMAR_VERSION) } ?: (point(k) ?: bare[undashed(k)])?.takeIf { !by.startsWith(RULES_VERSION) }
            }?.let { return it.chunk }
            val sentences = (korean + if (BLANK.containsMatchIn(q.prompt)) listOf(BLANK.replace(q.prompt.substringAfter(":"), q.correctAnswer)) else emptyList())
                .map { it.trim().trimEnd('.') }.filter { ' ' in it }
            return chunks.firstOrNull { c -> sentences.any { it in c.text } }
        }
    }

    private fun documentOf(card: FlashcardsEntity) = card.sourceChunkId?.let(::documentOfChunk)
    private fun documentOf(q: QuestionsEntity) = CHUNK_DOCUMENT.find(q.sourceChunkIds.orEmpty())?.groupValues?.get(1)?.toLongOrNull()
    private fun documentOfChunk(id: String) = id.substringBefore(":").toLongOrNull()

    suspend fun whatGoes(documentId: Long): WhatGoes {
        val living = living(without = documentId)
        val (stay, go) = db.flashcardsDao().all().filter { documentOf(it) == documentId }.partition { living.of(it) != null }
        val cards = go.map { it.id }.toSet()
        val questions = db.questionsDao().all().filter { documentOf(it) == documentId && living.of(it) == null }.map { it.id }.toSet()
        return WhatGoes(go.size, db.flashcardReviewsDao().all().count { it.flashcardId in cards }, db.questionAttemptsDao().all().count { it.questionId in questions }, stay.size)
    }

    /** Before the document's row goes: the deck that stays is called like the PDF, unless you gave it a name. */
    suspend fun nameDeck(documentId: Long) {
        val doc = db.documentsDao().all().first { it.id == documentId }
        val place = db.deckPlacesDao().all().firstOrNull { it.deckId == documentId }
        val name = topicName(GENERAL_TOPIC, doc.originalName)
        if (place == null) db.deckPlacesDao().insert(DeckPlacesEntity(documentId, name = name, position = null, groupId = null))
        else if (place.name.isNullOrEmpty()) db.deckPlacesDao().update(place.copy(name = name))
    }

    /**
     * Everything that still points at a PDF you don't have: moved to one that has it, or deleted. The cards no PDF has are
     * deleted only for [drop]; the others stay in their deck. [topics]: more topics to look at.
     */
    suspend fun settle(drop: Long? = null, topics: Collection<Long> = emptyList()): Settled {
        val alive = db.documentsDao().all().map { it.id }.toSet()
        val cards = db.flashcardsDao().all().filter { c -> documentOf(c)?.let { it !in alive } == true }
        val questions = db.questionsDao().all().filter { q -> documentOf(q)?.let { it !in alive } == true }
        if (cards.isEmpty() && questions.isEmpty() && topics.isEmpty() && drop == null) return Settled(0, 0, 0, 0)
        for (table in listOf("flashcards", "questions", "quiz_runs")) progress.neverAgain(table)
        val living = living()
        val ids = Topics(db, progress)
        val touched = topics.toMutableSet()
        val studied = studyDays()

        val decks = (db.flashcardsDao().all() - cards.toSet()).filter { it.customDeckId == null }
        val twins = decks.mapNotNull { c -> living.of(c)?.let { it to c } }.toMap(HashMap())
        val adopted = HashMap<Long, MutableList<Long>>() // the deck that was left without its PDF -> the PDFs that took its cards
        var moved = 0
        var kept = 0
        for (card in cards) {
            card.topicId?.let(touched::add)
            val home = living.of(card)
            if (home == null) {
                if (documentOf(card) == drop) deleteCard(card) else { kept++; if (card.topicId != null) db.flashcardsDao().update(card.copy(topicId = null)) }
                continue
            }
            moved++
            val at = card.at(home).copy(sourceChunkId = home.chunk.chromaId, topicId = ids.idFor(home.chunk))
            db.flashcardsDao().update(at)
            if (card.customDeckId != null) continue
            adopted.getOrPut(documentOf(card)!!) { mutableListOf() } += home.chunk.documentId
            twins[home] = twins[home]?.let { db.joinCards(it, listOf(at)) } ?: at
        }

        val answers = db.questionAttemptsDao().all().groupBy { it.questionId }
        var answersMoved = 0
        var answersDeleted = 0
        for (q in questions) {
            q.topicId?.let(touched::add)
            val its = answers[q.id].orEmpty()
            val chunk = living.of(q)
            if (chunk == null) {
                its.forEach { db.questionAttemptsDao().delete(it) }
                db.questionsDao().delete(q)
                answersDeleted += its.size
                continue
            }
            val topic = ids.idFor(chunk)
            touched += topic
            db.questionsDao().update(q.copy(sourceChunkIds = BackupFormat.pyJson(JsonArray(listOf(JsonPrimitive(chunk.chromaId)))), topicId = topic))
            for (session in its.mapNotNull { it.sessionId }.toSet()) {
                if (!db.hotDao().sessionHasTopic(session, topic)) db.studySessionTopicsDao().insert(StudySessionTopicsEntity(session, topic))
            }
            answersMoved += its.size
        }
        if (questions.isNotEmpty()) {
            db.questionWordsDao().deleteLoose()
            quizzesWithoutQuestions()
        }
        topicsWithoutMaterial(touched)
        emptyDecks(cards, drop, adopted, alive)
        keepDays(studied)
        return Settled(moved, kept, answersMoved, answersDeleted)
    }

    /** The card with what [home] says; its example stays if the PDFs you have say it too. */
    private fun FlashcardsEntity.at(home: Home): FlashcardsEntity {
        val korean = if (norm(koreanWord) == norm(home.korean)) koreanWord else home.korean.cut(120)
        val example = home.examples.firstOrNull { it.first == exampleSentence } ?: home.examples.firstOrNull()
        return copy(
            front = if (korean == koreanWord) front else home.korean, koreanWord = korean, back = home.meaning, translation = home.meaning,
            romanization = home.romanization?.takeIf { it.isNotEmpty() }?.cut(120),
            exampleSentence = example?.first, exampleTranslation = example?.second?.ifEmpty { null },
        )
    }

    /** The cards of the PDFs you have don't show a meaning or an example that only the deleted one ([gone]) had. */
    suspend fun meaningsWithout(gone: List<Chunk>) {
        val words = gone.flatMap(::extractPairs).map { norm(it.korean) }.toSet()
        val living = living()
        for (card in db.flashcardsDao().all()) {
            if (card.customDeckId != null || card.difficulty == GRAMMAR_DIFFICULTY || norm(card.koreanWord) !in words) continue
            val home = living.of(card)?.takeIf { !it.grammar } ?: continue
            val now = card.at(home).copy(romanization = card.romanization)
            if (now != card) db.flashcardsDao().update(now)
        }
    }

    private suspend fun deleteCard(card: FlashcardsEntity) {
        db.wordStateDao().reviewsOf(listOf(card.id)).forEach { db.flashcardReviewsDao().delete(it) }
        db.fsrsStateDao().delete(listOf(card.id))
        db.flashcardsDao().delete(card)
    }

    private suspend fun quizzesWithoutQuestions() {
        val there = db.questionsDao().all().map { it.id }.toSet()
        for (run in db.quizRunsDao().all()) {
            val ids = Json.parseToJsonElement(run.questionIds).jsonArray.map { it.jsonPrimitive.long }
            val left = ids.filter { it in there }
            if (left.size == ids.size) continue
            if (left.isEmpty()) db.quizRunsDao().delete(run) else db.quizRunsDao().update(run.copy(questionIds = BackupFormat.pyJson(JsonArray(left.map(::JsonPrimitive)))))
        }
    }

    suspend fun looseTopics(): Set<Long> = db.topicsDao().all().map { it.id }.toSet() -
        (db.documentTopicsDao().all().map { it.topicId } + db.questionsDao().all().mapNotNull { it.topicId } + db.flashcardsDao().all().mapNotNull { it.topicId }).toSet()

    /** Of [topics], the ones no PDF, card or question has go, with their progress; the others count their answers again. */
    private suspend fun topicsWithoutMaterial(topics: Set<Long>) {
        val (go, stay) = looseTopics().let { loose -> topics.partition { it in loose } }
        stay.forEach { progress.recomputeTopic(it) }
        db.userTopicProgressDao().all().filter { it.topicId in go }.forEach { db.userTopicProgressDao().delete(it) }
        db.mlTopicScoresDao().all().filter { it.topicId in go }.forEach { db.mlTopicScoresDao().delete(it) }
        db.studySessionTopicsDao().all().filter { it.topicId in go }.forEach { db.studySessionTopicsDao().delete(it) }
        db.notesFtsDao().deleteOrphanTopics()
    }

    /** Places, combined decks and decks of yours that were left without a card. */
    private suspend fun emptyDecks(cards: List<FlashcardsEntity>, drop: Long?, adopted: Map<Long, List<Long>>, alive: Set<Long>) {
        val places = db.deckPlacesDao()
        val full = db.flashcardsDao().all().map(::deckOf).groupingBy { it }.eachCount()
        for (deck in cards.map(::deckOf).toSet() + listOfNotNull(drop)) {
            if (deck in full) continue
            if (deck < 0) db.customDecksDao().all().filter { it.id == -deck }.forEach { db.customDecksDao().delete(it) }
            val place = places.all().firstOrNull { it.deckId == deck } ?: continue
            places.delete(place)
            // The same PDF again: its deck goes on where it was, called as it was.
            val to = adopted[deck].orEmpty().distinct().singleOrNull()?.takeIf { deck != drop && it in alive } ?: continue
            if (full[to] != adopted.getValue(deck).size || places.all().any { it.deckId == to }) continue
            val own = topicName(GENERAL_TOPIC, db.documentsDao().all().first { it.id == to }.originalName)
            val name = place.name?.takeIf { it != own }
            if (name != null || place.groupId != null || place.position != null) places.insert(place.copy(deckId = to, name = name))
        }
        val used = places.all().filter { !isGroup(it.deckId) && it.deckId in full }.mapNotNull { it.groupId }.toSet()
        for (group in db.deckGroupsDao().all().filter { it.id !in used }) {
            places.all().filter { it.groupId == group.id || it.deckId == groupDeckId(group.id) }.forEach { places.delete(it) }
            db.deckGroupsDao().delete(group)
        }
    }

    /**
     * What you practised only from the deleted PDF ([gone]: its text; [points]: its grammar): Games, Grammar Lab and
     * Listening Lab. The rounds stay, without those items: they are time and days you studied. A word with a card stays.
     */
    suspend fun practice(gone: List<Chunk>, points: List<String>) {
        val cards = db.flashcardsDao().all().flatMap { c -> wordKeys(c.koreanWord) }
        val left = db.documentsDao().all().flatMap(notes::chunks).flatMap(::itemKeys) + db.grammarPointsDao().all().map { "g:" + norm(it.pattern) }
        val keys = (gone.flatMap(::itemKeys) + points.map { "g:" + norm(it) }).toSet() - left.toSet() - cards.toSet()
        if (keys.isEmpty()) return
        keys.chunked(500).forEach { db.gameItemProgressDao().delete(it) }
        for (round in db.gameRoundsDao().all()) {
            val items = Json.parseToJsonElement(round.itemKeys).jsonArray.map { it.jsonPrimitive.content }
            val stay = items.filter { it !in keys }
            if (stay.size != items.size) db.gameRoundsDao().update(round.copy(itemKeys = org.json.JSONArray(stay).toString()))
        }
        db.grammarDrillAttemptsDao().all().filter { "g:" + it.pointKey in keys || "w:" + norm(it.verb) in keys }.forEach { db.grammarDrillAttemptsDao().delete(it) }
        db.listeningAttemptsDao().all().filter { it.itemKey in keys }.forEach { db.listeningAttemptsDao().delete(it) }
    }

    private fun wordKeys(korean: String) = (korean.split("/") + korean).map { "w:" + norm(it) }

    private fun itemKeys(chunk: Chunk): List<String> {
        val pairs = extractPairs(chunk)
        val points = extractGrammar(chunk)
        val sentences = pairs.flatMap { p -> p.examples.map { it.first } + p.korean } + points.flatMap { p -> (p.examples + p.translated).map { it.first } }
        return pairs.flatMap { wordKeys(it.korean) } + sentences.map { "s:" + norm(it) } + points.map { "g:" + norm(it.pattern) } + referencePoints(chunk).map { "g:" + norm(it.pattern) }
    }

    /** The days with a review, an answer or a session. */
    private suspend fun studyDays(): Set<LocalDate> =
        (db.flashcardReviewsDao().all().map { it.reviewedAt } + db.questionAttemptsDao().all().map { it.createdAt } + db.studySessionsDao().all().map { it.startedAt })
            .map { Instant.ofEpochMilli(it).atZone(clock.zone).toLocalDate() }.toSet()

    /** A day of [before] left without anything gets a session of 0 seconds: your streak and your days don't change. */
    private suspend fun keepDays(before: Set<LocalDate>) {
        for (day in before - studyDays()) {
            val noon = day.atTime(12, 0).atZone(clock.zone).toInstant().toEpochMilli()
            db.studySessionsDao().insert(StudySessionsEntity(progress.nextId("study_sessions"), noon, noon, 0, KEPT_DAY))
        }
    }
}

private fun undashed(pattern: String) = pointKey(pattern).trimStart('-', '~', '–')

/** A grammar title without its English: "~고 (and)" is the point "~고". */
internal fun pointKey(pattern: String) = norm(pattern.replace(ENGLISH_GLOSS, ""))

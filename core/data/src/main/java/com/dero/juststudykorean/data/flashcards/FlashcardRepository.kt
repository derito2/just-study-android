package com.dero.juststudykorean.data.flashcards

import androidx.room3.withWriteTransaction
import com.dero.juststudykorean.data.db.CustomDecksEntity
import com.dero.juststudykorean.data.db.DeckGroupsEntity
import com.dero.juststudykorean.data.db.DeckPlacesEntity
import com.dero.juststudykorean.data.db.DocumentsEntity
import com.dero.juststudykorean.data.db.FlashcardReviewsEntity
import com.dero.juststudykorean.data.db.FlashcardsEntity
import com.dero.juststudykorean.data.db.JustStudyDatabase
import com.dero.juststudykorean.data.notes.NotesSource
import com.dero.juststudykorean.data.prefs.CardDirection
import com.dero.juststudykorean.data.progress.ProgressRepository
import com.dero.juststudykorean.data.progress.WordProgress
import com.dero.juststudykorean.data.quiz.Topics
import com.dero.juststudykorean.data.time.AppClock
import android.util.Log
import com.dero.juststudykorean.data.db.FsrsStateEntity
import com.dero.juststudykorean.data.documents.pointKey
import com.dero.juststudykorean.data.prefs.RETENTION_DEFAULT
import com.dero.juststudykorean.korean.FsrsCard
import com.dero.juststudykorean.korean.FsrsConfig
import com.dero.juststudykorean.korean.FsrsPhase
import com.dero.juststudykorean.korean.Next
import com.dero.juststudykorean.korean.PyRandom
import com.dero.juststudykorean.korean.Rating
import com.dero.juststudykorean.korean.fsrsReplay
import com.dero.juststudykorean.korean.fsrsReview
import com.dero.juststudykorean.korean.label
import com.dero.juststudykorean.korean.englishSenses
import com.dero.juststudykorean.korean.extractGrammar
import com.dero.juststudykorean.korean.extractPairs
import com.dero.juststudykorean.korean.norm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.Json
import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

// Port of backend/app/services/flashcard_service.py (and reference_service's merged_words / earlier_*),
// checked against golden/db (FlashcardGoldenTest, and the replay of ops.json in ReplayGoldenTest).

data class LastCard(val koreanWord: String, val translation: String)

/** A deck: a document (> 0), "Other cards" (0), a coach deck (−id) or a combined deck (−(1e9 + group)). */
data class Deck(
    val id: Long,
    val custom: Boolean,
    val merged: Boolean,
    val members: List<String>,
    val name: String,
    val total: Int,
    val new: Int,
    val learning: Int,
    val due: Int,
    val availableNow: Int,
    val lastStudiedAt: ZonedDateTime?,
    val lastCard: LastCard?,
    val nextDueAt: ZonedDateTime?,
)

data class FlashcardStats(val total: Int, val new: Int, val dueNow: Int, val learning: Int, val learned: Int, val nextDueAt: ZonedDateTime?)

/** [fsrs]: the card's FSRS state now (D021-14), for the buttons' "10 min", "3 d"…. */
data class StudyCard(val card: FlashcardsEntity, val isNew: Boolean, val direction: CardDirection, val fsrs: FsrsCard = FsrsCard())

/**
 * D021-14: the app's FSRS settings at [retentionPercent]. The fuzz is seeded by the card and its last review, so
 * the button shows exactly the interval the review then gives.
 */
fun fsrsConfig(cardId: Long, state: FsrsCard, retentionPercent: Int) =
    FsrsConfig(retention = retentionPercent / 100.0, fuzz = Random(cardId * 1_000_003L + (state.lastReview ?: 0L)))

private fun ratingOf(s: String): Rating? = Rating.entries.firstOrNull { it.name.equals(s, ignoreCase = true) }

/** A card's reviews, oldest first, as FSRS replays them (a rating it doesn't know is skipped). */
private fun replayOf(reviews: List<FlashcardReviewsEntity>) =
    reviews.sortedWith(compareBy({ it.reviewedAt }, { it.id })).mapNotNull { r -> ratingOf(r.rating)?.let { it to r.reviewedAt } }

private fun FsrsStateEntity.card() = FsrsCard(FsrsPhase.of(state), step, stability, difficulty, lastReview)
private fun FsrsCard.row(cardId: Long) = FsrsStateEntity(cardId, stability!!, difficulty!!, phase.code, step, lastReview!!)

data class ReviewItem(
    val flashcardId: Long,
    val deckId: Long,
    val koreanWord: String,
    val translation: String,
    val rating: String,
    val reviewedAt: ZonedDateTime,
    val intervalHours: Long,
)

/** Everything a deck deletion removed, to put it back (Undo). */
data class DeletedDeck(
    val cards: List<FlashcardsEntity>,
    val reviews: List<FlashcardReviewsEntity>,
    val customDecks: List<CustomDecksEntity>,
    val places: List<DeckPlacesEntity>,
    val groups: List<DeckGroupsEntity>,
)

/** [skipped]: the words and points of those documents that already had a card, each once. */
data class CreateResult(val created: Int, val skipped: Int, val totalCards: Int)

class FlashcardException(message: String) : Exception(message)

/** What your notes say about a card, for its back ("From your notes"). */
data class CardDetails(
    val structure: List<String> = emptyList(),
    val examples: List<Pair<String, String>> = emptyList(),
    val explanation: List<String> = emptyList(),
    val notes: List<String> = emptyList(),
)

/** Where a card comes from: "Source: {name}, page {n}". */
data class CardSource(val filename: String, val page: Int)

private val LEARN_AHEAD = Duration.ofMinutes(20)

/** R1-13: more than 2 min without flipping or rating does not count as studying. */
val CARD_IDLE_CAP: Duration = Duration.ofMinutes(2)

/** A card's active time: from shown to flipped and from flipped to rated, each wait at most [CARD_IDLE_CAP]. */
fun activeCardMs(shownAt: Long, flippedAt: Long?, ratedAt: Long): Long {
    val cap = CARD_IDLE_CAP.toMillis()
    if (flippedAt == null) return minOf(ratedAt - shownAt, cap)
    return minOf(flippedAt - shownAt, cap) + minOf(ratedAt - flippedAt, cap)
}
private const val GROUP_BASE = 1_000_000_000L
internal const val GRAMMAR_DIFFICULTY = 2L
private const val NEW_CANDIDATES = 2000
private const val DECK_NAME_CHARS = 120
private const val MEANING_SEPARATOR = "; "

fun groupDeckId(groupId: Long) = -(GROUP_BASE + groupId)
fun isGroup(deckId: Long?) = deckId != null && deckId <= -GROUP_BASE
private fun groupOf(deckId: Long) = -deckId - GROUP_BASE

/** The deck key of a source chunk id ("3:1:0" -> 3; none -> 0). */
private fun deckKey(sourceChunkId: String?): Long = (sourceChunkId ?: "").split(":")[0].toLongOrNull() ?: 0

fun deckOf(card: FlashcardsEntity): Long = card.customDeckId?.let { -it } ?: deckKey(card.sourceChunkId)

/** s[:n] by code points (Python slicing). */
internal fun String.cut(n: Int): String = if (codePointCount(0, length) <= n) this else substring(0, offsetByCodePoints(0, n))

internal class Word(val korean: String, val firstDoc: Long, val meanings: MutableList<String> = mutableListOf(), val examples: MutableList<Pair<String, String>> = mutableListOf())

/** Each vocabulary word once, with all its meanings and examples from your ready documents, in upload order. */
internal fun mergedWords(notes: NotesSource, ready: List<DocumentsEntity>): Map<String, Word> {
    val words = LinkedHashMap<String, Word>()
    for (doc in ready) for (pair in notes.chunks(doc).flatMap(::extractPairs)) {
        val korean = pair.korean.trim()
        val english = pair.english.trim()
        if (korean.isEmpty() || english.isEmpty()) continue
        val word = words.getOrPut(norm(korean)) { Word(korean, doc.id) }
        if (norm(english) !in word.meanings.map(::norm)) word.meanings += english
        val example = (pair.exampleKo ?: "").trim() to (pair.exampleEn ?: "").trim()
        if (example.first.isNotEmpty() && example !in word.examples) word.examples += example
    }
    return words
}

/** All meanings without repeats: "Seat" and "Seat / Spot" -> "Seat / Spot". */
internal fun joinedMeaning(word: Word): String {
    var kept = mutableListOf<Pair<String, Set<String>>>()
    for (meaning in word.meanings) {
        val senses = englishSenses(meaning)
        if (kept.any { it.second.containsAll(senses) }) continue
        kept = kept.filterNot { senses.containsAll(it.second) }.toMutableList()
        kept += meaning to senses
    }
    return kept.joinToString(MEANING_SEPARATOR) { it.first }.ifEmpty { word.meanings.joinToString(MEANING_SEPARATOR) }
}

/**
 * [others]: cards of the same word or point as [keep]. Their reviews go to it, and the card you reviewed last says when it
 * is due (D0240-2). Its FSRS state is replayed from all of them at the next review.
 */
internal suspend fun JustStudyDatabase.joinCards(keep: FlashcardsEntity, others: List<FlashcardsEntity>): FlashcardsEntity {
    if (others.isEmpty()) return keep
    val ids = others.map { it.id } + keep.id
    val reviews = wordStateDao().reviewsOf(ids)
    reviews.filter { it.flashcardId != keep.id }.forEach { flashcardReviewsDao().update(it.copy(flashcardId = keep.id)) }
    fsrsStateDao().delete(ids)
    others.forEach { flashcardsDao().delete(it) }
    val last = reviews.maxWithOrNull(compareBy({ it.reviewedAt }, { it.id }))?.flashcardId
    val by = others.firstOrNull { it.id == last } ?: return keep
    return keep.copy(dueAt = by.dueAt, intervalHours = by.intervalHours, repetitions = by.repetitions).also { flashcardsDao().update(it) }
}

/** The words and the grammar points that have a card: "별" (star) is not "-별" (by). */
private class Carded(cards: List<FlashcardsEntity>) {
    private val words = HashSet<String>()
    private val points = HashSet<String>()
    private val glossless = HashSet<String>()

    init { cards.forEach { add(it.koreanWord, it.difficulty == GRAMMAR_DIFFICULTY) } }

    fun add(korean: String, grammar: Boolean) {
        if (grammar) { points += norm(korean); glossless += pointKey(korean) } else words += norm(korean)
    }

    fun word(korean: String) = norm(korean) in words

    /** The same point, also if only one of the two has an English name, as when a PDF is deleted: "-는 (topic)" is not "-는 (that)". */
    fun point(pattern: String) = norm(pattern) in points || pointKey(pattern) in points || norm(pattern) in glossless
}

@Singleton
class FlashcardRepository @Inject constructor(
    private val db: JustStudyDatabase,
    private val clock: AppClock,
    private val progress: ProgressRepository,
    private val notes: NotesSource,
    /** H-03 B: keeps word_state up to date (tests that do not look at it leave it out). */
    private val words: WordProgress? = null,
) {
    private val zone get() = clock.zone
    private fun local(millis: Long): ZonedDateTime = Instant.ofEpochMilli(millis).atZone(zone)

    private suspend fun reviewedIds(): Set<Long> = db.hotDao().reviewedCardIds().toSet()

    /** The decks behind an id: itself or, for a combined deck, the ones it combines. */
    private suspend fun members(deckId: Long?): List<Long>? = when {
        deckId == null -> null
        isGroup(deckId) -> db.deckPlacesDao().all().filter { it.groupId == groupOf(deckId) }.map { it.deckId }
        else -> listOf(deckId)
    }

    private fun inDeck(card: FlashcardsEntity, deckId: Long): Boolean = when {
        deckId < 0 -> card.customDeckId == -deckId
        deckId == 0L -> card.customDeckId == null && card.sourceChunkId == null
        else -> card.customDeckId == null && card.sourceChunkId?.startsWith("$deckId:") == true
    }

    private fun inDecks(card: FlashcardsEntity, decks: List<Long>?) = decks == null || decks.any { inDeck(card, it) }

    // ---------- reads ----------

    fun decks(): Flow<List<Deck>> =
        db.invalidationTracker.createFlow("flashcards", "flashcard_reviews", "deck_places", "deck_groups", "custom_decks", "documents").map { decksNow() }

    /** Each deck with its counters, what you reviewed last and when, arranged as you left them. */
    suspend fun decksNow(): List<Deck> = withContext(Dispatchers.IO) {
        val now = clock.now().toEpochMilli()
        val last = db.hotDao().lastReviews().associate { it.flashcardId to it.reviewedAt }
        val docs = db.documentsDao().all().associateBy { it.id }
        val customs = db.customDecksDao().all().associateBy { it.id }
        val groups = LinkedHashMap<Long, MutableList<FlashcardsEntity>>()
        for (card in db.flashcardsDao().all().sortedBy { it.id }) groups.getOrPut(deckOf(card)) { mutableListOf() } += card
        val base = groups.map { (deckId, cards) ->
            val seen = cards.filter { it.id in last }
            val waiting = seen.filter { it.dueAt > now }
            val due = seen.filter { it.dueAt <= now }
            // Like Anki: an "Again" back in under 20 minutes can be reviewed already.
            val ahead = waiting.filter { it.repetitions == 0L && it.dueAt <= now + LEARN_AHEAD.toMillis() }
            val latest = seen.maxByOrNull { last.getValue(it.id) }
            val upcoming = seen.filter { it.dueAt > now }.map { it.dueAt }
            val name = when {
                deckId < 0 -> customs[-deckId]?.name
                deckId > 0 -> docs[deckId]?.originalName ?: "Deleted document #$deckId"
                else -> "Other cards"
            } ?: "Deleted document #$deckId"
            Deck(
                deckId, deckId < 0, false, emptyList(), name, cards.size, cards.size - seen.size, waiting.size, due.size,
                cards.size - seen.size + due.size + ahead.size, latest?.let { local(last.getValue(it.id)) },
                latest?.let { LastCard(it.koreanWord, it.translation) }, upcoming.minOrNull()?.let(::local),
            )
        }.sortedWith(compareBy<Deck>({ it.lastStudiedAt == null }, { -(it.lastStudiedAt?.toEpochSecond() ?: 0) }, { it.name.lowercase() }))
        arranged(base)
    }

    /** What you changed in edit mode: names, combined decks and the order. */
    private suspend fun arranged(base: List<Deck>): List<Deck> {
        val places = db.deckPlacesDao().all().associateBy { it.deckId }
        val groups = db.deckGroupsDao().all().associateBy { it.id }
        val top = mutableListOf<Deck>()
        val inside = LinkedHashMap<Long, MutableList<Deck>>()
        for (d in base) {
            val place = places[d.id]
            val deck = if (place?.name != null && place.name.isNotEmpty() && !d.custom) d.copy(name = place.name) else d
            if (place?.groupId != null && place.groupId in groups) inside.getOrPut(place.groupId) { mutableListOf() } += deck else top += deck
        }
        for ((groupId, members) in inside) top += combined(groupDeckId(groupId), groups.getValue(groupId).name, members)
        val order = places.filterValues { it.position != null }.mapValues { it.value.position!! }
        return top.sortedWith(compareBy({ it.id !in order }, { order[it.id] ?: 0L }))
    }

    private fun combined(deckId: Long, name: String, members: List<Deck>): Deck {
        val latest = members.filter { it.lastStudiedAt != null }.maxByOrNull { it.lastStudiedAt!!.toInstant() }
        return Deck(
            deckId, false, true, members.map { it.name }, name, members.sumOf { it.total }, members.sumOf { it.new },
            members.sumOf { it.learning }, members.sumOf { it.due }, members.sumOf { it.availableNow }, latest?.lastStudiedAt,
            latest?.lastCard, members.mapNotNull { it.nextDueAt }.minByOrNull { it.toInstant() },
        )
    }

    fun stats(): Flow<FlashcardStats> = db.invalidationTracker.createFlow("flashcards", "flashcard_reviews").map { statsNow() }

    suspend fun statsNow(): FlashcardStats = withContext(Dispatchers.IO) {
        val now = clock.now().toEpochMilli()
        val reviewed = reviewedIds()
        val cards = db.flashcardsDao().all()
        val seen = cards.filter { it.id in reviewed }
        FlashcardStats(
            cards.size, cards.size - seen.size, seen.count { it.dueAt <= now }, seen.count { it.repetitions == 0L },
            seen.count { it.repetitions >= 1 }, seen.filter { it.dueAt > now }.minOfOrNull { it.dueAt }?.let(::local),
        )
    }

    /**
     * First the reviewed cards that are due (most overdue first), then new ones (in turns between documents),
     * up to [limit]; if nothing is left, Learning cards due in the next 20 minutes (like Anki).
     * [withNew] false (Study all): only the due ones.
     */
    suspend fun dueCards(limit: Int, deckId: Long? = null, rng: PyRandom? = null, withNew: Boolean = true): List<Pair<FlashcardsEntity, Boolean>> = withContext(Dispatchers.IO) {
        val now = clock.now().toEpochMilli()
        val reviewed = reviewedIds()
        val decks = members(deckId)
        val cards = db.flashcardsDao().all().filter { inDecks(it, decks) }
        val byDue = compareBy<FlashcardsEntity>({ it.dueAt }, { it.id })
        var items = mutableListOf<Pair<FlashcardsEntity, Boolean>>()
        if (reviewed.isNotEmpty()) {
            items = cards.filter { it.id in reviewed && it.dueAt <= now }.sortedWith(byDue).take(limit).map { it to false }.toMutableList()
            rng?.shuffle(items)
        }
        val room = limit - items.size
        if (withNew && room > 0) {
            val new = cards.filter { it.id !in reviewed }.sortedBy { it.id }.take(NEW_CANDIDATES).toMutableList()
            rng?.shuffle(new)
            items += mixByDocument(new).take(room).map { it to true }
        }
        if (items.isEmpty() && reviewed.isNotEmpty()) {
            items = cards.filter { it.id in reviewed && it.repetitions == 0L && it.dueAt <= now + LEARN_AHEAD.toMillis() }
                .sortedWith(byDue).take(limit).map { it to false }.toMutableList()
        }
        items
    }

    /** New cards in turns between documents (oldest first in each). */
    private fun mixByDocument(cards: List<FlashcardsEntity>): List<FlashcardsEntity> {
        val groups = LinkedHashMap<String, ArrayDeque<FlashcardsEntity>>()
        for (c in cards) groups.getOrPut((c.sourceChunkId ?: "").split(":")[0]) { ArrayDeque() } += c
        val mixed = mutableListOf<FlashcardsEntity>()
        while (groups.values.any { it.isNotEmpty() }) for (q in groups.values) q.removeFirstOrNull()?.let { mixed += it }
        return mixed
    }

    /** A round of study for a deck (null: all), shuffled. */
    suspend fun queue(deckId: Long?, direction: CardDirection, limit: Int = 20, withNew: Boolean = true): List<StudyCard> =
        dueCards(limit, deckId, PyRandom(clock.now().toEpochMilli()), withNew).let { due ->
            val states = fsrsStates(due.map { it.first.id })
            due.map { (card, isNew) -> StudyCard(card, isNew, direction, states.getValue(card.id)) }
        }

    /** Of [cardIds], the next ones that are due again before the day ends: how many and in how long ("10 min"); null: none today. */
    suspend fun backToday(cardIds: Set<Long>): Pair<Int, String>? = withContext(Dispatchers.IO) {
        val now = clock.now().toEpochMilli()
        val midnight = local(now).toLocalDate().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        db.flashcardsDao().all().filter { it.id in cardIds && it.dueAt > now && it.dueAt < midnight }.sortedBy { it.dueAt }
            .groupBy { label((it.dueAt - now + 59_999) / 60_000) }.entries.firstOrNull()?.let { it.value.size to it.key }
    }

    suspend fun history(limit: Int, deckId: Long? = null): List<ReviewItem> = withContext(Dispatchers.IO) {
        val decks = members(deckId)
        val cards = db.flashcardsDao().all().associateBy { it.id }
        // Without a deck the database cuts the list; with one, the deck filter has to come before the cut.
        db.hotDao().latestReviews(if (decks == null) limit else -1).filter { r -> inDecks(cards.getValue(r.flashcardId), decks) }.take(limit)
            .map { r ->
                val c = cards.getValue(r.flashcardId)
                ReviewItem(c.id, deckOf(c), c.koreanWord, c.translation, r.rating, local(r.reviewedAt), r.newInterval)
            }
    }

    /** Your processed documents (the Documents selector). */
    suspend fun readyDocuments(): List<DocumentsEntity> = withContext(Dispatchers.IO) { db.documentsDao().all().filter { it.status == "ready" }.sortedBy { it.id } }

    /** The document and page of each card, as the web's to_out (no source for coach cards or bad ids). */
    suspend fun sources(cards: List<FlashcardsEntity>): Map<Long, CardSource> = withContext(Dispatchers.IO) {
        val names = db.documentsDao().all().associate { it.id to it.originalName }
        cards.mapNotNull { c ->
            val parts = c.sourceChunkId?.split(":") ?: return@mapNotNull null
            if (parts.size != 3) return@mapNotNull null
            val doc = parts[0].toLongOrNull() ?: return@mapNotNull null
            val page = parts[1].toIntOrNull() ?: return@mapNotNull null
            names[doc]?.let { c.id to CardSource(it, page) }
        }.toMap()
    }

    /**
     * Port of the web's card_details: words gather the examples and notes of every document; grammar cards take the
     * Grammar screen's point (grammar_points). Read from your documents when a deck opens.
     */
    suspend fun details(cards: List<FlashcardsEntity>): Map<Long, CardDetails> = withContext(Dispatchers.IO) {
        if (cards.isEmpty()) return@withContext emptyMap()
        fun strings(json: String?) = json?.let { Json.parseToJsonElement(it) as? JsonArray }?.map { it.jsonPrimitive.content }.orEmpty()
        val grammar = LinkedHashMap<String, CardDetails>()
        for (gp in db.grammarPointsDao().all().sortedWith(compareBy({ it.documentId }, { it.id }))) {
            grammar.getOrPut(norm(gp.pattern)) {
                val examples = (Json.parseToJsonElement(gp.examples) as? JsonArray)?.map { e -> e.jsonArray.let { it[0].jsonPrimitive.content to it[1].jsonPrimitive.content } }.orEmpty()
                CardDetails(strings(gp.structure), examples, strings(gp.explanation), strings(gp.notes))
            }
        }
        class Acc(val examples: MutableList<Pair<String, String>> = mutableListOf(), val notes: MutableList<String> = mutableListOf())
        val words = HashMap<String, Acc>()
        for (doc in db.documentsDao().all().filter { it.status == "ready" }.sortedBy { it.id }) {
            for (chunk in notes.chunks(doc)) for (pair in extractPairs(chunk)) {
                val entry = words.getOrPut(norm(pair.korean)) { Acc() }
                pair.examples.forEach { if (it !in entry.examples) entry.examples += it }
                pair.notes.forEach { if (it !in entry.notes) entry.notes += it }
            }
        }
        cards.mapNotNull { card ->
            val key = norm(card.koreanWord)
            val d = when {
                card.difficulty == GRAMMAR_DIFFICULTY && key in grammar -> grammar.getValue(key)
                key in words -> words.getValue(key).let { CardDetails(examples = it.examples, notes = it.notes) }
                else -> grammar[key]
            }
            d?.let { card.id to it }
        }.toMap()
    }

    // ---------- writes ----------

    /** Applies the button (FSRS-6 at [retention] %, D021-14), saves the review and counts it in a flashcards session. */
    /** [activeMs]: the card's active time (activeCardMs), for the session's time (R1-13); null: [elapsedMs]. */
    suspend fun review(cardId: Long, rating: Rating, elapsedMs: Long, retention: Int = RETENTION_DEFAULT, activeMs: Long? = null): Next = withContext(Dispatchers.IO) {
        db.withWriteTransaction { reviewNow(cardId, rating, elapsedMs, retention, activeMs) }
            .also { db.hotDao().flashcard(cardId)?.let { words?.refresh(listOf(norm(it.koreanWord))) } }
    }

    /**
     * flashcards.interval_hours / repetitions / due_at are still written, so a 0.21 backup opens in 0.20.2; ease stays.
     * repetitions goes back to 0 while the card is on a 10 min step (as SM-2's Again did): Learning and the 20 min
     * look-ahead keep working.
     */
    private suspend fun reviewNow(cardId: Long, rating: Rating, elapsedMs: Long, retention: Int, activeMs: Long?): Next {
        val now = clock.now().toEpochMilli()
        val card = db.hotDao().flashcard(cardId) ?: throw FlashcardException("Flashcard not found.")
        val state = statesOf(listOf(card.id)).getValue(card.id)
        val next = fsrsReview(state, rating, now, fsrsConfig(card.id, state, retention))
        val hours = next.intervalMinutes / 60
        val repetitions = if (next.card.phase == FsrsPhase.Review) card.repetitions + 1 else 0L
        db.flashcardReviewsDao().insert(FlashcardReviewsEntity(progress.nextId("flashcard_reviews"), card.id, rating.name.lowercase(), now, card.intervalHours, hours))
        db.flashcardsDao().update(card.copy(intervalHours = hours, repetitions = repetitions, dueAt = now + next.intervalMinutes * 60_000))
        db.fsrsStateDao().upsert(listOf(next.card.row(card.id)))
        progress.attachSession(now, elapsedMs, card.topicId, mode = "flashcards", activeMs = activeMs)
        return Next(card.ease, hours.toInt(), repetitions.toInt(), next.intervalMinutes)
    }

    /** Each card's FSRS state (never reviewed: a new card). */
    suspend fun fsrsStates(cardIds: List<Long>): Map<Long, FsrsCard> = withContext(Dispatchers.IO) { statesOf(cardIds) }

    /** A row missing or behind the card's last review (decks merged or restored, an import) is replayed from its history. */
    private suspend fun statesOf(cardIds: List<Long>): Map<Long, FsrsCard> {
        if (cardIds.isEmpty()) return emptyMap()
        val last = cardIds.chunked(500).flatMap { db.fsrsStateDao().lastReviews(it) }.associate { it.flashcardId to it.reviewedAt }
        val rows = cardIds.chunked(500).flatMap { db.fsrsStateDao().of(it) }.associateBy { it.cardId }
        val stale = cardIds.filter { id -> last[id] != null && rows[id]?.lastReview != last[id] }
        val replayed = stale.chunked(500).flatMap { db.wordStateDao().reviewsOf(it) }.groupBy { it.flashcardId }.mapValues { fsrsReplay(replayOf(it.value)) }
        return cardIds.associateWith { id -> replayed[id] ?: rows[id]?.takeIf { last[id] != null }?.card() ?: FsrsCard() }
    }

    /**
     * D021-14: fsrs_state written again from every card's whole history, in order (first open on 0.21, after Import
     * backup). due_at is not touched, so there is no flood of reviews: the next review already comes from FSRS.
     */
    suspend fun rebuildFsrs(): Int = withContext(Dispatchers.IO) {
        val start = System.nanoTime()
        val count = db.withWriteTransaction {
            val ids = db.flashcardsDao().all().map { it.id }.toSet()
            val rows = db.flashcardReviewsDao().all().filter { it.flashcardId in ids }.groupBy { it.flashcardId }
                .mapNotNull { (id, reviews) -> fsrsReplay(replayOf(reviews)).takeIf { it.stability != null }?.row(id) }
            db.fsrsStateDao().deleteAll()
            db.fsrsStateDao().upsert(rows)
            rows.size
        }
        Log.i("JustStudy", "fsrs_rebuilt cards=$count ms=${(System.nanoTime() - start) / 1_000_000}") // counts only
        count
    }

    private suspend fun checkName(name: String): String {
        val clean = name.split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ")
        if (clean.isEmpty() || clean.codePointCount(0, clean.length) > DECK_NAME_CHARS) throw FlashcardException("Give the deck a name (1–120 characters).")
        return clean
    }

    private suspend fun checkDecks(deckIds: List<Long>) {
        val shown = decksNow().map { it.id }.toSet()
        deckIds.firstOrNull { it !in shown }?.let { throw FlashcardException("That deck doesn't exist: $it.") }
    }

    private suspend fun place(deckId: Long): DeckPlacesEntity =
        db.deckPlacesDao().all().firstOrNull { it.deckId == deckId } ?: DeckPlacesEntity(deckId, null, null, null).also { db.deckPlacesDao().insert(it) }

    /** Another name for a deck (the document keeps its name). */
    suspend fun rename(deckId: Long, name: String) {
        val clean = checkName(name)
        checkDecks(listOf(deckId))
        db.withWriteTransaction {
            when {
                isGroup(deckId) -> db.deckGroupsDao().all().first { it.id == groupOf(deckId) }.let { db.deckGroupsDao().update(it.copy(name = clean)) }
                deckId < 0 -> db.customDecksDao().all().first { it.id == -deckId }.let { db.customDecksDao().update(it.copy(name = clean)) }
                else -> db.deckPlacesDao().update(place(deckId).copy(name = clean))
            }
        }
    }

    /** The order you want to see your decks in (dragging them). */
    suspend fun reorder(deckIds: List<Long>) {
        checkDecks(deckIds)
        db.withWriteTransaction {
            deckIds.distinct().forEachIndexed { position, id -> db.deckPlacesDao().update(place(id).copy(position = position.toLong())) }
        }
    }

    /** Combines decks into one with a new name; the first is the one the other was dropped on. */
    suspend fun merge(deckIds: List<Long>, name: String): Long {
        val clean = checkName(name)
        val ids = deckIds.distinct()
        if (ids.size < 2) throw FlashcardException("Choose at least two decks to combine.")
        checkDecks(ids)
        return db.withWriteTransaction {
            val places = db.deckPlacesDao()
            val position = places.all().firstOrNull { it.deckId == ids[0] }?.position
            var target = ids.firstOrNull { isGroup(it) }
            if (target == null) {
                val group = DeckGroupsEntity(progress.nextId("deck_groups"), clean, clock.now().toEpochMilli())
                db.deckGroupsDao().insert(group)
                target = groupDeckId(group.id)
            }
            val groupId = groupOf(target)
            db.deckGroupsDao().all().first { it.id == groupId }.let { db.deckGroupsDao().update(it.copy(name = clean)) }
            for (id in ids) {
                if (id == target) continue
                if (isGroup(id)) { // a combined deck inside another: their decks come together
                    places.all().filter { it.groupId == groupOf(id) }.forEach { places.update(it.copy(groupId = groupId)) }
                    places.all().filter { it.deckId == id }.forEach { places.delete(it) }
                    db.deckGroupsDao().all().filter { it.id == groupOf(id) }.forEach { db.deckGroupsDao().delete(it) }
                } else {
                    places.update(place(id).copy(groupId = groupId, position = null))
                }
            }
            places.update(place(target).copy(position = position))
            target
        }
    }

    /** Deletes a deck's cards and their history (not the document nor the quiz). Undo with [undoDelete]. */
    suspend fun delete(deckId: Long): DeletedDeck = db.withWriteTransaction {
        val decks = members(deckId)!!
        val cards = db.flashcardsDao().all().filter { inDecks(it, decks) }
        if (cards.isEmpty()) throw FlashcardException("That deck has no cards.")
        val ids = cards.map { it.id }.toSet()
        val reviews = db.flashcardReviewsDao().all().filter { it.flashcardId in ids }
        val customs = db.customDecksDao().all().filter { -it.id in decks }
        val places = if (isGroup(deckId)) db.deckPlacesDao().all().filter { it.deckId == deckId } else emptyList()
        val groups = if (isGroup(deckId)) db.deckGroupsDao().all().filter { it.id == groupOf(deckId) } else emptyList()
        reviews.forEach { db.flashcardReviewsDao().delete(it) }
        cards.forEach { db.flashcardsDao().delete(it) }
        customs.forEach { db.customDecksDao().delete(it) }
        places.forEach { db.deckPlacesDao().delete(it) }
        groups.forEach { db.deckGroupsDao().delete(it) }
        DeletedDeck(cards, reviews, customs, places, groups)
    }.also { this.words?.rebuildWordState() } // cards came or went: word_state is written again from the sources

    suspend fun undoDelete(deleted: DeletedDeck) = db.withWriteTransaction {
        deleted.groups.forEach { db.deckGroupsDao().insert(it) }
        deleted.places.forEach { db.deckPlacesDao().insert(it) }
        deleted.customDecks.forEach { db.customDecksDao().insert(it) }
        deleted.cards.forEach { db.flashcardsDao().insert(it) }
        deleted.reviews.forEach { db.flashcardReviewsDao().insert(it) }
    }.also { this.words?.rebuildWordState() } // cards came or went: word_state is written again from the sources

    /**
     * Creates the cards still missing for some documents (empty: all), the oldest document first. A word or a point is
     * skipped only if it has a card in the deck of a document you have, whichever it is (D0241-1); each word keeps one card
     * with all its meanings.
     */
    suspend fun createCards(documentIds: List<Long>): CreateResult = db.withWriteTransaction {
        val now = clock.now().toEpochMilli()
        val ready = db.documentsDao().all().filter { it.status == "ready" }.sortedBy { it.id }
        val docs = if (documentIds.isEmpty()) ready else documentIds.distinct().map { id -> ready.firstOrNull { it.id == id } ?: throw FlashcardException("Document not found.") }.sortedBy { it.id }
        val there = db.documentsDao().all().map { it.id }.toSet()
        val decks = db.flashcardsDao().all().filter { it.customDeckId == null && deckKey(it.sourceChunkId) in there }
        val had = Carded(decks)
        val have = Carded(decks)
        val topics = Topics(db, progress)
        var created = 0
        val skipped = mutableSetOf<Pair<Boolean, String>>()
        var nextId = progress.nextId("flashcards")
        for (chunk in docs.flatMap(notes::chunks)) {
            suspend fun add(front: String, back: String, romanization: String?, exampleKo: String?, exampleEn: String?, difficulty: Long) = FlashcardsEntity(
                id = nextId++, vocabularyId = null, front = front, back = back, koreanWord = front.cut(120), translation = back,
                romanization = romanization?.takeIf { it.isNotEmpty() }?.cut(120), exampleSentence = exampleKo,
                topicId = topics.idFor(chunk), difficulty = difficulty, ease = 2.5, intervalHours = 0, repetitions = 0, dueAt = now,
                sourceChunkId = chunk.chromaId, exampleTranslation = exampleEn, createdAt = now, customDeckId = null,
            )
            for (pair in extractPairs(chunk)) {
                if (have.word(pair.korean)) { if (had.word(pair.korean)) skipped += false to norm(pair.korean); continue }
                have.add(pair.korean, grammar = false)
                db.flashcardsDao().insert(add(pair.korean, pair.english, pair.romanization, pair.exampleKo, pair.exampleEn, 1))
                created++
            }
            for (point in extractGrammar(chunk)) {
                if (have.point(point.pattern)) { if (had.point(point.pattern)) skipped += true to pointKey(point.pattern); continue }
                have.add(point.pattern, grammar = true)
                val (ko, en) = point.examples.firstOrNull() ?: (null to null)
                db.flashcardsDao().insert(add(point.pattern, point.meaning, null, ko, en, GRAMMAR_DIFFICULTY))
                created++
            }
        }
        mergeRepeatedCards(ready)
        CreateResult(created, skipped.size, db.flashcardsDao().count())
    }.also { this.words?.rebuildWordState() } // cards came or went: word_state is written again from the sources

    /**
     * A new deck from the coach with those words of your notes (flashcard_service.create_custom_deck): COPIES of the
     * cards, so no deck of yours nor its progress changes. Returns its deck id (negative, as custom decks are shown).
     */
    suspend fun createCustomDeck(name: String, words: List<String>): Long = db.withWriteTransaction {
        val deck = CustomDecksEntity(progress.nextId("custom_decks"), freeName(name.trim().cut(110)), clock.now().toEpochMilli())
        db.customDecksDao().insert(deck)
        if (copyInto(deck.id, words) == 0) throw FlashcardException("None of those words are in your notes.") // rolls the deck back
        -deck.id
    }.also { this.words?.rebuildWordState() } // cards came or went: word_state is written again from the sources

    /** F8 (Reader's Add to deck): copies of [words] into custom deck [deckId] (negative), the ones it doesn't have yet. */
    suspend fun addWords(deckId: Long, words: List<String>): Int = db.withWriteTransaction {
        if (db.customDecksDao().all().none { it.id == -deckId }) throw FlashcardException("Deck not found.")
        val have = db.flashcardsDao().all().filter { it.customDeckId == -deckId }.map { norm(it.koreanWord) }.toSet()
        val missing = words.filter { norm(it) !in have }
        if (missing.isEmpty()) 0
        else copyInto(-deckId, missing).also { if (it == 0) throw FlashcardException("None of those words are in your notes.") }
    }.also { if (it > 0) this.words?.rebuildWordState() }

    /**
     * D12-7 (Music Study): a card for a word you confirmed, with the meaning you left, in your deck [deckName] (made the
     * first time). Not from your notes, so no topic nor chunk; the backup's columns stay as they are. Null if that word
     * already has a card (never a duplicate). Returns the card's id.
     */
    suspend fun addOwnWord(deckName: String, korean: String, meaning: String): Long? = db.withWriteTransaction {
        val now = clock.now().toEpochMilli()
        if (db.flashcardsDao().all().any { norm(it.koreanWord) == norm(korean) }) null else {
            val deck = db.customDecksDao().all().firstOrNull { it.name == deckName }
                ?: CustomDecksEntity(progress.nextId("custom_decks"), deckName, now).also { db.customDecksDao().insert(it) }
            val card = FlashcardsEntity(
                id = progress.nextId("flashcards"), vocabularyId = null, front = korean, back = meaning, koreanWord = korean.cut(120),
                translation = meaning, romanization = null, exampleSentence = null, topicId = null, difficulty = 1, ease = 2.5,
                intervalHours = 0, repetitions = 0, dueAt = now, sourceChunkId = null, exampleTranslation = null, createdAt = now, customDeckId = deck.id,
            )
            db.flashcardsDao().insert(card)
            card.id
        }
    }.also { if (it != null) this.words?.rebuildWordState() }

    /** One card and its reviews out (Undo with [restoreCard]). */
    suspend fun removeCard(id: Long): Pair<FlashcardsEntity, List<FlashcardReviewsEntity>>? = db.withWriteTransaction {
        db.flashcardsDao().all().firstOrNull { it.id == id }?.let { card ->
            val reviews = db.flashcardReviewsDao().all().filter { it.flashcardId == id }
            reviews.forEach { db.flashcardReviewsDao().delete(it) }
            db.flashcardsDao().delete(card)
            card to reviews
        }
    }.also { if (it != null) this.words?.rebuildWordState() }

    suspend fun restoreCard(card: FlashcardsEntity, reviews: List<FlashcardReviewsEntity>) = db.withWriteTransaction {
        db.flashcardsDao().insert(card)
        reviews.forEach { db.flashcardReviewsDao().insert(it) }
    }.also { this.words?.rebuildWordState() }

    /** COPIES of the cards of [words] (from your notes, else from a card of yours) into custom deck [deckId]; how many. */
    private suspend fun copyInto(deckId: Long, words: List<String>): Int {
        val now = clock.now().toEpochMilli()
        val wanted = words.map(::norm).filter { it.isNotEmpty() }.distinct()
        val ready = db.documentsDao().all().filter { it.status == "ready" }.sortedBy { it.id }
        val fromNotes = LinkedHashMap<String, Pair<com.dero.juststudykorean.korean.Chunk, com.dero.juststudykorean.korean.VocabPair>>()
        for (chunk in ready.flatMap(notes::chunks)) for (pair in extractPairs(chunk)) {
            val key = norm(pair.korean)
            if (key in wanted && key !in fromNotes) fromNotes[key] = chunk to pair
        }
        // What is not in your notes but is a card of yours (from a deleted document, say).
        val fromCards = LinkedHashMap<String, FlashcardsEntity>()
        for (card in db.flashcardsDao().all().filter { it.customDeckId == null }) {
            val key = norm(card.koreanWord)
            if (key in wanted && key !in fromNotes && key !in fromCards) fromCards[key] = card
        }
        val topics = Topics(db, progress)
        var nextId = progress.nextId("flashcards")
        var added = 0
        for (key in wanted) {
            val card = fromNotes[key]?.let { (chunk, item) ->
                FlashcardsEntity(
                    id = nextId, vocabularyId = null, front = item.korean, back = item.english, koreanWord = item.korean.cut(120),
                    translation = item.english, romanization = item.romanization?.takeIf { it.isNotEmpty() }?.cut(120),
                    exampleSentence = item.exampleKo, topicId = topics.idFor(chunk), difficulty = 1, ease = 2.5, intervalHours = 0, repetitions = 0,
                    dueAt = now, sourceChunkId = chunk.chromaId, exampleTranslation = item.exampleEn, createdAt = now, customDeckId = deckId,
                )
            } ?: fromCards[key]?.copy( // without its progress
                id = nextId, vocabularyId = null, difficulty = 1, ease = 2.5, intervalHours = 0, repetitions = 0, dueAt = now, createdAt = now, customDeckId = deckId,
            ) ?: continue
            db.flashcardsDao().insert(card)
            nextId++
            added++
        }
        return added
    }

    /** R1-28 (design/flashcards.md): "Your mistakes", then "Your mistakes · 13 Nov", then "… (2)", "… (3)". */
    private suspend fun freeName(name: String): String {
        val taken = db.customDecksDao().all().map { it.name }.toSet()
        if (name !in taken) return name
        val dated = "$name · " + clock.now().atZone(zone).format(java.time.format.DateTimeFormatter.ofPattern("d MMM", java.util.Locale.US))
        if (dated !in taken) return dated
        return generateSequence(2) { it + 1 }.map { "$dated ($it)" }.first { it !in taken }
    }

    internal fun mergedWords(ready: List<DocumentsEntity>) = mergedWords(notes, ready)

    /** A word in several documents ends in ONE card with all its meanings; the others' reviews move to it. */
    private suspend fun mergeRepeatedCards(ready: List<DocumentsEntity>) {
        val merged = mergedWords(ready)
        val groups = LinkedHashMap<String, MutableList<FlashcardsEntity>>()
        for (card in db.flashcardsDao().all().filter { it.customDeckId == null && it.difficulty != GRAMMAR_DIFFICULTY }.sortedBy { it.id }) {
            val key = norm(card.koreanWord)
            if (key in merged) groups.getOrPut(key) { mutableListOf() } += card
        }
        for ((key, cards) in groups) {
            val word = merged.getValue(key)
            val sorted = cards.sortedWith(compareBy({ deckKey(it.sourceChunkId) != word.firstDoc }, { it.id }))
            var keep = sorted[0]
            val meaning = joinedMeaning(word)
            if (keep.translation != meaning || keep.back != meaning) keep = keep.copy(translation = meaning, back = meaning)
            if (keep.exampleSentence.isNullOrEmpty() && word.examples.isNotEmpty()) {
                keep = keep.copy(exampleSentence = word.examples[0].first, exampleTranslation = word.examples[0].second.ifEmpty { null })
            }
            if (keep != sorted[0]) db.flashcardsDao().update(keep)
            db.joinCards(keep, sorted.drop(1))
        }
    }
}

package com.dero.juststudykorean.ui.flashcards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dero.juststudykorean.data.ai.QuizAi
import com.dero.juststudykorean.data.flashcards.CardDetails
import com.dero.juststudykorean.data.flashcards.FlashcardException
import com.dero.juststudykorean.korean.Verdict
import com.dero.juststudykorean.korean.compareAnswer
import com.dero.juststudykorean.ui.components.runCatchingCancellable
import com.dero.juststudykorean.data.flashcards.CardSource
import com.dero.juststudykorean.data.flashcards.FlashcardRepository
import com.dero.juststudykorean.data.flashcards.activeCardMs
import com.dero.juststudykorean.data.flashcards.StudyCard
import com.dero.juststudykorean.data.prefs.CardDirection
import com.dero.juststudykorean.data.prefs.UserPrefs
import com.dero.juststudykorean.data.audio.KoreanVoice
import com.dero.juststudykorean.data.audio.KoreanVoices
import com.dero.juststudykorean.data.audio.VoiceState
import com.dero.juststudykorean.data.games.GameContentProvider
import com.dero.juststudykorean.korean.flashcards.CardMode
import com.dero.juststudykorean.korean.flashcards.Cloze
import com.dero.juststudykorean.korean.flashcards.clozeFor
import com.dero.juststudykorean.korean.flashcards.modeFor
import com.dero.juststudykorean.korean.norm
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.map
import com.dero.juststudykorean.korean.Rating
import com.dero.juststudykorean.data.flashcards.fsrsConfig
import com.dero.juststudykorean.data.prefs.RETENTION_DEFAULT
import com.dero.juststudykorean.korean.fsrsReview
import com.dero.juststudykorean.korean.isWordCard
import com.dero.juststudykorean.korean.label
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlinx.coroutines.CancellationException

data class StudyUi(
    val loading: Boolean = true,
    val queue: List<StudyCard> = emptyList(),
    val flipped: Boolean = false,
    val typed: String = "",
    val details: Map<Long, CardDetails> = emptyMap(),
    val sources: Map<Long, CardSource> = emptyMap(),
    val reviewed: Int = 0,
    /** Ratings finished, saved or not: the card on screen comes back into place after each one. */
    val ratings: Int = 0,
    val error: String? = null,
    /** The card whose typed meaning the model accepted (use 3), shown with AiMark; nothing is saved. */
    val aiAccepted: Long? = null,
    /** F2: a gap in one of your examples, per card id; null until the bank of your notes is read. */
    val clozes: Map<Long, Cloze>? = null,
    /** 🔊 was tapped with the media volume at 0 (design/beta.md 2.4). */
    val volumeHint: Boolean = false,
    /** D0230-3: cards done out of done + left, 0 to 1. It never goes back, though an Again card joins the queue. */
    val progress: Float = 0f,
    /** D0230-5: the first rating saved for each card in this session; with an empty queue, the session is done. */
    val firstRatings: Map<Long, Rating> = emptyMap(),
    /** Session done: how many of its cards are due again today, and in how long. */
    val back: Pair<Int, String>? = null,
) {
    val card: StudyCard? get() = queue.firstOrNull()
    val done: Boolean get() = !loading && queue.isEmpty() && error == null && firstRatings.isNotEmpty()
}

private fun StudyUi.advanced() = copy(progress = maxOf(progress, reviewed.toFloat() / (reviewed + queue.size).coerceAtLeast(1)))

/** The side a card shows: with Both, it alternates by card (the web's sideFor). */
fun sideFor(direction: CardDirection, card: StudyCard): CardDirection = when (direction) {
    CardDirection.Both -> if ((card.card.id + card.card.repetitions) % 2 == 0L) CardDirection.KoToEn else CardDirection.EnToKo
    else -> direction
}

/**
 * design/botones.md 4: the one language of this card's buttons, by chance. It is drawn from the card and the review it is
 * on, so it is the same on both sides, after a turn of the phone or a restart, and drawn again after each rating.
 */
fun koreanFor(card: StudyCard): Boolean = kotlin.random.Random(card.card.id * 1_000_003 + card.card.repetitions * 31 + (card.fsrs.lastReview ?: 0)).nextBoolean()

/** Type the answer only works on word cards. */
fun typingFor(on: Boolean, card: StudyCard?, details: Map<Long, CardDetails>) =
    on && card != null && isWordCard(card.card.front, details[card.card.id]?.structure?.isNotEmpty() == true)

/** F2: how this card is shown now (Fill the Gap and Listen Only need a word card; Listen also the voice). */
fun cardMode(card: StudyCard, ui: StudyUi, gap: Boolean, listen: Boolean, voiceReady: Boolean): CardMode {
    val word = typingFor(true, card, ui.details)
    return modeFor(card.card.id + card.card.repetitions, gap, listen, hasCloze = word && ui.clozes?.containsKey(card.card.id) == true, voice = word && voiceReady)
}

/** When the card would come back with each button ("10 min", "3 d"…): FSRS-6 at [retention] % now (D021-14). */
fun preview(card: StudyCard, retention: Int, now: Long = System.currentTimeMillis()): Map<Rating, String> =
    Rating.entries.associateWith { label(fsrsReview(card.fsrs, it, now, fsrsConfig(card.card.id, card.fsrs, retention)).intervalMinutes) }

/** A review session (design/flashcards.md C). Each rating is saved at once; a second tap on the same card is ignored. */
@HiltViewModel
class StudyViewModel @Inject constructor(
    private val repo: FlashcardRepository,
    private val prefs: UserPrefs,
    voices: KoreanVoices,
    private val content: GameContentProvider,
    private val ai: QuizAi? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(StudyUi())
    val state = _state.asStateFlow()
    /** F2: the phone's Korean voice. A call or another app taking the audio only stops it: the session doesn't pause. */
    private val voice: KoreanVoice = voices.create().also { v -> v.onInterrupted = { v.stop() } }
    val voiceReady: StateFlow<Boolean> = voice.state.map { it == VoiceState.Ready }.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val voiceMissing: StateFlow<Boolean> = voice.state.map { it == VoiceState.Missing }.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val gapCards: StateFlow<Boolean> = prefs.gapCards.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val optionsPinned: StateFlow<Boolean> = prefs.studyOptionsPinned.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val listenCards: StateFlow<Boolean> = prefs.listenCards.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    private var speaking: Job? = null
    val direction: StateFlow<CardDirection> = prefs.cardDirection.stateIn(viewModelScope, SharingStarted.Eagerly, CardDirection.KoToEn)
    val typeAnswer: StateFlow<Boolean> = prefs.typeAnswer.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val retention: StateFlow<Int> = prefs.retention.stateIn(viewModelScope, SharingStarted.Eagerly, RETENTION_DEFAULT)

    private var deckId: Long? = null
    private var onlyDue = false
    private var opened = false
    private var rating = false
    private var shownAt = 0L
    private var flippedAt: Long? = null // R1-13: flipping is activity too

    /** Loads the deck's cards that are due (all of them, like the web); [onlyDue]: without new ones. Once per screen. */
    fun open(deck: Long?, onlyDue: Boolean = false) {
        if (opened) return
        opened = true
        deckId = deck
        this.onlyDue = onlyDue
        viewModelScope.launch { load() }
    }

    private suspend fun load(rated: Int = 0) {
        try {
            val cards = repo.queue(deckId, prefs.cardDirection.first(), limit = 2000, withNew = !onlyDue)
            val entities = cards.map { it.card }
            val seen = _state.value.firstRatings.keys
            val back = if (cards.isEmpty() && seen.isNotEmpty()) repo.backToday(seen) else null
            _state.value = _state.value.copy(
                loading = false, queue = cards, flipped = false, typed = "", error = null, aiAccepted = null,
                details = repo.details(entities), sources = repo.sources(entities),
                reviewed = _state.value.reviewed + rated, ratings = _state.value.ratings + rated, // with the queue, so the rated card never shows again
                back = back,
            ).advanced()
            shownAt = System.nanoTime()
            flippedAt = null
            findGaps(cards)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.value = _state.value.copy(loading = false, queue = emptyList(), error = "Couldn't load the cards.", reviewed = _state.value.reviewed + rated, ratings = _state.value.ratings + rated)
        }
    }

    /**
     * Shows the back. [meaning]: (front, back) when you typed the meaning; if compareAnswer says it is wrong, the meaning
     * judge (use 3) may accept it. Only the screen changes: the rating stays yours.
     */
    fun flip(meaning: Pair<String, String>? = null) {
        val card = _state.value.card ?: return
        if (!_state.value.flipped) flippedAt = System.nanoTime()
        _state.value = _state.value.copy(flipped = true)
        val typed = _state.value.typed
        if (meaning == null || ai?.ready() != true || compareAnswer(typed, meaning.second, korean = false).verdict !in setOf(Verdict.Wrong, Verdict.Almost)) return
        viewModelScope.launch {
            val same = runCatchingCancellable { ai.sameMeaning("What does '${meaning.first}' mean?", meaning.second, typed) }.getOrDefault(false)
            if (same && _state.value.card?.card?.id == card.card.id) _state.value = _state.value.copy(aiAccepted = card.card.id)
        }
    }

    fun type(text: String) { _state.value = _state.value.copy(typed = text) }

    /** The gaps of these cards, from all the examples of each word in your notes (the bank Games uses, key "w:" + norm). */
    private suspend fun findGaps(cards: List<StudyCard>) {
        val words = runCatchingCancellable { content.bank().words.associateBy { it.key } }.getOrDefault(emptyMap())
        val gaps = cards.mapNotNull { c ->
            words["w:" + norm(c.card.koreanWord)]?.let { w -> clozeFor(c.card.koreanWord, w.examples, seed = c.card.id) }?.let { c.card.id to it }
        }.toMap()
        _state.value = _state.value.copy(clozes = _state.value.clozes.orEmpty() + gaps)
    }

    /** The mode of [card] with the switches and the voice as they are now. */
    fun modeOf(card: StudyCard) = cardMode(card, _state.value, gapCards.value, listenCards.value, voiceReady.value)

    /** 🔊: says [text] once; at volume 0 nothing sounds and the hint shows. */
    fun speak(text: String) {
        if (voice.muted) { _state.value = _state.value.copy(volumeHint = true); return }
        _state.value = _state.value.copy(volumeHint = false)
        speaking?.cancel()
        voice.stop()
        speaking = viewModelScope.launch { runCatchingCancellable { voice.speak(text) } }
    }

    fun setGapCards(on: Boolean) = viewModelScope.launch { prefs.setGapCards(on) }

    fun setOptionsPinned(on: Boolean) = viewModelScope.launch { prefs.setStudyOptionsPinned(on) }

    fun setListenCards(on: Boolean) = viewModelScope.launch { prefs.setListenCards(on) }

    override fun onCleared() = voice.release()

    fun setDirection(d: CardDirection) = viewModelScope.launch { prefs.setCardDirection(d) }

    fun setTypeAnswer(on: Boolean) = viewModelScope.launch { prefs.setTypeAnswer(on) }

    /** Saves the rating and shows the next card; when the queue ends, reloads (Again cards may be due again). */
    fun rate(value: Rating) {
        val s = _state.value
        val card = s.card ?: return
        if (!s.flipped || rating) return
        rating = true
        speaking?.cancel()
        voice.stop()
        viewModelScope.launch {
            try {
                val now = System.nanoTime()
                val active = activeCardMs(shownAt / 1_000_000, flippedAt?.let { it / 1_000_000 }, now / 1_000_000)
                withContext(NonCancellable) { repo.review(card.card.id, value, (now - shownAt) / 1_000_000, retention.value, activeMs = active) } // leaving now must not lose it (C7)
                val first = _state.value.firstRatings.let { if (card.card.id in it) it else it + (card.card.id to value) }
                _state.value = _state.value.copy(firstRatings = first)
                val rest = s.queue.drop(1)
                if (rest.isNotEmpty()) {
                    _state.value = _state.value.copy(queue = rest, flipped = false, typed = "", reviewed = s.reviewed + 1, ratings = s.ratings + 1, error = null, aiAccepted = null, volumeHint = false).advanced()
                    shownAt = System.nanoTime()
                    flippedAt = null
                } else {
                    load(rated = 1)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: FlashcardException) {
                load() // you deleted its PDF with this review open: on with the cards that are left
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = "Couldn't save the review.", ratings = _state.value.ratings + 1)
            } finally {
                rating = false
            }
        }
    }
}

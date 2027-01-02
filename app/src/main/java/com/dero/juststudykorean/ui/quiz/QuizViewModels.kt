package com.dero.juststudykorean.ui.quiz

import com.dero.juststudykorean.data.quiz.QuestionGoneException
import com.dero.juststudykorean.ui.components.speech.SpeakingMachine
import com.dero.juststudykorean.ui.components.speech.SpeakPhase
import com.dero.juststudykorean.ui.components.speech.SpeakingUi
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dero.juststudykorean.data.db.DocumentsEntity
import com.dero.juststudykorean.data.db.QuestionsEntity
import com.dero.juststudykorean.data.prefs.QuizForm
import com.dero.juststudykorean.data.prefs.UserPrefs
import com.dero.juststudykorean.data.quiz.Grade
import com.dero.juststudykorean.data.quiz.QuizRepository
import com.dero.juststudykorean.data.quiz.QuizRequest
import com.dero.juststudykorean.data.quiz.QuizRun
import com.dero.juststudykorean.data.quiz.ResultRow
import com.dero.juststudykorean.data.time.AppClock
import com.dero.juststudykorean.ui.components.HistoryLine
import com.dero.juststudykorean.ui.components.MistakeLine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.dero.juststudykorean.ai.NanoState
import com.dero.juststudykorean.data.ai.QuizAi
import com.dero.juststudykorean.ai.NanoStatus
import javax.inject.Inject
import com.dero.juststudykorean.ui.components.runCatchingCancellable
import kotlinx.coroutines.CancellationException
import com.dero.juststudykorean.data.audio.KoreanVoice
import com.dero.juststudykorean.data.audio.KoreanVoices
import com.dero.juststudykorean.data.audio.VoiceState
import com.dero.juststudykorean.data.quiz.SpokenItem
import com.dero.juststudykorean.data.speech.KoreanSpeech
import com.dero.juststudykorean.data.speech.SpeechAvailability

/** Each question type: name, Korean and hint (the web's TYPE_LABELS), in the form's order. */
val QUIZ_TYPES = linkedMapOf(
    "ko_to_en" to Triple("Korean → English", "한국어 → 영어", "Type the meaning"),
    "write_ko" to Triple("Write in Korean", "한국어로 쓰기", "Type the Korean"),
    "vocab_recognition" to Triple("Vocabulary recognition", "어휘 알아보기", "Pick the meaning"),
    "en_to_ko" to Triple("English → Korean", "영어 → 한국어", "Pick the Korean word"),
    "fill_blank" to Triple("Fill in the blank", "빈칸 채우기", "Pick what goes in the gap"),
    "multiple_choice" to Triple("Multiple choice", "객관식", "Pick one answer"),
    "grammar_selection" to Triple("Grammar selection", "문법 고르기", "Pick the correct form"),
    "short_answer" to Triple("Short answer", "단답형", "Type a short answer"),
    SPEAK to Triple("Say it in Korean", "한국어로 말하기", "Practice out loud · not scored"), // phase 9: last, alone in its row
)

/**
 * Types only the model can write. Without Nano the form shows them as unavailable and they never count
 * (design/quiz.md A.1); the saved preference keeps them. Fill in the blank is made by the rules (R-017, A.2).
 */
val MODEL_TYPES = setOf("short_answer")

/** The types of [this] form a quiz can be built from now ([ai]: Gemini Nano is Available). */
fun QuizForm.usableTypes(ai: Boolean = false, speech: Boolean = true): List<String> =
    QUIZ_TYPES.keys.filter { it in types && (ai || it !in MODEL_TYPES) && (speech || it != SPEAK) }

/** Say it in Korean can be offered: the recognizer is there, or only its Korean is missing (FASE_9_PLAN 5). */
fun SpeechAvailability?.offered() = this is SpeechAvailability.Ready || this is SpeechAvailability.NeedsDownload

/** Difficulty only counts with a type the model writes (multiple choice or short answer) and Nano Available. */
fun QuizForm.levelsCount(ai: Boolean) = ai && types.any { it in LEVEL_TYPES }

/** Types the model writes: only these change with the difficulty (the web's LEVEL_TYPES, without fill_blank: R-017). */
val LEVEL_TYPES = setOf("multiple_choice", "short_answer")
val LEVELS = listOf(Triple(1, "1 · Recall", "기억하기"), Triple(2, "2 · Similar options", "비슷한 선택지"), Triple(3, "3 · Apply a rule", "규칙 적용"))

/** How a question is answered (the web's answer_mode): options, typed English or typed Korean. */
fun answerMode(type: String) = when (type) {
    in com.dero.juststudykorean.data.quiz.CHOICE_TYPES -> "choice"
    "write_ko" -> "korean"
    else -> "text"
}

/** "Today, 8:10 PM", "Yesterday, 9:32 PM" or "Nov 6, 7:45 PM", in the phone's zone. */
fun whenText(millis: Long, now: Instant, zone: ZoneId): String {
    val t = Instant.ofEpochMilli(millis).atZone(zone)
    val today = now.atZone(zone).toLocalDate()
    val time = DateTimeFormatter.ofPattern("h:mm a", Locale.US).format(t)
    return when (t.toLocalDate()) {
        today -> "Today, $time"
        today.minusDays(1) -> "Yesterday, $time"
        else -> DateTimeFormatter.ofPattern("MMM d", Locale.US).format(t) + ", $time"
    }
}

sealed interface QuizEvent {
    data class Open(val runId: Long) : QuizEvent
    data class Message(val text: String) : QuizEvent
}

/** Quiz home (design/quiz.md A): the form (kept in DataStore), your weaknesses and the history. */
@HiltViewModel
class QuizHomeViewModel @Inject constructor(private val quiz: QuizRepository, private val prefs: UserPrefs, private val clock: AppClock, nano: NanoState? = null, private val speechEngine: KoreanSpeech? = null) : ViewModel() {
    /** Phase 9: Say it in Korean can be checked (design/quiz-speaking.md A). */
    private val _speech = MutableStateFlow(false)
    val speech: StateFlow<Boolean> = _speech.asStateFlow()
    /** Gemini Nano is Available: Short answer and Difficulty can be used (design/quiz.md A.2). */
    val ai: StateFlow<Boolean> = (nano?.status ?: MutableStateFlow(NanoStatus.Unavailable)).map { it == NanoStatus.Available }.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val form: StateFlow<QuizForm?> = prefs.quizForm.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val _documents = MutableStateFlow<List<DocumentsEntity>>(emptyList())
    val documents = _documents.asStateFlow()
    private val events = Channel<QuizEvent>(Channel.BUFFERED)
    val messages = events.receiveAsFlow()

    val mistakes: StateFlow<List<MistakeLine>?> = quiz.mistakes(5).map { list ->
        val names = quiz.documentNames(list.map { it.question })
        list.map { m ->
            val type = QUIZ_TYPES[m.question.type]?.first ?: m.question.type
            MistakeLine(names[m.question.id] ?: "Unknown document", "${whenText(m.lastAt, clock.now(), clock.zone)} · $type" + if (m.times > 1) " · wrong ${m.times}×" else "")
        }
    }.catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val history: StateFlow<List<HistoryLine>> = quiz.history().combine(prefs.quizSpoken) { cards, spoken ->
        cards.map { h ->
            val aloud = spoken[h.key.removePrefix("run-").toLongOrNull()].orEmpty() // practice: never "left"
            val left = h.items.count { it.result == "unanswered" && it.questionId !in aloud } + h.aiLeft
            HistoryLine(h.key, h.items.count { it.result == "correct" }, h.items.size + h.aiLeft, h.title, whenText(h.startedAt, clock.now(), clock.zone), h.leftEarly, left)
        }
    }.catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            _speech.value = runCatchingCancellable { speechEngine?.availability() }.getOrNull().offered()
            _documents.value = runCatchingCancellable { quiz.readyDocuments() }.getOrDefault(emptyList())
            runCatchingCancellable { quiz.warmUp(_documents.value) }
        }
    }

    fun setForm(f: QuizForm) = viewModelScope.launch { prefs.setQuizForm(f) }

    /** null while it loads, so the sections open once with their remembered state. */

    fun practiceSaved() = viewModelScope.launch {
        val run = runCatchingCancellable { quiz.practiceSaved() }.getOrNull()
        events.send(if (run != null) QuizEvent.Open(run.id) else QuizEvent.Message("You have no saved questions right now."))
    }

    fun fixWeaknesses() = viewModelScope.launch {
        runCatchingCancellable { quiz.fixWeaknesses() }.getOrNull()?.let { events.send(QuizEvent.Open(it.id)) }
    }
}

/**
 * What you answered to a question, and its grade. Wrong, with Nano Available: [explanation] is the model's (AiMark) or
 * your grammar point as it is ([explaining] while the model writes; design/quiz.md A.2).
 */
data class Answered(val given: String, val grade: Grade, val explanation: String? = null, val aiExplanation: Boolean = false, val explaining: Boolean = false)

data class QuestionUi(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val run: QuizRun? = null,
    val index: Int = 0,
    val answers: Map<Long, Answered> = emptyMap(),
    val typed: String = "",
    val documents: Map<Long, String> = emptyMap(),
    val finished: Boolean = false,
    /** The last answer could not be saved. */
    val error: String? = null,
    /** A.3: questions asked of the model that haven't arrived yet (the counter already counts them). */
    val pendingAi: Int = 0,
    /** Phase 9: the questions answered out loud (practice, not scored). */
    val spoken: Set<Long> = emptySet(),
    /** D0231-1: the ones you missed, again: all in memory, nothing saved. */
    val practice: Boolean = false,
) {
    val question: QuestionsEntity? get() = run?.questions?.getOrNull(index)
    val isSpoken: Boolean get() = question?.id?.let { it in spoken } == true
    val correct: Int get() = answers.values.count { it.grade.correct }
    /**
     * D0231-3: how many you can finish later from Quiz history; 0 when it can't be promised: the history only has a quiz
     * with a saved answer (the model's questions, ids under 0, are never saved).
     */
    val leftForLater: Int get() = if (practice || answers.keys.none { it > 0 }) 0 else run?.questions.orEmpty().count { it.id !in answers && it.id !in spoken }
}

/** A quiz (design/quiz.md B and C): created from the saved form when [open] gets no run; each answer is saved at once. */
@HiltViewModel
class QuestionViewModel @Inject constructor(
    private val quiz: QuizRepository,
    private val prefs: UserPrefs,
    private val ai: QuizAi? = null,
    private val saved: SavedStateHandle = SavedStateHandle(),
    private val speech: KoreanSpeech? = null,
    private val voices: KoreanVoices? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(QuestionUi())
    val state = _state.asStateFlow()

    // Phase 9: the spoken practice. What was heard stays in memory for the results; never saved nor logged.
    private var availability: SpeechAvailability = SpeechAvailability.Unsupported
    private val heard = HashMap<Long, String>()
    private val machine = speech?.let { SpeakingMachine(it, viewModelScope, talkBack = { talkBack }) { text -> _state.value.question?.let { q -> heard[q.id] = text } } }
    val speaking: StateFlow<SpeakingUi> = machine?.state ?: MutableStateFlow(SpeakingUi(phase = SpeakPhase.Unavailable))
    /** TalkBack is on (G: 600 ms before the microphone opens). */
    var talkBack = false
    /** The microphone permission was refused for good: spoken questions show Permission denied. */
    private var micDenied = false
    private var voice: KoreanVoice? = null
    private val _voiceReady = MutableStateFlow(false)
    /** Listen (design B): the offline Korean voice of phase 8 is ready. */
    val voiceReady: StateFlow<Boolean> = _voiceReady.asStateFlow()
    private var opened = false
    private var busy = false
    private var shownAt = 0L

    /** Milliseconds the last generation took (the 300 ms goal), for tests and logcat. */
    var lastGenerationMs: Long = -1
        private set

    fun open(route: Long?) {
        if (opened) return
        opened = true
        // R-008: the quiz this screen created is kept in its saved state (not in a new route: that would clear this
        // ViewModel and cancel the model's questions, phase 7), so a killed process opens it again, not a new one.
        val runId = route ?: saved.get<Long>(RUN_ID)
        viewModelScope.launch {
            try {
                availability = speech?.let { runCatchingCancellable { it.availability() }.getOrNull() } ?: SpeechAvailability.Unsupported
                val f = prefs.quizForm.first()
                val speakOn = SPEAK in f.types && availability.offered()
                var run = if (runId != null) quiz.run(runId) else generate()
                // design A: only Say it in Korean is practice only; a Write in Korean question that can't be said
                // (one block, or not only Hangul) would be typed and scored, so that quiz keeps the sayable ones only.
                if (runId == null && run != null && speakOn && "write_ko" !in f.types) {
                    val sayable = run.questions.filter(::speakable)
                    if (sayable.size != run.questions.size) run = if (sayable.isEmpty()) null else quiz.createRun(sayable.map { it.id })
                }
                if (runId == null) run?.let { saved[RUN_ID] = it.id }
                val spoken = if (runId == null) run?.let { r ->
                    spokenIds(r.questions, speakOn, "write_ko" in f.types).also { ids ->
                        saved[SPOKEN] = ids.toLongArray()
                        if (ids.isNotEmpty()) prefs.addQuizSpoken(r.id, ids)
                    }
                }.orEmpty() else saved.get<LongArray>(SPOKEN)?.toSet() ?: prefs.quizSpoken.first()[runId].orEmpty()
                val pending = if (runId == null) planned else 0
                if (run == null || (run.questions.isEmpty() && pending == 0)) { _state.value = QuestionUi(loading = false, failed = true); return@launch }
                if (run.questions.isEmpty()) { // A.3: all from the model: state B until the first one
                    _state.value = QuestionUi(loading = true, run = run, pendingAi = pending)
                    return@launch
                }
                // A quiz opened again (the process was killed half way) goes on where it was: the saved answers and the
                // first question without one. Text half typed is not kept.
                val answers = if (runId == null) emptyMap() else quiz.results("run-${run.id}").associate { r ->
                    r.question.id to Answered(r.given, Grade(r.correct, r.question.correctAnswer, r.question.explanation))
                }
                // Reopened after the process was killed: spoken questions are skipped (practice, nothing to keep).
                val next = run.questions.indexOfFirst { it.id !in answers && (runId == null || it.id !in spoken) }
                _state.value = QuestionUi(
                    loading = false, run = run, documents = quiz.documentNames(run.questions), answers = answers,
                    index = if (next < 0) run.questions.lastIndex else next, finished = next < 0, pendingAi = pending, spoken = spoken,
                )
                shownAt = System.nanoTime()
                // Reopened with only spoken questions left: they were skipped, so the results still show them (the
                // practice list, without what was heard: that was in memory, gone with the process).
                if (next < 0) keepSpoken()
                startSpeaking()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = QuestionUi(loading = false, failed = true)
            }
        }
    }

    /**
     * D0231-1: [questions] again, without a run: it never calls createRun nor answer, so nothing is saved. The screen that
     * asks is the results', with a ViewModel of its own: [open] is not called on it.
     */
    fun practice(questions: List<QuestionsEntity>) {
        _state.value = QuestionUi(loading = false, run = QuizRun(0, questions), practice = true)
        viewModelScope.launch {
            val names = runCatchingCancellable { quiz.documentNames(questions) }.getOrDefault(emptyMap())
            _state.value = _state.value.copy(documents = names)
        }
    }

    /** Leaving the practice half way: back to the results it came from. */
    fun leavePractice() { _state.value = QuestionUi() }

    private companion object { const val RUN_ID = "runId"; const val SPOKEN = "spokenIds" }

    /** A spoken question comes: the microphone is ready (or says why not). */
    private fun startSpeaking() {
        val s = _state.value
        val q = s.question ?: return
        if (!s.isSpoken || s.finished) { machine?.close(); return }
        machine?.start(q.correctAnswer, readAloud(q), availability, micDenied)
        if (voice == null && voices != null) voice = voices.create().also { v ->
            viewModelScope.launch { v.state.collect { _voiceReady.value = it == VoiceState.Ready } }
        }
    }

    fun tapMic() = machine?.tap()
    fun cancelMic() = machine?.close()
    /** Leave quiz opens, the app goes to the background, the screen turns off: the microphone closes. */
    fun closeMic() = machine?.close()
    fun tryAgain() = machine?.tryAgain()
    fun showAnswer() = machine?.showAnswer()
    fun micDenied() { micDenied = true; machine?.permissionDenied() }
    fun retrySpeech() = viewModelScope.launch {
        availability = speech?.let { runCatchingCancellable { it.availability() }.getOrNull() } ?: SpeechAvailability.Unsupported
        machine?.retry(availability)
    }

    /** Listen: your notes' answer in the offline Korean voice (phase 8). */
    fun listenNotes() {
        val q = _state.value.question ?: return
        val v = voice ?: return
        viewModelScope.launch { runCatchingCancellable { v.speak(q.correctAnswer.split(com.dero.juststudykorean.korean.KOREAN_ALTERNATIVES).first().trim()) } }
    }

    /** The results' spoken practice (in memory only): every spoken question of the quiz and the last thing heard. */
    private fun keepSpoken() {
        val s = _state.value
        val run = s.run?.takeIf { !s.practice } ?: return
        quiz.setSpoken(run.id, run.questions.filter { it.id in s.spoken }.map { SpokenItem(it, heard[it.id]) })
    }

    override fun onCleared() {
        machine?.close()
        voice?.release()
    }

    /** A.3: how many questions the model was asked for when this quiz was created. */
    private var planned = 0

    /** A.3: the model writes while you answer; each question goes at the end; the ones it couldn't write drop out. */
    private fun write(request: QuizRequest, levels: List<Int>, run: QuizRun) = viewModelScope.launch {
        var got = 0
        runCatchingCancellable {
            ai!!.questions(request, levels, System.currentTimeMillis()) { c ->
                val q = quiz.addAi(run.id, c)
                got++
                val s = _state.value
                val r = s.run ?: run
                _state.value = s.copy(run = r.copy(questions = r.questions + q), pendingAi = (planned - got).coerceAtLeast(0), loading = false)
                if (s.loading || s.question == null) shownAt = System.nanoTime()
            }
        }.onFailure { Log.w("JustStudy", "ai questions failed error=${it.javaClass.name}") } // the class only, never text
        quiz.setAiFailed(run.id, planned - got)
        val s = _state.value
        val size = s.run?.questions?.size ?: 0
        _state.value = when {
            size == 0 -> s.copy(pendingAi = 0, loading = false, failed = true)
            s.index >= size -> s.copy(pendingAi = 0, index = size - 1, finished = true) // you were waiting at the end
            else -> s.copy(pendingAi = 0)
        }
    }

    private suspend fun generate(): QuizRun? {
        val f = prefs.quizForm.first()
        val nano = ai?.ready() == true
        val types = requestTypes(f.usableTypes(nano, availability.offered())) // Say it in Korean asks for Write in Korean
        if (types.isEmpty()) return null // only model types saved: the form does not let you get here
        val start = System.nanoTime()
        val request = QuizRequest(documentIds = f.documentIds.toList(), count = f.count, types = types)
        // The model writes some multiple choice / short answer questions (kept in memory only); the rules, the rest.
        planned = if (nano) ai!!.planned(request) else 0
        val run = quiz.generate(request, pendingAi = planned)
        if (run != null && planned > 0) write(request, f.levels.sorted(), run)
        lastGenerationMs = (System.nanoTime() - start) / 1_000_000
        Log.i("JustStudy", "quiz generated: ${run?.questions?.size ?: 0} of ${f.count} questions in $lastGenerationMs ms") // counts only, never content
        return run
    }

    fun type(text: String) { _state.value = _state.value.copy(typed = text) }

    /** Sends [given] for the current question (once). */
    fun answer(given: String) {
        val s = _state.value
        val q = s.question ?: return
        if (busy || q.id in s.answers || given.isBlank() || s.isSpoken) return // spoken: never saved, never scored
        busy = true
        viewModelScope.launch {
            try {
                val elapsed = (System.nanoTime() - shownAt) / 1_000_000
                val text = given.trim()
                // Uses 1: only a typed English answer the rules rejected goes to the meaning judge; it can only approve.
                val accepted = ai != null && answerMode(q.type) == "text" && !quiz.check(q, text) && ai.sameMeaning(q.prompt, q.correctAnswer, text)
                val grade = if (s.practice) Grade(accepted || quiz.check(q, text), q.correctAnswer, q.explanation, aiAccepted = accepted)
                else quiz.answer(s.run!!.id, q.id, text, elapsed, accepted)
                val explain = !grade.correct && ai?.ready() == true
                _state.value = _state.value.copy(answers = _state.value.answers + (q.id to Answered(text, grade, explaining = explain)), error = null)
                if (explain) explain(q, text, grade)
            } catch (e: CancellationException) {
                throw e
            } catch (e: QuestionGoneException) {
                leaveGone()
            } catch (e: Exception) { // never logs the answer
                _state.value = _state.value.copy(error = "Couldn't save your answer. Try again.")
            } finally {
                busy = false
            }
        }
    }

    /** You deleted a PDF with this quiz open: its questions leave, and the quiz goes on with the others. */
    private suspend fun leaveGone() {
        val s = _state.value
        val left = quiz.stillThere(s.run!!.questions)
        val answers = s.answers.filterKeys { id -> left.any { it.id == id } }
        val next = left.indexOfFirst { it.id !in answers && it.id !in s.spoken }
        _state.value = if (left.isEmpty() && s.pendingAi == 0) QuestionUi(loading = false, failed = true) else s.copy(
            run = s.run.copy(questions = left), answers = answers, index = if (next < 0) left.size - (if (s.pendingAi > 0) 0 else 1) else next,
            finished = next < 0 && s.pendingAi == 0, typed = "", error = "Its PDF was deleted: that question is gone.",
        )
        shownAt = System.nanoTime()
        startSpeaking()
    }

    /** Use 2: the model explains the mistake; if it can't (or its answer is rejected), your grammar point as it is. */
    private fun explain(q: QuestionsEntity, given: String, grade: Grade) = viewModelScope.launch {
        val written = runCatchingCancellable { ai!!.explainMistake(q.prompt, q.correctAnswer, given, q.explanation) }.getOrNull()
        val a = _state.value.answers[q.id] ?: return@launch
        _state.value = _state.value.copy(answers = _state.value.answers + (q.id to a.copy(explanation = written ?: grade.explanation, aiExplanation = written != null, explaining = false)))
    }

    fun next() {
        val s = _state.value
        val total = s.run?.questions?.size ?: return
        machine?.close() // the microphone never stays open past its question
        // A.3: at the end with a model question still coming: wait for it ("Writing the next question…").
        if (s.index + 1 >= total && s.pendingAi > 0) _state.value = s.copy(index = s.index + 1, typed = "")
        else if (s.index + 1 >= total) { keepSpoken(); _state.value = s.copy(finished = true) }
        else { _state.value = s.copy(index = s.index + 1, typed = ""); shownAt = System.nanoTime() }
        startSpeaking()
    }
}

/** Results of a quiz or a history card ("run-{id}" / "session-{id}"). */
@HiltViewModel
class ResultsViewModel @Inject constructor(private val quiz: QuizRepository) : ViewModel() {
    private val _rows = MutableStateFlow<List<ResultRow>?>(null)
    val rows = _rows.asStateFlow()
    /** Phase 9, design F: this quiz's spoken practice (in memory; empty for history cards and after a restart). */
    private val _spoken = MutableStateFlow<List<SpokenItem>>(emptyList())
    val spoken = _spoken.asStateFlow()
    private val _aiFailed = MutableStateFlow(0)
    /** A.3: "{k} GNano questions couldn't be written this time." */
    val aiFailed = _aiFailed.asStateFlow()
    private val _mark = MutableStateFlow<Pair<Int, Int>?>(null)
    /** D0231-1: what Quiz history says of this quiz (right to total); null if it isn't there. */
    val mark = _mark.asStateFlow()
    private val _missed = MutableStateFlow<Set<Long>>(emptySet())
    /** The questions that still count as missed (Fix these weaknesses). */
    val missed = _missed.asStateFlow()
    private var opened = false

    fun open(key: String) {
        if (opened) return
        opened = true
        viewModelScope.launch {
            _spoken.value = key.removePrefix("run-").toLongOrNull()?.takeIf { key.startsWith("run-") }?.let(quiz::spoken).orEmpty()
            _rows.value = runCatchingCancellable { quiz.results(key) }.getOrDefault(emptyList())
            _aiFailed.value = key.removePrefix("run-").toLongOrNull()?.takeIf { key.startsWith("run-") }?.let(quiz::aiFailed) ?: 0
            _missed.value = runCatchingCancellable { quiz.mistakesNow(Int.MAX_VALUE) }.getOrDefault(emptyList()).map { it.question.id }.toSet()
            _mark.value = runCatchingCancellable { quiz.historyNow(20) }.getOrDefault(emptyList()).firstOrNull { it.key == key }
                ?.let { h -> h.items.count { it.result == "correct" } to h.items.size }
        }
    }
}

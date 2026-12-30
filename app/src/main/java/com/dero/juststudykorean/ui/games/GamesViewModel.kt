package com.dero.juststudykorean.ui.games

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dero.juststudykorean.data.games.BankSource
import com.dero.juststudykorean.data.games.GameContentProvider
import com.dero.juststudykorean.data.games.GameRepository
import com.dero.juststudykorean.data.games.GameSessionEngine
import com.dero.juststudykorean.data.games.SessionRef
import com.dero.juststudykorean.data.games.SessionState
import com.dero.juststudykorean.data.prefs.UserPrefs
import com.dero.juststudykorean.data.time.AppClock
import com.dero.juststudykorean.korean.games.GameItem
import com.dero.juststudykorean.korean.games.Outcome
import com.dero.juststudykorean.korean.games.RoundResult
import com.dero.juststudykorean.ui.components.runCatchingCancellable
import com.dero.juststudykorean.korean.games.GameBank
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import com.dero.juststudykorean.data.audio.KoreanVoice
import com.dero.juststudykorean.data.audio.KoreanVoices
import com.dero.juststudykorean.data.audio.VoiceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.dero.juststudykorean.data.speech.KoreanSpeech
import com.dero.juststudykorean.data.speech.SpeechAvailability
import dagger.hilt.android.qualifiers.ApplicationContext

/** What the bar, the pause sheet and the summary count in this session (design/games.md 5, 9, 10). */
data class SessionCounts(
    val rounds: Int = 0,
    val won: Int = 0,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val seconds: Long = 0,
    /** Grows at streak 3, 5, 10 and every 10 after: the petals (7.3). */
    val burst: Int = 0,
    /** Lost rounds in a row: after two, the next "Not quite" says "Almost. Keep going." (7.2). */
    val lostInARow: Int = 0,
    /** The items you failed in the session, newest last (the summary shows up to 5). */
    val failed: List<GameItem> = emptyList(),
)

private const val ROUND_CAP_MS = 120_000L // as the repository: a round untouched for 2 min counts 2 min
private const val SESSION_KEY = "games_session"
private const val COUNTS_KEY = "games_counts"
private const val FAILED_KEY = "games_failed"
private const val VOICE_CHECK_MS = 4_000L // the TTS engine binds in well under a second; past this the listening games stay off

/**
 * Games' screen state over [GameSessionEngine] (FASE_8_PLAN 5): the engine plays, this counts what the screen shows and
 * keeps the session in the SavedStateHandle (5.5). No listening games in this PR: the engine gets no voice.
 */
@HiltViewModel
class GamesViewModel @Inject constructor(
    private val content: GameContentProvider,
    private val repository: GameRepository,
    private val clock: AppClock,
    private val prefs: UserPrefs,
    private val saved: SavedStateHandle,
    voices: KoreanVoices,
    /** Speak It (PR 11): the recognizer, and the context only to read whether the microphone is granted. */
    val speech: KoreanSpeech? = null,
    @ApplicationContext private val context: Context? = null,
    /** GA-16: Music Study's lines, where Example in a phrase looks after your notes. */
    private val songs: com.dero.juststudykorean.data.music.SongRepository? = null,
) : ViewModel() {
    private val source: BankSource = content
    /** 4.11: made when Games opens, released when it closes; a call or another app taking the audio pauses. */
    val voice: KoreanVoice = voices.create().also { v -> v.onInterrupted = { viewModelScope.launch(Dispatchers.Main) { pause() } } }
    val voiceMissing: StateFlow<Boolean> = voice.state.map { it == VoiceState.Missing }.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    private val engine = GameSessionEngine(source, repository, clock, voice = voice, scope = viewModelScope, games = PLAYABLE, mic = ::micReady)
    val state: StateFlow<SessionState> = engine.state
    private val _counts = MutableStateFlow(SessionCounts())
    val counts: StateFlow<SessionCounts> = _counts.asStateFlow()
    val typingTimer: StateFlow<Boolean> = prefs.typingTimer.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    private val _songLines = MutableStateFlow(emptyList<String>())
    val songLines: StateFlow<List<String>> = _songLines.asStateFlow()
    private val _bank = MutableStateFlow(GameBank(emptyList(), emptyList()))
    val bank: StateFlow<GameBank> = _bank.asStateFlow()
    private var pausedAt: Long? = null
    private var started = false

    /** Try again after "Games couldn't start this time." (the engine reports the failure as SessionState.Failed). */
    fun retry() {
        started = false
        start()
    }

    fun start() {
        if (started) return
        started = true
        viewModelScope.launch {
            val ref = saved.get<String>(SESSION_KEY)?.split(":")?.let { (id, seed, n) -> SessionRef(id.toLong(), seed.toLong(), n.toInt()) }
            withTimeoutOrNull(VOICE_CHECK_MS) { voice.state.first { it != VoiceState.Checking } } // the listening games need to know
            if (ref != null) restore() // before the round shows: the figures never go through zero
            runCatchingCancellable { engine.start(ref) }
            val goesOn = state.value.let { it is SessionState.Ended || (it as? SessionState.Playing)?.ref?.sessionId == ref?.sessionId }
            if (ref != null && !goesOn) _counts.value = SessionCounts()
            runCatchingCancellable { content.bank() }.onSuccess { _bank.value = it } // cached by the provider
            remember()
        }
        songs?.let { s -> viewModelScope.launch { runCatchingCancellable { s.songs().flatMap { s.lines(it.id) }.map { it.text } }.onSuccess { _songLines.value = it } } }
    }

    /** A15: the figures and the words to review of the session that goes on after Android closed the app. */
    private suspend fun restore() {
        val n = saved.get<LongArray>(COUNTS_KEY) ?: return
        val bank = runCatchingCancellable { source.bank() }.getOrNull()
        _counts.value = SessionCounts(
            rounds = n[0].toInt(), won = n[1].toInt(), streak = n[2].toInt(), bestStreak = n[3].toInt(), seconds = n[4], lostInARow = n[5].toInt(),
            failed = saved.get<Array<String>>(FAILED_KEY).orEmpty().mapNotNull { bank?.byKey?.get(it) },
        )
    }

    private fun remember() {
        counts.value.let { c ->
            saved[COUNTS_KEY] = longArrayOf(c.rounds.toLong(), c.won.toLong(), c.streak.toLong(), c.bestStreak.toLong(), c.seconds, c.lostInARow.toLong())
            saved[FAILED_KEY] = c.failed.map { it.key }.toTypedArray()
        }
        (state.value as? SessionState.Playing)?.ref?.let { saved[SESSION_KEY] = "${it.sessionId}:${it.seed}:${it.roundIndex}" }
    }

    fun submit(result: RoundResult) = viewModelScope.launch {
        val bank = runCatchingCancellable { source.bank() }.getOrNull()
        _counts.update { c ->
            val graded = result.outcome != Outcome.SKIPPED
            val won = result.outcome == Outcome.WON
            val streak = when (result.outcome) { Outcome.WON -> c.streak + 1; Outcome.LOST -> 0; else -> c.streak }
            val burst = if (won && (streak in setOf(3, 5, 10) || (streak > 10 && streak % 10 == 0))) c.burst + 1 else c.burst
            val failed = result.failedKeys.mapNotNull { bank?.byKey?.get(it) }
            c.copy(
                rounds = c.rounds + if (graded) 1 else 0, won = c.won + if (won) 1 else 0, streak = streak, bestStreak = maxOf(c.bestStreak, streak),
                seconds = c.seconds + if (graded) (minOf(result.responseMs, ROUND_CAP_MS) + 500) / 1000 else 0, burst = burst,
                lostInARow = if (result.outcome == Outcome.LOST) c.lostInARow + 1 else if (won) 0 else c.lostInARow,
                failed = (c.failed + failed).distinctBy { it.key },
            )
        }
        remember()
        engine.submit(result)
    }

    fun feedbackDone() = viewModelScope.launch { engine.feedbackDone(); remember() }

    fun pause() {
        engine.pause()
        val paused = state.value as? SessionState.Paused ?: return
        if (pausedAt == null) pausedAt = clock.now().toEpochMilli()
        // The pause's figures are the saved session's (task 10): what the summary will say.
        viewModelScope.launch {
            runCatchingCancellable { repository.session(paused.ref.sessionId) }.getOrNull()?.let { row ->
                // a round that ended meanwhile is not in the row yet: it must not come off the score (D0226-10)
                _counts.update { if (row.rounds < it.rounds) it else it.copy(rounds = row.rounds.toInt(), won = row.won.toInt(), bestStreak = row.bestStreak.toInt(), seconds = row.durationSeconds) }
            }
        }
    }

    /** After more than 30 min paused, the session closes itself and the summary shows (games.md 9). */
    fun resume() {
        val since = pausedAt
        pausedAt = null
        if (since != null && clock.now().toEpochMilli() - since > 30 * 60_000L) end() else engine.resume()
    }

    fun end() = viewModelScope.launch { engine.end() }

    override fun onCleared() = voice.release()

    /** Play again: a new session, the counts from zero. */
    fun playAgain() {
        saved.remove<String>(SESSION_KEY)
        _counts.value = SessionCounts()
        viewModelScope.launch { runCatchingCancellable { engine.start() }; remember() }
    }

    fun setTypingTimer(on: Boolean) = viewModelScope.launch { prefs.setTypingTimer(on) }

    /** The card reads the items' progress (which word to teach, Mastered). */
    suspend fun itemProgress() = repository.progress()

    val speakWord: StateFlow<Boolean> = prefs.gamesSpeakWord.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    fun setSpeakWord(on: Boolean) = viewModelScope.launch { prefs.setGamesSpeakWord(on) }

    /** Speak It enters the draw with the recognizer ready and the microphone granted or never refused here (granted in Android's settings clears the refusal). */
    private suspend fun micReady(): Boolean {
        val s = speech ?: return false
        if (runCatchingCancellable { s.availability() }.getOrNull() != SpeechAvailability.Ready) return false
        val granted = context?.let { ContextCompat.checkSelfPermission(it, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED } == true
        if (granted) { prefs.setGamesMicDenied(false); return true }
        return !prefs.gamesMicDenied.first()
    }

    /** You refused the microphone in Speak It: it leaves the draw (from the next session) until it is granted. */
    fun micDenied() = viewModelScope.launch { prefs.setGamesMicDenied(true) }
    fun micGranted() = viewModelScope.launch { prefs.setGamesMicDenied(false) }
}

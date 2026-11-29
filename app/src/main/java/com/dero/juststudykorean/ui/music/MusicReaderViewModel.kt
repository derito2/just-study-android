package com.dero.juststudykorean.ui.music

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dero.juststudykorean.data.audio.KoreanVoice
import com.dero.juststudykorean.data.audio.KoreanVoices
import com.dero.juststudykorean.data.db.SongLinesEntity
import com.dero.juststudykorean.data.flashcards.Deck
import com.dero.juststudykorean.data.music.Analysis
import com.dero.juststudykorean.data.music.MusicAi
import com.dero.juststudykorean.data.music.SongProgress
import com.dero.juststudykorean.data.music.SongRepository
import com.dero.juststudykorean.data.music.SongWordsRepository
import com.dero.juststudykorean.data.prefs.UserPrefs
import com.dero.juststudykorean.data.reader.ReaderRepository
import com.dero.juststudykorean.korean.ai.MusicAction
import com.dero.juststudykorean.korean.ai.MusicSelection
import com.dero.juststudykorean.korean.ai.RuleRow
import com.dero.juststudykorean.korean.ai.musicFacts
import com.dero.juststudykorean.korean.ai.ruleRows
import com.dero.juststudykorean.korean.music.fontStep
import com.dero.juststudykorean.korean.music.longPress as selectOne
import com.dero.juststudykorean.korean.music.tapLine as tapSelection
import com.dero.juststudykorean.korean.reader.Gloss
import com.dero.juststudykorean.korean.reader.ReaderNotes
import com.dero.juststudykorean.korean.reader.lookup
import com.dero.juststudykorean.ui.components.runCatchingCancellable
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class MusicReaderUi(
    val loading: Boolean = true,
    val title: String = "",
    val artist: String? = null,
    val lines: List<SongLinesEntity> = emptyList(),
    val progress: SongProgress = SongProgress(0, 0),
    val fontSize: Int = 16,
    val selection: IntRange? = null,
    /** "Up to 4 lines at a time." */
    val tooMany: Boolean = false,
    /** The tapped word's sheet: the Reader's (F8), as it is. */
    val gloss: Gloss? = null,
    val decks: List<Deck>? = null,
    val added: String? = null,
    /** The analysis sheet (design/music.md 5), or null. */
    val analysis: AnalysisUi? = null,
    /** Save to Your Cards (design/music.md 6.1), or null. */
    val saveWord: SaveWordUi? = null,
    /** "Saved to Songs." for the snackbar. */
    val saved: String? = null,
)

/** [already]: that word has a card: no Save. */
data class SaveWordUi(val korean: String, val meaning: String, val already: Boolean)

private val NOT_HANGUL = Regex("[^가-힣 ]")

/** One tab's state (design/music.md 5). */
sealed interface TabState {
    data object Loading : TabState
    data class Ok(val text: String) : TabState
    data object NoNano : TabState
    data object Busy : TabState
    data object Failed : TabState
    data object Cancelled : TabState
}

/** [first]..[last]: the lines' positions; [word]: a word's analysis; [rules]: the rules' rows (no model). */
data class AnalysisUi(
    val first: Int,
    val last: Int,
    val word: String?,
    val quote: String,
    val withContext: Boolean,
    val tab: MusicAction = MusicAction.Meaning,
    val tabs: Map<MusicAction, TabState> = emptyMap(),
    val rules: List<RuleRow> = emptyList(),
    val inCards: Set<String> = emptySet(),
    val examples: List<Pair<String, String>> = emptyList(),
    /** Your translation of the line (only with one line chosen). */
    val yours: String? = null,
)

/** design/music.md 4: a song line by line. Not study time (D11-2); the lyrics are never logged (D12-8). */
@HiltViewModel
class MusicReaderViewModel @Inject constructor(
    private val songs: SongRepository,
    private val reader: ReaderRepository,
    private val prefs: UserPrefs,
    voices: KoreanVoices,
    private val ai: MusicAi? = null,
    private val songWords: SongWordsRepository? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(MusicReaderUi())
    val state = _state.asStateFlow()
    private val voice: KoreanVoice = voices.create()
    private lateinit var notes: Deferred<ReaderNotes>
    private var songId = 0L
    private var tapped = ""
    private var job: Job? = null

    fun open(id: Long) {
        if (songId == id) return
        songId = id
        notes = viewModelScope.async { reader.notes() }
        viewModelScope.launch {
            songs.open(id)
            val song = songs.song(id)
            val size = prefs.musicFontSize.first()
            val lines = songs.lines(id)
            val progress = songs.progress(id)
            _state.update { it.copy(loading = false, title = song?.title.orEmpty(), artist = song?.artist, fontSize = size, lines = lines, progress = progress) }
        }
    }

    // Read everything first, then update: a copy taken before a suspension would undo what changed meanwhile.
    private suspend fun reload() {
        val lines = songs.lines(songId)
        val progress = songs.progress(songId)
        _state.update { it.copy(lines = lines, progress = progress) }
    }

    fun font(step: Int) {
        val size = fontStep(_state.value.fontSize, step)
        _state.value = _state.value.copy(fontSize = size)
        viewModelScope.launch { prefs.setMusicFontSize(size) }
    }

    fun longPress(line: Int) { _state.value = _state.value.copy(selection = selectOne(line).lines, tooMany = false) }

    fun tapLine(line: Int) {
        val s = tapSelection(_state.value.selection, line)
        _state.value = _state.value.copy(selection = s.lines, tooMany = s.tooMany)
    }

    fun clearSelection() { _state.value = _state.value.copy(selection = null, tooMany = false) }

    /** Your translation of one line: yours, without AiMark; saving it reviews the line (design/music.md 4 and 5). */
    fun saveTranslation(position: Int, text: String) = viewModelScope.launch {
        songs.setTranslation(songId, position, text)
        if (text.isNotBlank()) songs.markReviewed(songId, position, position)
        reload()
    }

    fun tapWord(word: String) = viewModelScope.launch {
        tapped = word
        val gloss = withContext(Dispatchers.Default) { lookup(word, notes.await()) }
        _state.value = _state.value.copy(gloss = gloss, decks = null, added = null)
    }

    fun closeSheet() { _state.value = _state.value.copy(gloss = null, decks = null, added = null) }

    fun speakWord() = viewModelScope.launch { if (tapped.isNotEmpty()) { voice.stop(); runCatchingCancellable { voice.speak(tapped, 1f) } } }

    fun chooseDeck() = viewModelScope.launch { val decks = reader.decks(); _state.update { it.copy(decks = decks) } }

    /** Add to deck, only for a word of your notes (the Reader's rule: its entry's Korean). */
    fun addTo(deckId: Long?) = viewModelScope.launch {
        val word = when (val g = _state.value.gloss) { is Gloss.Entry -> g.korean; is Gloss.Inflected -> g.entry?.korean; else -> null } ?: return@launch
        val text = runCatchingCancellable {
            val id = reader.addTo(deckId, word)
            "Added to ${reader.decks().firstOrNull { it.id == id }?.name ?: "your deck"}."
        }.getOrElse { it.message ?: "Couldn't add it." }
        _state.value = _state.value.copy(decks = null, added = text)
    }

    fun analyze() { _state.value.selection?.let { openAnalysis(it.first, it.last, null) } }

    /** Analyze this Word (design/music.md 4): its line, for context. */
    fun analyzeWord(word: String, line: Int) { closeSheet(); openAnalysis(line, line, word) }

    private fun openAnalysis(first: Int, last: Int, word: String?) = viewModelScope.launch {
        val lines = _state.value.lines
        val text = word ?: lines.filter { it.position in first..last }.joinToString("\n") { it.text }
        val rows = withContext(Dispatchers.Default) { ruleRows(text, notes.await()) }
        val bases = rows.map { it.base ?: it.surface }
        val analysis = AnalysisUi(
            first, last, word, text.lines().joinToString("\n") { "\"$it\"" }, prefs.musicContext.first(), rules = rows,
            inCards = reader.inCards(bases), examples = reader.examplesWith(bases),
            yours = if (word == null && first == last) lines.firstOrNull { it.position == first }?.userTranslation else null,
        )
        _state.update { it.copy(selection = null, tooMany = false, analysis = analysis) }
        request(MusicAction.Meaning)
    }

    fun setTab(a: MusicAction) {
        val an = _state.value.analysis ?: return
        _state.value = _state.value.copy(analysis = an.copy(tab = a))
        if (an.tabs[a] == null) request(a)
    }

    /** Include Nearby Lines: remembered; another context is another analysis. */
    fun setContext(on: Boolean) {
        val an = _state.value.analysis ?: return
        job?.cancel()
        _state.value = _state.value.copy(analysis = an.copy(withContext = on, tabs = emptyMap()))
        viewModelScope.launch { prefs.setMusicContext(on) }
        request(an.tab)
    }

    fun retry() { _state.value.analysis?.let { request(it.tab) } }

    /** Cancel cuts the call (NanoGate drops a late answer). */
    fun cancel() {
        job?.cancel()
        val an = _state.value.analysis ?: return
        _state.value = _state.value.copy(analysis = an.copy(tabs = an.tabs + (an.tab to TabState.Cancelled)))
    }

    fun closeAnalysis() {
        job?.cancel()
        _state.value = _state.value.copy(analysis = null)
        viewModelScope.launch { reload() }
    }

    private fun request(a: MusicAction) {
        var an = _state.value.analysis ?: return
        // Another tab still loading is cut, and asks again when it is opened again.
        if (job?.isActive == true) an = an.copy(tabs = an.tabs.filterValues { it != TabState.Loading })
        job?.cancel()
        _state.value = _state.value.copy(analysis = an)
        setTab(a, TabState.Loading)
        job = viewModelScope.launch {
            val lines = _state.value.lines
            val text = an.word ?: lines.filter { it.position in an.first..an.last }.joinToString("\n") { it.text }
            fun at(p: Int) = lines.firstOrNull { it.position == p }?.text
            val (before, after) = when {
                !an.withContext -> null to null
                an.word != null -> at(an.first) to null // a word's context is its line
                else -> at(an.first - 1) to at(an.last + 1)
            }
            val sel = MusicSelection(text, before, after, withContext(Dispatchers.Default) { musicFacts(text, notes.await()) })
            val result = ai?.analyze(songId, an.first, an.last, an.word, a, an.withContext, sel, lines.map { it.text }) ?: Analysis.NoNano
            reload() // the review checks first, so they show with the answer
            setTab(a, when (result) {
                is Analysis.Ok -> TabState.Ok(result.text)
                Analysis.NoNano -> TabState.NoNano
                Analysis.Busy -> TabState.Busy
                Analysis.Failed -> TabState.Failed
            })
        }
    }

    private fun setTab(a: MusicAction, s: TabState) {
        val an = _state.value.analysis ?: return
        _state.value = _state.value.copy(analysis = an.copy(tabs = an.tabs + (a to s)))
    }

    /** Your Translation from the Translation tab (one line chosen): yours, without AiMark. */
    fun saveYours(text: String) {
        val an = _state.value.analysis ?: return
        _state.value = _state.value.copy(analysis = an.copy(yours = text.trim().ifEmpty { null }))
        saveTranslation(an.first, text)
    }

    /** Save Word: the base form from the rules (else the word) and the model's meaning, both to check (D12-7). */
    fun startSave(word: String, base: String?, meaning: String) = viewModelScope.launch {
        val korean = (base ?: word).replace(NOT_HANGUL, "").trim()
        val already = songWords?.inCards(korean) == true
        _state.update { it.copy(saveWord = SaveWordUi(korean, meaning, already)) }
    }

    /** Korean: Hangul only. */
    fun setSaveKorean(t: String) {
        val s = _state.value.saveWord ?: return
        val korean = t.replace(NOT_HANGUL, "").replace(Regex(" {2,}"), " ").trimStart()
        _state.value = _state.value.copy(saveWord = s.copy(korean = korean))
        viewModelScope.launch {
            val already = songWords?.inCards(korean.trim()) == true
            _state.update { ui -> ui.copy(saveWord = ui.saveWord?.copy(already = already)) }
        }
    }

    fun setSaveMeaning(t: String) { _state.value.saveWord?.let { _state.value = _state.value.copy(saveWord = it.copy(meaning = t)) } }

    fun cancelSave() { _state.value = _state.value.copy(saveWord = null) }

    /** Only now the word becomes yours, with the meaning you left. */
    fun confirmSave() = viewModelScope.launch {
        val s = _state.value.saveWord ?: return@launch
        if (s.korean.isBlank() || s.meaning.isBlank() || s.already) return@launch
        val line = _state.value.analysis?.first ?: 0
        val id = songWords?.save(songId, line, s.korean.trim(), s.meaning.trim())
        _state.value = _state.value.copy(saveWord = if (id == null) s.copy(already = true) else null, saved = if (id != null) "Saved to Songs." else null)
    }

    fun savedShown() { _state.value = _state.value.copy(saved = null) }

    override fun onCleared() = voice.release()
}

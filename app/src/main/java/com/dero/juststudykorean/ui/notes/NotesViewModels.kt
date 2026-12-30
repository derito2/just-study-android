package com.dero.juststudykorean.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dero.juststudykorean.data.ai.NotesAi
import com.dero.juststudykorean.data.ai.NotesSuggestion
import com.dero.juststudykorean.data.notes.DeletedNote
import com.dero.juststudykorean.data.notes.NotesBook
import com.dero.juststudykorean.data.reader.ReaderRepository
import com.dero.juststudykorean.korean.notes.MAX_NOTES
import com.dero.juststudykorean.korean.notes.NoteEntry
import com.dero.juststudykorean.korean.notes.NoteKind
import com.dero.juststudykorean.korean.notes.draftOf
import com.dero.juststudykorean.korean.notes.hasHangul
import com.dero.juststudykorean.korean.notes.splitNotes
import com.dero.juststudykorean.ui.components.runCatchingCancellable
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** [entries] in page order; the screen shows them newest first. */
data class NotesUi(val loading: Boolean = true, val entries: List<NoteEntry> = emptyList(), val error: Boolean = false)

/** A Snackbar: its text and, after Delete, what Undo puts back. */
data class NotesMessage(val text: String, val undo: DeletedNote? = null)

/** design/notes.md 2: My Notes. */
@HiltViewModel
class NotesViewModel @Inject constructor(private val book: NotesBook, private val draft: NotesDraft) : ViewModel() {
    private val _state = MutableStateFlow(NotesUi())
    val state = _state.asStateFlow()
    val busy = book.busy
    private val events = Channel<NotesMessage>(Channel.BUFFERED)
    val messages = events.receiveAsFlow()

    init {
        viewModelScope.launch { book.messages.collect { events.send(NotesMessage(it)) } }
        viewModelScope.launch { book.busy.collect { if (!it) read() } } // after each save, the list as the document has it
    }

    /** The Snackbar Where It Goes left (Added to Notes…), once. */
    fun takeSnackbar() = draft.snackbar?.also { draft.snackbar = null }

    fun load() = viewModelScope.launch { if (!busy.value) read() }

    private suspend fun read() {
        _state.value = runCatchingCancellable { NotesUi(false, book.entries()) }.getOrElse { NotesUi(false, error = true) }
    }

    fun edit(index: Int) {
        val shown = _state.value.entries.getOrNull(index) ?: return
        draft.items = listOf(NoteItem.of(shown))
        draft.editing = EditedNote(index, shown)
    }

    fun delete(index: Int, withCard: Boolean) {
        val shown = _state.value.entries.getOrNull(index) ?: return // the one you touched, whatever the list becomes meanwhile
        viewModelScope.launch {
            runCatchingCancellable { book.delete(index, shown, withCard) }
                .onSuccess { events.send(NotesMessage("Note deleted.", it)) }
                .onFailure { events.send(NotesMessage("Couldn't delete the note.")) }
        }
    }

    fun undo(d: DeletedNote) = book.background { undo(d) }
}

data class WriteUi(val text: String = "", val busy: Boolean = false, val checked: Boolean = false) {
    private val pieces get() = splitNotes(text)
    val tooMany get() = pieces.size > MAX_NOTES
    val noKorean get() = pieces.isNotEmpty() && pieces.none(::hasHangul)
    val canCheck get() = text.isNotBlank() && !tooMany && !noKorean && !busy
}

/** design/notes.md 3: Write a Note. Check splits, sorts by rules and looks for what you already have. */
@HiltViewModel
class NoteWriteViewModel @Inject constructor(private val book: NotesBook, private val reader: ReaderRepository, private val draft: NotesDraft) : ViewModel() {
    /** Back from Where It Goes (D3): the notes as you left them there. */
    private val before = if (draft.text.isEmpty()) emptyList() else draft.items
    private val _state = MutableStateFlow(WriteUi(draft.text))
    val state = _state.asStateFlow()

    init { draft.text = "" }

    fun setText(t: String) = _state.update { it.copy(text = t.take(MAX_CHARS)) }
    fun consumed() = _state.update { it.copy(checked = false) }

    fun check() = viewModelScope.launch {
        if (!_state.value.canCheck) return@launch
        _state.update { it.copy(busy = true) }
        draft.items = splitNotes(_state.value.text).mapIndexed { i, piece ->
            before.firstOrNull { it.piece == piece }?.let { return@mapIndexed it.copy(key = i, thinking = false, aiOff = false) }
            val d = draftOf(piece)
            itemFor(d.kind ?: NoteKind.Word, d.korean, d.meaning).copy(key = i, kindByRules = d.kind != null, piece = piece)
        }
        draft.editing = null
        _state.update { it.copy(busy = false, checked = true) }
    }

    private suspend fun itemFor(kind: NoteKind, korean: String, meaning: String) = if (!hasHangul(korean)) NoteItem(kind, korean, meaning) else NoteItem(
        kind, korean, meaning, existing = book.findExisting(kind, korean),
        fromNotes = if (kind == NoteKind.Sentence) emptyList() else reader.examplesFromNotes(listOf(korean)),
    )

    companion object { const val MAX_CHARS = 1500 }
}

data class SuggestUi(val items: List<NoteItem> = emptyList(), val editing: Boolean = false, val dirty: Boolean = false, val done: Boolean = false, val saving: Boolean = false, val error: String? = null) {
    /** Discard asks first: there are notes you wrote, or changes to the one you are editing (D3). */
    val asks get() = if (editing) dirty else items.any { it.korean.isNotBlank() }
}

/**
 * design/notes.md 4: Where It Goes. The rules first; then Nano (FASE_14_PLAN PR 4), one card at a time, in order,
 * proposes in English what's still missing. Leaving the screen cancels what's left (the viewModelScope).
 */
@HiltViewModel
class NoteSuggestViewModel @Inject constructor(private val book: NotesBook, private val draft: NotesDraft, private val ai: NotesAi) : ViewModel() {
    private val _state = MutableStateFlow(SuggestUi(draft.items, draft.editing != null))
    val state = _state.asStateFlow()

    init {
        if (draft.editing == null) viewModelScope.launch { suggestAll() }
    }

    private fun byKey(key: Int, f: (NoteItem) -> NoteItem) = _state.update { s -> s.copy(items = s.items.map { if (it.key == key) f(it) else it }) }

    private suspend fun suggestAll() {
        for (key in _state.value.items.map { it.key }) {
            val item = _state.value.items.firstOrNull { it.key == key } ?: continue // removed from the batch meanwhile
            if (!hasHangul(item.korean)) continue
            if (!ai.ready()) return _state.update { s -> s.copy(items = s.items.map { it.copy(aiOff = true) }) }
            byKey(key) { it.copy(thinking = true) }
            val s = ai.suggest(item.korean.trim(), if (item.kindByRules) item.kind else null, item.meaning)
            byKey(key) { it.copy(thinking = false) }
            val now = _state.value.items.firstOrNull { it.key == key } ?: continue
            if (s == null) { byKey(key) { it.copy(aiOff = true) }; continue }
            val kind = s.kind?.takeIf { !now.kindByRules && it != now.kind }
            byKey(key) { it.proposed(s, kind ?: it.kind) }
            if (kind != null) refreshExisting(key, kind)
        }
    }

    /** Only into empty fields (yours always win), each marked until you decide. */
    private fun NoteItem.proposed(s: NotesSuggestion, kind: NoteKind): NoteItem {
        var out = copy(kind = kind)
        s.meaning?.let { if (out.meaning.isBlank()) out = out.copy(meaning = it, ai = out.ai + AiField.Meaning) }
        s.context?.let { if (kind != NoteKind.Grammar && out.context.isBlank()) out = out.copy(context = it, ai = out.ai + AiField.Context) }
        s.explanation?.let { if (kind == NoteKind.Grammar && out.explanation.isBlank()) out = out.copy(explanation = it, ai = out.ai + AiField.Explanation) }
        return out
    }

    fun update(i: Int, f: (NoteItem) -> NoteItem) = _state.update { s -> s.copy(items = s.items.toMutableList().apply { this[i] = f(this[i]) }, dirty = true) }

    /** Keep and Edit: the field becomes yours (no AiMark); ✕ empties it. */
    fun decide(i: Int, field: AiField, clear: Boolean) = update(i) { item ->
        val decided = item.copy(ai = item.ai - field)
        if (!clear) decided else when (field) {
            AiField.Meaning -> decided.copy(meaning = "")
            AiField.Context -> decided.copy(context = "")
            AiField.Explanation -> decided.copy(explanation = "")
        }
    }

    /** Another kind may already be in your notes (or not): the rules look again. */
    fun setKind(i: Int, kind: NoteKind) = viewModelScope.launch {
        update(i) { it.copy(kind = kind, kindByRules = true) } // your choice: Nano no longer picks the kind
        _state.value.items.getOrNull(i)?.let { refreshExisting(it.key, kind) }
    }

    private suspend fun refreshExisting(key: Int, kind: NoteKind) {
        val item = _state.value.items.firstOrNull { it.key == key } ?: return
        val existing = if (hasHangul(item.korean)) book.findExisting(kind, item.korean) else null
        byKey(key) { if (it.kind == kind) it.copy(existing = existing) else it }
    }

    fun remove(i: Int) {
        if (_state.value.saving) return // the ones being saved go by their place
        _state.update { s -> s.copy(items = s.items.filterIndexed { j, _ -> j != i }, dirty = true, done = s.items.size == 1) }
        if (_state.value.done) draft.keep(emptyList())
    }

    /**
     * Add: only the Ready ones (one write, D14-9); the rest stay here. Edit: Save replaces the note. They stay on screen until they
     * are saved (A10); if you leave meanwhile and it fails, Write a Note opens with them.
     */
    fun add() {
        val s = _state.value
        if (s.saving) return
        val edited = draft.editing
        val places = s.items.indices.filter { edited != null || s.items[it].status == ItemStatus.Ready }.toSet()
        if (places.isEmpty()) return
        val entries = places.map { s.items[it].entry() }
        _state.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            val error = book.saved {
                if (edited != null) return@saved replace(edited.index, edited.shown, entries.single())
                try {
                    add(entries)
                } catch (e: Exception) {
                    draft.keep(s.items)
                    throw e
                }
                draft.keep(s.items.filterIndexed { i, _ -> i !in places })
            }
            if (error != null) return@launch _state.update { it.copy(saving = false, error = error) }
            draft.snackbar = when {
                edited != null -> "Note saved."
                entries.size == 1 -> "Added to Notes. It shows up in Flashcards, Games and Grammar in a moment."
                else -> "Added ${entries.size} notes. They show up in Flashcards, Games and Grammar in a moment."
            }
            _state.update { now -> now.items.filterIndexed { i, _ -> i !in places }.let { now.copy(items = it, saving = false, done = it.isEmpty()) } }
        }
    }

    /** Back (D3): to Write a Note, with the text. */
    fun toWrite() = draft.keep(_state.value.items)

    fun discard() {
        draft.keep(emptyList())
        _state.update { it.copy(done = true) }
    }
}

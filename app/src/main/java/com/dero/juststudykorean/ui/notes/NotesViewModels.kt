package com.dero.juststudykorean.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
        viewModelScope.launch { book.busy.collect { if (!it) load() } } // after each save, the list as the document has it
    }

    /** The Snackbar Where It Goes left (Added to Notes…), once. */
    fun takeSnackbar() = draft.snackbar?.also { draft.snackbar = null }

    private suspend fun load() {
        _state.value = runCatchingCancellable { NotesUi(false, book.entries()) }.getOrElse { NotesUi(false, error = true) }
    }

    fun edit(index: Int) {
        draft.items = listOf(NoteItem.of(_state.value.entries[index]))
        draft.editing = index
    }

    fun delete(index: Int, withCard: Boolean) = viewModelScope.launch {
        runCatchingCancellable { book.delete(index, withCard) }
            .onSuccess { events.send(NotesMessage("Note deleted.", it)) }
            .onFailure { events.send(NotesMessage("Couldn't delete the note.")) }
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
    private val _state = MutableStateFlow(WriteUi())
    val state = _state.asStateFlow()

    fun setText(t: String) = _state.update { it.copy(text = t.take(MAX_CHARS)) }
    fun consumed() = _state.update { it.copy(checked = false) }

    fun check() = viewModelScope.launch {
        if (!_state.value.canCheck) return@launch
        _state.update { it.copy(busy = true) }
        draft.items = splitNotes(_state.value.text).map { piece ->
            val d = draftOf(piece)
            itemFor(d.kind ?: NoteKind.Word, d.korean, d.meaning)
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

data class SuggestUi(val items: List<NoteItem> = emptyList(), val editing: Boolean = false, val dirty: Boolean = false, val done: Boolean = false)

/** design/notes.md 4: Where It Goes. Only rules here (FASE_14_PLAN PR 3): every field is yours to write. */
@HiltViewModel
class NoteSuggestViewModel @Inject constructor(private val book: NotesBook, private val draft: NotesDraft) : ViewModel() {
    private val _state = MutableStateFlow(SuggestUi(draft.items, draft.editing != null))
    val state = _state.asStateFlow()

    fun update(i: Int, f: (NoteItem) -> NoteItem) = _state.update { s -> s.copy(items = s.items.toMutableList().apply { this[i] = f(this[i]) }, dirty = true) }

    /** Another kind may already be in your notes (or not): the rules look again. */
    fun setKind(i: Int, kind: NoteKind) = viewModelScope.launch {
        update(i) { it.copy(kind = kind) }
        val item = _state.value.items.getOrNull(i) ?: return@launch
        val existing = if (hasHangul(item.korean)) book.findExisting(kind, item.korean) else null
        if (_state.value.items.getOrNull(i)?.kind == kind) _state.update { s -> s.copy(items = s.items.toMutableList().apply { this[i] = this[i].copy(existing = existing) }) }
    }

    fun remove(i: Int) = _state.update { s -> s.copy(items = s.items.filterIndexed { j, _ -> j != i }, dirty = true, done = s.items.size == 1) }

    /** Add: only the Ready ones (one write, D14-9); the rest stay here. Edit: Save replaces the note. */
    fun add() {
        val s = _state.value
        val index = draft.editing
        if (index != null) {
            val entry = s.items.single().entry()
            book.background { replace(index, entry) }
            draft.snackbar = "Note saved."
            _state.update { it.copy(done = true) }
            return
        }
        val ready = s.items.filter { it.status == ItemStatus.Ready }
        if (ready.isEmpty()) return
        val entries = ready.map { it.entry() }
        book.background { add(entries) }
        draft.snackbar = if (ready.size == 1) "Added to Notes. It shows up in Flashcards, Games and Grammar in a moment."
        else "Added ${ready.size} notes. They show up in Flashcards, Games and Grammar in a moment."
        val rest = s.items - ready.toSet()
        _state.update { it.copy(items = rest, done = rest.isEmpty()) }
    }

    fun discard() {
        draft.items = emptyList()
        _state.update { it.copy(done = true) }
    }
}

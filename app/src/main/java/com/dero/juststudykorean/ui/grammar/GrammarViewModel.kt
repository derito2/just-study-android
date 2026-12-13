package com.dero.juststudykorean.ui.grammar

import kotlinx.coroutines.flow.update
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dero.juststudykorean.data.grammar.GrammarFilter
import com.dero.juststudykorean.data.grammar.GrammarPointUi
import com.dero.juststudykorean.data.grammar.GrammarRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class GrammarUi(
    val filter: GrammarFilter = GrammarFilter.All,
    val query: String = "",
    /** null while it loads. */
    val points: List<GrammarPointUi>? = null,
    /** Any grammar at all in your notes (else the empty state). */
    val any: Boolean = true,
    val open: Long? = null,
    val error: Boolean = false,
    /** D0202-10: points where AI Explain or Practice sentence was tapped: "AI (Claude) hasn't written this point yet." */
    val claude: Set<Long> = emptySet(),
)

/** Grammar (design/grammar-calendar-settings.md): filter pills, search as you type, one card open at a time. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class GrammarViewModel @Inject constructor(private val repo: GrammarRepository) : ViewModel() {
    private val claude = MutableStateFlow<Set<Long>>(emptySet())
    private val filter = MutableStateFlow(GrammarFilter.All)
    private val query = MutableStateFlow("")
    private val open = MutableStateFlow<Long?>(null)
    private val retry = MutableStateFlow(0)

    private val points = combine(filter, query, retry) { f, q, _ -> f to q }.flatMapLatest { (f, q) ->
        repo.points(f, q).map<List<GrammarPointUi>, List<GrammarPointUi>?> { it }.catch { emit(null) }
    }
    private val any = retry.flatMapLatest { repo.points(GrammarFilter.All, "").map { it.isNotEmpty() }.catch { emit(true) } }

    val state: StateFlow<GrammarUi> = combine(combine(filter, query, points, any, open) { f, q, p, a, o ->
        GrammarUi(f, q, p, a, o, error = p == null) // combine emits once points did: null here is a failure
    }, claude) { ui, asked -> ui.copy(claude = asked) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GrammarUi())

    fun setFilter(f: GrammarFilter) { filter.value = f; open.value = null }
    fun setQuery(q: String) { query.value = q }

    /** Opens a card and closes the one that was open; tapping the open one closes it. */
    fun toggle(id: Long) { open.value = if (open.value == id) null else id }

    fun retry() { retry.value++ }

    /** D0202-10: no Gemini Nano in Grammar; Claude writes these in phase 13 (D13-10). Immediate, nothing is saved. */
    fun askClaude(id: Long) = claude.update { it + id }
}

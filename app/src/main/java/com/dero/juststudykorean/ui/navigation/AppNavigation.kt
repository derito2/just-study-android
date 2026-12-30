package com.dero.juststudykorean.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import com.dero.juststudykorean.ui.dashboard.streak.streakLot

/**
 * A screen on a tab's stack: the tab root, a More section opened on top of that tab, or a [Screen] on top
 * (a review session, a quiz…), which hides the bottom bar.
 */
data class Route(val tab: TopLevel, val section: MoreDestination? = null, val screen: Screen? = null)

/** Screens over a tab, without the bottom bar. */
sealed interface Screen {
    /** [onlyDue]: Study all, without new cards. */
    data class Study(val deckId: Long?, val deckName: String, val onlyDue: Boolean = false) : Screen
    data class Question(val runId: Long?) : Screen
    /** [key]: "run-{id}" or "session-{id}" (a history card). */
    data class Results(val key: String) : Screen
    /** Library's All vocabulary (the search sits above the keyboard, so no bottom bar). */
    data object Vocabulary : Screen
    /** Games (design/games.md, D8-1): full screen over the tab it was opened from. */
    data object Games : Screen
    /** BETA's menu, opened from More. Its functions are destinations ([TopLevel]); below, what opens from another screen. */
    data object Beta : Screen
    /** [pointKey]: norm of a grammar point's pattern; null = all your points. */
    data class GrammarLab(val pointKey: String?) : Screen
    /** [keys]: word_state keys (My Mistakes' Practice this): only a dictation of sentences with them; null = Listening Lab as always. */
    data class Listening(val keys: List<String>?) : Screen
    /** [documentId]: null = choose a document first. */
    data class Reader(val documentId: Long?) : Screen
    /** Phase 12 (design/music.md): Add a Song and the editor ([songId]: null = the song being imported). */
    data object MusicImport : Screen
    data class MusicEdit(val songId: Long?) : Screen
    data class MusicReader(val songId: Long) : Screen
    data object MusicWords : Screen
    /** Phase 14 (design/notes.md): Write a Note and Where It Goes (the notes being checked, or one to edit). */
    data object NoteWrite : Screen
    data object NoteSuggest : Screen

    companion object {
        fun encode(s: Screen): String = when (s) {
            is Study -> "${if (s.onlyDue) "studydue" else "study"}|${s.deckId ?: ""}|${s.deckName}"
            is Question -> "question|${s.runId ?: ""}"
            is Results -> "results|${s.key}"
            Vocabulary -> "vocabulary|"
            Games -> "games|"
            Beta -> "beta|"
            is GrammarLab -> "grammarlab|${s.pointKey ?: ""}"
            is Listening -> "listening|" + (s.keys?.let { "=" + it.joinToString("\n") } ?: "")
            is Reader -> "reader|${s.documentId ?: ""}"
            MusicImport -> "musicimport|"
            is MusicEdit -> "musicedit|${s.songId ?: ""}"
            is MusicReader -> "musicreader|${s.songId}"
            MusicWords -> "musicwords|"
            NoteWrite -> "notewrite|"
            NoteSuggest -> "notesuggest|"
        }
        fun decode(text: String): Screen {
            val p = text.split("|", limit = 3)
            return when (p[0]) {
                "study", "studydue" -> Study(p[1].toLongOrNull(), p.getOrElse(2) { "" }, onlyDue = p[0] == "studydue")
                "question" -> Question(p[1].toLongOrNull())
                "vocabulary" -> Vocabulary
                "games" -> Games
                "beta" -> Beta
                "grammarlab" -> GrammarLab(p.drop(1).joinToString("|").ifEmpty { null }) // a pattern may hold "|"
                "listening" -> Listening(p.drop(1).joinToString("|").takeIf { it.startsWith("=") }?.drop(1)?.split("\n")?.filter { it.isNotEmpty() })
                "reader" -> Reader(p[1].toLongOrNull())
                "musicimport" -> MusicImport
                "musicedit" -> MusicEdit(p[1].toLongOrNull())
                "musicreader" -> MusicReader(p[1].toLong())
                "musicwords" -> MusicWords
                "notewrite" -> NoteWrite
                "notesuggest" -> NoteSuggest
                "results" -> Results(p.drop(1).joinToString("|"))
                else -> error("unknown screen") // saved by another version: AppNavState starts afresh
            }
        }
    }
}

/**
 * One stack per tab ("exit through home", as the Navigation 3 multiple back stacks recipe): Back at a tab root
 * goes to Dashboard; at Dashboard's root it leaves the app.
 */
class AppNavState(current: TopLevel, sections: Map<TopLevel, List<Route>>) {
    var current by mutableStateOf(current)
        private set

    val stacks: Map<TopLevel, SnapshotStateList<Route>> = TopLevel.entries.associateWith { tab ->
        mutableStateListOf(Route(tab)).apply { addAll(sections[tab].orEmpty()) }
    }

    /** The current tab shows a screen without the bottom bar. */
    val fullScreen: Boolean get() = stacks.getValue(current).last().screen != null

    /** What the bar marks: nothing with Settings or Quiz Guide open (D022-3). */
    val marked: TopLevel? get() = current.takeIf { stacks.getValue(it).last().section == null }

    private val _reselected = MutableSharedFlow<TopLevel>(extraBufferCapacity = 1)
    /** The current destination's icon was tapped (Reader goes back to its list). */
    val reselected = _reselected.asSharedFlow()

    /** Opens [screen] on top of [tab] (and makes it the current tab). [replace]: instead of the top screen. */
    fun push(tab: TopLevel, screen: Screen, replace: Boolean = false) {
        current = tab
        val stack = stacks.getValue(tab)
        if (replace && stack.last().screen != null) stack.removeAt(stack.lastIndex)
        stack.add(Route(tab, screen = screen))
        moved()
    }

    /** Going to the Dashboard's root is what plays its streak's scene: a saved state that comes back (a rotation) hasn't gone anywhere. */
    private fun moved() = streakLot.at(current == TopLevel.Dashboard && stacks.getValue(current).size == 1)
    init { moved() }

    /** Dashboard's stack, plus the current tab's stack on top. */
    val visibleTabs: List<TopLevel> get() = if (current == TopLevel.Dashboard) listOf(current) else listOf(TopLevel.Dashboard, current)

    /**
     * Tapping the active tab takes it back to its root; another tab keeps its own stack, but the tab you leave
     * drops its More sections (D0202-1), so coming back shows the tab, not Settings.
     */
    fun select(tab: TopLevel) {
        if (tab == current) { stacks.getValue(tab).let { it.removeRange(1, it.size) }; _reselected.tryEmit(tab); return moved() }
        stacks.getValue(current).let { s -> s.indexOfFirst { it.section != null }.takeIf { it > 0 }?.let { s.removeRange(it, s.size) } }
        current = tab
        moved()
    }

    /** Opens a More section on top of the current tab (back to it if it is already on the stack). */
    fun open(section: MoreDestination) {
        val stack = stacks.getValue(current)
        val at = stack.indexOf(Route(current, section))
        if (at >= 0) stack.removeRange(at + 1, stack.size) else stack.add(Route(current, section))
        moved()
    }

    fun back() {
        val stack = stacks.getValue(current)
        if (stack.size > 1) stack.removeAt(stack.lastIndex) else current = TopLevel.Dashboard
        moved()
    }

    companion object {
        // Saved as names: "Quiz", then each tab as "Tab:Section,~screen" (a screen starts with "~"; "\u0001" separates).
        val saver = Saver<AppNavState, List<String>>(
            save = { s ->
                listOf(s.current.name) + s.stacks.map { (tab, stack) ->
                    tab.name + ":" + stack.drop(1).joinToString("\u0001") { r -> r.screen?.let { "~" + Screen.encode(it) } ?: r.section!!.name }
                }
            },
            // A state saved by another version may name a section or a screen that no longer exists: then start afresh (null = rememberSaveable's init).
            restore = { saved -> runCatching {
                val sections = saved.drop(1).associate { line ->
                    val (tab, list) = line.split(":", limit = 2)
                    TopLevel.valueOf(tab) to list.split("\u0001").filter { it.isNotEmpty() }.map { e ->
                        if (e.startsWith("~")) Route(TopLevel.valueOf(tab), screen = Screen.decode(e.drop(1))) else Route(TopLevel.valueOf(tab), MoreDestination.valueOf(e))
                    }
                }
                AppNavState(TopLevel.valueOf(saved.first()), sections)
            }.getOrNull() },
        )
    }
}

@Composable
fun rememberAppNavState(): AppNavState = rememberSaveable(saver = AppNavState.saver) {
    streakLot.at(home = false) // the app opens: that is an entry, also if the process was still alive
    AppNavState(TopLevel.Dashboard, emptyMap())
}

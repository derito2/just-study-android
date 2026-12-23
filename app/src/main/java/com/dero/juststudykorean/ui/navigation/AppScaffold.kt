package com.dero.juststudykorean.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.dero.juststudykorean.ui.components.BarDestination
import com.dero.juststudykorean.ui.components.HalfMoon
import com.dero.juststudykorean.ui.components.JsBottomBar
import com.dero.juststudykorean.ui.components.MoonState
import com.dero.juststudykorean.ui.components.MoreSheet
import com.dero.juststudykorean.ui.components.behind
import com.dero.juststudykorean.ui.calendar.CalendarScreen
import com.dero.juststudykorean.ui.dashboard.DashboardScreen
import com.dero.juststudykorean.ui.grammar.GrammarScreen
import com.dero.juststudykorean.ui.library.AllVocabularyScreen
import com.dero.juststudykorean.ui.library.LibraryScreen
import com.dero.juststudykorean.ui.flashcards.DecksScreen
import com.dero.juststudykorean.ui.flashcards.StudyScreen
import com.dero.juststudykorean.ui.quiz.QuestionScreen
import com.dero.juststudykorean.ui.quiz.QuizHomeScreen
import com.dero.juststudykorean.ui.quiz.ResultsScreen
import com.dero.juststudykorean.ui.screens.SettingsScreen
import com.dero.juststudykorean.ui.teacher.TeacherScreen

/**
 * PhoneLayout (design/shell.md): each screen draws its own JsTopBar under the status bar; JsBottomBar goes to the
 * bottom edge, under the system navigation buttons. Edge to edge.
 */
@Composable
fun AppScaffold(
    darkMode: Boolean,
    onDarkMode: (Boolean) -> Unit,
    nav: AppNavState = rememberAppNavState(),
    studyAll: Boolean = false,
    onStudyAllOpened: () -> Unit = {},
    barOrder: List<String> = emptyList(),
    onBarOrder: (List<String>) -> Unit = {},
) {
    // design/beta.md 8: the Daily Reminder opens All decks' session.
    androidx.compose.runtime.LaunchedEffect(studyAll) {
        if (studyAll) { nav.push(TopLevel.Flashcards, Screen.Study(null, "All decks")); onStudyAllOpened() }
    }
    var moreOpen by rememberSaveable { mutableStateOf(false) }
    var coachAsks by rememberSaveable { mutableIntStateOf(0) } // Dashboard's "Ask what to do": Teacher in the coach's mode
    // One decorator per tab stack, so a tab keeps its screens' state while another tab is shown.
    val entries = TopLevel.entries.associateWith { tab ->
        rememberDecoratedNavEntries(
            backStack = nav.stacks.getValue(tab),
            entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()),
            entryProvider = { route ->
                NavEntry(route, contentKey = "${route.tab}/${route.section}/${route.screen}") {
                    val more = { moreOpen = true }
                    val back = { nav.back() }
                    val screen = route.screen
                    when {
                        screen is Screen.Study -> StudyScreen(screen.deckId, screen.deckName, onBack = back)
                        screen is Screen.Question -> QuestionScreen(
                            screen.runId, onLeave = back, onResults = { nav.push(TopLevel.Quiz, Screen.Results("run-$it"), replace = true) },
                        )
                        screen is Screen.Results -> ResultsScreen(screen.key, onClose = back, onNewQuiz = back)
                        screen is Screen.Vocabulary -> AllVocabularyScreen(onBack = back)
                        // Without a way in since the half moon (design/barra-media-luna.md 1): More will be redesigned.
                        screen is Screen.Beta -> com.dero.juststudykorean.ui.beta.BetaScreen(onBack = back, onOpen = { nav.back(); nav.select(it) })
                        // These three opened from My Mistakes or Notes; from their icon, below.
                        screen is Screen.GrammarLab -> com.dero.juststudykorean.ui.grammarlab.GrammarLabScreen(
                            screen.pointKey, onBack = back, onLibrary = { nav.back(); nav.select(TopLevel.Library) },
                        )
                        screen is Screen.Listening -> com.dero.juststudykorean.ui.listening.ListeningScreen(screen.keys, onBack = back)
                        screen is Screen.Reader -> com.dero.juststudykorean.ui.reader.ReaderScreen(screen.documentId, onBack = back)
                        screen is Screen.MusicImport -> com.dero.juststudykorean.ui.music.MusicImportScreen(
                            onBack = back, onReady = { nav.push(route.tab, Screen.MusicEdit(null), replace = true) },
                        )
                        // design/music.md 3.2: Save opens the reader in the editor's place.
                        screen is Screen.MusicEdit -> com.dero.juststudykorean.ui.music.MusicEditScreen(
                            screen.songId, onBack = back, onSaved = { nav.push(route.tab, Screen.MusicReader(it), replace = true) },
                        )
                        screen is Screen.MusicWords -> com.dero.juststudykorean.ui.music.MusicWordsScreen(onBack = back, onStudy = { nav.push(TopLevel.Flashcards, Screen.Study(it, com.dero.juststudykorean.data.music.SONGS_DECK)) })
                        screen is Screen.MusicReader -> com.dero.juststudykorean.ui.music.MusicReaderScreen(screen.songId, onBack = back, onSettings = { nav.open(MoreDestination.Settings) })
                        screen is Screen.NoteWrite -> com.dero.juststudykorean.ui.notes.NoteWriteScreen(onBack = back, onChecked = { nav.push(route.tab, Screen.NoteSuggest, replace = true) })
                        screen is Screen.NoteSuggest -> com.dero.juststudykorean.ui.notes.NoteSuggestScreen(onBack = back, onOpen = { nav.push(route.tab, Screen.Reader(it)) })
                        screen is Screen.Games -> com.dero.juststudykorean.ui.games.GamesScreen(onBack = back, onLibrary = { nav.back(); nav.select(TopLevel.Library) })
                        route.section == MoreDestination.Settings -> SettingsScreen(onMore = more)
                        route.section == MoreDestination.QuizGuide -> com.dero.juststudykorean.ui.quiz.QuizGuideScreen(onMore = more)
                        else -> when (route.tab) {
                            TopLevel.Dashboard -> DashboardScreen(
                                onMore = more, onOpenQuiz = { nav.push(TopLevel.Quiz, Screen.Question(it)) }, onAsk = { coachAsks++; nav.select(TopLevel.Teacher) },
                                onGoLibrary = { nav.select(TopLevel.Library) }, onStartQuiz = { nav.select(TopLevel.Quiz) },
                            )
                            TopLevel.Library -> LibraryScreen(onMore = more, onAllVocabulary = { nav.push(TopLevel.Library, Screen.Vocabulary) }, onTemplate = { nav.open(MoreDestination.Settings) })
                            TopLevel.Flashcards -> DecksScreen(onMore = more, onStudy = { nav.push(TopLevel.Flashcards, Screen.Study(it.id, it.name)) })
                            TopLevel.Quiz -> QuizHomeScreen(
                                onMore = more, onGenerate = { nav.push(TopLevel.Quiz, Screen.Question(null)) },
                                onOpenRun = { nav.push(TopLevel.Quiz, Screen.Question(it)) }, onDetails = { nav.push(TopLevel.Quiz, Screen.Results(it)) },
                            )
                            TopLevel.Teacher -> TeacherScreen(
                                coachAsks, { coachAsks = 0 }, onMore = more, onOpenQuiz = { nav.push(TopLevel.Quiz, Screen.Question(it)) },
                                onOpenFlashcards = { nav.select(TopLevel.Flashcards) },
                            )
                            TopLevel.Grammar -> GrammarScreen(onMore = more, onLibrary = { nav.select(TopLevel.Library) })
                            TopLevel.Calendar -> CalendarScreen(onMore = more)
                            TopLevel.Listening -> com.dero.juststudykorean.ui.listening.ListeningScreen(null, onBack = null)
                            TopLevel.GrammarLab -> com.dero.juststudykorean.ui.grammarlab.GrammarLabScreen(null, onBack = null, onLibrary = { nav.select(TopLevel.Library) })
                            TopLevel.Mistakes -> com.dero.juststudykorean.ui.mistakes.MistakesScreen(
                                onGrammarLab = { nav.push(route.tab, Screen.GrammarLab(it)) }, onDictation = { nav.push(route.tab, Screen.Listening(it)) },
                                onQuiz = { nav.push(TopLevel.Quiz, Screen.Question(it)) },
                            )
                            TopLevel.Reader -> com.dero.juststudykorean.ui.reader.ReaderScreen(null, onBack = back, bar = true, reselected = nav.reselected)
                            TopLevel.Music -> com.dero.juststudykorean.ui.music.MusicScreen(
                                onAdd = { nav.push(route.tab, Screen.MusicImport) }, onWords = { nav.push(route.tab, Screen.MusicWords) },
                                onOpen = { nav.push(route.tab, Screen.MusicReader(it)) }, onEdit = { nav.push(route.tab, Screen.MusicEdit(it)) },
                            )
                            TopLevel.Notes -> com.dero.juststudykorean.ui.notes.NotesScreen(
                                onWrite = { nav.push(route.tab, Screen.NoteWrite) }, onEdit = { nav.push(route.tab, Screen.NoteSuggest) },
                            )
                        }
                    }
                }
            },
        )
    }
    val saveOrder by rememberUpdatedState(onBarOrder)
    val openGames = { nav.push(nav.current, Screen.Games) } // as from More before: on top of the current destination
    val moon = remember { MoonState(BarDestination.order(barOrder)) { saveOrder(it.map(BarDestination::id)) } } // not saved: a recreated app comes back with the bar closed
    Scaffold(
        modifier = Modifier.behind(moon),
        bottomBar = { if (!nav.fullScreen) JsBottomBar(current = nav.marked, onSelect = nav::select, moon = moon, onGames = openGames) },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0), // the top bar handles the status bar; the bottom bar, the navigation bar
    ) { padding ->
        NavDisplay(
            entries = nav.visibleTabs.flatMap { entries.getValue(it) },
            modifier = Modifier.padding(padding).consumeWindowInsets(padding), // so a screen's imePadding doesn't add the bottom bar again
            onBack = { nav.back() },
        )
    }
    HalfMoon(
        moon, current = BarDestination.entries.firstOrNull { it.target != null && it.target == nav.marked }, leaving = nav.fullScreen,
        onOpen = { d -> d.target?.let(nav::select) ?: openGames() },
    )
    if (moreOpen) {
        MoreSheet(
            darkMode = darkMode,
            onDarkMode = onDarkMode,
            onOpen = { moreOpen = false; nav.open(it) },
            onDismiss = { moreOpen = false },
        )
    }
}

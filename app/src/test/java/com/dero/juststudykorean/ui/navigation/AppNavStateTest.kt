package com.dero.juststudykorean.ui.navigation

import androidx.compose.runtime.saveable.SaverScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** D0202-1: the tab you leave drops its More sections (Settings, Quiz Guide) and comes back at its root. D022: 13 destinations. */
class AppNavStateTest {
    private fun restored(s: AppNavState): AppNavState = with(AppNavState.saver) {
        restore(SaverScope { true }.save(s)!!)!!
    }

    @Test
    fun leavingATabDropsItsMoreSections() {
        val nav = AppNavState(TopLevel.Dashboard, emptyMap())
        nav.select(TopLevel.Library)
        nav.open(MoreDestination.Settings)
        nav.select(TopLevel.Flashcards)
        nav.select(TopLevel.Library)
        assertEquals(listOf(Route(TopLevel.Library)), nav.stacks.getValue(TopLevel.Library).toList())
    }

    @Test
    fun afterSaveAndRestore() {
        val nav = AppNavState(TopLevel.Dashboard, emptyMap())
        nav.select(TopLevel.Library)
        nav.open(MoreDestination.Settings)
        val back = restored(nav)
        assertEquals(TopLevel.Library, back.current)
        back.select(TopLevel.Flashcards)
        back.select(TopLevel.Library)
        assertEquals(listOf(Route(TopLevel.Library)), restored(back).stacks.getValue(TopLevel.Library).toList())
    }

    /** Everything that can be on top of a destination. */
    private val overlays = listOf(
        Screen.Games, Screen.Study(null, "All decks"), Screen.Question(1), Screen.Results("run-1"), Screen.Vocabulary, Screen.Beta,
        Screen.MusicImport, Screen.MusicEdit(1), Screen.MusicReader(1), Screen.MusicWords, Screen.NoteWrite, Screen.NoteSuggest,
        Screen.GrammarLab("a"), Screen.Listening(listOf("a")), Screen.Reader(1),
    )

    // design/barra-media-luna.md 2: the table.
    @Test
    fun theThirteenDestinationsSettingsAndQuizGuideHaveTheBarAndTheRestDoNot() {
        assertEquals(13, TopLevel.entries.size)
        for (tab in TopLevel.entries) {
            val nav = AppNavState(TopLevel.Dashboard, emptyMap())
            nav.select(tab)
            assertFalse(nav.fullScreen)
            for (section in MoreDestination.entries) { nav.open(section); assertFalse(nav.fullScreen); nav.back() }
            for (screen in overlays) { nav.push(tab, screen); assertTrue("$screen", nav.fullScreen); nav.back(); assertFalse(nav.fullScreen) }
        }
    }

    // D022-3: the open destination, or nothing with Settings or Quiz Guide on top.
    @Test
    fun settingsAndQuizGuideLeaveTheBarPlain() {
        for (tab in TopLevel.entries) {
            val nav = AppNavState(tab, emptyMap())
            assertEquals(tab, nav.marked)
            for (section in MoreDestination.entries) { nav.open(section); assertNull(nav.marked); nav.back(); assertEquals(tab, nav.marked) }
        }
    }

    @Test
    fun eachDestinationKeepsItsScreensWhileAnotherIsOpen() {
        val nav = AppNavState(TopLevel.Music, emptyMap())
        nav.push(TopLevel.Music, Screen.MusicReader(4))
        nav.push(TopLevel.Quiz, Screen.Question(1))
        nav.back()
        nav.select(TopLevel.Music)
        assertEquals(Route(TopLevel.Music, screen = Screen.MusicReader(4)), nav.stacks.getValue(TopLevel.Music).last())
        assertEquals(nav.stacks.getValue(TopLevel.Music).toList(), restored(nav).stacks.getValue(TopLevel.Music).toList())
    }

    @Test
    fun anyIconTakesSettingsAwayAlsoTheOneUnderIt() {
        for (icon in TopLevel.entries) {
            val nav = AppNavState(TopLevel.Library, emptyMap())
            nav.open(MoreDestination.Settings)
            nav.select(icon)
            assertEquals(icon, nav.marked)
            assertEquals(listOf(Route(TopLevel.Library)), nav.stacks.getValue(TopLevel.Library).toList())
        }
    }

    @Test
    fun theCurrentIconGoesToTheFirstScreenAndSaysSo() = runTest(UnconfinedTestDispatcher()) {
        val nav = AppNavState(TopLevel.Reader, emptyMap())
        val said = mutableListOf<TopLevel>()
        backgroundScope.launch { nav.reselected.collect { said += it } }
        nav.select(TopLevel.Reader)
        nav.select(TopLevel.Notes) // another destination: not a second tap
        assertEquals(listOf(TopLevel.Reader), said)
        nav.push(TopLevel.Notes, Screen.NoteWrite)
        nav.select(TopLevel.Notes)
        assertEquals(listOf(Route(TopLevel.Notes)), nav.stacks.getValue(TopLevel.Notes).toList())
    }

    @Test
    fun gamesComesBackToTheDestinationItWasOpenedFrom() {
        for (tab in TopLevel.entries) {
            val nav = AppNavState(tab, emptyMap())
            nav.push(nav.current, Screen.Games)
            nav.back()
            assertEquals(tab, nav.marked)
            assertFalse(nav.fullScreen)
        }
    }

    @Test
    fun backAtADestinationGoesToDashboard() {
        for (tab in TopLevel.entries) assertEquals(TopLevel.Dashboard, AppNavState(tab, emptyMap()).also { it.back() }.current)
    }

    // A state saved by 0.21.2 (five tabs): what still exists comes back; what doesn't starts afresh instead of crashing.
    @Test
    fun aStateOfTheVersionBeforeNeverFails() {
        fun restore(vararg saved: String) = with(AppNavState.saver) { restore(saved.toList()) }
        val kept = restore("Library", "Dashboard:", "Library:Settings", "Flashcards:", "Quiz:", "Teacher:")!!
        assertEquals(TopLevel.Library, kept.current)
        assertEquals(listOf(Route(TopLevel.Notes)), kept.stacks.getValue(TopLevel.Notes).toList())
        assertNull(restore("Quiz", "Quiz:Grammar"))
        assertNull(restore("Quiz", "Quiz:Calendar"))
        for (old in listOf("mistakes|", "music|", "notes|")) assertNull(restore("Quiz", "Quiz:~beta|\u0001~$old"))
    }

    @Test
    fun backInSettingsAndActiveTabStayTheSame() {
        val nav = AppNavState(TopLevel.Library, emptyMap())
        nav.open(MoreDestination.Settings)
        nav.back()
        assertEquals(listOf(Route(TopLevel.Library)), nav.stacks.getValue(TopLevel.Library).toList())
        nav.open(MoreDestination.QuizGuide)
        nav.select(TopLevel.Library)
        assertEquals(listOf(Route(TopLevel.Library)), nav.stacks.getValue(TopLevel.Library).toList())
    }
}

package com.dero.juststudykorean.ui.navigation

import androidx.compose.runtime.saveable.SaverScope
import org.junit.Assert.assertEquals
import org.junit.Test

/** D0202-1: the tab you leave drops its More sections (Settings, Calendar, Quiz guide) and comes back at its root. */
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
    fun dashboardToo() {
        val nav = AppNavState(TopLevel.Dashboard, emptyMap())
        nav.open(MoreDestination.Calendar)
        nav.select(TopLevel.Quiz)
        assertEquals(listOf(Route(TopLevel.Dashboard)), nav.stacks.getValue(TopLevel.Dashboard).toList())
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

    // D0212-7: Grammar and Games open from More on top of the current tab, which stays selected.
    @Test
    fun grammarAndGamesFromMoreKeepTheSelectedTab() {
        val nav = AppNavState(TopLevel.Quiz, emptyMap())
        nav.open(MoreDestination.Grammar)
        assertEquals(TopLevel.Quiz, nav.current)
        assertEquals(Route(TopLevel.Quiz, MoreDestination.Grammar), nav.stacks.getValue(TopLevel.Quiz).last())
        nav.back()
        nav.push(nav.current, Screen.Games)
        assertEquals(TopLevel.Quiz, nav.current)
        nav.back()
        assertEquals(listOf(Route(TopLevel.Quiz)), nav.stacks.getValue(TopLevel.Quiz).toList())
    }

    // A state saved with the old Grammar tab (before D0212-7) starts afresh instead of crashing.
    @Test
    fun theOldGrammarTabRestoresToNothing() {
        assertEquals(null, with(AppNavState.saver) { restore(listOf("Grammar", "Grammar:")) })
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

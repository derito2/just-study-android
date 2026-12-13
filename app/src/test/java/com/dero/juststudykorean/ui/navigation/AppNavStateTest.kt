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

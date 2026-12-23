package com.dero.juststudykorean.data.prefs

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class UserPrefsTest {
    @get:Rule val tmp = TemporaryFolder()

    /** A UserPrefs on [file]; the scope is cancelled and joined so a second instance can open the same file. */
    private fun <T> withPrefs(file: File, block: suspend (UserPrefs) -> T): T {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val store = PreferenceDataStoreFactory.create(scope = scope) { file }
            return runBlocking { block(UserPrefs(store)) }
        } finally {
            // DataStore allows one active instance per file: wait until this one is really closed.
            runBlocking { scope.coroutineContext[Job]!!.cancelAndJoin() }
        }
    }

    @Test
    fun defaultsAreSystemKoToEnFalse() {
        withPrefs(File(tmp.root, "prefs.preferences_pb")) { prefs ->
            assertEquals(ThemeMode.System, prefs.themeMode.first())
            assertEquals(CardDirection.KoToEn, prefs.cardDirection.first())
            assertEquals(false, prefs.typeAnswer.first())
        }
    }

    @Test
    fun themeModePersists() {
        val file = File(tmp.root, "prefs.preferences_pb")
        withPrefs(file) { it.setThemeMode(ThemeMode.Dark) }
        assertEquals(ThemeMode.Dark, withPrefs(file) { it.themeMode.first() })
    }

    @Test
    fun theGamesMicrophoneRefusalPersists() { // PR 11: Speak It stays out of the draw
        val file = File(tmp.root, "prefs.preferences_pb")
        assertEquals(false, withPrefs(file) { it.gamesMicDenied.first() })
        withPrefs(file) { it.setGamesMicDenied(true) }
        assertEquals(true, withPrefs(file) { it.gamesMicDenied.first() })
    }

    @Test
    fun skippedRepeatsPersist() { // R1-14
        val file = File(tmp.root, "prefs.preferences_pb")
        withPrefs(file) { it.addSkippedDuplicates(listOf("3:word:학교")); it.addSkippedDuplicates(listOf("3:grammar:거든")) }
        assertEquals(setOf("3:word:학교", "3:grammar:거든"), withPrefs(file) { it.skippedDuplicates.first() })
    }

    @Test
    fun decksLayoutDefaultsToGridAndPersists() { // design/ajustes.md AJ-25
        val file = File(tmp.root, "prefs.preferences_pb")
        assertEquals(DecksLayout.Grid, withPrefs(file) { it.decksLayout.first() })
        withPrefs(file) { it.setDecksLayout(DecksLayout.List) }
        assertEquals(DecksLayout.List, withPrefs(file) { it.decksLayout.first() })
    }

    @Test
    fun theBarsOrderIsSavedAndReadBack() { // D022-15
        val file = File(tmp.root, "prefs.preferences_pb")
        assertEquals(emptyList<String>(), withPrefs(file) { it.barOrder.first() })
        withPrefs(file) { it.setBarOrder(listOf("music", "dash", "notes")) }
        assertEquals(listOf("music", "dash", "notes"), withPrefs(file) { it.barOrder.first() })
    }
}

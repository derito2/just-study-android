package com.dero.juststudykorean.ui.notes

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.korean.notes.NoteEntry
import com.dero.juststudykorean.korean.notes.NoteKind
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** A3 (audit of Dec 28): the menu and the question go by the note's place, so they close when the list under them changes. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class NotesListChangesTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    @Test
    fun theMenuClosesWhenTheListChangesUnderIt() {
        val giraffe = NoteEntry(NoteKind.Word, "기린", "giraffe")
        val hippo = NoteEntry(NoteKind.Word, "하마", "hippo")
        var ui by mutableStateOf(NotesUi(false, listOf(giraffe, hippo)))
        compose.setContent {
            CompositionLocalProvider(LocalFrozenMotion provides true) { JustStudyTheme(darkTheme = false) { NotesContent(ui, busy = true, NotesActions()) } }
        }
        compose.onNodeWithText("기린").performTouchInput { longClick() }
        compose.onNodeWithText("Delete").assertExists() // the list is not blocked while it says "Updating your notes…"
        ui = NotesUi(false, listOf(hippo)) // the save before this one ends: another note is in that place now
        compose.waitForIdle()
        compose.onNodeWithText("Delete").assertDoesNotExist()
    }
}

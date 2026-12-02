package com.dero.juststudykorean.ui.library

import com.dero.juststudykorean.ui.components.displayName
import org.junit.Assert.assertEquals
import org.junit.Test

/** design/notes.md 5: a Notes.pdf you pick never takes the app's name; the app's shows as "Notes" (its deck too). */
class NotesRenamedTest {
    @Test
    fun aPickedNotesPdfIsRenamed() {
        assertEquals("Notes (2).pdf", notesRenamed("Notes.pdf"))
        assertEquals("Notes (2).pdf", notesRenamed("notes.PDF"))
        assertEquals("My Notes.pdf", notesRenamed("My Notes.pdf"))
        assertEquals("Notes", displayName("Notes.pdf", 40))
    }
}

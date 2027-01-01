package com.dero.juststudykorean.ui.library

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.db.DocumentsEntity
import com.dero.juststudykorean.data.documents.LibraryDocument
import com.dero.juststudykorean.data.documents.WhatGoes
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.ZoneId

/** design/botones.md 5: the bin turns each file's icons into a red cross, and the arrow opens the details. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class DeleteModeTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    private fun doc(id: Long, name: String, status: String = "ready") =
        LibraryDocument(DocumentsEntity(id, name, "$id.pdf", "sha$id", 2, status, true, 0, 0, 100, null, null, 0, null), emptyList(), null)

    private var docs by mutableStateOf(listOf(doc(1, "Unit 1.pdf"), doc(2, "Unit 2.pdf")))
    private var open by mutableStateOf<Long?>(null)
    private var here by mutableStateOf(true)
    private var goes by mutableStateOf<Pair<Long, WhatGoes>?>(null)
    private val deleted = mutableListOf<Pair<Long, Boolean>>()
    private lateinit var back: OnBackPressedDispatcher

    private fun show() = compose.setContent {
        back = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
        JustStudyTheme(darkTheme = false) {
            if (here) LibraryContent(
                DocumentsState(docs), false, open, emptyMap(), null, SnackbarHostState(), ZoneId.of("UTC"),
                {}, {}, {}, {}, { open = if (open == it) null else it }, { id, cards -> deleted += id to cards; docs = docs.filter { it.document.id != id } }, {}, {}, {}, {},
                goes = goes, onAskDelete = { goes = it to WhatGoes(246, 31, 94, 12) },
            )
        }
    }

    private fun tap(name: String) = compose.onNodeWithContentDescription(name).performClick()
    private fun count(name: String, n: Int) = compose.onAllNodesWithContentDescription(name).assertCountEquals(n)
    private fun iconsAre(back: Boolean) {
        for (name in listOf("Reprocess", "Details", "Save PDF")) count(name, if (back) 2 else 0)
        for (name in listOf("Delete Unit 1.pdf", "Delete Unit 2.pdf")) count(name, if (back) 0 else 1)
    }

    @Test
    fun theBinTakesTheIconsAndGivesThemBack() {
        show()
        iconsAre(true)
        tap("Delete files")
        iconsAre(false)
        tap("Done deleting")
        iconsAre(true)
    }

    @Test
    fun backLeavesTheMode() {
        show()
        tap("Delete files")
        compose.runOnIdle { back.onBackPressed() }
        iconsAre(true)
    }

    @Test
    fun leavingLibraryLeavesTheMode() {
        show()
        tap("Delete files")
        here = false
        compose.waitForIdle()
        here = true
        iconsAre(true)
    }

    @Test
    fun theCrossAsksForItsFileAndCancelKeepsIt() {
        show()
        tap("Delete files")
        tap("Delete Unit 2.pdf")
        compose.onNodeWithText("Delete Unit 2.pdf?").assertExists()
        compose.onNodeWithText("$goneText 12 are also in other PDFs and stay.$last").assertExists()
        tap("Cancel")
        assertEquals(emptyList<Any>(), deleted)
        tap("Delete Unit 2.pdf")
        compose.onNodeWithText("Keep its flashcards").performClick()
        compose.onNodeWithText("This deletes 94 quiz answers. Its 246 flashcards stay, with their reviews. 12 are also in other PDFs and stay.$last").assertExists()
        tap("Delete")
        assertEquals(listOf(2L to false), deleted)
        count("Delete Unit 1.pdf", 1) // still deleting
        tap("Delete Unit 1.pdf")
        tap("Delete")
        assertEquals(listOf(2L to false, 1L to true), deleted)
        for (bin in listOf("Delete files", "Done deleting")) count(bin, 0) // no files, no bin
    }

    private val goneText = "This deletes 246 flashcards, their reviews and 94 quiz answers."
    private val last = "\n\nThis can't be undone. Your streak and study time stay."

    @Test
    fun theDialogSaysOnlyWhatThereIs() {
        assertEquals("$goneText$last", deleteText(WhatGoes(246, 31, 94, 0), keep = false))
        assertEquals("This deletes 1 flashcard and 1 quiz answer. 1 is also in another PDF and stays.$last", deleteText(WhatGoes(1, 0, 1, 1), keep = false))
        assertEquals("This deletes the PDF and its text. Its 3 flashcards are also in other PDFs and stay.$last", deleteText(WhatGoes(0, 0, 0, 3), keep = false))
        assertEquals("This deletes the PDF and its text. Its flashcard stays, with its reviews.$last", deleteText(WhatGoes(1, 1, 0, 0), keep = true))
        assertEquals("This deletes the PDF and its text.$last", deleteText(WhatGoes(0, 0, 0, 0), keep = false))
        assertEquals("This deletes 8 flashcards. Every note you wrote in Notes goes too.$last", deleteText(WhatGoes(8, 0, 0, 0), keep = false, notes = true))
    }

    @Test
    fun theArrowOpensAndClosesTheDetails() {
        docs = docs.take(1)
        show()
        fun arrowSays(state: String) = compose.onNodeWithContentDescription("Details").assertIsEnabled().assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, state))
        arrowSays("Collapsed")
        tap("Details")
        arrowSays("Expanded")
        tap("Details")
        arrowSays("Collapsed")
        assertEquals(null, open)
    }

    @Test
    fun theArrowWaitsForTheFile() {
        docs = listOf(doc(3, "Broken.pdf", "failed"))
        show()
        compose.onNodeWithContentDescription("Details").assertIsNotEnabled()
    }
}

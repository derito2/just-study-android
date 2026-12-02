package com.dero.juststudykorean.ui.notes

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.korean.notes.NoteKind
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Found on the phone (PR 3): a batch's later cards must be reachable by swiping the list. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class NoteSuggestScrollTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    @Test
    fun theLastCardCanBeReached() {
        val ui = SuggestUi(listOf(NoteItem(NoteKind.Word, "기린", "giraffe"), NoteItem(NoteKind.Grammar, "-지만", "but"), NoteItem(NoteKind.Sentence, "같이 먹을까요?", "Shall we eat?")))
        compose.setContent { CompositionLocalProvider(LocalFrozenMotion provides true) { JustStudyTheme { NoteSuggestContent(ui, SuggestActions()) } } }
        repeat(6) { compose.onNode(hasScrollAction()).performTouchInput { swipe(androidx.compose.ui.geometry.Offset(20f, bottom - 40f), androidx.compose.ui.geometry.Offset(20f, top + 40f), 400) } }
        compose.onNodeWithText("Note 3 of 3").assertIsDisplayed()
    }

    @Test
    fun byIndex() {
        val ui = SuggestUi(listOf(NoteItem(NoteKind.Word, "기린", "giraffe"), NoteItem(NoteKind.Grammar, "-지만", "but"), NoteItem(NoteKind.Sentence, "같이 먹을까요?", "Shall we eat?")))
        compose.setContent { CompositionLocalProvider(LocalFrozenMotion provides true) { JustStudyTheme { NoteSuggestContent(ui, SuggestActions()) } } }
        compose.onNode(hasScrollAction()).performScrollToIndex(2)
        compose.onNodeWithText("Note 3 of 3").assertIsDisplayed()
    }
}

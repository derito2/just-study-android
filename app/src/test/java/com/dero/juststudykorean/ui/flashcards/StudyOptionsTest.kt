package com.dero.juststudykorean.ui.flashcards

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.db.FlashcardsEntity
import com.dero.juststudykorean.data.flashcards.StudyCard
import com.dero.juststudykorean.data.prefs.CardDirection
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** D0230-4: the study options wait in their sheet, and the lock leaves them over the card. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class StudyOptionsTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    private val card = StudyCard(FlashcardsEntity(2, null, "도서관", "library", "도서관", "library", null, null, null, 1, 2.5, 0, 0, 0, "1:4:0", null, null, null), true, CardDirection.KoToEn)

    @Test
    fun theLockLeavesTheOptionsOverTheCardAndPutsThemAway() {
        var pinned by mutableStateOf(false)
        var direction by mutableStateOf(CardDirection.KoToEn)
        compose.setContent {
            JustStudyTheme { StudyContent(StudyUi(loading = false, queue = listOf(card)), "Deck", direction, false, 90, {}, { direction = it }, {}, {}, {}, {}, pinned = pinned, onPinned = { pinned = it }) }
        }
        compose.onNodeWithText("Type the answer").assertDoesNotExist() // the first time: only the card
        compose.onNodeWithContentDescription("Study options").performClick()
        compose.onNodeWithText("Both").performClick()
        assertEquals("a change applies at once", CardDirection.Both, direction)
        compose.onNodeWithContentDescription("Keep the options on the card").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Tap the lock to keep them on the card.").assertDoesNotExist()
        compose.onNodeWithText("Type the answer").assertExists()
        compose.onNodeWithContentDescription("Hide the options").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Type the answer").assertDoesNotExist()
        compose.onNodeWithContentDescription("Study options").assertExists()
    }
}

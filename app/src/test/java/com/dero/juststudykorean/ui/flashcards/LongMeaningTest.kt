package com.dero.juststudykorean.ui.flashcards

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.db.FlashcardsEntity
import com.dero.juststudykorean.data.flashcards.StudyCard
import com.dero.juststudykorean.data.prefs.CardDirection
import com.dero.juststudykorean.korean.FsrsCard
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** D0238-4: a meaning that does not fit on the front of the card (English → Korean) is reached by scrolling; a short one does not scroll. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class LongMeaningTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    private fun range(meaning: String): Float {
        val card = StudyCard(
            FlashcardsEntity(1, null, "묘사하다", meaning, "묘사하다", meaning, null, null, null, 1, 2.5, 0, 0, 0, "1:4:0", null, null, null), true, CardDirection.EnToKo, FsrsCard(),
        )
        compose.setContent { JustStudyTheme { StudyContent(StudyUi(loading = false, queue = listOf(card)), "Deck", CardDirection.EnToKo, false, 90, {}, {}, {}, {}, {}, {}) } }
        val node = compose.onNode(hasScrollAction() and androidx.compose.ui.test.hasContentDescription("Card front"))
        val before = node.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
        node.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 100_000f) }
        compose.waitForIdle()
        val after = node.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
        assertEquals(before.maxValue(), after.value(), 1f)
        return before.maxValue()
    }

    @Test
    fun theWholeLongMeaningIsReached() = assertTrue(range("To describe something with many words that go on and on. ".repeat(9)) > 0f)

    @Test
    fun aShortMeaningStaysStill() = assertEquals(0f, range("To describe"), 0f)
}

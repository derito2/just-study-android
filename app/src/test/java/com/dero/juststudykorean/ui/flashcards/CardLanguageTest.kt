package com.dero.juststudykorean.ui.flashcards

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import org.robolectric.annotation.GraphicsMode
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.db.FlashcardsEntity
import com.dero.juststudykorean.data.flashcards.StudyCard
import com.dero.juststudykorean.data.prefs.CardDirection
import com.dero.juststudykorean.korean.FsrsCard
import com.dero.juststudykorean.korean.Rating
import com.dero.juststudykorean.ui.components.RatingButtons
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** A card [id] whose buttons are in Korean or in English. */
internal fun StudyCard.saying(korean: Boolean): StudyCard = (1L..100L).map { copy(card = card.copy(id = it)) }.first { koreanFor(it) == korean }

/** design/botones.md 4: each card's buttons are in one language, by chance, and it doesn't change under you. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class CardLanguageTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    private fun card(id: Long, reviews: Long = 0, last: Long? = null) = StudyCard(
        FlashcardsEntity(id, null, "근처", "near", "근처", "near", null, null, null, 1, 2.5, 0, reviews, 0, "1:4:0", null, null, null), reviews == 0L, CardDirection.KoToEn, FsrsCard(lastReview = last),
    )

    /** The app started again reads the same card and says the same: the numbers are fixed here, not compared with themselves. */
    @Test
    fun itOnlyDependsOnTheCardAndItsReview() {
        assertEquals(koreanFor(card(7)), koreanFor(card(7).copy(isNew = false, direction = CardDirection.EnToKo)))
        assertEquals(listOf(kotlin.random.Random(7L * 1_000_003 + 2 * 31 + 500).nextBoolean()), listOf(koreanFor(card(7, 2, 500))))
    }

    @Test
    fun bothLanguagesComeUp() {
        val korean = (1L..40L).count { koreanFor(card(it)) }
        assertTrue("$korean of 40 in Korean", korean in 10..30)
        val again = (0L..39L).count { koreanFor(card(7, it, 1_000 * it)) } // the same card, review after review
        assertTrue("$again of 40 in Korean", again in 10..30)
    }

    @Test
    fun neverTwoLanguagesAtOnceNorAChangeWhenItTurns() {
        var ui by mutableStateOf(StudyUi(loading = false, queue = listOf(card(1).saying(true))))
        compose.setContent { JustStudyTheme { StudyContent(ui, "Deck", CardDirection.KoToEn, false, 90, {}, {}, {}, {}, {}, {}) } }
        for (korean in listOf(true, false)) for (flipped in listOf(false, true)) {
            ui = ui.copy(queue = listOf(card(1).saying(korean)), flipped = flipped)
            val english = if (flipped) listOf("AGAIN", "HARD", "GOOD", "EASY") else listOf("SHOW ANSWER")
            for (word in english) compose.onAllNodesWithText(word, useUnmergedTree = true).assertCountEquals(if (korean) 0 else 1)
            // TalkBack always hears it in English, once.
            if (flipped) assertEquals(1, compose.onNodeWithContentDescription("Good, next review in", substring = true).said().size)
        }
    }

    private fun SemanticsNodeInteraction.said() = fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()

    @Test
    fun theTimeIsTogether() {
        var shown by mutableStateOf("10 min")
        compose.setContent { JustStudyTheme { RatingButtons(mapOf(Rating.Good to shown), {}, korean = false) } }
        for ((label, seen) in listOf("10 min" to "10min", "5 h" to "5h", "3 d" to "3d", "2 mo" to "2mo", "1 y" to "1y")) {
            shown = label
            compose.onAllNodesWithText(seen, useUnmergedTree = true).assertCountEquals(1)
        }
    }

    // D0233-2: with the text twice as big a rating gets smaller instead of breaking in two ("AGAI/N").
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE) // real text widths
    fun aRatingStaysWholeWithLargeText() {
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 2f)) {
                JustStudyTheme { RatingButtons(Rating.entries.associateWith { "15 min" }, {}, korean = false) }
            }
        }
        val texts = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes().map { n ->
            mutableListOf<TextLayoutResult>().also { n.config[SemanticsActions.GetTextLayoutResult].action?.invoke(it) }.single()
        }
        assertEquals(listOf("AGAIN", "15min", "HARD", "15min", "GOOD", "15min", "EASY", "15min"), texts.map { it.layoutInput.text.text })
        texts.forEach { assertTrue("${it.layoutInput.text.text}: one line, whole", it.lineCount == 1 && !it.hasVisualOverflow) }
    }
}

package com.dero.juststudykorean.ui.flashcards

import com.dero.juststudykorean.data.db.FlashcardsEntity
import com.dero.juststudykorean.data.flashcards.StudyCard
import com.dero.juststudykorean.data.prefs.CardDirection
import com.dero.juststudykorean.korean.FsrsCard
import com.dero.juststudykorean.korean.Rating
import com.dero.juststudykorean.korean.fsrsReview
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** D021-14: the buttons' labels come from FSRS at the chosen retention. */
class FsrsPreviewTest {
    private val t0 = 1_767_258_000_000L
    private val entity = FlashcardsEntity(7, null, "학교", "school", "학교", "school", null, null, null, 1, 2.5, 48, 1, t0, null, null, t0, null)
    private fun card(state: FsrsCard) = StudyCard(entity, false, CardDirection.KoToEn, state)

    @Test
    fun aNewCardShowsTheTenMinuteStep() {
        val labels = preview(StudyCard(entity, true, CardDirection.KoToEn), 90, t0)
        assertEquals("10 min", labels[Rating.Again])
        assertEquals("15 min", labels[Rating.Hard])
        assertEquals("2 d", labels[Rating.Good])
    }

    @Test
    fun retentionChangesTheLabels() {
        var state = fsrsReview(FsrsCard(), Rating.Good, t0).card
        state = fsrsReview(state, Rating.Good, t0 + 2 * 86_400_000L).card
        val at = t0 + 12 * 86_400_000L
        val low = preview(card(state), 85, at)
        val high = preview(card(state), 95, at)
        assertNotEquals(low[Rating.Good], high[Rating.Good])
        assertEquals("10 min", high[Rating.Again])
    }
}

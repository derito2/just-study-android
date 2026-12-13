package com.dero.juststudykorean.ui.components

import com.dero.juststudykorean.data.flashcards.Deck
import com.dero.juststudykorean.data.flashcards.LastCard
import org.junit.Assert.assertEquals
import org.junit.Test

/** D0202-14: Beom's pose on a deck, by its state, in this order. */
class DeckPoseTest {
    private val seen = LastCard("학교", "school")
    private fun deck(last: LastCard?, due: Int, available: Int) = Deck(1, false, false, emptyList(), "Made up", 10, 0, 0, due, available, null, last, null)

    @Test
    fun poseFollowsTheDeck() {
        assertEquals(DeckPose.Curious, deckPose(deck(null, due = 3, available = 5))) // never studied wins over due
        assertEquals(DeckPose.Wave, deckPose(deck(seen, due = 3, available = 5)))
        assertEquals(DeckPose.Lurk, deckPose(deck(seen, due = 0, available = 2)))
        assertEquals(DeckPose.Rest, deckPose(deck(seen, due = 0, available = 0)))
    }
}

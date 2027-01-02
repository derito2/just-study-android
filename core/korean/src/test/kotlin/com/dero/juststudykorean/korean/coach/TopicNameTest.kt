package com.dero.juststudykorean.korean.coach

import com.dero.juststudykorean.korean.Chunk
import org.junit.Assert.assertEquals
import org.junit.Test

/** D0239-1: under a title that says nothing, the topic is the PDF's name. */
class TopicNameTest {
    private fun name(topic: String, file: String = "My_Korean_Words_2.pdf") = topicName(Chunk(1, file, 1, 0, topic, topic, "vocabulary", "mixed", "물 = Water"))

    @Test
    fun aGenericTitleIsThePdf() {
        for (t in listOf("Vocabulary", "vocabulary", "Words", "Sentences", "Grammar", "Particles", "Particles 3", "Vocabulary 12", "Words 1–25", "General")) assertEquals(t, "My Korean Words 2", name(t))
    }

    @Test
    fun aTitleOfYoursStays() {
        for (t in listOf("Food", "Vocabulary: travel", "Sentences from dramas", "3. -는 동안", "Grammar: week 14", "Passwords")) assertEquals(t, name(t))
    }

    @Test
    fun theNameHasNoExtensionAndKeepsItsDashes() {
        assertEquals("Extra Unit1 Lessons 1-25", name("Vocabulary", "Extra_Unit1_Lessons_1-25.pdf"))
        assertEquals("v1.2 notes", name("Words", "v1.2_notes.pdf"))
    }
}

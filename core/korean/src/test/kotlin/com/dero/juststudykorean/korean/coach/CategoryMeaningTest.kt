package com.dero.juststudykorean.korean.coach

import org.junit.Assert.assertEquals
import org.junit.Test

/** D0238-1: a word is in a category for what its whole meaning says, not for one of its words. */
class CategoryMeaningTest {
    private fun wrong(vararg cases: Pair<String, String>) = cases.mapNotNull { (meaning, expected) ->
        val got = CATEGORIES.keys.filter { belongs(it, meaning) }.joinToString(",")
        if (got == expected) null else "$meaning: $got (expected: $expected)"
    }

    @Test fun oneWordOfTheMeaningIsNotEnough() = assertEquals(
        emptyList<String>(),
        wrong(
            *listOf(
                "upset stomach", "On the other hand", "To fall down", "To fall; To drop", "blood pressure", "yellow dust", "Hair salon", "Rice cooker",
                "water purifier", "To step back", "To go back", "As one wishes", "Phone number", "To be the only one", "Counter for books",
                "Gas station", "Fire station", "Post office", "head office", "Karaoke room", "Going to work", "night view", "To change clothes",
            ).map { it to "" }.toTypedArray(),
        ),
    )

    @Test fun theWholeMeaningStays() = assertEquals(
        emptyList<String>(),
        wrong(
            "Younger sibling" to "family", "Older brother (said by a male)" to "family", "Rice cake" to "food", "Every day" to "days",
            "The day after tomorrow" to "days", "Day off; Holiday" to "days", "These days; Lately" to "days", "Two days" to "days",
            "heavy rain" to "weather", "Rainy season (monsoon)" to "weather", "Living room" to "house", "Dining table" to "house",
            "Dress shoes" to "clothes", "T-shirt" to "clothes", "White (color)" to "colors", "To be red" to "colors", "Part-time job" to "jobs",
            "Office worker" to "jobs", "Transportation card" to "transportation", "Belly button" to "body", "Instant noodles" to "food", "First" to "numbers",
        ),
    )

    @Test fun aVerbIsNotItsNoun() = assertEquals(
        emptyList<String>(),
        wrong(
            "To get angry" to "emotions", "To be afraid; To fear" to "emotions", "To cry" to "emotions", "To rain" to "weather",
            "To transfer" to "transportation", "To fish" to "", "To book" to "", "To close eyes" to "",
        ),
    )

    @Test fun theParenthesisSaysWhichOne() = assertEquals(
        emptyList<String>(),
        wrong(
            "Fish (food)" to "food", "Fish (living)" to "animals", "Second (time)" to "", "Back (of the body)" to "body", "Salt (of the earth)" to "",
            "Work (of art)" to "", "To be hot (weather)" to "weather", "To be hot (things)" to "", "Scarf (winter)" to "clothes",
            "To be cool" to "weather", "To be cool; Trendy" to "", "Cold/Flu" to "",
        ),
    )
}

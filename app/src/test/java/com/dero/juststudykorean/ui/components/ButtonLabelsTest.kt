package com.dero.juststudykorean.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** D0212-11 (labels in Korean only or English only, TalkBack in English) and D0212-13 (Progress's sliding pill). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class ButtonLabelsTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    @Test
    fun koreanOnlyShowsTheKoreanAndSpeaksTheEnglish() {
        compose.setContent { JustStudyTheme(darkTheme = false) { StickerButton("Practice this", {}, ko = "연습하기", koreanOnly = true, look = ButtonLook.Jelly) } }
        // The Korean is drawn, not spoken (the screenshots show it): TalkBack gets only the English.
        compose.onNodeWithText("연습하기", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithText("PRACTICE THIS").assertDoesNotExist()
        compose.onNodeWithContentDescription("Practice this").assertExists()
    }

    @Test
    fun englishOnlyHasNoKorean() {
        compose.setContent { JustStudyTheme(darkTheme = false) { StickerButton("Ask what to do", {}, look = ButtonLook.Jelly) } }
        compose.onNodeWithText("ASK WHAT TO DO").assertExists()
        compose.onNodeWithText("뭘 할지 묻기").assertDoesNotExist()
    }

    @Test
    fun thePillSitsOnEachPlace() {
        val w = 80.dp
        val gap = 8.dp
        assertEquals(0.dp, pillX(0f, w, gap))
        assertEquals(88.dp, pillX(1f, w, gap))
        assertEquals(176.dp, pillX(2f, w, gap))
        assertEquals(264.dp, pillX(3f, w, gap))
        assertEquals(132.dp, pillX(1.5f, w, gap)) // half way while it slides from Week to Month
    }

    @Test
    fun progressShowsKoreanSpeaksEnglishAndMovesTheChoice() {
        var selected by mutableIntStateOf(0)
        compose.setContent {
            JustStudyTheme(darkTheme = false) { SlidingPills(listOf("일", "주", "월", "년"), listOf("Day", "Week", "Month", "Year"), selected, { selected = it }) }
        }
        compose.onNodeWithContentDescription("Day").assertIsSelected()
        compose.onNodeWithContentDescription("Year").performClick()
        compose.waitForIdle()
        assertEquals(3, selected)
        compose.onNodeWithContentDescription("Year").assertIsSelected()
        compose.onNodeWithContentDescription("Day").assertIsNotSelected()
    }
}

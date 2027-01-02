package com.dero.juststudykorean.ui.music

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.korean.ai.MusicAction
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** D0241-4: a failed analysis asks for a shorter selection only when there is one: several lines. Invented lyrics. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class AnalysisFailedTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    private fun failed(first: Int, last: Int, word: String?) = compose.setContent {
        JustStudyTheme { AnalysisSheet(AnalysisUi(first, last, word, "\"우산\"", false, tab = MusicAction.Words, tabs = mapOf(MusicAction.Words to TabState.Failed)), AnalysisActions()) }
    }

    @Test
    fun oneWordCannotBeShorter() {
        failed(1, 1, "우산")
        compose.onAllNodesWithText("shorter", substring = true).assertCountEquals(0)
        compose.onNodeWithText("Couldn't analyze this text. Try again.").assertExists()
    }

    @Test
    fun severalLinesCan() {
        failed(1, 3, null)
        compose.onNodeWithText("Couldn't analyze this text. Try a shorter selection.").assertExists()
    }
}

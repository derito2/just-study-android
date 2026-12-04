package com.dero.juststudykorean.ui.components.speech

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.korean.speech.SpokenComparison
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** GA-20 (Speak It): Listen sits on the right of Your notes' word, in its row and centred on it. Invented words. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class ComparisonLayoutTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    @Test
    fun listenBesideTheNotesWord() {
        val cmp = SpokenComparison("사가", "사과", false, listOf(1), listOf(1))
        compose.setContent {
            CompositionLocalProvider(LocalFrozenMotion provides true) { JustStudyTheme { Comparison(cmp, null, voiceReady = true, onListen = {}, showMatch = false, listenBeside = true) } }
        }
        val word = compose.onNodeWithText("사과").fetchSemanticsNode().boundsInRoot
        val listen = compose.onNodeWithContentDescription("Listen").fetchSemanticsNode().boundsInRoot
        assertTrue("Listen right of the word", listen.left >= word.right)
        assertEquals(word.center.y, listen.center.y, 40f) // its button's centre, on the word's line (the label sits a little above the button's middle)
    }
}

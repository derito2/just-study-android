package com.dero.juststudykorean.ui.listening

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.korean.listening.LabSentence
import com.dero.juststudykorean.korean.listening.ListenMode
import com.dero.juststudykorean.ui.components.speech.SpeakingUi
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Beta round (2026-11-29): Hands-free said Resume before it had ever started. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class HandsFreeButtonTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    private val hands = ListeningUi(loading = false, mode = ListenMode.HandsFree, items = listOf(LabSentence("w:근처", "근처", "near")))

    private fun label(ui: ListeningUi): String {
        compose.setContent { CompositionLocalProvider(LocalFrozenMotion provides true) { JustStudyTheme { ListeningContent(ui, SpeakingUi(), false, voiceReady = true, permissionNeeded = false) } } }
        return listOf("Start", "Pause", "Resume", "Done").single { compose.onAllNodesWithContentDescription(it).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun beforeItStartsItSaysStart() = check("Start", label(hands))
    @Test fun runningItSaysPause() = check("Pause", label(hands.copy(running = true, begun = true)))
    @Test fun pausedItSaysResume() = check("Resume", label(hands.copy(begun = true)))

    /** Beta round B-10: the number on top is the list it goes through; once through, Done. */
    private fun shows(ui: ListeningUi, text: String) {
        compose.setContent { CompositionLocalProvider(LocalFrozenMotion provides true) { JustStudyTheme { ListeningContent(ui, SpeakingUi(), false, voiceReady = true, permissionNeeded = false) } } }
        compose.onAllNodesWithText(text, ignoreCase = true).assertCountEquals(1)
    }

    @Test fun theNumberIsTheList() = shows(hands.copy(items = hands.items + LabSentence("w:가다", "가다", "to go")), "2 cards due · not rated here")
    @Test fun hardWordsSaySo() = shows(hands.copy(hard = true), "1 hard word · not rated here")
    @Test fun onceThroughItSaysDone() = check("Done", label(hands.copy(begun = true, done = true)))

    private fun check(expected: String, actual: String) = org.junit.Assert.assertEquals(expected, actual)
}

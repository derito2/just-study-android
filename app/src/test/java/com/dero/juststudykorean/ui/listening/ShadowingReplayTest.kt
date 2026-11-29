package com.dero.juststudykorean.ui.listening

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.korean.listening.LabSentence
import com.dero.juststudykorean.korean.listening.ListenMode
import com.dero.juststudykorean.ui.components.speech.SpeakPhase
import com.dero.juststudykorean.ui.components.speech.SpeakingUi
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Beta round (2026-11-29): Shadowing played the sentence once and had no way to hear it again. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class ShadowingReplayTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    private val ui = ListeningUi(loading = false, mode = ListenMode.Shadowing, items = listOf(LabSentence("s:1", "학교에 가요.", "I go to school.")))

    private fun show(speaking: SpeakingUi, onReplay: () -> Unit) = compose.setContent {
        CompositionLocalProvider(LocalFrozenMotion provides true) { JustStudyTheme { ListeningContent(ui, speaking, false, voiceReady = true, permissionNeeded = false, onReplay = onReplay) } }
    }

    @Test
    fun replaySaysTheSentenceAgain() {
        var replays = 0
        show(SpeakingUi()) { replays++ }
        compose.onNodeWithContentDescription("Replay").performClick()
        assertEquals(1, replays)
    }

    @Test
    fun notWhileTheMicrophoneListens() { // the recognizer would hear the phone's voice
        show(SpeakingUi(phase = SpeakPhase.Listening)) {}
        compose.onNodeWithContentDescription("Replay").assertIsNotEnabled()
    }
}

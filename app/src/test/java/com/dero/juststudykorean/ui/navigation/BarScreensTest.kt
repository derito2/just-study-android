package com.dero.juststudykorean.ui.navigation

import com.dero.juststudykorean.ui.testing.finish
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.audio.KoreanVoice
import com.dero.juststudykorean.data.audio.VoiceState
import com.dero.juststudykorean.data.documents.DocumentFiles
import com.dero.juststudykorean.data.reader.ReaderRepository
import com.dero.juststudykorean.data.teacher.TeacherService
import com.dero.juststudykorean.ui.calendar.CalendarContent
import com.dero.juststudykorean.ui.calendar.CalendarUi
import com.dero.juststudykorean.ui.components.speech.SpeakingUi
import com.dero.juststudykorean.ui.grammar.GrammarContent
import com.dero.juststudykorean.ui.grammar.GrammarUi
import com.dero.juststudykorean.ui.grammarlab.GrammarLabContent
import com.dero.juststudykorean.ui.grammarlab.GrammarLabUi
import com.dero.juststudykorean.ui.listening.ListeningContent
import com.dero.juststudykorean.ui.listening.ListeningUi
import com.dero.juststudykorean.ui.mistakes.MistakesContent
import com.dero.juststudykorean.ui.mistakes.MistakesUi
import com.dero.juststudykorean.ui.music.MusicActions
import com.dero.juststudykorean.ui.music.MusicContent
import com.dero.juststudykorean.ui.music.MusicUi
import com.dero.juststudykorean.ui.notes.NotesActions
import com.dero.juststudykorean.ui.notes.NotesContent
import com.dero.juststudykorean.ui.notes.NotesUi
import com.dero.juststudykorean.ui.reader.ReaderScreen
import com.dero.juststudykorean.ui.reader.ReaderViewModel
import com.dero.juststudykorean.ui.testing.FakeKoreanVoices
import com.dero.juststudykorean.ui.testing.GoldenApp
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.testing.idleUntil
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.YearMonth

/** D022-2: a screen with the bar has no arrow, except the Reader with a document open. Settings and Quiz Guide: in their own tests. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class BarScreensTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    private class CountingVoice : KoreanVoice {
        override val state = MutableStateFlow(VoiceState.Ready)
        var stops = 0
        override var onInterrupted: (() -> Unit)? = null
        override suspend fun speak(text: String, rate: Float) = Unit
        override fun stop() { stops++ }
        override fun release() = Unit
    }

    private var app: GoldenApp? = null

    @After
    fun close() { app?.close() }

    private fun arrow(exists: Boolean) = compose.onNodeWithContentDescription("Back").run { if (exists) assertExists() else assertDoesNotExist() }

    @Test
    fun noArrowWithTheBar() {
        val screens = listOf<Pair<String, @Composable () -> Unit>>(
            "Grammar" to { GrammarContent(GrammarUi(), {}, {}, {}, {}, {}, {}) },
            "Calendar" to { CalendarContent(CalendarUi(YearMonth.of(2026, 11), LocalDate.of(2026, 11, 8)), {}, {}, {}, {}, {}) },
            "Listening Lab" to { ListeningContent(ListeningUi(), SpeakingUi(), false, voiceReady = true, permissionNeeded = false, onBack = null) },
            "Grammar Lab" to { GrammarLabContent(GrammarLabUi(), false, false, null, {}, {}, {}, {}, {}, {}, {}, {}, {}) },
            "My Mistakes" to { MistakesContent(MistakesUi(), {}, {}, {}) },
            "Music Study" to { MusicContent(MusicUi(), MusicActions()) },
            "Notes" to { NotesContent(NotesUi(), false, NotesActions()) },
        )
        var shown by mutableStateOf(screens.first())
        compose.setContent { CompositionFrozen { shown.second() } }
        for (s in screens) {
            shown = s
            compose.waitForIdle()
            compose.onNodeWithText(s.first).assertExists()
            arrow(false)
        }
    }

    // Opened from My Mistakes or Notes: without the bar, so they keep their arrow.
    @Test
    fun openedFromAnotherScreenTheyKeepTheirArrow() {
        var back = 0
        var lab by mutableStateOf(false)
        compose.setContent {
            CompositionFrozen {
                if (lab) GrammarLabContent(GrammarLabUi(), false, false, { back++ }, {}, {}, {}, {}, {}, {}, {}, {}, {})
                else ListeningContent(ListeningUi(), SpeakingUi(), false, voiceReady = true, permissionNeeded = false, onBack = { back++ })
            }
        }
        compose.onNodeWithContentDescription("Back").performClick()
        lab = true
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(2, back)
    }

    @Test
    fun theReaderHasAnArrowOnlyWithADocumentAndTheIconGoesToTheList() {
        val golden = GoldenApp().also { app = it }
        val voice = CountingVoice()
        val vm = ReaderViewModel(ReaderRepository(golden.db, DocumentFiles(golden.context), golden.flashcards, TeacherService(golden.db)), FakeKoreanVoices(golden.context, voice), ai = null)
        val taps = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        var back = 0
        var open by mutableStateOf(true)
        compose.setContent { CompositionFrozen { if (open) ReaderScreen(null, onBack = { back++ }, bar = true, reselected = taps, vm = vm) } }
        fun choose() {
            idleUntil { compose.waitForIdle(); vm.state.value.documents.isNotEmpty() }
            vm.choose(vm.state.value.documents.first())
            idleUntil { vm.state.value.document != null }
            compose.waitForIdle()
        }
        idleUntil { !vm.state.value.loading }
        compose.waitForIdle()
        arrow(false)
        choose()
        arrow(true)
        compose.onNodeWithContentDescription("Back").performClick()
        assertNull(vm.state.value.document)
        assertEquals("the arrow never leaves the Reader", 0, back)
        choose()
        taps.tryEmit(Unit)
        compose.waitForIdle()
        assertNull(vm.state.value.document)
        arrow(false)
        // Another destination and back: the document is still open, and the voice stopped.
        choose()
        val stops = voice.stops
        open = false
        compose.waitForIdle()
        assertTrue(voice.stops > stops)
        open = true
        compose.waitForIdle()
        assertNotNull(vm.state.value.document)
        arrow(true)
        vm.finish()
    }

    @Composable
    private fun CompositionFrozen(content: @Composable () -> Unit) =
        androidx.compose.runtime.CompositionLocalProvider(LocalFrozenMotion provides true) { JustStudyTheme(darkTheme = false) { content() } }
}

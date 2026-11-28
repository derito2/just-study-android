package com.dero.juststudykorean.ui.music

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.audio.KoreanVoice
import com.dero.juststudykorean.data.audio.VoiceState
import com.dero.juststudykorean.data.documents.DocumentFiles
import com.dero.juststudykorean.data.music.SongProgress
import com.dero.juststudykorean.data.music.SongRepository
import com.dero.juststudykorean.data.music.SongSource
import com.dero.juststudykorean.data.reader.ReaderRepository
import com.dero.juststudykorean.data.teacher.TeacherService
import com.dero.juststudykorean.korean.music.LyricLine
import com.dero.juststudykorean.ui.testing.FakeKoreanVoices
import com.dero.juststudykorean.ui.testing.GoldenApp
import com.dero.juststudykorean.ui.testing.idleUntil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** design/music.md 4: the song reader. Invented lyrics only (D12-8). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class MusicReaderViewModelTest {
    private class SilentVoice : KoreanVoice {
        override val state = MutableStateFlow(VoiceState.Ready)
        val said = mutableListOf<String>()
        override var onInterrupted: (() -> Unit)? = null
        override suspend fun speak(text: String, rate: Float) { said += text }
        override fun stop() = Unit
        override fun release() = Unit
    }

    private val app = GoldenApp()
    private val songs = SongRepository(app.db, app.clock)
    private val voice = SilentVoice()
    private val reader = ReaderRepository(app.db, DocumentFiles(app.context), app.flashcards, TeacherService(app.db))
    private val id = runBlocking { songs.create("Rain Song", "Test Artist", null, SongSource.Paste, (1..6).map { LyricLine("비가 와요 $it") }) }

    @After
    fun close() = app.close()

    private fun vm() = MusicReaderViewModel(songs, reader, app.prefs, FakeKoreanVoices(app.context, voice)).also {
        it.open(id)
        idleUntil { !it.state.value.loading }
    }

    @Test
    fun openingShowsTheSongAndDatesTheOpening() {
        val ui = vm().state.value
        assertEquals("Rain Song" to "Test Artist", ui.title to ui.artist)
        assertEquals(6, ui.lines.size)
        assertEquals(app.clock.now().toEpochMilli(), runBlocking { songs.song(id)!!.openedAt })
    }

    @Test
    fun selectingLines() {
        val m = vm()
        m.longPress(1)
        m.tapLine(3)
        assertEquals(1..3, m.state.value.selection)
        m.tapLine(5)
        assertTrue("1..5 is five lines", m.state.value.tooMany)
        assertEquals(1..3, m.state.value.selection)
        m.tapLine(2)
        assertEquals(1..2, m.state.value.selection)
        m.clearSelection()
        assertNull(m.state.value.selection)
    }

    @Test
    fun theFontSizeIsRemembered() {
        val m = vm()
        assertEquals(16, m.state.value.fontSize)
        m.font(+1); m.font(+1)
        assertEquals(20, m.state.value.fontSize)
        idleUntil { runBlocking { app.prefs.musicFontSize.first() } == 20 }
        assertEquals(20, vm().state.value.fontSize)
    }

    @Test
    fun yourTranslationShowsUnderTheLineAndCountsAsReviewed() {
        val m = vm()
        m.saveTranslation(2, "  It rains  ")
        idleUntil { m.state.value.lines[2].userTranslation != null }
        assertEquals("It rains", m.state.value.lines[2].userTranslation)
        assertEquals(SongProgress(1, 6), m.state.value.progress)
        assertNotNull(m.state.value.lines[2].reviewedAt)
    }

    @Test
    fun tappingAWordOpensTheReadersSheet() {
        val m = vm()
        m.tapWord("비가")
        idleUntil { m.state.value.gloss != null }
        m.speakWord()
        idleUntil { voice.said.isNotEmpty() }
        assertEquals("비가", voice.said.last())
        m.closeSheet()
        assertNull(m.state.value.gloss)
    }
}

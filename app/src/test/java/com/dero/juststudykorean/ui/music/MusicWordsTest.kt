package com.dero.juststudykorean.ui.music

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.audio.KoreanVoice
import com.dero.juststudykorean.data.audio.VoiceState
import com.dero.juststudykorean.data.documents.DocumentFiles
import com.dero.juststudykorean.data.music.SongRepository
import com.dero.juststudykorean.data.music.SongSource
import com.dero.juststudykorean.data.music.SongWordsRepository
import com.dero.juststudykorean.data.reader.ReaderRepository
import com.dero.juststudykorean.data.teacher.TeacherService
import com.dero.juststudykorean.korean.music.LyricLine
import com.dero.juststudykorean.ui.testing.FakeKoreanVoices
import com.dero.juststudykorean.ui.testing.GoldenApp
import com.dero.juststudykorean.ui.testing.idleUntil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** design/music.md 6: Save to Your Cards and Song Words. Invented lyrics (D12-8). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class MusicWordsTest {
    private class Silent : KoreanVoice {
        override val state = MutableStateFlow(VoiceState.Ready)
        override var onInterrupted: (() -> Unit)? = null
        override suspend fun speak(text: String, rate: Float) = Unit
        override fun stop() = Unit
        override fun release() = Unit
    }

    private val app = GoldenApp()
    private val songs = SongRepository(app.db, app.clock)
    private val words = SongWordsRepository(app.db, app.flashcards)
    private val id = runBlocking { songs.create("Rain Song", null, null, SongSource.Paste, listOf(LyricLine("노란 우산을 들고 가요"), LyricLine("창문 밖을 봐요"))) }

    @After
    fun close() = app.close()

    private fun reader() = MusicReaderViewModel(
        songs, ReaderRepository(app.db, DocumentFiles(app.context), app.flashcards, TeacherService(app.db)), app.prefs,
        FakeKoreanVoices(app.context, Silent()), ai = null, songWords = words,
    ).also { it.open(id); idleUntil(30_000) { !it.state.value.loading } }

    @Test
    fun withoutConfirmingNothingIsSaved() {
        val m = reader()
        m.longPress(0); m.analyze()
        idleUntil(30_000) { m.state.value.analysis != null }
        m.startSave("들고", "들다", "to hold")
        idleUntil(30_000) { m.state.value.saveWord != null }
        m.cancelSave()
        assertNull(m.state.value.saveWord)
        assertTrue(runBlocking { words.all() }.isEmpty())
    }

    @Test
    fun theMeaningSavedIsTheEditedOneAndKoreanKeepsOnlyHangul() {
        val m = reader()
        m.longPress(0); m.analyze()
        idleUntil(30_000) { m.state.value.analysis != null }
        m.startSave("들고", "들다", "to hold")
        idleUntil(30_000) { m.state.value.saveWord != null }
        m.setSaveKorean("들다 deul-da")
        m.setSaveMeaning("to carry, to hold up")
        assertEquals("only Hangul is kept (a space stays while you type)", "들다", m.state.value.saveWord!!.korean.trim())
        m.confirmSave()
        idleUntil(30_000) { m.state.value.saved != null }
        assertEquals("Saved to Songs.", m.state.value.saved)
        val row = runBlocking { words.all() }.single()
        assertEquals(Triple("들다", "to carry, to hold up", "Rain Song"), Triple(row.korean, row.meaning, row.songTitle))
    }

    @Test
    fun aWordAlreadyInYourCardsSaysSo() {
        val existing = runBlocking { app.db.flashcardsDao().all().first().koreanWord }
        val m = reader()
        m.longPress(0); m.analyze()
        idleUntil(30_000) { m.state.value.analysis != null }
        m.startSave(existing, null, "anything")
        idleUntil(30_000) { m.state.value.saveWord != null }
        assertTrue(m.state.value.saveWord!!.already)
    }

    @Test
    fun songWordsListsStudiesAndRemovesWithUndo() {
        val card = runBlocking { words.save(id, 0, "들다", "to hold")!! }
        val vm = MusicWordsViewModel(words).also { it.load(); idleUntil(30_000) { !it.state.value.loading } }
        assertEquals(listOf("들다"), vm.state.value.words.map { it.korean })
        assertEquals(runBlocking { words.songsDeck() }, vm.state.value.deckId)
        vm.remove(card)
        idleUntil(30_000) { vm.state.value.words.isEmpty() && vm.state.value.undo != null }
        vm.undo()
        idleUntil(30_000) { vm.state.value.words.size == 1 }
    }
}

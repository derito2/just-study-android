package com.dero.juststudykorean.ui.music

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.ai.AppForeground
import com.dero.juststudykorean.ai.NanoGate
import com.dero.juststudykorean.ai.NanoModel
import com.dero.juststudykorean.ai.NanoState
import com.dero.juststudykorean.ai.NanoStatus
import com.dero.juststudykorean.data.audio.KoreanVoice
import com.dero.juststudykorean.data.audio.VoiceState
import com.dero.juststudykorean.data.documents.DocumentFiles
import com.dero.juststudykorean.data.music.MusicAi
import com.dero.juststudykorean.data.music.SongRepository
import com.dero.juststudykorean.data.music.SongSource
import com.dero.juststudykorean.data.reader.ReaderRepository
import com.dero.juststudykorean.data.teacher.TeacherService
import com.dero.juststudykorean.korean.ai.MusicAction
import com.dero.juststudykorean.korean.music.LyricLine
import com.dero.juststudykorean.ui.testing.FakeKoreanVoices
import com.dero.juststudykorean.ui.testing.GoldenApp
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/** design/music.md 5: the analysis sheet's tabs, cache, states and context. Invented lyrics (D12-8). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class MusicAnalysisTest {
    private class Fake(val status: NanoStatus = NanoStatus.Available, val hang: CompletableDeferred<Unit>? = null) : NanoModel {
        val asked = mutableListOf<String>()
        override suspend fun status() = status
        override fun download() = emptyFlow<NanoStatus>()
        override suspend fun generate(system: String, prompt: String, maxTokens: Int, temperature: Float?): String {
            hang?.await()
            asked += prompt
            return when {
                "Reply with these headings" in prompt -> "Meaning: It is raining today.\nTone: Calm and quiet.\nHow Korean and English combine: The English sets the day and the Korean says it rains.\nOther readings: None\nCertainty: The rain is sure from the words."
                "Translate the song text" in prompt -> "Literal: rain comes\nNatural: It is raining."
                "Explain the Korean grammar" in prompt -> "- The particle marks the subject of the line here.\n- The ending is the polite present tense."
                "List at most 5" in prompt -> "- rainy day (rainy day): a day with rain — it sets the time"
                else -> "Explanation: The line says that it is raining, in a calm and polite way."
            }
        }
    }

    private class Silent : KoreanVoice {
        override val state = MutableStateFlow(VoiceState.Ready)
        override var onInterrupted: (() -> Unit)? = null
        override suspend fun speak(text: String, rate: Float) = Unit
        override fun stop() = Unit
        override fun release() = Unit
    }

    private val app = GoldenApp()
    private val songs = SongRepository(app.db, app.clock)
    private val lines = listOf("작은 고양이가 걸어요", "on a rainy day 비가 와요", "노란 우산을 들고 가요", "창문 밖을 봐요")
    private val id = runBlocking { songs.create("Rain Song", null, null, SongSource.Paste, lines.map { LyricLine(it) }) }

    @After
    fun close() { app.close(); AppForeground.visible = false }

    private fun idle(done: () -> Boolean) {
        val end = System.currentTimeMillis() + 30_000
        while (!done()) {
            check(System.currentTimeMillis() < end) { "timed out: " + gate?.lastResult + " " + last?.state?.value?.analysis?.tabs?.keys }
            shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofMillis(10)); Thread.sleep(2) // the fake answers on another thread: give it real time before the 8 s deadline runs out
        }
    }

    private var last: MusicReaderViewModel? = null
    private var gate: NanoGate? = null

    private fun vm(model: Fake): MusicReaderViewModel {
        AppForeground.visible = true
        val state = NanoState(model).also { it.refresh() }
        runTest { state.status.first { it == model.status } }
        val reader = ReaderRepository(app.db, DocumentFiles(app.context), app.flashcards, TeacherService(app.db))
        return MusicReaderViewModel(songs, reader, app.prefs, FakeKoreanVoices(app.context, Silent()), MusicAi(NanoGate(model, state) { false }.also { gate = it }, songs)).also {
            last = it
            it.open(id)
            idle { !it.state.value.loading }
        }
    }

    private fun MusicReaderViewModel.tab(a: MusicAction) = state.value.analysis?.tabs?.get(a)

    @Test
    fun eachTabAsksOnceAndTheCacheAnswersAgain() {
        val model = Fake()
        val m = vm(model)
        m.longPress(1); m.tapLine(2)
        m.analyze()
        idle { m.tab(MusicAction.Meaning) is TabState.Ok }
        assertEquals("\"on a rainy day 비가 와요\"\n\"노란 우산을 들고 가요\"", m.state.value.analysis!!.quote)
        assertTrue("the opened analysis reviews its lines", m.state.value.lines.filter { it.position in 1..2 }.all { it.reviewedAt != null })
        m.setTab(MusicAction.Translation)
        idle { m.tab(MusicAction.Translation) is TabState.Ok }
        m.setTab(MusicAction.Meaning)
        assertEquals(2, model.asked.size)
        m.closeAnalysis()
        m.longPress(1); m.tapLine(2); m.analyze()
        idle { m.tab(MusicAction.Meaning) is TabState.Ok }
        assertEquals("song_analyses answers the second time", 2, model.asked.size)
    }

    @Test
    fun nearbyLinesChangeTheAnalysisAndAreRemembered() {
        val model = Fake()
        val m = vm(model)
        m.longPress(1); m.analyze()
        idle { m.tab(MusicAction.Meaning) is TabState.Ok }
        m.setContext(true)
        idle { m.tab(MusicAction.Meaning) is TabState.Ok && model.asked.size == 2 }
        assertTrue("before: \"작은 고양이가 걸어요\"" in model.asked.last())
        idle { runBlocking { app.prefs.musicContext.first() } }
    }

    @Test
    fun withoutNanoTheRulesStay() {
        val m = vm(Fake(NanoStatus.Unavailable))
        m.longPress(1); m.analyze()
        idle { m.tab(MusicAction.Meaning) == TabState.NoNano }
        assertTrue(m.state.value.analysis!!.rules.any { it.surface == "비가" })
    }

    @Test
    fun aWordAndCancel() {
        val hang = CompletableDeferred<Unit>()
        val m = vm(Fake(hang = hang))
        m.analyzeWord("우산을", 2)
        idle { m.tab(MusicAction.Meaning) == TabState.Loading }
        assertEquals("\"우산을\"", m.state.value.analysis!!.quote)
        m.cancel()
        assertEquals(TabState.Cancelled, m.tab(MusicAction.Meaning))
        hang.complete(Unit)
    }
}

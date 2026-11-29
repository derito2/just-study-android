package com.dero.juststudykorean.data.music

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.ai.AppForeground
import com.dero.juststudykorean.ai.NanoGate
import com.dero.juststudykorean.ai.NanoModel
import com.dero.juststudykorean.ai.NanoState
import com.dero.juststudykorean.ai.NanoStatus
import com.dero.juststudykorean.data.golden.GoldenDb
import com.dero.juststudykorean.korean.ai.MusicAction
import com.dero.juststudykorean.korean.ai.MusicSelection
import com.dero.juststudykorean.korean.music.LyricLine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** FASE_12_PLAN PR 4: Nano through NanoGate, cached in song_analyses, and its states. Invented lyrics (D12-8). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class MusicAiTest : GoldenDb() {
    private class Fake(var answer: String, var status: NanoStatus = NanoStatus.Available) : NanoModel {
        var calls = 0
        override suspend fun status() = status
        override fun download() = emptyFlow<NanoStatus>()
        override suspend fun generate(system: String, prompt: String, maxTokens: Int, temperature: Float?): String { calls++; return answer }
    }

    private val lines = listOf("작은 고양이가 걸어요", "on a rainy day 비가 와요", "노란 우산을 들고 가요")
    private val songs by lazy { SongRepository(db, clock) }
    private val song by lazy { runBlocking { songs.create("Rain Song", null, null, SongSource.Paste, lines.map { LyricLine(it) }) } }
    private val sel = MusicSelection(lines[1], null, null, emptyList())
    private val good = "Literal: on a rainy day, rain comes\nNatural: On a rainy day, it is raining."

    private fun ai(model: Fake, pdfs: Boolean = false): MusicAi {
        AppForeground.visible = true
        val state = NanoState(model).also { it.refresh() }
        runTest { state.status.first { it == model.status } }
        return MusicAi(NanoGate(model, state) { pdfs }, songs)
    }

    private fun ask(ai: MusicAi) = runBlocking { ai.analyze(song, 1, 1, null, MusicAction.Translation, false, sel, lines) }

    @Test
    fun anAnswerIsCachedAndReviewsItsLines() {
        val model = Fake(good)
        val m = ai(model)
        assertEquals(Analysis.Ok(good), ask(m))
        assertEquals(Analysis.Ok(good), ask(m))
        assertEquals("the second time comes from song_analyses", 1, model.calls)
        assertEquals(SongProgress(1, 3), runBlocking { songs.progress(song) })
        assertEquals(1, db.songAnalysesDao().let { runBlocking { it.count(song) } })
    }

    @Test
    fun aRejectedAnswerIsNeverShownNorCached() {
        val model = Fake("Literal only, with 눈이 내려요 invented here")
        assertEquals(Analysis.Failed, ask(ai(model)))
        assertEquals(0, runBlocking { db.songAnalysesDao().count(song) })
    }

    @Test
    fun withoutNanoOrWithAPdfInTheQueue() {
        assertEquals(Analysis.NoNano, ask(ai(Fake(good, NanoStatus.Unavailable))))
        assertEquals(Analysis.Busy, ask(ai(Fake(good), pdfs = true)))
        assertTrue(runBlocking { db.songAnalysesDao().count(song) } == 0)
    }
}

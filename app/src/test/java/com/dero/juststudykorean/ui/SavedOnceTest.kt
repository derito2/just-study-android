package com.dero.juststudykorean.ui

import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.coach.CoachEngine
import com.dero.juststudykorean.data.documents.DocumentFiles
import com.dero.juststudykorean.data.documents.DocumentIndexer
import com.dero.juststudykorean.data.games.GameContentProvider
import com.dero.juststudykorean.data.games.GameRepository
import com.dero.juststudykorean.data.games.SessionState
import com.dero.juststudykorean.data.listening.ListeningRepository
import com.dero.juststudykorean.data.music.SongRepository
import com.dero.juststudykorean.data.music.SongSource
import com.dero.juststudykorean.data.speech.SpeechEvent
import com.dero.juststudykorean.data.teacher.TeacherService
import com.dero.juststudykorean.korean.games.Outcome
import com.dero.juststudykorean.korean.games.RoundResult
import com.dero.juststudykorean.korean.listening.ListenMode
import com.dero.juststudykorean.korean.music.ImportedLyrics
import com.dero.juststudykorean.korean.music.LyricLine
import com.dero.juststudykorean.ui.components.speech.SpeakPhase
import com.dero.juststudykorean.ui.games.GamesViewModel
import com.dero.juststudykorean.ui.listening.ListeningViewModel
import com.dero.juststudykorean.ui.music.MusicDraft
import com.dero.juststudykorean.ui.music.MusicEditViewModel
import com.dero.juststudykorean.ui.teacher.TeacherViewModel
import com.dero.juststudykorean.ui.testing.FakeKoreanSpeech
import com.dero.juststudykorean.ui.testing.FakeKoreanVoice
import com.dero.juststudykorean.ui.testing.FakeKoreanVoices
import com.dero.juststudykorean.ui.testing.GoldenApp
import com.dero.juststudykorean.ui.testing.finish
import com.dero.juststudykorean.ui.testing.idleUntil
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** What you do is saved, and once (audit of Dec 28: A13 Shadowing, A15 Games, A16 Teacher, A14 Music). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class SavedOnceTest {
    private val app = GoldenApp()

    @After
    fun close() = app.close()

    private fun games(saved: SavedStateHandle = SavedStateHandle()) =
        GamesViewModel(GameContentProvider(app.db, app.notes, DocumentFiles(app.context)), GameRepository(app.db, app.clock), app.clock, app.prefs, saved, FakeKoreanVoices(app.context))

    @Test
    fun shadowingSavesEverySentence() {
        val speech = FakeKoreanSpeech()
        val repo = ListeningRepository(app.db, GameContentProvider(app.db, app.notes, DocumentFiles(app.context)), app.flashcards, app.clock, app.words)
        val vm = ListeningViewModel(repo, app.prefs, FakeKoreanVoices(app.context, FakeKoreanVoice()), speech)
        vm.setMode(ListenMode.Shadowing); vm.open()
        idleUntil { !vm.state.value.loading && vm.state.value.current != null }
        repeat(2) { n ->
            speech.script(SpeechEvent.Final(listOf(vm.state.value.current!!.korean), null))
            vm.tapMic()
            idleUntil { vm.speaking.value.phase == SpeakPhase.Compared }
            repeat(20) { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); Thread.sleep(10) }
            assertEquals("after sentence ${n + 1}", n + 1, runBlocking { app.db.listeningAttemptsDao().all() }.size)
            vm.next()
        }
    }

    @Test
    fun aSessionBackAfterAKillKeepsItsCounts() {
        val saved = SavedStateHandle(); val one = games(saved); one.start()
        idleUntil { one.state.value is SessionState.Playing }
        val a = (one.state.value as SessionState.Playing).round
        one.submit(RoundResult(Outcome.WON, 0, 2000, a.targets)); idleUntil { one.state.value is SessionState.Feedback }
        one.feedbackDone(); idleUntil { one.state.value is SessionState.Playing }
        val b = (one.state.value as SessionState.Playing).round
        one.submit(RoundResult(Outcome.LOST, 1, 2000, b.targets, b.targets)); idleUntil { one.state.value is SessionState.Feedback }
        one.feedbackDone(); idleUntil { one.state.value is SessionState.Playing && saved.get<String>("games_session")?.endsWith(":2") == true }
        val copy = SavedStateHandle(saved.keys().associateWith { saved.get<Any?>(it) })
        val two = games(copy); two.start()
        idleUntil { two.state.value is SessionState.Playing }
        assertEquals("same session", (one.state.value as SessionState.Playing).ref, (two.state.value as SessionState.Playing).ref)
        assertEquals("rounds, won, words to review", listOf(one.counts.value.rounds, one.counts.value.won, one.counts.value.failed.size), listOf(two.counts.value.rounds, two.counts.value.won, two.counts.value.failed.size))
    }

    @Test
    fun tryAgainWhileAnotherIsThinkingKeepsTheQuestion() {
        runBlocking { DocumentIndexer(app.db, app.clock, app.progress, app.notes, DocumentFiles(app.context)).rebuildIndex() }
        val vm = TeacherViewModel(TeacherService(app.db), CoachEngine(app.db, app.clock, app.progress, app.flashcards, app.notes), app.quiz, app.flashcards)
        vm.send("What does 사과 mean?")
        idleUntil { vm.state.value.exchanges.size == 1 && !vm.state.value.busy }
        val first = vm.state.value.exchanges[0].id
        vm.send("What does 우유 mean?")
        assertTrue(vm.state.value.busy)
        vm.retry(first) // the button of a failed one shows also now
        assertEquals("the question went away and was not sent", 2, vm.state.value.exchanges.size)
        idleUntil { !vm.state.value.busy } // not finish(): Teacher keeps watching for mistakes (D0232-1)
    }

    @Test
    fun savingTwiceMakesOneSong() {
        val songs = SongRepository(app.db, app.clock); val draft = MusicDraft()
        draft.lyrics = ImportedLyrics("Rain Song", null, listOf(LyricLine("작은 고양이가 걸어요"))); draft.source = SongSource.Paste
        val vm = MusicEditViewModel(songs, draft).also { it.load(null); idleUntil { !it.state.value.loading } }
        vm.save(); vm.save()
        idleUntil { vm.state.value.savedId != null }; vm.finish()
        assertEquals(1, runBlocking { app.db.songsDao().all() }.size)
    }
}

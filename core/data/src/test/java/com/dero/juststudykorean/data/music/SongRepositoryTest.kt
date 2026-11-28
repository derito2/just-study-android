package com.dero.juststudykorean.data.music

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.db.SongAnalysesEntity
import com.dero.juststudykorean.data.db.SongWordsEntity
import com.dero.juststudykorean.data.golden.GoldenDb
import com.dero.juststudykorean.korean.music.LyricLine
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** FASE_12_PLAN PR 1 task 2 on the golden base. Invented lyrics only (D12-8). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class SongRepositoryTest : GoldenDb() {
    private val repo by lazy { SongRepository(db, clock) }
    private val lines = listOf(LyricLine("작은 고양이가 걸어요"), LyricLine("on a rainy day 비가 와요"), LyricLine("노란 우산", stanzaBreak = true))

    private suspend fun analysis(songId: Long) = db.songAnalysesDao().insert(
        SongAnalysesEntity(db.songAnalysesDao().maxId() + 1, songId, 0, 1, null, "meaning", false, "music-3", "- A cat walks.", NOW.toEpochMilli()),
    )

    @Test
    fun createRenameFavoriteAndOpen() = runBlocking {
        val id = repo.create("Rain Song", "Test Artist", null, SongSource.Paste, lines)
        val song = repo.song(id)!!
        assertEquals(listOf("Rain Song", "Test Artist", null, "paste", false, null), listOf(song.title, song.artist, song.album, song.source, song.favorite, song.openedAt))
        assertEquals(lines, repo.lines(id).map { LyricLine(it.text, it.stanzaBreak) })
        assertEquals(listOf(0, 1, 2), repo.lines(id).map { it.position })

        repo.rename(id, "Rain Song (Live)", null, "Test Album")
        repo.setFavorite(id, true)
        repo.open(id)
        val after = repo.song(id)!!
        assertEquals(listOf("Rain Song (Live)", null, "Test Album", true, NOW.toEpochMilli()), listOf(after.title, after.artist, after.album, after.favorite, after.openedAt))
        assertEquals(listOf(id), repo.songs().map { it.id })
    }

    @Test
    fun replacingLinesKeepsYourTranslationsAndDropsTheStaleAnalyses() = runBlocking {
        val id = repo.create("Rain Song", null, null, SongSource.Txt, lines)
        repo.setTranslation(id, 1, "on a rainy day, it rains")
        repo.markReviewed(id, 1, 1)
        analysis(id)

        repo.replaceLines(id, listOf(LyricLine("새 줄"), lines[1], lines[2]))
        val now = repo.lines(id)
        assertEquals(listOf("새 줄", lines[1].text, "노란 우산"), now.map { it.text })
        assertEquals("on a rainy day, it rains", now[1].userTranslation)
        assertEquals(NOW.toEpochMilli(), now[1].reviewedAt)
        assertNull(now[0].userTranslation)
        assertEquals("positions moved: the cached analyses no longer match", 0, db.songAnalysesDao().count(id))
    }

    @Test
    fun progressCountsReviewedLines() = runBlocking {
        val id = repo.create("Rain Song", null, null, SongSource.Paste, lines)
        assertEquals(SongProgress(0, 3), repo.progress(id))
        repo.markReviewed(id, 0, 1)
        repo.markReviewed(id, 1, 1) // twice is once
        assertEquals(SongProgress(2, 3), repo.progress(id))
    }

    @Test
    fun deletingASongTakesItsLinesAndAnalysesButNeverTheCards() = runBlocking {
        val keep = repo.create("Other Song", null, null, SongSource.Paste, lines)
        val id = repo.create("Rain Song", null, null, SongSource.Pdf, lines)
        analysis(id)
        analysis(keep)
        val card = db.flashcardsDao().all().first().id
        db.songWordsDao().insert(SongWordsEntity(card, id, 1, NOW.toEpochMilli()))
        val cards = db.flashcardsDao().count()

        repo.delete(id)
        assertNull(repo.song(id))
        assertTrue(repo.lines(id).isEmpty())
        assertEquals(0, db.songAnalysesDao().count(id))
        assertEquals("the other song is untouched", 3 to 1, repo.lines(keep).size to db.songAnalysesDao().count(keep))
        assertEquals(cards, db.flashcardsDao().count())
        assertEquals("song_words stays: it shows (deleted song)", listOf(id), db.songWordsDao().all().map { it.songId })
    }
}

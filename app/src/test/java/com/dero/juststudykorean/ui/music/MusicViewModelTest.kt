package com.dero.juststudykorean.ui.music

import com.dero.juststudykorean.ui.testing.finish
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.music.SongRepository
import com.dero.juststudykorean.data.music.SongSource
import com.dero.juststudykorean.korean.music.LyricLine
import com.dero.juststudykorean.ui.testing.GoldenApp
import com.dero.juststudykorean.ui.testing.idleUntil
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** design/music.md 2: My Songs' filters, star, rename and delete. Invented lyrics only (D12-8). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class MusicViewModelTest {
    private val app = GoldenApp()
    private val songs = SongRepository(app.db, app.clock)

    @After
    fun close() = app.close()

    private val two = listOf(LyricLine("비가 와요"), LyricLine("노란 우산"))

    /** fresh: never opened; half: 1 of 2 reviewed; done: 2 of 2, favorite. */
    private fun seed(): Triple<Long, Long, Long> = runBlocking {
        val fresh = songs.create("Fresh Song", null, null, SongSource.Paste, two)
        val half = songs.create("Half Song", "Test Artist", null, SongSource.Txt, two)
        val done = songs.create("Done Song", null, null, SongSource.Pdf, two)
        songs.markReviewed(half, 0, 0)
        songs.markReviewed(done, 0, 1)
        songs.setFavorite(done, true)
        songs.open(half)
        Triple(fresh, half, done)
    }

    private fun vm() = MusicViewModel(songs, app.prefs).also { it.load(); idleUntil { !it.state.value.loading } }

    @Test
    fun filtersAndTheirOrder() {
        val (fresh, half, done) = seed()
        val m = vm()
        assertEquals("the last opened first, then the newest", listOf(half, done, fresh), m.state.value.songs.map { it.id })
        val counts = m.state.value.songs.associate { it.id to (it.reviewed to it.lines) }
        assertEquals(mapOf(fresh to (0 to 2), half to (1 to 2), done to (2 to 2)), counts)
        for ((f, ids) in listOf(SongFilter.Favorites to listOf(done), SongFilter.InProgress to listOf(half), SongFilter.Done to listOf(done), SongFilter.All to listOf(half, done, fresh))) {
            m.setFilter(f)
            idleUntil { m.state.value.filter == f }
            assertEquals(f.name, ids, m.state.value.songs.map { it.id })
        }
    }

    @Test
    fun theFilterIsRemembered() {
        seed()
        vm().apply { setFilter(SongFilter.Done) }.finish()
        assertEquals(SongFilter.Done.name, runBlocking { app.prefs.musicFilter.first() })
        assertEquals(SongFilter.Done, vm().state.value.filter)
    }

    @Test
    fun starRenameAndDelete() {
        val (fresh, half, _) = seed()
        val m = vm()
        m.toggleFavorite(fresh)
        idleUntil { m.state.value.songs.first { it.id == fresh }.favorite }
        m.rename(half, "  New Title ", " ", "Test Album")
        idleUntil { m.state.value.songs.any { it.title == "New Title" } }
        val renamed = runBlocking { songs.song(half)!! }
        assertEquals(listOf("New Title", null, "Test Album"), listOf(renamed.title, renamed.artist, renamed.album))
        m.delete(fresh)
        idleUntil { m.state.value.songs.none { it.id == fresh } }
        assertEquals(2, runBlocking { songs.songs() }.size)
    }

    @Test
    fun theImportBannerShowsOnceAndStaysThroughFilters() {
        seed()
        val draft = MusicDraft().apply { banner = "Added 3 songs." }
        val vm = MusicViewModel(songs, app.prefs, null, draft).also { it.load(); idleUntil { !it.state.value.loading } }
        assertEquals("Added 3 songs.", vm.state.value.banner)
        assertEquals(null, draft.banner)
        vm.setFilter(SongFilter.Done)
        idleUntil { vm.state.value.filter == SongFilter.Done }
        assertEquals("Added 3 songs.", vm.state.value.banner)
        vm.load() // D022: back from another destination
        vm.finish()
        assertEquals(null, vm.state.value.banner)
    }
}

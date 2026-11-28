package com.dero.juststudykorean.ui.music

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.music.SongRepository
import com.dero.juststudykorean.data.music.SongSource
import com.dero.juststudykorean.korean.music.ImportedLyrics
import com.dero.juststudykorean.korean.music.LyricLine
import com.dero.juststudykorean.ui.testing.GoldenApp
import com.dero.juststudykorean.ui.testing.idleUntil
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** design/music.md 3.2: the editor. Invented lyrics only (D12-8). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class MusicEditViewModelTest {
    private val app = GoldenApp()
    private val songs = SongRepository(app.db, app.clock)
    private val draft = MusicDraft()

    @After
    fun close() = app.close()

    private val lines = listOf(LyricLine("작은 고양이가 걸어요"), LyricLine("on a rainy day 비가 와요"), LyricLine("노란 우산", stanzaBreak = true))

    private fun vm(songId: Long?) = MusicEditViewModel(songs, draft).also { it.load(songId); idleUntil { !it.state.value.loading } }

    @Test
    fun aNewSongStartsFromTheDraftAndNeedsATitle() {
        draft.lyrics = ImportedLyrics(null, null, lines); draft.source = SongSource.Txt
        val m = vm(null)
        assertEquals(lines, m.state.value.lines)
        assertFalse("no title, no save", m.state.value.canSave)
        assertFalse(m.state.value.dirty)
        m.setTitle("Rain Song")
        assertTrue(m.state.value.canSave)
        assertTrue("a change asks before leaving", m.state.value.dirty)
        m.save()
        idleUntil { m.state.value.savedId != null }
        val song = runBlocking { songs.song(m.state.value.savedId!!)!! }
        assertEquals("Rain Song" to "txt", song.title to song.source)
        assertNull("the draft is used once", draft.lyrics)
    }

    @Test
    fun theHeaderFillsTitleAndArtist() {
        draft.lyrics = ImportedLyrics("Rain Song", "Test Artist", lines)
        val ui = vm(null).state.value
        assertEquals("Rain Song" to "Test Artist", ui.title to ui.artist)
        assertTrue(ui.canSave)
    }

    @Test
    fun editsSplitMergeAndDeleteByHand() {
        draft.lyrics = ImportedLyrics("Rain Song", null, lines)
        val m = vm(null)
        m.setLine(1, "on a rainy day\n비가 와요") // Enter splits the line where it is pressed
        assertEquals(listOf("작은 고양이가 걸어요", "on a rainy day", "비가 와요", "노란 우산"), m.state.value.lines.map { it.text })
        m.merge(1)
        assertEquals("on a rainy day 비가 와요", m.state.value.lines[1].text)
        m.splitHere(1) // at the space nearest the middle
        assertEquals(listOf("on a rainy", "day 비가 와요"), m.state.value.lines.subList(1, 3).map { it.text })
        m.delete(0)
        assertEquals(3, m.state.value.lines.size)
        m.setLine(0, "   ")
        m.save()
        idleUntil { m.state.value.savedId != null }
        assertEquals("a blank line is not saved", listOf("day 비가 와요", "노란 우산"), runBlocking { songs.lines(m.state.value.savedId!!) }.map { it.text })
    }

    @Test
    fun anExistingSongIsRenamedAndItsLinesReplaced() {
        val id = runBlocking { songs.create("Rain Song", null, null, SongSource.Paste, lines) }
        val m = vm(id)
        assertEquals("Rain Song" to lines, m.state.value.title to m.state.value.lines)
        m.setAlbum("Test Album")
        m.delete(2)
        m.save()
        idleUntil { m.state.value.savedId == id }
        assertEquals("Test Album", runBlocking { songs.song(id)!!.album })
        assertEquals(2, runBlocking { songs.lines(id) }.size)
    }
}

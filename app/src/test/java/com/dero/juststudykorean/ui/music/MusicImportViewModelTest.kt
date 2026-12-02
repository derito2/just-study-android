package com.dero.juststudykorean.ui.music

import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.music.SongRepository
import com.dero.juststudykorean.data.music.SongSource
import com.dero.juststudykorean.korean.music.LyricsError
import com.dero.juststudykorean.ui.testing.GoldenApp
import com.dero.juststudykorean.ui.testing.idleUntil
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

/** design/music.md 3.1: pasted text and a .txt become the editor's draft; an error stays on Add a Song. Invented text (D12-8). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class MusicImportViewModelTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val app = GoldenApp()
    private val songs = SongRepository(app.db, app.clock)
    private val draft = MusicDraft()
    private val vm = MusicImportViewModel(context, draft, songs)

    @After
    fun close() = app.close()

    private fun txt(text: String, name: String = "song.txt"): Uri = Uri.fromFile(File(context.cacheDir, name).apply { writeText(text) })

    @Test
    fun pastedLyricsBecomeTheDraftWithoutAHeader() {
        vm.paste("Rain Song - Test Artist\n비가 와요")
        idleUntil { vm.state.value.ready }
        assertEquals(SongSource.Paste, draft.source)
        assertEquals(listOf("Rain Song - Test Artist", "비가 와요"), draft.lyrics!!.lines.map { it.text })
        assertNull(draft.lyrics!!.title)
    }

    @Test
    fun aTxtFillsTitleAndArtist() {
        vm.txt(listOf(txt("Rain Song - Test Artist\n\n비가 와요\n노란 우산")))
        idleUntil { vm.state.value.ready }
        assertEquals(SongSource.Txt, draft.source)
        assertEquals("Rain Song" to "Test Artist", draft.lyrics!!.title to draft.lyrics!!.artist)
        assertEquals(2, draft.lyrics!!.lines.size)
    }

    @Test
    fun errorsStayHereAndTryAgainClearsThem() {
        vm.txt(listOf(txt("   \n\n")))
        idleUntil { vm.state.value.error != null }
        assertEquals(LyricsError.Empty, vm.state.value.error)
        vm.tryAgain()
        assertNull(vm.state.value.error)

        vm.paste((1..401).joinToString("\n") { "줄 $it" })
        idleUntil { vm.state.value.error != null }
        assertEquals(LyricsError.TooLong, vm.state.value.error)
        assertNull("nothing reaches the editor", draft.lyrics)
    }

    @Test
    fun aTxtTooBigToBeLyricsIsUnreadable() {
        vm.txt(listOf(txt("가".repeat(MAX_TXT_BYTES))))
        idleUntil { vm.state.value.error != null }
        assertEquals(LyricsError.Unreadable, vm.state.value.error)
    }

    @Test
    fun eachErrorHasTheDesignsMessage() {
        assertEquals("This PDF has no text. Paste the lyrics instead.", LyricsError.NoText.message())
        assertEquals("This file has no lyrics I can read.", LyricsError.Empty.message())
        assertEquals("This file has no lyrics I can read.", LyricsError.Unreadable.message())
        assertEquals("Too long for one song (max 400 lines).", LyricsError.TooLong.message())
    }

    @Test
    fun severalFilesGoStraightToMySongsAndTheBannerNamesTheFailures() {
        val pdf = Uri.fromFile(File(context.cacheDir, "Blank Page.pdf").apply { writeBytes(ByteArray(64)) })
        vm.pdf(listOf(pdf)) // one file still goes through the editor
        idleUntil { vm.state.value.error != null }
        vm.tryAgain()

        vm.txt(listOf(txt("Rain Song - Test Artist\n\n비가 와요", "a.txt"), txt("작은 고양이\n노란 우산", "Little Cat.txt"), txt("  \n", "empty.txt")))
        idleUntil { vm.state.value.done }
        val all = runBlocking { songs.songs() }.sortedBy { it.id }
        assertEquals(listOf("Rain Song" to "Test Artist", "Little Cat" to null), all.map { it.title to it.artist })
        assertEquals(listOf("비가 와요"), runBlocking { songs.lines(all[0].id) }.map { it.text })
        assertEquals("Added 2 songs. 1 couldn't be read: empty.txt", draft.banner)
        assertNull("nothing goes to the editor", draft.lyrics)

        assertEquals("A PDF MuPDF can't read counts as a failure", "Added 0 songs. 2 couldn't be read: Blank Page.pdf, Blank Page.pdf", run { vm.pdf(listOf(pdf, pdf)); idleUntil { draft.banner!!.startsWith("Added 0") }; draft.banner })
        assertEquals("Added 1 song.", importedBanner(1, emptyList()))
        assertEquals("Added 3 songs.", importedBanner(3, emptyList()))
    }

    @Test
    fun moreThanTwentyFilesImportsNone() {
        vm.txt((1..21).map { txt("비가 와요", "s$it.txt") })
        idleUntil { vm.state.value.tooMany }
        assertTrue(runBlocking { songs.songs() }.isEmpty())
        vm.tryAgain()
        assertEquals(false, vm.state.value.tooMany)
    }
}

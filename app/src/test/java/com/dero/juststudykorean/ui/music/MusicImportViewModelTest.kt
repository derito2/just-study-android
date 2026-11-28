package com.dero.juststudykorean.ui.music

import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.music.SongSource
import com.dero.juststudykorean.korean.music.LyricsError
import com.dero.juststudykorean.ui.testing.idleUntil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

/** design/music.md 3.1: pasted text and a .txt become the editor's draft; an error stays on Add a Song. Invented text (D12-8). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class MusicImportViewModelTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val draft = MusicDraft()
    private val vm = MusicImportViewModel(context, draft)

    private fun txt(text: String): Uri = Uri.fromFile(File(context.cacheDir, "song.txt").apply { writeText(text) })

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
        vm.txt(txt("Rain Song - Test Artist\n\n비가 와요\n노란 우산"))
        idleUntil { vm.state.value.ready }
        assertEquals(SongSource.Txt, draft.source)
        assertEquals("Rain Song" to "Test Artist", draft.lyrics!!.title to draft.lyrics!!.artist)
        assertEquals(2, draft.lyrics!!.lines.size)
    }

    @Test
    fun errorsStayHereAndTryAgainClearsThem() {
        vm.txt(txt("   \n\n"))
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
        vm.txt(txt("가".repeat(MAX_TXT_BYTES)))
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
}

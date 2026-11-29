package com.dero.juststudykorean.data.music

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.flashcards.FlashcardRepository
import com.dero.juststudykorean.data.golden.GoldenDb
import com.dero.juststudykorean.data.notes.NotesSource
import com.dero.juststudykorean.data.progress.ProgressRepository
import com.dero.juststudykorean.data.progress.TempPrefs
import com.dero.juststudykorean.data.progress.WordProgress
import com.dero.juststudykorean.korean.music.LyricLine
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** design/music.md 6 (D12-7): a song word is yours only when you confirm it, in your deck Songs. Invented lyrics (D12-8). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class SongWordsTest : GoldenDb() {
    private val songs by lazy { SongRepository(db, clock) }
    private val temp = TempPrefs()
    private val wordProgress by lazy { WordProgress(db, clock, temp.prefs) }
    private val cards by lazy { FlashcardRepository(db, clock, ProgressRepository(db, clock), NotesSource(context), wordProgress) }
    private val words by lazy { SongWordsRepository(db, cards) }
    private val song by lazy { runBlocking { songs.create("Rain Song", null, null, SongSource.Paste, listOf(LyricLine("노란 우산을 들고 가요"), LyricLine("창문 밖을 봐요"))) } }

    @After
    fun closePrefs() = temp.close()

    @Test
    fun aConfirmedWordIsACardInSongsWithYourMeaning() = runBlocking {
        val before = db.flashcardsDao().count()
        val learned = wordProgress.learned()
        val id = words.save(song, 0, "들다", "  to hold (an umbrella)  ")!!
        val card = db.flashcardsDao().all().single { it.id == id }
        assertEquals("the meaning saved is the one you left" , "to hold (an umbrella)", card.translation)
        assertEquals("들다", card.koreanWord)
        val deck = db.customDecksDao().all().single { it.id == card.customDeckId }
        assertEquals("Songs", deck.name)
        assertEquals(before + 1, db.flashcardsDao().count())
        assertEquals(-deck.id, words.songsDeck())
        words.save(song, 1, "창문", "window")
        assertEquals("one Songs deck", 1, db.customDecksDao().all().count { it.name == "Songs" })
        assertEquals(listOf("창문" to "Rain Song", "들다" to "Rain Song"), words.all().map { it.korean to it.songTitle })
        assertEquals("a new card is not learned (D11-1)", learned, wordProgress.learned())
        assertNotNull(db.wordStateDao().let { runBlocking { it.all() } }.firstOrNull { it.wordKey == "들다" })
    }

    @Test
    fun aWordAlreadyInYourCardsIsNotDuplicated() = runBlocking {
        val existing = db.flashcardsDao().all().first().koreanWord
        val count = db.flashcardsDao().count()
        assertTrue(words.inCards(existing))
        assertNull(words.save(song, 0, existing, "anything"))
        assertEquals(count, db.flashcardsDao().count())
        assertTrue(words.all().isEmpty())
    }

    @Test
    fun removeWithUndoAndADeletedSong() = runBlocking {
        val id = words.save(song, 0, "들다", "to hold")!!
        val removed = words.remove(id)
        assertTrue(db.flashcardsDao().all().none { it.id == id })
        assertTrue(words.all().isEmpty())
        words.undo(removed)
        assertEquals(listOf(id), words.all().map { it.cardId })
        songs.delete(song)
        assertEquals("the card stays; the song shows as deleted", null to "들다", words.all().single().let { it.songTitle to it.korean })
    }
}

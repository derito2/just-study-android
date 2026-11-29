package com.dero.juststudykorean.ui.music

import androidx.compose.runtime.Composable
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.db.SongWord
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.flashcards.ChannelToleranceComparator
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** design/music.md 6: Song Words (list and empty) and Save to Your Cards, light and dark. Invented words (D12-8). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class MusicWordsScreenshotTest {
    private val list = MusicWordsUi(
        loading = false, deckId = -7,
        words = listOf(SongWord(3, "들다", "to hold (an umbrella)", 1, "Rain Song", 2), SongWord(2, "창문", "window", 9, null, 0)),
    )

    /** A dialog's Korean is antialiased a little differently on the CI's Linux (as FlashcardsScreenshotTest's merge dialog). */
    private val koreanAlphaTolerance = RoborazziOptions(
        compareOptions = RoborazziOptions.CompareOptions(imageComparator = ChannelToleranceComparator(maxSteps = 8), changeThreshold = 0.001f),
    )

    private fun snap(name: String, dark: Boolean, content: @Composable () -> Unit) =
        captureRoboImage("src/test/screenshots/$name.png", koreanAlphaTolerance) { JustStudyTheme(darkTheme = dark) { content() } }

    @Test fun words() = snap("music_words", false) { MusicWordsContent(list, {}, {}, {}) }
    @Test fun wordsDark() = snap("music_words_dark", true) { MusicWordsContent(list, {}, {}, {}) }
    @Test fun empty() = snap("music_words_empty", false) { MusicWordsContent(MusicWordsUi(loading = false), {}, {}, {}) }
    @Test fun save() = snap("music_save_word", false) { SaveWordDialog(SaveWordUi("들다", "to hold", false), {}, {}, {}, {}) }
    @Test fun saveDark() = snap("music_save_word_dark", true) { SaveWordDialog(SaveWordUi("들다", "to hold", false), {}, {}, {}, {}) }
    @Test fun already() = snap("music_save_word_already", false) { SaveWordDialog(SaveWordUi("우산", "umbrella", true), {}, {}, {}, {}) }
}

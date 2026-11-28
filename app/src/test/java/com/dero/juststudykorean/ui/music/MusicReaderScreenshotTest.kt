package com.dero.juststudykorean.ui.music

import androidx.compose.runtime.Composable
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.db.SongLinesEntity
import com.dero.juststudykorean.data.music.SongProgress
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** design/music.md 4: the reader without a selection, with 2 lines chosen and with your translation, light and dark. Invented lyrics (D12-8). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class MusicReaderScreenshotTest {
    private val texts = listOf("작은 고양이가 걸어요", "on a rainy day 비가 와요", "oh 노란 우산 yeah", "창문 밖을 봐요", "I'm walking 혼자서", "내일은 맑을 거예요")
    private val lines = texts.mapIndexed { i, t -> SongLinesEntity(i + 1L, 1, i, t, i == 3, null, if (i < 2) 1L else null) }
    private val ui = MusicReaderUi(loading = false, title = "Rain Song", artist = "Test Artist", lines = lines, progress = SongProgress(2, 6))
    private val translated = ui.copy(lines = lines.mapIndexed { i, l -> if (i == 1) l.copy(userTranslation = "On a rainy day, it rains") else l })

    private fun snap(name: String, dark: Boolean, content: @Composable () -> Unit) =
        captureRoboImage("src/test/screenshots/$name.png") { JustStudyTheme(darkTheme = dark) { content() } }

    @Test fun reader() = snap("music_reader", false) { MusicReaderContent(ui, ReaderActions()) }
    @Test fun readerDark() = snap("music_reader_dark", true) { MusicReaderContent(ui, ReaderActions()) }
    @Test fun twoLines() = snap("music_reader_selected", false) { MusicReaderContent(ui.copy(selection = 1..2), ReaderActions()) }
    @Test fun twoLinesDark() = snap("music_reader_selected_dark", true) { MusicReaderContent(ui.copy(selection = 1..2), ReaderActions()) }
    @Test fun withTranslation() = snap("music_reader_translation", false) { MusicReaderContent(translated, ReaderActions()) }
    @Test fun withTranslationDark() = snap("music_reader_translation_dark", true) { MusicReaderContent(translated, ReaderActions()) }
}

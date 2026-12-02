package com.dero.juststudykorean.ui.music

import androidx.compose.runtime.Composable
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.korean.music.LyricsError
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** design/music.md 3.1: the origin, Paste and the PDF without text, light and dark, at 411 dp. Invented text (D12-8). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class MusicImportScreenshotTest {
    private fun snap(name: String, dark: Boolean, content: @Composable () -> Unit) =
        captureRoboImage("src/test/screenshots/$name.png") { JustStudyTheme(darkTheme = dark) { content() } }

    @Composable
    private fun Screen(ui: ImportUi) = MusicImportContent(ui, ImportActions())

    private val paste = ImportUi(pasting = true, text = "작은 고양이가 걸어요\non a rainy day 비가 와요\n노란 우산")
    private val noText = ImportUi(error = LyricsError.NoText)

    @Test fun origin() = snap("music_import", false) { Screen(ImportUi()) }
    @Test fun originDark() = snap("music_import_dark", true) { Screen(ImportUi()) }
    @Test fun pasting() = snap("music_import_paste", false) { Screen(paste) }
    @Test fun pastingDark() = snap("music_import_paste_dark", true) { Screen(paste) }
    @Test fun pdfWithoutText() = snap("music_import_no_text", false) { Screen(noText) }
    @Test fun pdfWithoutTextDark() = snap("music_import_no_text_dark", true) { Screen(noText) }
    @Test fun several() = snap("music_import_several", false) { Screen(ImportUi(busy = true, progress = 2 to 5)) }
    @Test fun tooMany() = snap("music_import_too_many_dark", true) { Screen(ImportUi(tooMany = true)) }
}

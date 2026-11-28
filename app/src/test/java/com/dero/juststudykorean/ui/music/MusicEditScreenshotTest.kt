package com.dero.juststudykorean.ui.music

import androidx.compose.runtime.Composable
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.korean.music.LyricLine
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** design/music.md 3.2: the editor with a stanza break and English in italics, light and dark. Invented lyrics (D12-8). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class MusicEditScreenshotTest {
    private val ui = EditUi(
        loading = false, title = "Rain Song", artist = "Test Artist",
        lines = listOf(
            LyricLine("작은 고양이가 걸어요"), LyricLine("on a rainy day 비가 와요"), LyricLine("oh 노란 우산 yeah"),
            LyricLine("창문 밖을 봐요", stanzaBreak = true), LyricLine("I'm walking 혼자서"),
        ),
    )

    private fun snap(name: String, dark: Boolean, content: @Composable () -> Unit) =
        captureRoboImage("src/test/screenshots/$name.png") { JustStudyTheme(darkTheme = dark) { content() } }

    @Test fun editor() = snap("music_edit", false) { MusicEditContent(ui, EditActions()) }
    @Test fun editorDark() = snap("music_edit_dark", true) { MusicEditContent(ui, EditActions()) }
    @Test fun withoutTitle() = snap("music_edit_no_title", false) { MusicEditContent(ui.copy(title = ""), EditActions()) }
}

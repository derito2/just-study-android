package com.dero.juststudykorean.ui.music

import com.dero.juststudykorean.ui.testing.WithBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.db.SongSummary
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** design/music.md 2: My Songs empty and with 3 songs, light and dark, at 411 dp. Invented titles only (D12-8). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class MusicScreenshotTest {
    private val three = MusicUi(
        loading = false,
        songs = listOf(
            SongSummary(2, "Rainy Day Umbrella", "Test Artist", null, false, 34, 12),
            SongSummary(3, "A Very Long Song Title That Does Not Fit On One Line", null, null, true, 20, 20),
            SongSummary(1, "작은 고양이", "테스트 가수", null, false, 48, 0),
        ),
        total = 3,
        words = 5,
    )

    private fun snap(name: String, dark: Boolean, content: @Composable () -> Unit) =
        captureRoboImage("src/test/screenshots/$name.png") {
            CompositionLocalProvider(LocalFrozenMotion provides true) { JustStudyTheme(darkTheme = dark) { content() } }
        }

    @Composable
    private fun Screen(ui: MusicUi) = MusicContent(ui, MusicActions())

    @Test fun songs() = snap("music_songs", false) { Screen(three) }
    @Test fun songsDark() = snap("music_songs_dark", true) { Screen(three) }
    @Test fun empty() = snap("music_empty", false) { Screen(MusicUi(loading = false)) }
    @Test fun emptyDark() = snap("music_empty_dark", true) { Screen(MusicUi(loading = false)) }
    @Test fun imported() = snap("music_songs_imported", false) { Screen(three.copy(banner = "Added 2 songs. 1 couldn't be read: empty.txt")) }
    @Test fun importedDark() = snap("music_songs_imported_dark", true) { Screen(three.copy(banner = "Added 3 songs.")) }

    @Test fun withTheBar() { for (dark in listOf(false, true)) snap("bar_music${if (dark) "_dark" else ""}", dark) { WithBar { Screen(three) } } }
}

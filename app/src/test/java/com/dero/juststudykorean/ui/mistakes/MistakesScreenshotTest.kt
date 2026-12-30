package com.dero.juststudykorean.ui.mistakes

import com.dero.juststudykorean.ui.testing.captureScrolled
import com.dero.juststudykorean.ui.testing.WithBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.korean.mistakes.Mistake
import com.dero.juststudykorean.korean.mistakes.patterns
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** design/beta.md 6: My Mistakes with patterns and empty, light and dark, at 411 dp. Synthetic mistakes only. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class MistakesScreenshotTest {
    private val list = patterns(listOf(
        Mistake("Grammar Lab", "먹어서", "먹아서", "먹다", "아서어서", 5),
        Mistake("Quiz", "좋아요", "좋어요", null, null, 4),
        Mistake("Quiz", "거울", "구름", "거울", null, 3),
        Mistake("Flashcards", "학교", null, "학교", null, 2),
        Mistake("Quiz", "책을 읽어요", "책를 읽어요", "책", null, 1),
    ), since = 0)
    private val full = MistakesUi(loading = false, period = 1, patterns = list)

    private fun snap(name: String, dark: Boolean, content: @Composable () -> Unit) =
        captureRoboImage("src/test/screenshots/$name.png") { JustStudyTheme(darkTheme = dark) { content() } }

    @Composable
    private fun Screen(ui: MistakesUi) = MistakesContent(ui, {}, {}, {})

    @Test fun patterns() = snap("mistakes_patterns", false) { Screen(full) }
    @Test fun patternsDark() = snap("mistakes_patterns_dark", true) { Screen(full) }
    // Beta round 2, B-17: English answers, without "N wrong letters".
    private val meanings = MistakesUi(loading = false, period = 2, patterns = patterns(listOf(
        Mistake("Quiz", "Shoe", "no idea", "신발", null, 2), Mistake("Quiz", "Noisily", "quietly", "시끄럽게", null, 1),
    ), since = 0))
    @Test fun meanings() = snap("mistakes_meanings", false) { Screen(meanings) }
    @Test fun meaningsDark() = snap("mistakes_meanings_dark", true) { Screen(meanings) }
    @Test fun meanings130() = snap("mistakes_meanings_130", false) { CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) { Screen(meanings) } }
    // Beta round 2, B-18: an extra 으, named alone.
    private val extra = MistakesUi(loading = false, period = 2, patterns = patterns(listOf(Mistake("Grammar Lab", "가면", "가으면", "가다", null, 1)), since = 0))
    @Test fun extraEu() = snap("mistakes_extra_eu", false) { Screen(extra) }
    @Test fun extraEuDark() = snap("mistakes_extra_eu_dark", true) { Screen(extra) }
    @Test fun empty() = snap("mistakes_empty", false) { Screen(MistakesUi(loading = false)) }
    @Test fun emptyDark() = snap("mistakes_empty_dark", true) { Screen(MistakesUi(loading = false)) }

    @Test fun withTheBar() { for (dark in listOf(false, true)) snap("bar_mistakes${if (dark) "_dark" else ""}", dark) { WithBar { Screen(full) } } }

    @Test fun scrolled() = captureScrolled("mistakes") { Screen(full) }
}

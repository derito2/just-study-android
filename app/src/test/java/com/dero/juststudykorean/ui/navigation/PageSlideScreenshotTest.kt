package com.dero.juststudykorean.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.input.TextFieldValue
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.progress.ProgressSummary
import com.dero.juststudykorean.data.progress.Today
import com.dero.juststudykorean.ui.components.BarDestination
import com.dero.juststudykorean.ui.components.JsBottomBar
import com.dero.juststudykorean.ui.components.KpiCountUp
import com.dero.juststudykorean.ui.components.MoonState
import com.dero.juststudykorean.ui.dashboard.DashboardContent
import com.dero.juststudykorean.ui.dashboard.DashboardUi
import com.dero.juststudykorean.ui.library.DocumentsState
import com.dero.juststudykorean.ui.library.LibraryContent
import com.dero.juststudykorean.data.prefs.QuizForm
import com.dero.juststudykorean.ui.quiz.QuizHomeContent
import com.dero.juststudykorean.ui.teacher.TeacherContent
import com.dero.juststudykorean.ui.teacher.TeacherUi
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.ZoneId

/** design/deslizar-pantallas.md: half way between two of the five, and the first one giving way. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class PageSlideScreenshotTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    private val today = LocalDate.of(2026, 11, 8)
    private val dashboard = DashboardUi(today = today, summary = ProgressSummary(320, 250, 0.78, 40, 24_000, 18, null, Today(today, 15, 12, 0.8, 1_500, 2, 40)))

    /** The finger stops with the screens at [part] of the width (null: as far as it pulls). */
    private fun snap(name: String, tab: TopLevel, part: Float?, dark: Boolean) {
        KpiCountUp.consume()
        val nav = AppNavState(tab, emptyMap())
        lateinit var slide: PageSlide
        compose.setContent {
            CompositionLocalProvider(LocalFrozenMotion provides true) {
                JustStudyTheme(darkTheme = dark) {
                    val moon = remember { MoonState() }
                    slide = remember { PageSlide(nav, { moon.slots }, {}) }
                    Column(Modifier.background(MaterialTheme.colorScheme.background)) {
                        Box(Modifier.weight(1f)) {
                            AppNavDisplay(nav, slide) { route ->
                                val snackbar = remember { SnackbarHostState() }
                                when (route.tab) {
                                    TopLevel.Dashboard -> DashboardContent(dashboard, onMore = {}, onUnit = {}, onPractice = {}, onAsk = {}, onRetry = {})
                                    TopLevel.Library -> LibraryContent(DocumentsState(emptyList(), false), false, null, emptyMap(), null, snackbar, ZoneId.of("America/Mexico_City"), {}, {}, {}, {}, {}, { _, _ -> }, {}, {}, {}, {})
                                    TopLevel.Quiz -> QuizHomeContent(QuizForm(), emptyList(), emptyList(), emptyList(), snackbar, {}, {}, {}, {}, {}, {})
                                    else -> TeacherContent(TeacherUi(), TextFieldValue(), {}, {}, {}, {}, {}, { _, _ -> }, {}, {})
                                }
                            }
                        }
                        JsBottomBar(nav.marked, {}, moon = moon, slide = slide)
                    }
                }
            }
        }
        compose.waitForIdle()
        val y = 1000f
        compose.onRoot().performTouchInput {
            if (part == null) { down(Offset(10f, y)); repeat(10) { moveBy(Offset(100f, 0f)) } } else { down(Offset(900f, y)); repeat(4) { moveBy(Offset(-50f, 0f)) } }
        }
        compose.waitForIdle()
        if (part != null) compose.onRoot().performTouchInput { moveBy(Offset(-part * slide.width - slide.offset, 0f)) }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test fun dashToLibrary() = snap("slide_dash_library", TopLevel.Dashboard, 0.5f, dark = false)

    @Test fun dashToLibraryDark() = snap("slide_dash_library_dark", TopLevel.Dashboard, 0.5f, dark = true)

    @Test fun quizToTeacher() = snap("slide_quiz_teacher", TopLevel.Quiz, 0.5f, dark = false)

    @Test fun quizToTeacherDark() = snap("slide_quiz_teacher_dark", TopLevel.Quiz, 0.5f, dark = true)

    @Test fun theEndGivesWay() = snap("slide_end", TopLevel.Dashboard, null, dark = false)

    @Test fun theEndGivesWayDark() = snap("slide_end_dark", TopLevel.Dashboard, null, dark = true)
}

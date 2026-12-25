package com.dero.juststudykorean.macrobenchmark

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Point 9 of the plan: cold start under 1 s; frames in Flashcards, Quiz, Teacher, Games (phase 8) and Reader (phase 11). Before and after the profile. */
@RunWith(AndroidJUnit4::class)
class StartupBenchmark {
    @get:Rule val rule = MacrobenchmarkRule()

    private fun startup(mode: CompilationMode) = requireBackup().let { measureStartup(mode) }

    private fun measureStartup(mode: CompilationMode) = rule.measureRepeated(TARGET, listOf(StartupTimingMetric()), mode, StartupMode.COLD, iterations = 5) {
        pressHome()
        startActivityAndWait()
    }

    @Test fun startupWithoutProfile() = startup(CompilationMode.None())

    @Test fun startupWithProfile() = startup(CompilationMode.Partial(BaselineProfileMode.Require))

    private fun frames(mode: CompilationMode, flow: androidx.benchmark.macro.MacrobenchmarkScope.() -> Unit) =
        requireBackup().let { measureFrames(mode, flow) }

    private fun measureFrames(mode: CompilationMode, flow: androidx.benchmark.macro.MacrobenchmarkScope.() -> Unit) =
        rule.measureRepeated(TARGET, listOf(FrameTimingMetric()), mode, StartupMode.WARM, iterations = 2, setupBlock = { startActivityAndWait() }) { flow() }

    @Test fun flashcardsFrames() = frames(CompilationMode.Partial(BaselineProfileMode.Require)) { flashcards() }

    /** 0.21.0 delivery: with the 300 invented cards (tools/benchmark/invented_cards.py). */
    @Test fun decksFrames() = requireInventedCards().let { frames(CompilationMode.Partial(BaselineProfileMode.Require)) { decks() } }

    @Test fun study20Frames() = requireInventedCards().let { frames(CompilationMode.Partial(BaselineProfileMode.Require)) { study20() } }

    @Test fun dashboardScrollFrames() = frames(CompilationMode.Partial(BaselineProfileMode.Require)) { scrollTab("Dashboard") }

    @Test fun libraryScrollFrames() = frames(CompilationMode.Partial(BaselineProfileMode.Require)) { scrollTab("Library") }

    @Test fun tabsFrames() = frames(CompilationMode.Partial(BaselineProfileMode.Require)) { tabs() }

    /** design/deslizar-pantallas.md: P90 of the CPU under 8.3 ms (120 Hz). */
    @Test fun slideFrames() = frames(CompilationMode.Partial(BaselineProfileMode.Require)) { slides() }

    /** The first slide after opening the app: the neighbour has never been composed. */
    @Test fun firstSlideFrames() = requireBackup().let {
        rule.measureRepeated(
            TARGET, listOf(FrameTimingMetric()), CompilationMode.Partial(BaselineProfileMode.Require), StartupMode.COLD, iterations = 5,
            setupBlock = { pressHome() },
        ) {
            startActivityAndWait()
            android.os.SystemClock.sleep(4_000) // the splash is over
            slide(-1)
            val at = device.findObject(androidx.test.uiautomator.By.selected(true))?.contentDescription
            check(at == "Library") { "The slide was lost: on $at" }
        }
    }

    /** design/barra-media-luna.md: P90 of the CPU under 8.3 ms (120 Hz). */
    @Test fun moonFrames() = frames(CompilationMode.Partial(BaselineProfileMode.Require)) { moon() }

    /** Taking an icon from layer 3 to layer 1: the same limit. */
    @Test fun swapFrames() = frames(CompilationMode.Partial(BaselineProfileMode.Require)) { swapIcons() }

    @Test fun quizFrames() = frames(CompilationMode.Partial(BaselineProfileMode.Require)) { quiz() }

    @Test fun teacherFrames() = frames(CompilationMode.Partial(BaselineProfileMode.Require)) { teacher() }

    /** D021-16: Teacher with only questions your notes answer, the same work in every version (the fair comparison). */
    @Test fun teacherNotesFrames() = frames(CompilationMode.Partial(BaselineProfileMode.Require)) { teacherNotes() }

    @Test fun gamesFrames() = frames(CompilationMode.Partial(BaselineProfileMode.Require)) { games() }

    @Test fun readerFrames() = frames(CompilationMode.Partial(BaselineProfileMode.Require)) { reader() }

    /** GA-34: the Games scene with a streak of 15 (the biggest campfire) for 6 s; P90 ≤ 8.4 ms, P99 ≤ 13.5 ms (the reference). */
    @Test fun campfireFrames() = rule.measureRepeated(TARGET, listOf(FrameTimingMetric()), CompilationMode.Partial(BaselineProfileMode.Require), StartupMode.COLD, iterations = 3) {
        startActivityAndWait(android.content.Intent().setClassName(TARGET, "com.dero.juststudykorean.benchmark.CampfireBenchActivity"))
        Thread.sleep(6_000)
    }

    /** design/racha-deung: the Dashboard entered seven times with a streak of 200 (the most leaves), a scene each; P90 of the CPU under 8.3 ms (120 Hz). */
    @Test fun streakFrames() = rule.measureRepeated(TARGET, listOf(FrameTimingMetric()), CompilationMode.Partial(BaselineProfileMode.Require), StartupMode.COLD, iterations = 3) {
        startActivityAndWait(android.content.Intent().setClassName(TARGET, "com.dero.juststudykorean.benchmark.StreakBenchActivity"))
        Thread.sleep(21_000)
    }

    /** Phase 17: the same in the light theme (the sunset and the blue campfire); same reference. */
    @Test fun campfireFramesLight() = rule.measureRepeated(TARGET, listOf(FrameTimingMetric()), CompilationMode.Partial(BaselineProfileMode.Require), StartupMode.COLD, iterations = 3) {
        startActivityAndWait(android.content.Intent().setClassName(TARGET, "com.dero.juststudykorean.benchmark.CampfireBenchActivity").putExtra("light", true))
        Thread.sleep(6_000)
    }

    /** Phase 19C: the Rive scene at a streak of 16 (Beom's run to the city, in a loop), dark and light; same reference. */
    @Test fun campfireFrames16() = rule.measureRepeated(TARGET, listOf(FrameTimingMetric()), CompilationMode.Partial(BaselineProfileMode.Require), StartupMode.COLD, iterations = 3) {
        startActivityAndWait(android.content.Intent().setClassName(TARGET, "com.dero.juststudykorean.benchmark.CampfireBenchActivity").putExtra("streak", 16))
        Thread.sleep(6_000)
    }

    @Test fun campfireFrames16Light() = rule.measureRepeated(TARGET, listOf(FrameTimingMetric()), CompilationMode.Partial(BaselineProfileMode.Require), StartupMode.COLD, iterations = 3) {
        startActivityAndWait(android.content.Intent().setClassName(TARGET, "com.dero.juststudykorean.benchmark.CampfireBenchActivity").putExtra("streak", 16).putExtra("light", true))
        Thread.sleep(6_000)
    }

    /** Phase 19C: the same at 16 with the Canvas scene of before, for the comparison. */
    @Test fun campfireFrames16Canvas() = rule.measureRepeated(TARGET, listOf(FrameTimingMetric()), CompilationMode.Partial(BaselineProfileMode.Require), StartupMode.COLD, iterations = 3) {
        startActivityAndWait(android.content.Intent().setClassName(TARGET, "com.dero.juststudykorean.benchmark.CampfireBenchActivity").putExtra("streak", 16).putExtra("canvas", true))
        Thread.sleep(6_000)
    }

    /** Phase 19C-2 (D19-15, D19-20): the opening in Rive with a slow session (1 s: asleep, then awake) and a quick one (A8); same reference. */
    @Test fun openingFramesSlow() = bench("opening" to 1000)

    @Test fun openingFramesQuick() = bench("opening" to 0)

    /** Phase 19C-2 (D19-16): the summary in Rive (A10 won and its tail); same reference. */
    @Test fun summaryFrames() = bench("ended" to "won")

    private fun bench(extra: Pair<String, Any>) = rule.measureRepeated(TARGET, listOf(FrameTimingMetric()), CompilationMode.Partial(BaselineProfileMode.Require), StartupMode.COLD, iterations = 3) {
        val intent = android.content.Intent().setClassName(TARGET, "com.dero.juststudykorean.benchmark.CampfireBenchActivity")
        when (val v = extra.second) { is Int -> intent.putExtra(extra.first, v); else -> intent.putExtra(extra.first, v.toString()) }
        startActivityAndWait(intent)
        Thread.sleep(6_000)
    }

    /** Phase 12 (FASE_12_PLAN PR 3): scrolling a 400-line song; P90 ≤ 8.4 ms (the reference of 2026-11-27). */
    @Test fun musicFrames() = frames(CompilationMode.Partial(BaselineProfileMode.Require)) { music() }
}

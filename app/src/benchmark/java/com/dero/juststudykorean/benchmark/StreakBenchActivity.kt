package com.dero.juststudykorean.benchmark

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import com.dero.juststudykorean.data.progress.ProgressSummary
import com.dero.juststudykorean.data.progress.Today
import com.dero.juststudykorean.data.progress.Weekly
import com.dero.juststudykorean.ui.dashboard.DashboardContent
import com.dero.juststudykorean.ui.dashboard.DashboardUi
import com.dero.juststudykorean.ui.dashboard.streak.streakLot
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import kotlinx.coroutines.delay
import java.time.LocalDate

/**
 * Benchmark build only: the Dashboard with invented figures and a streak of 200, the one with the most leaves, entered as many times as
 * extra "entries" says (7: the seven scenes, each once), one every 3 s; then it stays still. Nothing is read or saved.
 * Extra "streak": another number of days. Extra "light": the light theme.
 */
class StreakBenchActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val day = LocalDate.of(2026, 11, 8)
        val streak = intent.getIntExtra("streak", 200).coerceIn(0, 9_999)
        val entries = intent.getIntExtra("entries", 7).coerceIn(1, 70)
        val light = intent.getBooleanExtra("light", false)
        val ui = DashboardUi(day, ProgressSummary(0, 0, null, 0, 24_000, streak, null, Today(day, 0, 0, null, 0, 0, 0)), Weekly(37, 33, 0.84, 0.89, 50, 60, 6_300), recommended = emptyList())
        setContent {
            LaunchedEffect(Unit) {
                repeat(entries) {
                    streakLot.at(home = false)
                    streakLot.at(home = true)
                    delay(3_000)
                }
            }
            JustStudyTheme(darkTheme = !light && isSystemInDarkTheme()) { DashboardContent(ui, onMore = {}, onUnit = {}, onPractice = {}, onAsk = {}, onRetry = {}) }
        }
    }
}

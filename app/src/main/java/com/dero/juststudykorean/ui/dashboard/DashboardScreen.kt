package com.dero.juststudykorean.ui.dashboard

import com.dero.juststudykorean.ui.navigation.LocalPeeking
import com.dero.juststudykorean.ui.components.rememberKpiClock
import com.dero.juststudykorean.ui.components.KpiCountUp
import com.dero.juststudykorean.ui.components.KpiGrid
import com.dero.juststudykorean.ui.splash.splashCovers
import com.dero.juststudykorean.ui.splash.splashPlays
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dero.juststudykorean.data.progress.TimelineUnit
import com.dero.juststudykorean.ui.components.CalendarMonthCompact
import com.dero.juststudykorean.ui.components.ErrorState
import com.dero.juststudykorean.ui.components.JsTopBarScreen
import com.dero.juststudykorean.ui.components.ProgressChart
import com.dero.juststudykorean.ui.components.StatTile
import com.dero.juststudykorean.ui.components.TodayHero
import com.dero.juststudykorean.ui.components.accuracyTrend
import com.dero.juststudykorean.ui.components.percent
import com.dero.juststudykorean.ui.dashboard.streak.StreakTile
import com.dero.juststudykorean.ui.dashboard.streak.rememberStreakShow
import com.dero.juststudykorean.ui.dashboard.streak.streakLevel
import com.dero.juststudykorean.ui.components.studyTime
import com.dero.juststudykorean.ui.components.wordsTrend
import com.dero.juststudykorean.ui.theme.Tokens

@Composable
fun DashboardScreen(onMore: () -> Unit, onOpenQuiz: (Long) -> Unit, onAsk: () -> Unit, onGoLibrary: () -> Unit, onStartQuiz: () -> Unit, viewModel: DashboardViewModel = hiltViewModel()) {
    val loaded by viewModel.state.collectAsStateWithLifecycle()
    val ui = if (splashPlays) DashboardUi(loaded.today) else loaded // drawing the data behind the scene would freeze it
    val peeking = LocalPeeking.current
    LaunchedEffect(viewModel, peeking) { if (!peeking) viewModel.openQuiz.collect(onOpenQuiz) }
    DashboardContent(ui, onMore = onMore, onUnit = viewModel::setUnit, onPractice = { viewModel.practice(it) }, onAsk = onAsk, onRetry = viewModel::retry, onGoLibrary = onGoLibrary, onStartQuiz = onStartQuiz)
}

/** Design/dashboard.md: top bar, four KPIs, Today's session on your photo, the month and Progress. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardContent(
    ui: DashboardUi,
    onMore: () -> Unit,
    onUnit: (TimelineUnit) -> Unit,
    onPractice: (String) -> Unit,
    onAsk: () -> Unit,
    onRetry: () -> Unit,
    photo: Boolean = true,
    onGoLibrary: () -> Unit = {},
    onStartQuiz: () -> Unit = {},
) {
    val scroll = rememberScrollState()
    JsTopBarScreen("Dashboard", "대시보드", onMore = onMore, onBack = null, bare = { scroll.value == 0 }) { top ->
        Column(
            Modifier.fillMaxSize().verticalScroll(scroll).padding(top).padding(start = Tokens.Space4, end = Tokens.Space4, bottom = Tokens.Space4),
            verticalArrangement = Arrangement.spacedBy(Tokens.Space3),
        ) {
            if (ui.error) ErrorState("Couldn't load your progress.", onRetry)
            val s = ui.summary
            val w = ui.weekly
            LaunchedEffect(s != null) { if (s != null) KpiCountUp.consume() } // M-5: only the first time after the app starts
            val clock = rememberKpiClock(ready = s != null && !splashCovers) // behind the splash nobody would see them come in
            val show = rememberStreakShow(ready = s != null && !splashCovers, scenes = s != null && streakLevel(s.streakDays) > 0)
            // 26 dp to Today's session: the tags of the second row hang 13 there.
            KpiGrid(Modifier.padding(bottom = 26.dp - Tokens.Space3)) {
                val streak = s?.streakDays
                StreakTile(streak, show, bump = streak != null && ui.previousStreak != null && streak > ui.previousStreak, clock = clock)
                StatTile("Study time", s?.let { studyTime(it.totalStudySeconds) } ?: "—", week = w?.let { "${studyTime(it.studySecondsThisWeek)} this week" }, clock = clock)
                StatTile(
                    "Words learned/wk", w?.let { "${it.wordsThisWeek} ${if (it.wordsThisWeek == 1) "word" else "words"}" } ?: "—",
                    trend = w?.let { wordsTrend(it.wordsThisWeek, it.wordsLastWeek) }, spoken = "Words learned this week", clock = clock,
                )
                StatTile(
                    "Quiz accuracy/wk", percent(w?.accuracyThisWeek),
                    trend = w?.let { accuracyTrend(it.accuracyThisWeek, it.accuracyLastWeek) }, spoken = "Quiz accuracy this week", clock = clock,
                )
            }
            TodayHero(s?.today, ui.recommended, onPractice, onAsk, photo = photo, notice = ui.notice, hasDocuments = ui.hasDocuments, onGoLibrary = onGoLibrary, onStartQuiz = onStartQuiz)
            ui.calendar?.let { CalendarMonthCompact(it, ui.today) }
            ProgressChart(ui.timeline, ui.unit, onUnit)
        }
    }
}

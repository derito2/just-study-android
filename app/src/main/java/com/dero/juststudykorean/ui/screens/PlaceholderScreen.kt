package com.dero.juststudykorean.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.dero.juststudykorean.ui.components.EmptyState
import com.dero.juststudykorean.ui.components.JsTopBar
import com.dero.juststudykorean.ui.components.Lucide
import com.dero.juststudykorean.ui.navigation.MoreDestination
import com.dero.juststudykorean.ui.navigation.Route
import com.dero.juststudykorean.ui.navigation.TopLevel
import com.dero.juststudykorean.ui.theme.Tokens

private data class ScreenText(val title: String, val ko: String, val icon: Lucide)

// Texts from design/shell.md, "Pantallas provisionales".
private val Route.text: ScreenText
    get() = when (section) {
        MoreDestination.Calendar -> ScreenText("Calendar", "달력", Lucide.CalendarDays)
        MoreDestination.Settings -> ScreenText("Settings", "설정", Lucide.Settings)
        MoreDestination.QuizGuide -> ScreenText("Quiz Guide", "퀴즈 안내", Lucide.BookOpenText)
        MoreDestination.Grammar -> ScreenText("Grammar", "문법", Lucide.Languages)
        null -> when (tab) {
            TopLevel.Dashboard -> ScreenText("Dashboard", "대시보드", Lucide.LayoutGrid)
            TopLevel.Library -> ScreenText("Library", "자료실", Lucide.BookText)
            TopLevel.Flashcards -> ScreenText("Flashcards", "단어 카드", Lucide.Layers)
            TopLevel.Quiz -> ScreenText("Quiz", "퀴즈", Lucide.Rocket)
            TopLevel.Teacher -> ScreenText("Teacher", "선생님", Lucide.GraduationCap)
        }
    }

/** Phase 2 placeholder: the destination's top bar and the "Coming in phase 3" empty state with its icon. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaceholderScreen(route: Route, onMore: () -> Unit, onBack: (() -> Unit)?) {
    val text = route.text
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).nestedScroll(scroll.nestedScrollConnection)) {
        JsTopBar(text.title, text.ko, scroll, onMore = onMore, onBack = onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Tokens.Space4)) {
            EmptyState(text.icon, "Coming in phase 3", ko = null, message = null)
        }
    }
}

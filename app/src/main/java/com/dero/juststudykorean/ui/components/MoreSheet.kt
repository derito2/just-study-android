package com.dero.juststudykorean.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.dero.juststudykorean.ui.navigation.MoreDestination
import com.dero.juststudykorean.ui.navigation.TopLevel
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.Tokens

/** More: Calendar, Quiz Guide, Games, Grammar, Beta · divider · Dark mode with ThemeSwitch · Settings. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreSheet(darkMode: Boolean, onDarkMode: (Boolean) -> Unit, onOpen: (MoreDestination) -> Unit, onDestination: (TopLevel) -> Unit, onBeta: () -> Unit, onGames: () -> Unit, onDismiss: () -> Unit) {
    val shape = RoundedCornerShape(topStart = Tokens.RadiusLg, topEnd = Tokens.RadiusLg)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = shape,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = MaterialTheme.colorScheme.scrim, // the token already carries its alpha
        dragHandle = null, // drawn inside the border below
        contentWindowInsets = { WindowInsets(0) },
    ) {
        // The sheet is its own window: no contrast scrim behind the system buttons there either.
        val view = LocalView.current
        SideEffect { generateSequence(view.parent) { it.parent }.filterIsInstance<DialogWindowProvider>().firstOrNull()?.window?.isNavigationBarContrastEnforced = false }
        Column(Modifier.border(Tokens.Border, JustStudyTheme.colors.line, shape).navigationBarsPadding()) {
            SheetHeader("More", "더 보기")
            MoreSheetContent(darkMode, onDarkMode, onOpen, onDestination, onBeta, onGames)
        }
    }
}

/** The rows of MoreSheet, without the sheet (screenshot tests render this). */
@Composable
internal fun MoreSheetContent(darkMode: Boolean, onDarkMode: (Boolean) -> Unit, onOpen: (MoreDestination) -> Unit, onDestination: (TopLevel) -> Unit = {}, onBeta: () -> Unit = {}, onGames: () -> Unit = {}) {
    Column(Modifier.fillMaxWidth().padding(vertical = Tokens.Space2)) {
        MoreRow(Lucide.CalendarDays, "Calendar", "달력") { onDestination(TopLevel.Calendar) }
        MoreRow(Lucide.BookOpenText, "Quiz Guide", "퀴즈 안내") { onOpen(MoreDestination.QuizGuide) }
        // D022-6 (provisional, until the half moon opens): Calendar and Grammar go to their destination; Games opens on top.
        MoreRow(Lucide.Gamepad2, "Games", "게임", onGames)
        MoreRow(Lucide.Languages, "Grammar", "문법") { onDestination(TopLevel.Grammar) }
        MoreRow(Lucide.FlaskConical, "Beta", "베타", onBeta) // design/beta.md 1 (D11-5): a Screen over the current tab
        HorizontalDivider(Modifier.padding(vertical = Tokens.Space2), thickness = Tokens.Border, color = JustStudyTheme.colors.line)
        var moonTaps by remember { mutableIntStateOf(0) }
        Row(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .toggleable(darkMode, role = Role.Switch) { moonTaps++; onDarkMode(it) } // the whole row toggles
                .padding(horizontal = Tokens.Space6),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.Moon, contentDescription = null, tint = JustStudyTheme.colors.control, animateKey = moonTaps)
            Spacer(Modifier.width(Tokens.Space4))
            Text("Dark mode", Modifier.weight(1f), style = JustStudyTheme.korean.bodyBold, color = MaterialTheme.colorScheme.onSurface)
            ThemeSwitch(checked = darkMode, onCheckedChange = null)
        }
        MoreRow(Lucide.Settings, "Settings", "설정") { onOpen(MoreDestination.Settings) }
    }
}

@Composable
private fun MoreRow(icon: Lucide, name: String, ko: String, onClick: () -> Unit) {
    var taps by remember { mutableIntStateOf(0) }
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clickable { taps++; onClick() }
            .padding(horizontal = Tokens.Space6),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LucideIcon(icon, contentDescription = null, tint = JustStudyTheme.colors.control, animateKey = taps)
        Spacer(Modifier.width(Tokens.Space4))
        Text(name, style = JustStudyTheme.korean.bodyBold, color = MaterialTheme.colorScheme.onSurface)
        KoSide(ko, JustStudyTheme.korean.bodyBold.fontSize, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

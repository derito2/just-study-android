package com.dero.juststudykorean.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dero.juststudykorean.data.db.DocumentsEntity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.Tokens

/** A bottom sheet like MoreSheet: `surface`, radius 16 on top, `line` border and a 32 × 4 dp handle. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JsSheet(onDismiss: () -> Unit, title: String? = null, ko: String? = null, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(topStart = Tokens.RadiusLg, topEnd = Tokens.RadiusLg)
    // A long list made the sheet as tall as the window, its title under the clock: stop below the status bar.
    val density = LocalDensity.current
    val maxHeight = with(density) { (LocalWindowInfo.current.containerSize.height - WindowInsets.statusBars.getTop(density)).toDp() }
    ModalBottomSheet(
        onDismissRequest = onDismiss, shape = shape, containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = MaterialTheme.colorScheme.scrim, dragHandle = null, contentWindowInsets = { WindowInsets(0) },
    ) {
        Column(Modifier.heightIn(max = maxHeight).border(Tokens.Border, JustStudyTheme.colors.line, shape).navigationBarsPadding().padding(bottom = Tokens.Space4)) {
            SheetHeader(title, ko)
            Column(Modifier.verticalScroll(rememberScrollState())) { content() }
        }
    }
}

/** The Documents selector field: "All documents" (or how many) and `chevron-left` turned −90°. */
@Composable
fun DocumentsField(selected: Set<Long>, documents: List<DocumentsEntity>, onClick: () -> Unit, modifier: Modifier = Modifier, maxLines: Int = 2) {
    val text = when {
        selected.isEmpty() -> "All documents"
        selected.size == 1 -> documents.firstOrNull { it.id in selected }?.originalName ?: "1 document"
        else -> "${selected.size} documents"
    }
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp)
            .border(Tokens.Border, JustStudyTheme.colors.line, MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClickLabel = "Choose documents", onClick = onClick)
            .padding(horizontal = Tokens.Space4, vertical = Tokens.Space3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FileName(text, Modifier.weight(1f), maxLines = maxLines)
        LucideIcon(Lucide.ChevronLeft, contentDescription = null, size = 20.dp, tint = JustStudyTheme.colors.muted, modifier = Modifier.rotate(-90f))
    }
}

/** One checkbox per processed document, plus All documents (an empty selection means all). */
@Composable
fun DocumentsSheet(documents: List<DocumentsEntity>, selected: Set<Long>, onChange: (Set<Long>) -> Unit, onDismiss: () -> Unit) {
    JsSheet(onDismiss, "Documents", "문서") {
        CheckRow("All documents", selected.isEmpty()) { onChange(emptySet()) }
        documents.forEach { d -> CheckRow(d.originalName, d.id in selected) { onChange(if (d.id in selected) selected - d.id else selected + d.id) } }
    }
}

@Composable
private fun CheckRow(text: String, checked: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(checked, role = Role.Checkbox) { onClick() }.padding(horizontal = Tokens.Space6), // R1-24: each row says if it is checked
        verticalAlignment = Alignment.CenterVertically,
    ) {
        JsCheckbox(checked)
        Spacer(Modifier.width(Tokens.Space3))
        FileName(text, Modifier.weight(1f))
    }
}

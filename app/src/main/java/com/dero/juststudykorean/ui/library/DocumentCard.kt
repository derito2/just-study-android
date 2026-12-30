package com.dero.juststudykorean.ui.library

import com.dero.juststudykorean.ui.theme.reduceMotion
import com.dero.juststudykorean.ui.theme.Motion
import com.dero.juststudykorean.ui.components.IconAction
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import com.dero.juststudykorean.ui.components.PillTone
import com.dero.juststudykorean.ui.components.Pill
import com.dero.juststudykorean.data.ai.MessyNotesState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import com.dero.juststudykorean.ui.components.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dero.juststudykorean.data.documents.LibraryDocument
import com.dero.juststudykorean.data.documents.STAGE_CHUNKING
import com.dero.juststudykorean.data.documents.STAGE_EXTRACTING
import com.dero.juststudykorean.data.documents.STAGE_INDEXING
import com.dero.juststudykorean.data.documents.STAGE_PARSING
import com.dero.juststudykorean.data.documents.STAGE_PENDING
import com.dero.juststudykorean.ui.components.Lucide
import com.dero.juststudykorean.ui.components.LucideIcon
import com.dero.juststudykorean.ui.components.StickerColor
import com.dero.juststudykorean.ui.components.plural
import com.dero.juststudykorean.ui.components.FileName
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.Tokens
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val uploadedFormat = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

/** What the card shows: Queued, Processing… (with its stage), Ready, Failed or Not supported. */
internal enum class DocState(val label: String) { Queued("Queued"), Processing("Processing…"), Ready("Ready"), Failed("Failed"), NotSupported("Not supported") }

internal fun stateOf(d: LibraryDocument): DocState = when {
    d.stage == STAGE_PENDING || (d.stage == null && d.document.status == "uploaded") -> DocState.Queued
    d.stage != null || d.document.status == "processing" -> DocState.Processing
    d.document.status == "ready" -> DocState.Ready
    d.document.status == "unsupported_scanned" -> DocState.NotSupported
    else -> DocState.Failed
}

private val STAGES = listOf(STAGE_EXTRACTING to "Extracting text", STAGE_PARSING to "Parsing", STAGE_CHUNKING to "Chunking", STAGE_INDEXING to "Indexing")

/** A document (design/library.md A): name, date, state pill, Reprocess, progress or counts, warnings, Details and Save PDF; [removing] leaves only the red cross. */
@Composable
internal fun DocumentCard(
    item: LibraryDocument,
    open: Boolean,
    extracted: ExtractedState?,
    zone: ZoneId,
    onReprocess: () -> Unit,
    onDetails: () -> Unit,
    onDelete: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    messy: MessyNotesState? = null,
    removing: Boolean = false,
    onAddPairs: (List<com.dero.juststudykorean.korean.VocabPair>) -> Unit = {},
) {
    val c = JustStudyTheme.colors
    val doc = item.document
    val state = stateOf(item)
    Column(
        modifier.fillMaxWidth()
            .border(Tokens.Border, c.line, MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.large)
            .padding(Tokens.Space4),
        verticalArrangement = Arrangement.spacedBy(Tokens.Space2),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                FileName(doc.originalName, style = JustStudyTheme.korean.bodyBold)
                Text("Uploaded ${uploadedFormat.format(Instant.ofEpochMilli(doc.createdAt).atZone(zone))}", style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp), color = c.muted)
            }
            Spacer(Modifier.width(Tokens.Space2))
            StatePill(state)
            if (removing) {
                IconAction(Lucide.X, "Delete ${doc.originalName}", onDelete, color = StickerColor.Danger)
            } else {
                var taps by remember { mutableIntStateOf(0) }
                IconButton({ taps++; onReprocess() }, Modifier.size(48.dp), enabled = state != DocState.Processing && state != DocState.Queued) {
                    LucideIcon(Lucide.RefreshCw, contentDescription = "Reprocess", size = 20.dp, tint = c.control, animateKey = taps)
                }
            }
        }
        when (state) {
            DocState.Processing -> {
                val step = STAGES.indexOfFirst { it.first == item.stage }.coerceAtLeast(0)
                LinearProgressIndicator(progress = { (step + 1f) / STAGES.size }, Modifier.fillMaxWidth(), color = c.brand, trackColor = c.tint)
                Text(STAGES[step].second, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp), color = c.muted)
            }
            DocState.Queued -> Unit
            DocState.Ready -> {
                Text(
                    listOf(plural(doc.pageCount.toInt(), "page"), plural(doc.tableCount.toInt(), "table"), plural(doc.charCount.toInt(), "character")).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp), color = c.muted,
                )
                // design/library.md E: the messy notes wait for the app.
                if (messy?.waiting == true) Text("Waiting for you to open the app to read messy notes.", style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp), color = c.muted)
            }
            DocState.Failed, DocState.NotSupported -> Unit
        }
        // Ready too: reprocessing it failed and it stays as it was.
        if (state != DocState.Processing && state != DocState.Queued) doc.errorMessage?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp), color = c.wrongInk)
        }
        if (item.warnings.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Tokens.Space2), verticalArrangement = Arrangement.spacedBy(Tokens.Space2)) {
                item.warnings.forEach { Pill(it, PillTone.Warn) }
            }
        }
        if (!removing) Row(verticalAlignment = Alignment.CenterVertically) {
            val turn by animateFloatAsState(if (open) 180f else 0f, tween(if (reduceMotion()) 0 else Motion.Base), label = "details")
            IconAction(
                Lucide.ChevronDown, "Details", onDetails,
                Modifier.semantics { stateDescription = if (open) "Expanded" else "Collapsed" }.graphicsLayer { rotationZ = turn }, enabled = state == DocState.Ready,
            )
            Spacer(Modifier.weight(1f))
            var taps by remember { mutableIntStateOf(0) }
            IconButton({ taps++; onSave() }, Modifier.size(48.dp)) {
                LucideIcon(Lucide.Download, contentDescription = "Save PDF", size = 20.dp, tint = c.control, animateKey = taps)
            }
        }
        if (open) ExtractedView(extracted, aiPairs = messy?.pairs.orEmpty(), onAdd = onAddPairs)
    }
}

@Composable
private fun StatePill(state: DocState) {
    val tone = when (state) {
        DocState.Queued -> PillTone.Neutral
        DocState.Processing -> PillTone.Info
        DocState.Ready -> PillTone.Correct
        DocState.Failed -> PillTone.Wrong
        DocState.NotSupported -> PillTone.Warn
    }
    Pill(state.label, tone)
}

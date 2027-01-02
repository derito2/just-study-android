package com.dero.juststudykorean.ui.library

import androidx.compose.foundation.selection.toggleable
import com.dero.juststudykorean.data.documents.WhatGoes
import com.dero.juststudykorean.ui.navigation.LocalPeeking
import com.dero.juststudykorean.ui.components.Lucide
import com.dero.juststudykorean.ui.components.IconAction
import androidx.activity.compose.BackHandler
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dero.juststudykorean.data.documents.LibraryDocument
import com.dero.juststudykorean.data.notes.NOTES_PDF
import com.dero.juststudykorean.ui.components.ButtonLook
import com.dero.juststudykorean.ui.components.ErrorState
import com.dero.juststudykorean.ui.components.JsCheckbox
import com.dero.juststudykorean.ui.components.JsDialog
import com.dero.juststudykorean.ui.components.JsSnackbarHost
import com.dero.juststudykorean.ui.components.JsTopBarScreen
import com.dero.juststudykorean.ui.components.LoadingState
import com.dero.juststudykorean.ui.components.StickerButton
import com.dero.juststudykorean.ui.components.StickerColor
import com.dero.juststudykorean.ui.components.StickerSize
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.Tokens
import java.time.ZoneId

@Composable
fun LibraryScreen(onMore: () -> Unit, onAllVocabulary: () -> Unit, onTemplate: () -> Unit, vm: LibraryViewModel = hiltViewModel()) {
    val docs by vm.documents.collectAsStateWithLifecycle()
    val uploading by vm.uploading.collectAsStateWithLifecycle()
    val open by vm.open.collectAsStateWithLifecycle()
    val extracted by vm.extracted.collectAsStateWithLifecycle()
    val duplicates by vm.duplicates.collectAsStateWithLifecycle()
    val goes by vm.goes.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val peeking = LocalPeeking.current
    LaunchedEffect(peeking) { if (!peeking) vm.messages.collect { snackbar.showSnackbar(it) } }

    val context = LocalContext.current
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { vm.upload(it) }
    // The first upload asks for notifications (the progress); if you say no, the PDF is processed all the same.
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { pick.launch(arrayOf("application/pdf")) }
    var saving by remember { mutableStateOf<String?>(null) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val stored = saving
        saving = null
        if (uri != null && stored != null) vm.savePdf(stored, uri)
    }

    LibraryContent(
        docs, uploading, open, extracted, duplicates, snackbar, ZoneId.systemDefault(), onMore, onAllVocabulary,
        onTemplate = onTemplate,
        onUpload = {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                pick.launch(arrayOf("application/pdf"))
            } else {
                ask.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onReprocess = vm::reprocess, onDetails = vm::toggle, onDelete = vm::delete,
        onSave = { d -> saving = d.document.storedName; save.launch(d.document.originalName) },
        onRetry = vm::retry, onSkip = vm::skipDuplicate, onSkipAll = vm::skipAllDuplicates,
        goes = goes, onAskDelete = vm::askDelete,
    )
}

/** Library (design/library.md): upload, All vocabulary and a Card per PDF, newest first. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryContent(
    state: DocumentsState,
    uploading: Boolean,
    open: Long?,
    extracted: Map<Long, ExtractedState>,
    duplicates: DuplicatesShown?,
    snackbar: SnackbarHostState,
    zone: ZoneId,
    onMore: () -> Unit,
    onAllVocabulary: () -> Unit,
    onUpload: () -> Unit,
    onReprocess: (Long) -> Unit,
    onDetails: (Long) -> Unit,
    onDelete: (Long, Boolean) -> Unit,
    onSave: (LibraryDocument) -> Unit,
    onRetry: () -> Unit,
    onSkip: () -> Unit,
    onSkipAll: () -> Unit,
    removingAtStart: Boolean = false,
    onTemplate: () -> Unit = {},
    /** What deleting a document takes, counted when its dialog opens ([onAskDelete]). */
    goes: Pair<Long, WhatGoes>? = null,
    onAskDelete: (Long) -> Unit = {},
) {
    val c = JustStudyTheme.colors
    var deleting by remember { mutableStateOf<LibraryDocument?>(null) }
    // design/botones.md 5: leaving Library forgets it.
    var removing by remember { mutableStateOf(removingAtStart) }
    val hasFiles = state.documents?.isNotEmpty() == true
    LaunchedEffect(hasFiles, state.documents == null) { if (state.documents != null && !hasFiles) removing = false }
    BackHandler(removing && !LocalPeeking.current) { removing = false }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        JsTopBarScreen("Library", "자료실", onMore = onMore, onBack = null) { top ->
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = top + PaddingValues(Tokens.Space4),
                verticalArrangement = Arrangement.spacedBy(Tokens.Space3),
            ) {
                item(key = "upload") { UploadCard(uploading, onUpload) }
                item(key = "vocabulary") {
                    Row(horizontalArrangement = Arrangement.spacedBy(Tokens.Space2), verticalAlignment = Alignment.CenterVertically) {
                        StickerButton("All vocabulary", onAllVocabulary, Modifier.weight(1f), color = StickerColor.Fix, ko = "모든 단어", look = ButtonLook.Jelly)
                        if (hasFiles) IconAction(Lucide.Trash2, if (removing) "Done deleting" else "Delete files", { removing = !removing }, color = if (removing) StickerColor.Danger else StickerColor.Gray)
                    }
                }
                val docs = state.documents
                when {
                    state.error -> item(key = "error") { ErrorState("Could not load documents.", onRetry) }
                    docs == null -> item(key = "loading") { LoadingState("Loading…") }
                    docs.isEmpty() -> item(key = "empty") {
                        Column {
                            Text("No documents yet. Upload a PDF and get to work.", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp), color = c.muted)
                            // Fase 10: the Notes template lives in Settings; back returns here.
                            Box(Modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onTemplate), contentAlignment = Alignment.CenterStart) {
                                Text("How to write notes: Notes template", style = JustStudyTheme.korean.bodyBold.copy(fontSize = 14.sp), color = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) c.brandText else c.action)
                            }
                        }
                    }
                    else -> items(docs, key = { it.document.id }) { d ->
                        DocumentCard(
                            d, open == d.document.id, extracted[d.document.id], zone,
                            onReprocess = { onReprocess(d.document.id) }, onDetails = { onDetails(d.document.id) },
                            onDelete = { deleting = d; onAskDelete(d.document.id) }, onSave = { onSave(d) }, removing = removing,
                        )
                    }
                }
            }
        }
        JsSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
    deleting?.let { d ->
        var keep by rememberSaveable { mutableStateOf(false) }
        DeleteDialog(d.document.originalName, goes?.takeIf { it.first == d.document.id }?.second, keep, { keep = it }, { deleting = null }) { deleting = null; onDelete(d.document.id, !keep) }
    }
    duplicates?.let { DuplicateDialog(it, onSkip, onSkipAll) }
}

/** D0240-8: [goes] null while it is counted; [keep]: «Keep its flashcards» is ticked. */
@Composable
internal fun DeleteDialog(filename: String, goes: WhatGoes?, keep: Boolean, onKeep: (Boolean) -> Unit, onDismiss: () -> Unit, onDelete: () -> Unit) = JsDialog(
    "Delete ${filename.replace("_", "_\u200B")}?", null, // a long name goes on in the next line, after a "_"
    if (goes == null) "Counting its flashcards…" else deleteText(goes, keep, notes = filename == NOTES_PDF),
    onDismiss,
    confirm = { m -> StickerButton("Delete", onDelete, m, enabled = goes != null, color = StickerColor.Danger, ko = "삭제", koreanOnly = true, look = ButtonLook.Soft) },
    dismiss = { m -> StickerButton("Cancel", onDismiss, m, color = StickerColor.Gray, ko = "취소", koreanOnly = true, look = ButtonLook.Soft) },
) {
    if (goes != null && goes.cards > 0) Row(
        Modifier.fillMaxWidth().toggleable(keep, role = Role.Checkbox, onValueChange = onKeep).padding(vertical = Tokens.Space3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        JsCheckbox(keep)
        Spacer(Modifier.width(Tokens.Space3))
        Text("Keep its flashcards", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

private fun count(n: Int, one: String) = if (n == 1) "1 $one" else "$n ${one}s"

/** D0240-8: what goes and what stays, with the real numbers ([keep]: its deck stays; [notes]: it is the PDF of Notes, design/notes.md 5). */
internal fun deleteText(w: WhatGoes, keep: Boolean, notes: Boolean = false): String {
    val cards = count(w.cards, "flashcard")
    val reviews = if (w.cards == 1) "its reviews" else "their reviews"
    val gone = listOfNotNull(
        cards.takeIf { w.cards > 0 && !keep }, reviews.takeIf { w.reviews > 0 && !keep }, count(w.answers, "quiz answer").takeIf { w.answers > 0 },
    ).ifEmpty { listOf("the PDF and its text") }
    return listOfNotNull(
        "This deletes ${if (gone.size < 3) gone.joinToString(" and ") else "${gone[0]}, ${gone[1]} and ${gone[2]}"}.",
        if (w.cards == 1) "Its flashcard stays, with its reviews.".takeIf { keep } else "Its $cards stay, with their reviews.".takeIf { keep && w.cards > 0 },
        when {
            w.shared == 0 -> null
            w.shared == 1 -> if (w.cards == 0) "Its flashcard is also in another PDF and stays." else "1 is also in another PDF and stays."
            else -> if (w.cards == 0) "Its ${w.shared} flashcards are also in other PDFs and stay." else "${w.shared} are also in other PDFs and stay."
        },
        "Every note you wrote in Notes goes too.".takeIf { notes },
    ).joinToString(" ") + "\n\nThis can't be undone. Your streak and study time stay."
}

/** Upload a PDF: dashed 2 dp `field` border, 24 dp padding, centered; Choose files opens SAF (several PDFs at once). */
@Composable
private fun UploadCard(uploading: Boolean, onUpload: () -> Unit) {
    val c = JustStudyTheme.colors
    Column(
        Modifier.fillMaxWidth()
            .drawBehind {
                val r = 16.dp.toPx()
                drawRoundRect(
                    c.field, cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))),
                )
            }
            .padding(Tokens.Space6),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Tokens.Space2),
    ) {
        Text("Upload a PDF · PDF 올리기", style = JustStudyTheme.korean.bodyBold, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
        Text(
            "Digital PDFs only, one or several at once. Scanned PDFs are not supported (no OCR).",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp), color = c.muted, textAlign = TextAlign.Center,
        )
        StickerButton(if (uploading) "Uploading…" else "Choose files", onUpload, enabled = !uploading, size = StickerSize.Default, ko = if (uploading) "올리는 중…" else "파일 선택", koreanOnly = true, look = ButtonLook.JellyRound)
    }
}

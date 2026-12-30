package com.dero.juststudykorean.ui.screens

import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.dero.juststudykorean.ui.components.ButtonLook
import com.dero.juststudykorean.ui.components.PillTone
import com.dero.juststudykorean.ui.components.Pill
import com.dero.juststudykorean.ui.components.StickerSize
import com.dero.juststudykorean.ai.NanoStatus
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import com.dero.juststudykorean.ui.components.JsDialog
import androidx.compose.foundation.border
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dero.juststudykorean.data.prefs.ThemeMode
import com.dero.juststudykorean.ui.components.ErrorState
import com.dero.juststudykorean.ui.components.JsTopBarScreen
import com.dero.juststudykorean.ui.components.Lucide
import com.dero.juststudykorean.ui.components.LucideIcon
import com.dero.juststudykorean.ui.components.SelectedGroup
import com.dero.juststudykorean.ui.components.StickerButton
import com.dero.juststudykorean.ui.components.StickerColor
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.Tokens
import java.time.LocalDate

private val BACKUP_TYPES = arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")

/** Settings (design/shell.md): Theme, Import backup and Export backup. Files only through SAF. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onMore: () -> Unit, vm: SettingsViewModel = hiltViewModel()) {
    val theme by vm.themeMode.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val importing by vm.importing.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val nano by vm.nano.collectAsStateWithLifecycle()
    val reminder by vm.reminder.collectAsStateWithLifecycle()
    var notificationsOff by rememberSaveable { mutableStateOf(false) }
    var pickingTime by rememberSaveable { mutableStateOf(false) }
    // Android asks for the notification permission the first time; refused, the switch stays off with the notice.
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationsOff = !granted
        if (granted) vm.setReminder(reminder.copy(on = true))
    }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(vm) { vm.messages.collect { snackbar.showSnackbar(it) } }

    var pending by rememberSaveable { mutableStateOf<String?>(null) } // chosen file, waiting for confirmation
    var licenses by rememberSaveable { mutableStateOf(false) }
    var importTaps by remember { mutableIntStateOf(0) }
    var exportTaps by remember { mutableIntStateOf(0) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> pending = uri?.toString() }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri -> uri?.let(vm::export) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val saveTemplateAs = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(DOCX_MIME)) { uri ->
        uri?.let { scope.launch { snackbar.showSnackbar(if (saveTemplate(context, it)) TEMPLATE_SAVED else TEMPLATE_FAILED) } }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        JsTopBarScreen("Settings", "설정", onMore = onMore, onBack = null) { top ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top)) {
                SettingsRow(Lucide.Moon, "Theme", "System follows your phone.", animateKey = theme)
                SelectedGroup(
                    options = ThemeMode.entries.map { it.name },
                    selected = theme.ordinal,
                    onSelect = { vm.setTheme(ThemeMode.entries[it]) },
                    modifier = Modifier.fillMaxWidth().padding(start = Tokens.Space4, end = Tokens.Space4, bottom = Tokens.Space2),
                )
                GroupDivider()
                ReminderRow(reminder, notificationsOff, onToggle = { on ->
                    when {
                        !on -> vm.setReminder(reminder.copy(on = false))
                        android.os.Build.VERSION.SDK_INT < 33 || androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) ==
                            android.content.pm.PackageManager.PERMISSION_GRANTED -> { notificationsOff = false; vm.setReminder(reminder.copy(on = true)) }
                        else -> askNotifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }
                }, onTime = { pickingTime = true })
                GroupDivider()
                SettingsRow(Lucide.Download, "Import backup", "Replace everything with a .jsbackup.zip.", animateKey = importTaps, enabled = !busy) {
                    importTaps++
                    pick.launch(BACKUP_TYPES)
                }
                SettingsRow(Lucide.Download, "Export backup", "Save everything to a .jsbackup.zip.", animateKey = exportTaps, iconRotation = 180f, enabled = !busy) {
                    exportTaps++
                    save.launch("juststudy-backup-${LocalDate.now()}.jsbackup.zip")
                }
                NotesTemplateRow { saveTemplateAs.launch(NOTES_TEMPLATE_FILE) }
                OnDeviceAiRow(nano, vm::downloadNano)
                Column(Modifier.padding(horizontal = Tokens.Space4), verticalArrangement = Arrangement.spacedBy(Tokens.Space3)) {
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth(), color = JustStudyTheme.colors.brand, trackColor = JustStudyTheme.colors.tint, gapSize = 0.dp)
                    error?.let { ErrorState(it, onRetry = { pick.launch(BACKUP_TYPES) }, title = "Couldn't finish") }
                }
                SettingsRow(Lucide.FileText, "Licenses", "Poppins (OFL), Lucide (ISC), MuPDF (AGPL), Kiwi (Apache 2.0).", animateKey = null) { licenses = true } // R1-04
                val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
                Text("Version $version", Modifier.fillMaxWidth().padding(vertical = Tokens.Space6), style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp), color = JustStudyTheme.colors.muted, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }

    if (licenses) LicensesScreen { licenses = false }
    if (pickingTime) ReminderTimeDialog(reminder.minuteOfDay, onDismiss = { pickingTime = false }) { minute ->
        pickingTime = false
        vm.setReminder(reminder.copy(minuteOfDay = minute))
    }

    ImportDialogs(
        confirming = pending != null, importing = importing,
        onCancel = { pending = null },
        onReplace = { pending?.let { uri -> pending = null; vm.import(android.net.Uri.parse(uri)) } },
    )
}

/** P-50: Replace everything? with its two buttons. P-51: while it runs, a dialog that can't be dismissed, with a progress bar. */
@Composable
internal fun ImportDialogs(confirming: Boolean, importing: Boolean, onCancel: () -> Unit, onReplace: () -> Unit) {
    if (confirming) JsDialog(
        "Replace everything?", null,
        "Everything in the app now is deleted and replaced with the backup. This can't be undone.",
        onCancel,
        confirm = { m -> StickerButton("Replace", onReplace, m, color = StickerColor.Danger, look = ButtonLook.Soft) },
        dismiss = { m -> StickerButton("Cancel", onCancel, m, color = StickerColor.Gray, ko = "취소", koreanOnly = true, look = ButtonLook.Soft) },
    )
    if (importing) Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
        Column(
            Modifier.fillMaxWidth()
                .border(Tokens.Border, JustStudyTheme.colors.line, MaterialTheme.shapes.large)
                .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.large)
                .padding(Tokens.Space6),
            verticalArrangement = Arrangement.spacedBy(Tokens.Space4),
        ) {
            Text("Importing your backup…", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            LinearProgressIndicator(Modifier.fillMaxWidth(), color = JustStudyTheme.colors.brand, trackColor = JustStudyTheme.colors.tint, gapSize = 0.dp)
        }
    }
}

/** Settings → Notes: saves the .docx template through SAF (the caller opens the file picker). */
@Composable
internal fun NotesTemplateRow(onClick: () -> Unit) =
    SettingsRow(Lucide.FileText, "Notes template", "A .docx to write notes the app can read.", animateKey = null, onClick = onClick)

/** design/grammar-calendar-settings.md: a 2 dp `line` divider between groups. */
@Composable
private fun GroupDivider() =
    androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = Tokens.Space2), thickness = Tokens.Border, color = JustStudyTheme.colors.line)

private val TIME = java.time.format.DateTimeFormatter.ofPattern("h:mm a", java.util.Locale.US)

/**
 * Settings → Study → Daily Reminder (design/beta.md 8): a ThemeSwitch; on, the time in `action` (opens the TimePicker);
 * after a refused permission, *Notifications are off for this app.* (12 sp, `wrong-ink`).
 */
@Composable
internal fun ReminderRow(reminder: com.dero.juststudykorean.data.prefs.Reminder, notificationsOff: Boolean, onToggle: (Boolean) -> Unit, onTime: () -> Unit) {
    val colors = JustStudyTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            SettingsRow(Lucide.Bell, "Daily Reminder", "A quiet reminder with your cards due.", animateKey = null, below = {
                if (reminder.on) Text(
                    java.time.LocalTime.MIN.plusMinutes(reminder.minuteOfDay.toLong()).format(TIME),
                    Modifier.clickable(onClick = onTime).padding(vertical = Tokens.Space1),
                    // `action` is a fill colour, the same in both themes: on dark it is unreadable, so dark uses brandText.
                    style = JustStudyTheme.korean.bodyBold, color = if (colors.background == Tokens.BackgroundDark) colors.brandText else colors.action,
                )
                if (notificationsOff && !reminder.on) Text("Notifications are off for this app.", style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp), color = colors.wrongInk)
            })
        }
        com.dero.juststudykorean.ui.components.ThemeSwitch(
            reminder.on, onToggle,
            Modifier.padding(end = Tokens.Space6).semantics { contentDescription = "Daily Reminder" }, // TalkBack: not just "Switch"
        )
    }
}

/** Material 3's TimePicker in a dialog (*Cancel* / *OK*). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(minuteOfDay: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    val state = androidx.compose.material3.rememberTimePickerState(minuteOfDay / 60, minuteOfDay % 60, is24Hour = false)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { DialogText("OK") { onPick(state.hour * 60 + state.minute) } },
        dismissButton = { DialogText("Cancel", onDismiss) },
        text = { androidx.compose.material3.TimePicker(state) },
    )
}

/** Material's text button with the app's press (D0229-1). */
@Composable
private fun DialogText(text: String, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    androidx.compose.material3.TextButton(onClick, Modifier.indication(source, LocalIndication.current), interactionSource = source) { Text(text) }
}

/** A Settings row, like MoreSheet's: 56 dp, `control` icon, `body-bold` name and one `muted` line ([below]: under it). */
@Composable
private fun SettingsRow(
    icon: Lucide,
    title: String,
    line: String,
    animateKey: Any?,
    iconRotation: Float = 0f,
    enabled: Boolean = true,
    below: (@Composable () -> Unit)? = null, // before onClick: a trailing lambda stays the click
    onClick: (() -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(if (onClick != null) Modifier.clickable(enabled = enabled, onClick = onClick) else Modifier)
            .padding(horizontal = Tokens.Space6, vertical = Tokens.Space2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LucideIcon(icon, contentDescription = null, modifier = Modifier.rotate(iconRotation), tint = JustStudyTheme.colors.control, animateKey = animateKey)
        Spacer(Modifier.width(Tokens.Space4))
        Column {
            Text(title, style = JustStudyTheme.korean.bodyBold, color = MaterialTheme.colorScheme.onSurface)
            Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            below?.invoke()
        }
    }
}

/** Settings → On-device AI (design/grammar-calendar-settings.md): AICore's state and, only if Downloadable, Download. */
@Composable
internal fun OnDeviceAiRow(status: NanoStatus, onDownload: () -> Unit) {
    val colors = JustStudyTheme.colors
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { SettingsRow(Lucide.Sparkles, "GNano", "Gemini Nano runs on your phone. No internet.", animateKey = null) }
            Box(Modifier.padding(end = Tokens.Space6)) {
                when (status) {
                    NanoStatus.Available -> Pill("Ready", PillTone.Correct)
                    NanoStatus.Downloadable -> StickerButton("Download", onDownload, color = StickerColor.Action, size = StickerSize.Small, look = ButtonLook.Soft)
                    is NanoStatus.Downloading -> Text(status.percent?.let { "$it %" } ?: "Downloading…", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                    NanoStatus.Unavailable -> Pill("Not available", PillTone.Neutral)
                }
            }
        }
        val below = Modifier.padding(start = Tokens.Space6 + 24.dp + Tokens.Space4, end = Tokens.Space6, bottom = Tokens.Space2)
        when (status) {
            NanoStatus.Downloadable -> Text("Needs Wi-Fi and a few GB of space.", below, style = MaterialTheme.typography.bodySmall, color = colors.muted)
            is NanoStatus.Downloading -> status.percent?.let { pct ->
                LinearProgressIndicator({ pct / 100f }, below.fillMaxWidth(), color = colors.brand, trackColor = colors.tint, gapSize = 0.dp)
            } ?: LinearProgressIndicator(below.fillMaxWidth(), color = colors.brand, trackColor = colors.tint, gapSize = 0.dp)
            NanoStatus.Unavailable -> Text("The app works the same without it.", below, style = MaterialTheme.typography.bodySmall, color = colors.muted)
            NanoStatus.Available -> Unit
        }
    }
}


/** R1-04 (design/grammar-calendar-settings.md): the licenses' texts, from assets/licenses (no internet). */
@Composable
private fun LicensesScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    val texts = remember {
        context.assets.list("licenses").orEmpty().sorted().map { name -> context.assets.open("licenses/$name").bufferedReader().use { it.readText() } }
    }
    androidx.compose.ui.window.Dialog(onClose, androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            com.dero.juststudykorean.ui.quiz.SmallBar(Lucide.X, "Close licenses", "Licenses", null, onClose)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Tokens.Space4), verticalArrangement = Arrangement.spacedBy(Tokens.Space4)) {
                texts.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface) }
            }
        }
    }
}

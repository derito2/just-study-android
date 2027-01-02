package com.dero.juststudykorean.ui.music

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dero.juststudykorean.korean.ai.MusicAction
import com.dero.juststudykorean.korean.ai.bullets
import com.dero.juststudykorean.korean.ai.explanation
import com.dero.juststudykorean.korean.ai.meaningSections
import com.dero.juststudykorean.korean.ai.translationParts
import com.dero.juststudykorean.korean.ai.wordRows
import com.dero.juststudykorean.korean.norm
import com.dero.juststudykorean.ui.components.ButtonLook
import com.dero.juststudykorean.ui.components.AiMark
import com.dero.juststudykorean.ui.components.BannerTone
import com.dero.juststudykorean.ui.components.FilterPill
import com.dero.juststudykorean.ui.components.JsTextField
import com.dero.juststudykorean.ui.components.LoadingState
import com.dero.juststudykorean.ui.components.Pill
import com.dero.juststudykorean.ui.components.PillTone
import com.dero.juststudykorean.ui.components.ResultBanner
import com.dero.juststudykorean.ui.components.StickerButton
import com.dero.juststudykorean.ui.components.StickerColor
import com.dero.juststudykorean.ui.components.StickerSize
import com.dero.juststudykorean.ui.components.ThemeSwitch
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.Tokens

private val HANGUL = Regex("[가-힣]")

data class AnalysisActions(
    val onTab: (MusicAction) -> Unit = {},
    val onContext: (Boolean) -> Unit = {},
    val onCancel: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onSettings: () -> Unit = {},
    val onYours: (String) -> Unit = {},
    /** Save Word (design/music.md 6.1): the word, its base form from the rules (or null) and the model's meaning. */
    val onSaveWord: (String, String?, String) -> Unit = { _, _, _ -> },
)

/** design/music.md 5: the quoted text, Include Nearby Lines, the five tabs and each tab's state. Goes inside a JsSheet titled Analyze. */
@Composable
fun AnalysisSheet(an: AnalysisUi, a: AnalysisActions) {
    val c = JustStudyTheme.colors
    Column(Modifier.padding(horizontal = Tokens.Space6), verticalArrangement = Arrangement.spacedBy(Tokens.Space3)) {
        Text(
            an.quote, Modifier.heightIn(max = 84.dp).verticalScroll(rememberScrollState()),
            style = JustStudyTheme.korean.koBody, color = MaterialTheme.colorScheme.onSurface,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Include Nearby Lines", Modifier.weight(1f), style = JustStudyTheme.korean.bodyBold, color = MaterialTheme.colorScheme.onSurface)
            ThemeSwitch(an.withContext, a.onContext)
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Tokens.Space2)) {
            MusicAction.entries.forEach { t -> FilterPill(t.name, t == an.tab, { a.onTab(t) }) }
        }
        // The rules' parts never wait for the model (Grammar's From the rules, Words from your notes).
        if (an.tab == MusicAction.Grammar) FromTheRules(an)
        if (an.tab == MusicAction.Words) NotesWords(an)
        when (val s = an.tabs[an.tab]) {
            null, TabState.Loading -> {
                LoadingState("Analyzing…")
                StickerButton("Cancel", a.onCancel, size = StickerSize.Small, color = StickerColor.Gray, ko = "취소", koreanOnly = true, look = ButtonLook.Soft)
            }
            TabState.NoNano -> {
                Text("GNano isn't ready. The rules and your own translation still work.", style = MaterialTheme.typography.bodyMedium, color = c.muted)
                StickerButton("Open Settings", a.onSettings, size = StickerSize.Small, look = ButtonLook.JellyRound)
            }
            TabState.Busy -> Retry("GNano is busy. Try again in a moment.", a.onRetry)
            TabState.Failed -> ResultBanner(
                BannerTone.Wrong, if (an.first == an.last) "Couldn't analyze this text. Try again." else "Couldn't analyze this text. Try a shorter selection.", Modifier.fillMaxWidth(),
                action = { StickerButton("Retry", a.onRetry, size = StickerSize.Small, color = StickerColor.Gray, look = ButtonLook.Soft) },
            )
            TabState.Cancelled -> Retry("Analysis cancelled.", a.onRetry)
            is TabState.Ok -> Result(an, s.text, a.onSaveWord)
        }
        if (an.tab == MusicAction.Translation && an.word == null && an.first == an.last) YourTranslation(an.yours, a.onYours)
        if (an.tab == MusicAction.Explain) Examples(an)
    }
}

@Composable
private fun Retry(text: String, onRetry: () -> Unit) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = JustStudyTheme.colors.muted)
    StickerButton("Retry", onRetry, size = StickerSize.Small, color = StickerColor.Gray, look = ButtonLook.Soft)
}

@Composable
private fun Title(text: String) = Text(text, style = JustStudyTheme.korean.bodyBold, color = MaterialTheme.colorScheme.onSurface)

@Composable
private fun Body(text: String) = Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)

/** The model's part of a tab, with its AiMark. */
@Composable
private fun Result(an: AnalysisUi, text: String, onSaveWord: (String, String?, String) -> Unit) {
    when (an.tab) {
        MusicAction.Meaning -> { AiMark(); meaningSections(text).forEach { (h, t) -> Title(h); Body(t) } }
        MusicAction.Translation -> {
            Pill("GNano translation · may be wrong", PillTone.Warn)
            AiMark()
            val (literal, natural, note) = translationParts(text)
            Title("Literal"); Body(literal)
            Title("Natural"); Body(natural)
            note?.let { Title("Note"); Body(it) }
        }
        MusicAction.Grammar -> { AiMark(); bullets(text, except = an.quote).take(5).forEach { Body("• $it") } }
        MusicAction.Words -> {
            val known = an.rules.filter { it.meaning != null }.flatMap { listOfNotNull(it.surface, it.base) }.map(::norm).toSet()
            val rows = wordRows(text)
                .filter { (w, _) -> norm(w.substringBefore(" (")) !in known }.take(5)
            if (rows.isNotEmpty()) AiMark()
            rows.forEach { (w, meaning) ->
                val word = w.substringBefore(" (").trim()
                val base = an.rules.firstOrNull { it.surface == word }?.base ?: w.substringAfter(" (", "").substringBefore(")").takeIf { HANGUL.containsMatchIn(it) }
                Column(verticalArrangement = Arrangement.spacedBy(Tokens.Space1)) {
                    Title(w); Body(meaning.substringBefore(" — "))
                    // English expressions have a meaning but are not saved (design/music.md 5).
                    if (HANGUL.containsMatchIn(word)) StickerButton("Save Word", { onSaveWord(word, base, meaning.substringBefore(" — ").trim()) }, size = StickerSize.Small, look = ButtonLook.JellyRound)
                }
            }
        }
        MusicAction.Explain -> { AiMark(); Body(explanation(text)) }
    }
}

/** Grammar's first part, by the rules only (no AiMark): base form, particle, ending, and a point of your notes. */
@Composable
private fun FromTheRules(an: AnalysisUi) {
    val rows = an.rules.filter { it.base != null || it.particle != null || it.ending != null || it.point != null }
    if (rows.isEmpty()) return
    Title("From the rules")
    rows.forEach { r ->
        val parts = listOfNotNull(r.base?.let { "base form $it" }, r.particle?.let { "particle $it" }, r.ending?.let { "ending $it" }, r.point?.let { "your point ${it.first}: ${it.second}" })
        Body("${r.surface}: ${parts.joinToString(" · ")}")
    }
}

/** Words of your notes: without the model, with From your notes and In your cards. */
@Composable
private fun NotesWords(an: AnalysisUi) {
    an.rules.filter { it.meaning != null }.take(5).forEach { r ->
        val base = r.base ?: r.surface
        Column(verticalArrangement = Arrangement.spacedBy(Tokens.Space1)) {
            Title(if (base != r.surface) "${r.surface} ($base)" else base)
            Body(r.meaning!!)
            Row(horizontalArrangement = Arrangement.spacedBy(Tokens.Space2)) {
                Pill("From your notes", PillTone.Info)
                if (base in an.inCards) Pill("In your cards", PillTone.Neutral)
            }
        }
    }
}

@Composable
private fun Examples(an: AnalysisUi) {
    Title("Examples from Your Notes")
    if (an.examples.isEmpty()) Text("No examples in your notes for these words.", style = MaterialTheme.typography.bodyMedium, color = JustStudyTheme.colors.muted)
    an.examples.forEach { (sentence, doc) ->
        Column {
            Text(sentence, style = JustStudyTheme.korean.koBody, color = MaterialTheme.colorScheme.onSurface)
            Text(doc, style = MaterialTheme.typography.bodySmall, color = JustStudyTheme.colors.muted)
        }
    }
}

/** Yours, without AiMark; it shows under the line in the reader. */
@Composable
private fun YourTranslation(saved: String?, onSave: (String) -> Unit) {
    var text by rememberSaveable(saved) { mutableStateOf(saved.orEmpty()) }
    Title("Your Translation")
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Tokens.Space2)) {
        JsTextField(text, { text = it }, Modifier.weight(1f), placeholder = "Your translation")
        StickerButton("Save", { onSave(text) }, size = StickerSize.Small, enabled = text.trim() != saved.orEmpty(), ko = "저장", koreanOnly = true, look = ButtonLook.JellyRound)
    }
}

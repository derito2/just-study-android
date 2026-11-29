package com.dero.juststudykorean.ui.music

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.korean.ai.MusicAction
import com.dero.juststudykorean.korean.ai.RuleRow
import com.dero.juststudykorean.ui.components.SheetHeader
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** design/music.md 5: the analysis sheet's 5 tabs and its states. Invented lyrics and answers (D12-8). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class MusicAnalysisScreenshotTest {
    private val rules = listOf(
        RuleRow("비가", "비", "가", "rain", null, null),
        RuleRow("와요", "오다", null, null, "-아/어요", null),
    )
    private val base = AnalysisUi(1, 1, null, "\"on a rainy day 비가 와요\"", false, rules = rules, inCards = setOf("비"), yours = "On a rainy day, it rains")
    private val answers = mapOf(
        MusicAction.Meaning to "Meaning: It is raining on this day.\nTone: Calm and a little sad.\nHow Korean and English combine: The English sets the day; 비가 와요 says it rains.\nOther readings: None\nCertainty: The rain is sure; the mood is a reading.",
        MusicAction.Translation to "Literal: on a rainy day, rain comes\nNatural: On a rainy day, it is raining.\nNote: In Korean, rain \"comes\".",
        MusicAction.Grammar to "- 비가: 비 with the subject particle 가.\n- 와요: polite present of 오다, used for rain.",
        MusicAction.Words to "- 비 (비): rain — the subject\n- rainy day (rainy day): a day with rain — sets the time",
        MusicAction.Explain to "Explanation: In Korean, rain \"comes\", so 비가 와요 means it is raining. The English part sets the scene.",
    )

    private fun snap(name: String, dark: Boolean, an: AnalysisUi) = captureRoboImage("src/test/screenshots/$name.png") {
        JustStudyTheme(darkTheme = dark) { Sheet { SheetHeader("Analyze", "분석"); AnalysisSheet(an, AnalysisActions()) } }
    }

    @Composable
    private fun Sheet(content: @Composable () -> Unit) = Column(Modifier.background(MaterialTheme.colorScheme.surface)) { content() }

    private fun tab(a: MusicAction, examples: List<Pair<String, String>> = emptyList()) =
        base.copy(tab = a, tabs = mapOf(a to TabState.Ok(answers.getValue(a))), examples = examples)

    @Test fun meaning() = snap("music_analysis_meaning", false, tab(MusicAction.Meaning))
    @Test fun meaningDark() = snap("music_analysis_meaning_dark", true, tab(MusicAction.Meaning))
    @Test fun translation() = snap("music_analysis_translation", false, tab(MusicAction.Translation))
    @Test fun grammar() = snap("music_analysis_grammar", false, tab(MusicAction.Grammar))
    @Test fun words() = snap("music_analysis_words", false, tab(MusicAction.Words))
    @Test fun explain() = snap("music_analysis_explain", false, tab(MusicAction.Explain, listOf("비가 오면 우산을 써요. = When it rains, I use an umbrella." to "Vocab_weather.pdf")))
    @Test fun explainNoExamples() = snap("music_analysis_explain_none", false, tab(MusicAction.Explain))
    @Test fun loading() = snap("music_analysis_loading", false, base.copy(tabs = mapOf(MusicAction.Meaning to TabState.Loading)))
    @Test fun noNano() = snap("music_analysis_no_nano", false, base.copy(tab = MusicAction.Grammar, tabs = mapOf(MusicAction.Grammar to TabState.NoNano)))
    @Test fun noNanoDark() = snap("music_analysis_no_nano_dark", true, base.copy(tab = MusicAction.Grammar, tabs = mapOf(MusicAction.Grammar to TabState.NoNano)))
    @Test fun failed() = snap("music_analysis_failed", false, base.copy(tabs = mapOf(MusicAction.Meaning to TabState.Failed)))
    @Test fun busy() = snap("music_analysis_busy", false, base.copy(tabs = mapOf(MusicAction.Meaning to TabState.Busy)))
}

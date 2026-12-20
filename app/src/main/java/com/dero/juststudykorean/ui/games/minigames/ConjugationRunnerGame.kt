package com.dero.juststudykorean.ui.games.minigames

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.dero.juststudykorean.ui.games.rememberSavedList
import com.dero.juststudykorean.korean.games.Evaluators
import com.dero.juststudykorean.korean.games.Outcome
import com.dero.juststudykorean.korean.games.RUNNER_FORMS
import com.dero.juststudykorean.korean.games.RoundResult
import com.dero.juststudykorean.korean.games.RoundSpec
import com.dero.juststudykorean.ui.components.OptionState
import com.dero.juststudykorean.ui.components.QuizOption
import com.dero.juststudykorean.ui.games.stage.StageEvent
import com.dero.juststudykorean.ui.games.stage.StageScope
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import com.dero.juststudykorean.ui.theme.reduceMotion
import kotlinx.coroutines.delay

private const val STILL_MS = 6_000L // GA-41
private const val TICK_MS = 100L // a pause loses or gains at most this

/**
 * Conjugation Runner (design/beta.md 7, F7, GA-27): the verb and the ending on top; 5 forms (GA-41) stay still as wide
 * QuizOptions and fade from 1 to 0 in the level's fallMs; tap the right one before it disappears. With "Remove
 * animations" they don't fade: a 6 s counter. Below, {n}/5. Won with 4 of 5. The fade is drawn in the layer.
 */
@Composable
fun ConjugationRunnerGame(spec: RoundSpec.ConjugationRunner, paused: Boolean, onResult: (RoundResult) -> Unit, stage: StageScope) {
    val c = JustStudyTheme.colors
    val still = LocalFrozenMotion.current || reduceMotion()
    // D0211-1: the round outlives the activity (screen off, ColorOS, dark mode): item, choice, score and the time left.
    var index by rememberSaveable(spec) { mutableIntStateOf(0) }
    var right by rememberSaveable(spec) { mutableIntStateOf(0) }
    val failed = rememberSavedList<String>()
    var chosen by rememberSaveable(spec) { mutableStateOf<String?>(null) }
    var missed by rememberSaveable(spec) { mutableStateOf(false) }
    var leftMs by rememberSaveable(spec) { mutableLongStateOf(STILL_MS) }
    val fall = rememberSaveable(spec, saver = Saver({ it.value }, { Animatable(it) })) { Animatable(0f) }
    val started = rememberSaveable(spec) { System.currentTimeMillis() }
    var sent by rememberSaveable(spec) { mutableStateOf(false) }
    // D0211-1: the clock stops while the app is not seen (ON_STOP) and goes on from what was left.
    val seen = LocalLifecycleOwner.current.lifecycle.currentStateAsState().value.isAtLeast(Lifecycle.State.STARTED)
    val q = spec.questions.getOrNull(index)
    val answered = chosen != null || missed
    LaunchedEffect(spec) { stage.clear() }

    fun choose(option: String) {
        if (paused || answered || q == null) return
        chosen = option
        if (option == q.answer) { right++; stage.send(StageEvent.PieceCorrect) } else failed += q.item.key
    }
    // The fade (or the counter); it stops while paused and goes on from where it was.
    LaunchedEffect(index, paused, answered, seen) {
        if (paused || !seen || answered || q == null) return@LaunchedEffect
        if (still) {
            while (leftMs > 0) { delay(TICK_MS); leftMs -= TICK_MS }
        } else {
            fall.animateTo(1f, tween(((1f - fall.value) * spec.fallMs).toInt().coerceAtLeast(1), easing = LinearEasing))
        }
        missed = true
        failed += q.item.key
    }
    LaunchedEffect(index, answered) {
        if (!answered || q == null) return@LaunchedEffect
        delay(if (chosen == q.answer) 400 else 900)
        if (index + 1 >= spec.questions.size) {
            if (sent) return@LaunchedEffect // restored after its result: not sent twice
            sent = true
            val won = Evaluators.runnerWon(right)
            onResult(RoundResult(if (won) Outcome.WON else Outcome.LOST, spec.questions.size - right, System.currentTimeMillis() - started, spec.targets, failed.distinct()))
        } else {
            index++; chosen = null; missed = false; leftMs = STILL_MS; fall.snapTo(0f)
        }
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (q != null) {
            Text("${q.item.korean} · ${q.ending.label}", style = JustStudyTheme.korean.koPrompt, color = MaterialTheme.colorScheme.onSurface)
            Text(q.item.meaning, style = MaterialTheme.typography.bodySmall, color = c.muted)
        }
        Box(Modifier.fillMaxWidth().height(280.dp).clipToBounds()) {
            if (q != null) Column(
                Modifier.fillMaxWidth()
                    .graphicsLayer { alpha = if (still || answered) 1f else 1f - fall.value }, // GA-27: in place, fading; shown whole once answered
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                q.options.forEachIndexed { i, o ->
                    val state = when {
                        !answered -> OptionState.Open
                        o == q.answer -> OptionState.Correct
                        o == chosen -> OptionState.Chosen
                        else -> OptionState.Other
                    }
                    QuizOption(i + 1, o, state, { choose(o) })
                }
            }
        }
        if (still && !answered) Text("${(leftMs + 999) / 1000} s", style = JustStudyTheme.korean.bodyBold, color = c.muted)
        Text(
            "${minOf(index + 1, RUNNER_FORMS)}/${spec.questions.size}", style = MaterialTheme.typography.bodySmall, color = c.muted,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite; contentDescription = "${index + 1} of ${spec.questions.size}, $right right" },
        )
    }
}

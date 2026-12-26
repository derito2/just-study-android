package com.dero.juststudykorean.ui.games.minigames

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.rive.ExperimentalRiveGlobalViewModels
import app.rive.Fit
import app.rive.Rive
import app.rive.RivePointerInputMode
import com.dero.juststudykorean.korean.games.BeomQuestion
import com.dero.juststudykorean.korean.games.GameItem
import com.dero.juststudykorean.ui.components.OptionState
import com.dero.juststudykorean.ui.components.QuizOption
import com.dero.juststudykorean.ui.teacher.BeomMood
import com.dero.juststudykorean.ui.teacher.BeomRive
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import com.dero.juststudykorean.ui.theme.Motion
import com.dero.juststudykorean.ui.theme.reduceMotion

/** What Beom and Deung show in the question card: asking, or the answer to the last one. */
internal enum class BeomCue { Asking, Right, Wrong }

/**
 * D0201-11: "Let's see if you learned", the card over Memory Flip's board once the last pair is found. Beom and Deung on top (Rive,
 * the cast artboards of the Games scene; none if Rive cannot load), the question and its 3 options. [chosen]: the option picked for
 * this question (its colours show until the game moves on); [index]: which question (a new one plays Beom's short `next`).
 */
@Composable
internal fun BeomQuestionCard(
    items: List<GameItem>, question: BeomQuestion, index: Int, chosen: Int?, beom: BeomRive?, deung: BeomRive?, onPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = JustStudyTheme.colors
    val still = LocalFrozenMotion.current || reduceMotion()
    // The app's entrance (as the ribbon's): up 8 dp and in, 240 ms.
    val enter = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, tween(Motion.Base, easing = Motion.EaseOut)) }
    val density = LocalDensity.current.density
    val cue = when (chosen) { null -> BeomCue.Asking; question.item -> BeomCue.Right; else -> BeomCue.Wrong }
    Column(
        modifier.fillMaxWidth()
            .graphicsLayer { alpha = Motion.bannerAlpha(enter.value); translationY = Motion.bannerOffsetDp(enter.value) * density }
            .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.extraLarge)
            .padding(16.dp)
            .semantics { paneTitle = "Let's see if you learned" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (beom != null || deung != null) Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (beom != null) CastRive(beom, cue, index, beomSide = true, still = still, w = 72, h = 94)
            if (deung != null) CastRive(deung, cue, index, beomSide = false, still = still, w = 48, h = 80)
        }
        Spacer(Modifier.height(8.dp))
        Text("Let's see if you learned", Modifier.semantics { heading() }, style = JustStudyTheme.korean.bodyBold, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
        Text("배운 걸 확인해 볼까요?", style = JustStudyTheme.korean.koBody, color = c.muted, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        val asked = items[question.item]
        Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, horizontalAlignment = Alignment.CenterHorizontally) {
            if (question.koreanAsks) {
                Text("What does this mean?", style = MaterialTheme.typography.bodySmall, color = c.muted)
                Text(asked.korean, style = JustStudyTheme.korean.koTitle, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
            } else {
                Text("How do you say it in Korean?", style = MaterialTheme.typography.bodySmall, color = c.muted)
                Text(asked.meaning, style = JustStudyTheme.korean.bodyBold, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
            }
        }
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            question.options.forEachIndexed { i, o ->
                val state = when {
                    chosen == null -> OptionState.Open
                    o == question.item -> OptionState.Correct
                    o == chosen -> OptionState.Chosen
                    else -> OptionState.Other
                }
                QuizOption(i + 1, if (question.koreanAsks) items[o].meaning else items[o].korean, state, { onPick(o) }, marks = false)
            }
        }
    }
}

/**
 * Beom or Deung in the card. Beom thinks while asking (the Teacher `think` pose), plays `correct` / `wrong` with the answer and the
 * short `next` between two questions; Deung is attentive while asking, glad with a right answer and worried with a wrong one.
 * Decoration: TalkBack does not hear it. Motion off: one fixed frame per change.
 */
@OptIn(ExperimentalRiveGlobalViewModels::class)
@Composable
private fun CastRive(rive: BeomRive, cue: BeomCue, index: Int, beomSide: Boolean, still: Boolean, w: Int, h: Int) {
    var frame by remember { mutableIntStateOf(0) }
    LaunchedEffect(rive) { rive.vm.setBoolean("present", true); rive.vm.setBoolean("awake", true) }
    LaunchedEffect(rive, index) { if (index > 0 && beomSide && !still) rive.vm.fireTrigger("next") }
    LaunchedEffect(rive, cue, index) {
        val vm = rive.vm
        vm.setBoolean("attention", cue == BeomCue.Asking)
        if (beomSide) rive.mood(if (cue == BeomCue.Asking) BeomMood.Think else BeomMood.Rest) else vm.setBoolean("nervous", cue == BeomCue.Wrong)
        if (!still) when (cue) {
            BeomCue.Right -> vm.fireTrigger("correct")
            BeomCue.Wrong -> vm.fireTrigger("wrong")
            BeomCue.Asking -> Unit
        }
        if (still) { rive.settle(); frame++ }
    }
    Box(Modifier.size(w.dp, h.dp).clearAndSetSemantics { }) {
        Rive(
            file = rive.file, modifier = Modifier.size(w.dp, h.dp),
            playing = !still, artboard = rive.artboard, stateMachine = rive.stateMachine, viewModelInstance = rive.vm,
            fit = Fit.Contain(), backgroundColor = frame % 2, // both transparent: a new value redraws the fixed frame with motion off
            pointerInputMode = RivePointerInputMode.PassThrough, globalViewModelInstances = mapOf("Palette" to rive.palette),
        )
    }
}


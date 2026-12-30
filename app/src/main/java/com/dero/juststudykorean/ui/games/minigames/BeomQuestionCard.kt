package com.dero.juststudykorean.ui.games.minigames

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dero.juststudykorean.korean.games.BeomQuestion
import com.dero.juststudykorean.korean.games.GameItem
import com.dero.juststudykorean.ui.components.OptionState
import com.dero.juststudykorean.ui.components.QuizOption
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import com.dero.juststudykorean.ui.theme.Motion
import com.dero.juststudykorean.ui.theme.reduceMotion

/**
 * D0201-11: "Let's see if you learned", the card over Memory Flip's board once the last pair is found: the question, its 3 options
 * and Beom or Deung, one of them ([pair], D0232-3). [chosen]: the option picked for this question (its colours show until the game
 * moves on); [index]: which question.
 */
@Composable
internal fun BeomQuestionCard(
    items: List<GameItem>, question: BeomQuestion, index: Int, chosen: Int?, onPick: (Int) -> Unit, modifier: Modifier = Modifier,
    pair: GuestPair = rememberGuests(index),
) {
    val c = JustStudyTheme.colors
    val still = LocalFrozenMotion.current || reduceMotion()
    // The app's entrance (as the ribbon's): up 8 dp and in, 240 ms.
    val enter = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, tween(Motion.Base, easing = Motion.EaseOut)) }
    val density = LocalDensity.current.density
    val ink = MaterialTheme.colorScheme.onSurface
    val images = listOf(pair.first, pair.second).associateWith { painterResource(it.image) }
    // Where everything is, in the card: read when painting, so a character never takes part in the layout.
    var above by remember { mutableFloatStateOf(0f) }
    var card by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val texts = remember { mutableStateMapOf<Int, Rect>() }
    fun Modifier.text(n: Int) = onGloballyPositioned { t -> card?.takeIf { it.isAttached }?.let { texts[n] = it.localBoundingBoxOf(t, clipBounds = false) } }
    Column(
        modifier.fillMaxWidth()
            .onGloballyPositioned { above = it.boundsInParent().top }
            .drawWithContent { // outside the layer below, which would cut the one on top while it comes in
                drawContent()
                val options = texts[OPTIONS] ?: return@drawWithContent
                val place = placeGuest(pair, size.width, above, texts.filterKeys { it != OPTIONS }.values, options.top, this.density) ?: return@drawWithContent
                translate(place.second.left, place.second.top + Motion.bannerOffsetDp(enter.value) * this.density) {
                    with(images.getValue(place.first)) { draw(place.second.size, alpha = Motion.bannerAlpha(enter.value)) }
                }
            }
            .graphicsLayer { alpha = Motion.bannerAlpha(enter.value); translationY = Motion.bannerOffsetDp(enter.value) * density }
            .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.extraLarge)
            .onGloballyPositioned { card = it }
            .padding(start = 16.dp, end = 16.dp, top = 44.dp, bottom = 28.dp)
            .semantics { paneTitle = "Let's see if you learned" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val title = JustStudyTheme.korean.bodyBold.copy(fontSize = 17.5.sp)
        Text("Let's see if you learned", Modifier.text(0).semantics { heading() }, style = title, color = ink, textAlign = TextAlign.Center)
        Text("배운 걸 확인해 볼까요?", Modifier.text(1), style = JustStudyTheme.korean.koBody.copy(fontSize = 14.5.sp), color = c.muted, textAlign = TextAlign.Center)
        Spacer(Modifier.height(14.dp))
        val asked = items[question.item]
        Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (question.koreanAsks) "What does this mean?" else "How do you say it in Korean?", Modifier.text(2), style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.3.sp), color = c.muted)
            if (question.koreanAsks) Text(asked.korean, Modifier.text(3), style = JustStudyTheme.korean.koTitle.copy(fontSize = 26.sp), color = ink, textAlign = TextAlign.Center)
            else Text(asked.meaning, Modifier.text(3), style = title, color = ink, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(16.dp))
        Column(Modifier.text(OPTIONS), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            question.options.forEachIndexed { i, o ->
                val state = when {
                    chosen == null -> OptionState.Open
                    o == question.item -> OptionState.Correct
                    o == chosen -> OptionState.Chosen
                    else -> OptionState.Other
                }
                QuizOption(i + 1, if (question.koreanAsks) items[o].meaning else items[o].korean, state, { onPick(o) }, Modifier.heightIn(min = 57.dp), marks = false, size = 16.sp)
            }
        }
    }
}

private const val OPTIONS = 4

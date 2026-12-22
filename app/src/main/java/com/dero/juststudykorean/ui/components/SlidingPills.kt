package com.dero.juststudykorean.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.Motion
import com.dero.juststudykorean.ui.theme.Tokens
import com.dero.juststudykorean.ui.theme.reduceMotion

/** Where the chosen pill's left edge is: [position] places along, each [width] wide with [gap] between. */
internal fun pillX(position: Float, width: Dp, gap: Dp): Dp = (width + gap) * position

/**
 * Dashboard's Progress (design/botones.md): 1B pills showing [labels] (Korean),
 * TalkBack says [spoken]. The chosen color is one pill that slides to the chosen place (300 ms), never disappears.
 */
@Composable
fun SlidingPills(labels: List<String>, spoken: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = JustStudyTheme.colors
    val gap = Tokens.Space2
    val height = Tokens.ButtonSmH + Tokens.EdgeMd // the height SelectedGroup had, edge included
    val position by animateFloatAsState(selected.toFloat(), if (reduceMotion()) snap() else tween(300, easing = Motion.EaseInOut), label = "pill")
    BoxWithConstraints(modifier.fillMaxWidth().height(height).selectableGroup()) {
        val sources = remember(labels.size) { List(labels.size) { MutableInteractionSource() } }
        val presses = sources.map { rememberButtonPress(ButtonLook.Soft, it) }
        val paint = buttonPaint(StickerColor.Gray)
        val w = (maxWidth - gap * (labels.size - 1)) / labels.size
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            presses.forEach { ButtonFace(ButtonLook.Soft, paint, it, Modifier.weight(1f).fillMaxHeight()) }
        }
        Box(Modifier.offset(x = pillX(position, w, gap)).width(w).fillMaxHeight().posed(ButtonLook.Soft, presses[selected]).background(colors.action, CircleShape))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            labels.forEachIndexed { i, label ->
                val chosen = i == selected
                val ink by animateColorAsState(if (chosen) Color.White else paint.ink, tween(300, easing = Motion.EaseInOut), label = "ink")
                Box(
                    Modifier.weight(1f).fillMaxHeight()
                        .selectable(chosen, sources[i], indication = null, role = Role.Tab) { onSelect(i) }
                        .clearAndSetSemantics { contentDescription = spoken[i]; this.selected = chosen; role = Role.Tab },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, Modifier.posed(ButtonLook.Soft, presses[i]), color = ink, style = JustStudyTheme.korean.buttonSm, textAlign = TextAlign.Center, maxLines = 1)
                }
            }
        }
    }
}

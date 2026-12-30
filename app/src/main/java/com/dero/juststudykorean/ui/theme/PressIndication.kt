package com.dero.juststudykorean.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** How small what you press gets. */
private const val PRESSED = 0.97f

/**
 * D0229-1: pressing never paints a box; what is inside shrinks a little and comes back. Focus from a keyboard draws a
 * [ring]. [still] (Remove animations): no shrinking.
 */
internal data class PressIndication(private val ring: Color, private val still: Boolean) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = PressNode(interactionSource, ring, still)
}

private class PressNode(private val source: InteractionSource, private val ring: Color, private val still: Boolean) : Modifier.Node(), DrawModifierNode {
    private val size = Animatable(1f)
    private var presses = 0
    private var focuses by mutableIntStateOf(0)

    override fun onAttach() {
        coroutineScope.launch {
            var move: Job? = null
            source.interactions.collect {
                when (it) {
                    is FocusInteraction.Focus -> focuses++
                    is FocusInteraction.Unfocus -> focuses--
                    is PressInteraction.Press -> { presses++; move?.cancel(); if (!still) move = launch { size.animateTo(PRESSED, tween(Motion.Press)) } }
                    is PressInteraction.Release, is PressInteraction.Cancel -> {
                        presses--
                        val down = move
                        // A quick tap still shows: it goes all the way down before it comes back.
                        if (presses == 0 && !still) move = launch { down?.join(); size.animateTo(1f, tween(Motion.Fast, easing = Motion.EaseOut)) }
                    }
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        val s = this@PressNode.size.value
        if (s == 1f) drawContent() else scale(s) { this@draw.drawContent() }
        if (focuses > 0) {
            val line = 2.dp.toPx()
            drawRoundRect(ring, Offset(line / 2, line / 2), Size(size.width - line, size.height - line), CornerRadius(8.dp.toPx()), Stroke(line))
        }
    }
}

package com.dero.juststudykorean.ui.teacher

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import com.dero.juststudykorean.ui.theme.Tokens
import com.dero.juststudykorean.ui.theme.reduceMotion
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

/** beom-habla-v1/burbuja.json, in dp: the thinking bubble, and where the tail leaves its edge and ends. */
private const val THINK_W = 151.72f
private const val THINK_H = 46f
private const val TAIL_X = 101.09f
private const val TAIL_W = 16.35f
private const val TIP_X = 93.7f
private const val TIP_Y = -17.16f

/** `burbuja_crece`: 2.5 Hz with damping 0.8 (stiffness = (2π · 2.5)²). */
private const val GROW_DAMPING = 0.8f
private const val GROW_STIFFNESS = 246.7f

/**
 * Teacher's answer: a small bubble with three dots while [thinking] ([label] is what TalkBack hears), then it grows to 90 % of the width
 * and with what is written in it. [tail]: towards Beom, when he is there. [onTap]: a tap on it while the answer is being written.
 */
@Composable
internal fun Bubble(thinking: Boolean, tail: Boolean, label: String = "", onTap: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val colors = JustStudyTheme.colors
    val grow = remember { Animatable(if (thinking) 0f else 1f) }
    LaunchedEffect(thinking) { grow.animateTo(if (thinking) 0f else 1f, spring(GROW_DAMPING, GROW_STIFFNESS)) }
    val density = LocalDensity.current
    val tailLine = remember(density) { with(density) { tail() } }
    val tailFill = remember(density) { with(density) { tail().apply { relativeLineTo(0f, 2.dp.toPx()); relativeLineTo(-TAIL_W.dp.toPx(), 0f); close() } } } // past the edge's line, so none of it is left across the tail
    val dots by remember { derivedStateOf { grow.value < 1 / 2.2f } }
    Box(
        Modifier.testTag("bubble")
            .drawBehind {
                // Not one path for it all: the GPU kept a picture of every size it went through while growing.
                val line = Stroke(Tokens.Border.toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round)
                val corner = CornerRadius(16.dp.toPx())
                drawRoundRect(colors.surface, cornerRadius = corner)
                drawRoundRect(colors.line, cornerRadius = corner, style = line)
                if (tail) { drawPath(tailFill, colors.surface); drawPath(tailLine, colors.line, style = line) }
            }
            .animateContentSize(spring(GROW_DAMPING, GROW_STIFFNESS, IntSize.VisibilityThreshold))
            .then(if (onTap == null) Modifier else Modifier.pointerInput(onTap) { detectTapGestures { onTap() } })
            .then(
                if (thinking) Modifier.size(THINK_W.dp, THINK_H.dp).clearAndSetSemantics { contentDescription = label; testTag = "bubble" }
                else Modifier.fillMaxWidth(0.9f),
            ),
    ) {
        if (!thinking) Column(
            Modifier.graphicsLayer { alpha = ((grow.value - 0.55f) / 0.35f).coerceIn(0f, 1f); compositingStrategy = CompositingStrategy.ModulateAlpha }.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(Tokens.Space2),
        ) { content() }
        if (dots) Dots { max(0f, 1 - grow.value * 2.2f) }
    }
}

/** The three dots, jumping one after the other every 1.05 s; [scale] shrinks them away when the bubble grows. */
@Composable
private fun Dots(scale: () -> Float) {
    val color = JustStudyTheme.colors.muted
    val still = LocalFrozenMotion.current || reduceMotion()
    val turn = if (still) remember { mutableFloatStateOf(0f) }
    else rememberInfiniteTransition(label = "dots").animateFloat(0f, 1f, infiniteRepeatable(tween(1_050, easing = LinearEasing)), label = "dots")
    Canvas(Modifier.size(THINK_W.dp, THINK_H.dp)) {
        repeat(3) { i ->
            val up = max(0f, sin(2 * PI.toFloat() * turn.value - i * 0.8f))
            drawCircle(color, 4.2f.dp.toPx() * scale() * (1 + 0.12f * up), Offset((THINK_W / 2 - 15 + i * 15).dp.toPx(), (24 - 5 * up).dp.toPx()))
        }
    }
}

/** The tail (herramientas/pantalla.py, burbuja()), from one end of its base to the other. */
private fun Density.tail() = Path().apply {
    val x = TAIL_X.dp.toPx(); val w = TAIL_W.dp.toPx(); val px = TIP_X.dp.toPx(); val py = TIP_Y.dp.toPx()
    moveTo(x, 0f)
    cubicTo(x + w * 0.05f, -w * 0.45f, x - w * 0.1f, -w * 0.8f, px, py)
    cubicTo(x + w * 0.55f, py + w * 0.2f, x + w * 0.9f, -w * 0.35f, x + w, 0f)
}

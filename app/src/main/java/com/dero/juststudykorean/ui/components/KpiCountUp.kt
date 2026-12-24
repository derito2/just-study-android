package com.dero.juststudykorean.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import com.dero.juststudykorean.ui.theme.reduceMotion
import kotlin.math.PI
import kotlin.math.cos

/** M-5 (design/polish.md P-06): the KPIs come in only the first time the Dashboard shows its data after the app starts. */
object KpiCountUp {
    @Volatile private var consumed = false

    /** The Dashboard has shown its data: from now on the figures are simply there. */
    fun consume() { consumed = true }

    internal fun shouldAnimate() = !consumed

    internal fun reset() { consumed = false }
}

/** design/kpis-etiqueta.md 3: how the KPIs come in, by the milliseconds since the data arrived. */
internal object KpiEntry {
    /** The arrow's second hop ends: everything is in place. */
    const val End = 2_400f
    private val Roll = CubicBezierEasing(0.2f, 0.9f, 0.2f, 1f)
    private val Pop = CubicBezierEasing(0.34f, 1.7f, 0.6f, 1f)

    /** How far (0..1) the digit at [index] of its number has rolled: 1 s, each one 90 ms after the one before. */
    fun roll(ms: Float, index: Int): Float = Roll.transform(((ms - 90f * index) / 1_000f).coerceIn(0f, 1f))

    /** The tag's scale: from 500 ms, in 450 ms, a little over 1 before it settles. */
    fun tag(ms: Float): Float = Pop.transform(((ms - 500f) / 450f).coerceIn(0f, 1f))

    /** The arrow's way (0..1) towards where it points: there and back, twice, 700 ms each, from 1 s. */
    fun arrow(ms: Float): Float = (1f - cos(2 * PI * ((ms - 1_000f) / 700f).coerceIn(0f, 2f)).toFloat()) / 2f
}

/**
 * The clock of the four KPIs, in ms, to be read while drawing. It runs once, when the data is [ready], if it is the first time
 * after the app starts; otherwise (and with "Remove animations") it is already at the end.
 */
@Composable
fun rememberKpiClock(ready: Boolean): () -> Float {
    val still = reduceMotion() || LocalFrozenMotion.current
    val ms = remember { Animatable(if (KpiCountUp.shouldAnimate() && !still) 0f else KpiEntry.End) }
    LaunchedEffect(ready) { if (ready) ms.animateTo(KpiEntry.End, tween((KpiEntry.End - ms.value).toInt(), easing = LinearEasing)) }
    return remember { { ms.value } }
}

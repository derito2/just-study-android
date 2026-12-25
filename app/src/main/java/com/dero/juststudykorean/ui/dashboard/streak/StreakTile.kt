package com.dero.juststudykorean.ui.dashboard.streak

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.dero.juststudykorean.ui.components.KpiCard
import com.dero.juststudykorean.ui.components.KpiEntry
import com.dero.juststudykorean.ui.navigation.LocalPeeking
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import com.dero.juststudykorean.ui.theme.reduceMotion
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter

/** What the card draws now: a scene and its second, read while drawing. */
class StreakShow(private val seen: () -> StreakScene, private val clock: () -> Float) {
    val scene get() = seen()
    val seconds get() = clock()
}

/**
 * The scene of this visit to the Dashboard. It waits on its first frame until it can be seen ([ready]: the data is there and
 * nothing covers it, and we have arrived), plays once and stays still. With "Remove animations", the pendulum's still drawing.
 */
@Composable
fun rememberStreakShow(ready: Boolean, scenes: Boolean, lot: StreakLot = streakLot): StreakShow {
    val peeking = LocalPeeking.current
    // A neighbour in a slide is frozen too, but it isn't "Remove animations": it shows the scene that comes next.
    val still = reduceMotion() || LocalFrozenMotion.current && !peeking
    val clock = remember { Animatable(STREAK_END) }
    var previewed by remember { mutableStateOf(lot.home == false) } // Back's preview: seen before arriving
    val go by rememberUpdatedState(ready && !peeking)
    val spends by rememberUpdatedState(scenes)
    LaunchedEffect(still) {
        if (!still) snapshotFlow { lot.entered && go }.filter { it }.collectLatest {
            clock.snapTo(0f)
            previewed = false
            lot.play(spends)
            clock.animateTo(STREAK_END, tween((STREAK_END * 1000).toInt(), easing = LinearEasing))
        }
    }
    val waits by rememberUpdatedState(peeking || previewed)
    return remember(still) {
        if (still) StreakShow({ StreakScene.Pendulum }, { STREAK_END })
        else StreakShow({ if (waits || lot.entered) lot.next else lot.current }, { if (waits || lot.entered) 0f else clock.value })
    }
}

/** *Study streak* with Deung (design/racha-deung). [days] null: loading, the edge at rest and "—". */
@Composable
fun StreakTile(days: Int?, show: StreakShow, bump: Boolean = false, clock: () -> Float = { KpiEntry.End }, modifier: Modifier = Modifier) {
    val colors = JustStudyTheme.colors
    val dark = colors.background.luminance() < .5f
    val level = days?.let(::streakLevel)
    val ink = remember(level, colors) { streakInk(level ?: 0, colors, dark) }
    val side = level != null && level > 0 && show.scene.side
    KpiCard(
        "Study streak", if (days == null) "—" else "$days ${if (days == 1) "day" else "days"}", modifier, titleColor = ink.ink, bump = bump, clock = clock,
        titleRoom = if (side) 32.dp else 12.dp, figureRoom = if (side) 40.dp else 12.dp,
        bottom = if (LocalDensity.current.fontScale > 1f) 25.dp else 22.dp, // a bigger figure would touch the fire, 26 dp over the edge
        behind = { Layer(level, ink) { if (level == null) it.rest() else it.back(show.scene, show.seconds) } },
    ) { if (level != null) Layer(level, ink) { it.front(show.scene, show.seconds) } }
}

/** One of the two layers of the drawing, in dp. It has its own display list: while it moves, nothing else is drawn again. */
@Composable
private fun BoxScope.Layer(level: Int?, ink: StreakInk, draw: StreakArt.(DrawScope) -> Unit) = Spacer(
    Modifier.matchParentSize().graphicsLayer().drawWithCache {
        val art = StreakArt(size.width / density, size.height / density, level ?: 0, ink)
        onDrawBehind { scale(density, Offset.Zero) { art.draw(this) } }
    },
)

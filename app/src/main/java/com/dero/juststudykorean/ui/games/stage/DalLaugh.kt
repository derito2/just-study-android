package com.dero.juststudykorean.ui.games.stage

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import com.dero.juststudykorean.ui.theme.Motion
import kotlin.math.PI
import kotlin.math.sin

// design/dal-risa.md, A14: Dal laughs when a lost round breaks a streak of 2 or more. 1100 ms, alongside A4; no text anywhere.

const val LAUGH_MS = 1100f

/**
 * Dal at one instant of A14. [face] 0…1 (the face's opacity), [mouth] 1 open → 0 a dot, [dy] the disc's bounce in dp (up is
 * negative), [rot] its turn in degrees, [halo] the halo's radius in dp, [ks] each ㅋ in the air (its index, 0…1 of its 450 ms), [beom]
 * 0…1 how much Beom looks at Dal, [deung] 0…1 how far Deung has stepped in between.
 */
class DalLaugh(val face: Float, val mouth: Float, val dy: Float, val rot: Float, val halo: Float, val ks: List<Pair<Int, Float>>, val beom: Float, val deung: Float)

/** Remove animations: one frame of Dal laughing (happy eyes, open mouth, a single ㅋ), no bounce and no particles. */
val STILL_LAUGH = DalLaugh(face = 1f, mouth = 1f, dy = 0f, rot = 0f, halo = 46f, ks = listOf(0 to 0f), beom = 0f, deung = 0f)

private fun ramp(ms: Float, from: Float, to: Float) = ((ms - from) / (to - from)).coerceIn(0f, 1f)

/** A14 at [ms] from its start; [nervous]: Dal was the clock's Nervous face, which goes back to Calm in 60 ms first. */
fun dalLaugh(ms: Float, nervous: Boolean): DalLaugh {
    val face = (if (nervous) ramp(ms, 60f, 120f) else ramp(ms, 0f, 120f)) * (1f - ramp(ms, 900f, 1100f))
    // 120–660: three bounces of 180 ms (y −3 dp → 0, ±4°, the halo 46 → 52 dp).
    val k = (ms - 120f) / 180f
    val beat = if (k >= 0f && k < 3f) sin(PI.toFloat() * (k - k.toInt())) else 0f // a sine: eases in and out
    val turn = if (k.toInt() % 2 == 0) 4f else -4f
    val ks = (0 until 3).map { it to (ms - 150f - 150f * it) / 450f }.filter { it.second >= 0f && it.second < 1f }
    val beom = ramp(ms, 400f, 480f) * (1f - ramp(ms, 720f, 800f))
    val deung = Motion.EaseInOut.transform(ramp(ms, 500f, 650f)) * (1f - Motion.EaseInOut.transform(ramp(ms, 900f, 1100f)))
    return DalLaugh(face, 1f - ramp(ms, 900f, 1000f), -3f * beat, turn * beat, 46f + 6f * beat, ks, beom, deung)
}

/** Beom from 400 ms: looks up at Dal, ears down, cheeks puffed (annoyed, but funny). */
internal fun annoyedAtDal(p: BeomPose, w: Float): BeomPose =
    if (w <= 0f) p else lerp(p, p.copy(lookX = 2f, lookY = -2f, earL = -15f, earR = -15f, cheeks = 1f, mouth = BeomMouth.Flat), w)

/** The laughing face on the disc centred on ([cx], [cy]) px: closed happy eyes and an open half-moon mouth, in [ink]. */
fun DrawScope.drawDalLaughFace(u: Float, cx: Float, cy: Float, laugh: DalLaugh, ink: Color) {
    if (laugh.face <= 0f) return
    val c = ink.copy(alpha = ink.alpha * laugh.face)
    withTransform({ translate(cx, cy); scale(u, u, Offset.Zero) }) {
        for (side in listOf(-1f, 1f)) drawPath( // eyes squeezed shut: two tight arcs
            Path().apply { moveTo(side * 7f - 3.5f, -1f); quadraticTo(side * 7f, -6f, side * 7f + 3.5f, -1f) }, c, style = Stroke(1.8f, cap = StrokeCap.Round),
        )
        if (laugh.mouth > 0.15f) {
            val m = laugh.mouth
            drawPath(Path().apply { moveTo(-6f * m, 5f); quadraticTo(0f, 5f + 11f * m, 6f * m, 5f); close() }, c)
        } else drawCircle(c, 1.2f, Offset(0f, 6f)) // a hand over the mouth: a dot
    }
}

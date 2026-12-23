package com.dero.juststudykorean.ui.components

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.dp
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.reduceMotion
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * design/botones.md 1, the owner's names: [Soft] is 1B (a pill with a soft shadow that shrinks when pressed), [Jelly] is 8B
 * (16 dp corners and a 5 dp edge: it sinks, squashes and bounces back like jelly) and [JellyRound] is 8B as a pill.
 */
enum class ButtonLook { Soft, Jelly, JellyRound }

/** The edge of the two jellies; it fits inside the button's own height. */
internal val ButtonEdge = 5.dp

/** Every face is its colour, see-through; what is behind shows blurred (a single colour is its own blur). */
internal data class ButtonPaint(val face: Color, val pressed: Color, val edge: Color, val ink: Color)

@Composable
internal fun buttonPaint(color: StickerColor, chosen: Boolean = false): ButtonPaint {
    val c = JustStudyTheme.colors
    if (chosen) return ButtonPaint(c.action, c.actionPressed, c.actionEdge, Color.White)
    val photo = LocalPhotoBehind.current != null
    val dark = photo || MaterialTheme.colorScheme.background.luminance() < 0.5f // on a photo, the dark values in both modes
    val base = when (color) {
        StickerColor.Action -> c.action
        StickerColor.Go -> c.go
        StickerColor.Fix -> c.fix
        StickerColor.Danger -> c.danger
        StickerColor.Gray -> if (dark) Color(0xFF8B96B0) else c.control
    }
    val ink = when {
        photo -> if (color == StickerColor.Fix) c.onFix else Color.White
        color == StickerColor.Action -> if (dark) Color(0xFFA5C8FF) else Color(0xFF0047A0)
        color == StickerColor.Go -> if (dark) Color(0xFF8BE84A) else Color(0xFF2F7A00)
        color == StickerColor.Fix -> if (dark) Color(0xFFFBD04A) else Color(0xFF755000)
        color == StickerColor.Danger -> if (dark) Color(0xFFFFA3A6) else Color(0xFFB52733)
        else -> if (dark) Color(0xFFD5DCE8) else Color(0xFF4A5261)
    }
    // Over its photo, Fix is almost solid, so that its dark letters can be read.
    if (photo && color == StickerColor.Fix) return ButtonPaint(base.copy(alpha = 0.82f), base.copy(alpha = 0.94f), base.copy(alpha = 0.72f), ink)
    return ButtonPaint(base.copy(alpha = if (dark) 0.28f else 0.14f), base.copy(alpha = if (dark) 0.40f else 0.26f), base.copy(alpha = if (dark) 0.72f else 0.46f), ink)
}

/** How a button is moved: [down] in dp, and its size. */
internal data class ButtonPose(val down: Float, val x: Float, val y: Float)

private val Rest = ButtonPose(0f, 1f, 1f)
private val Shrunk = listOf(0f to ButtonPose(0f, 0.9f, 0.9f), 0.6f to ButtonPose(0f, 1.02f, 1.02f), 1f to Rest)
private val Jellied = listOf(
    0f to ButtonPose(5f, 1.05f, 0.86f), 0.28f to ButtonPose(-4f, 0.94f, 1.09f), 0.52f to ButtonPose(1f, 1.035f, 0.96f),
    0.76f to ButtonPose(0f, 0.985f, 1.015f), 1f to Rest,
)
private val EaseOutCss = CubicBezierEasing(0f, 0f, 0.58f, 1f)

private fun between(a: ButtonPose, b: ButtonPose, t: Float) = ButtonPose(a.down + (b.down - a.down) * t, a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

/** Where [look] is at [t] (0–1) of the bounce after letting go. */
internal fun bouncePose(look: ButtonLook, t: Float): ButtonPose {
    val steps = if (look == ButtonLook.Soft) Shrunk else Jellied
    val i = steps.indexOfLast { it.first <= t }.coerceIn(0, steps.size - 2)
    val (from, a) = steps[i]
    val (to, b) = steps[i + 1]
    return between(a, b, EaseOutCss.transform(((t - from) / (to - from)).coerceIn(0f, 1f)))
}

private const val PressMs = 160
/** A quick tap is seen too. */
private const val ShownMs = 130L

/** What a finger does to a button, read only when drawing. */
internal class ButtonPress(private val look: ButtonLook, private val still: Boolean, pressed: Boolean) {
    private val down = Animatable(if (pressed) 1f else 0f)
    private val bounce = Animatable(1f)

    /** 0 at rest, 1 pressed: the colour, the edge and the shadow. */
    val pressed: Float get() = down.value
    val pose: ButtonPose
        get() = when {
            still -> Rest
            bounce.value < 1f -> bouncePose(look, bounce.value)
            else -> between(Rest, bouncePose(look, 0f), down.value)
        }

    suspend fun follow(source: InteractionSource) = coroutineScope {
        var since = 0L
        var moving: Job? = null
        source.interactions.collect { i ->
            when (i) {
                is PressInteraction.Press -> {
                    since = SystemClock.uptimeMillis()
                    moving?.cancel()
                    moving = launch { bounce.snapTo(1f); down.animateTo(1f, tween(PressMs, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f))) }
                }
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    val pressing = moving
                    moving = launch {
                        delay(ShownMs - (SystemClock.uptimeMillis() - since))
                        pressing?.cancel()
                        if (i is PressInteraction.Release && !still) launch { bounce.snapTo(0f); bounce.animateTo(1f, tween(if (look == ButtonLook.Soft) 300 else 620, easing = LinearEasing)) }
                        down.animateTo(0f, tween(PressMs))
                    }
                }
            }
        }
    }
}

@Composable
internal fun rememberButtonPress(look: ButtonLook, source: InteractionSource, forcePressed: Boolean = false): ButtonPress {
    val still = reduceMotion()
    val press = remember(look, still, forcePressed) { ButtonPress(look, still, forcePressed) }
    LaunchedEffect(press, source) { press.follow(source) }
    return press
}

internal fun Modifier.posed(look: ButtonLook, press: ButtonPress): Modifier = graphicsLayer {
    val p = press.pose
    if (look != ButtonLook.Soft) transformOrigin = TransformOrigin(0.5f, 1f)
    translationY = p.down.dp.toPx()
    scaleX = p.x; scaleY = p.y
}

/** The face of a button and all it wears: edge or shadow, and the photo blurred behind it. The jellies need [ButtonEdge] below. */
@Composable
internal fun ButtonFace(
    look: ButtonLook, paint: ButtonPaint, press: ButtonPress, modifier: Modifier = Modifier, enabled: Boolean = true, small: Boolean = false,
    shape: Shape = if (look == ButtonLook.Jelly) RoundedCornerShape(if (small) 13.dp else 16.dp) else CircleShape,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val flat = JustStudyTheme.colors.disabledFill
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val photo = LocalPhotoBehind.current
    val here = remember { arrayOfNulls<LayoutCoordinates>(1) }
    Box(modifier.posed(look, press), propagateMinConstraints = true) {
        // Only outside the face: under it, the see-through colour would get dirty.
        if (enabled && look == ButtonLook.Soft) Box(
            Modifier.matchParentSize().outside(shape).dropShadow(shape) {
                val d = press.pressed
                radius = (14f - 11f * d).dp.toPx()
                offset = Offset(0f, (5f - 4f * d).dp.toPx())
                color = if (dark) Color.Black.copy(alpha = 0.30f) else Color(0xFF283C78).copy(alpha = 0.16f + 0.02f * d)
            },
        )
        Box(
            Modifier
                .then(if (photo == null) Modifier else Modifier.onPlaced { here[0] = it })
                .drawWithCache {
                    val face = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
                    onDrawBehind {
                        if (!enabled) { drawPath(face, flat); return@onDrawBehind }
                        val d = press.pressed
                        val at = here[0]?.takeIf { it.isAttached }?.let { photo?.from(it) }
                        if (photo != null && at != null) clipPath(face) { translate(-at.x, -at.y) { drawLayer(photo.blurred) } }
                        if (look != ButtonLook.Soft && d < 1f) clipPath(face, ClipOp.Difference) { translate(top = ButtonEdge.toPx() * (1f - d)) { drawPath(face, paint.edge) } }
                        drawPath(face, lerp(paint.face, paint.pressed, d))
                    }
                },
            contentAlignment = Alignment.Center, propagateMinConstraints = true, content = content,
        )
    }
}

private fun Modifier.outside(shape: Shape) = drawWithContent {
    val face = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithContent)) }
    clipPath(face, ClipOp.Difference) { this@drawWithContent.drawContent() }
}

/** A photo with buttons on it: they show it blurred (8 dp). It is blurred once, for all of them. */
internal class PhotoBehind(val blurred: GraphicsLayer) {
    var place: LayoutCoordinates? = null
    fun from(button: LayoutCoordinates): Offset? = place?.takeIf { it.isAttached }?.localPositionOf(button, Offset.Zero)
}

internal val LocalPhotoBehind = compositionLocalOf<PhotoBehind?> { null }

/** [photo] fills the box; the buttons of [content] know it is behind them. */
@Composable
internal fun OverPhoto(modifier: Modifier, photo: @Composable BoxScope.() -> Unit, content: @Composable BoxScope.() -> Unit) {
    val sharp = rememberGraphicsLayer()
    val blurred = rememberGraphicsLayer()
    val behind = remember(blurred) { PhotoBehind(blurred) }
    Box(modifier) {
        Box(
            Modifier.matchParentSize().onPlaced { behind.place = it }.drawWithContent {
                sharp.record { this@drawWithContent.drawContent() }
                val r = 8.dp.toPx()
                blurred.renderEffect = BlurEffect(r, r, TileMode.Clamp)
                blurred.record { drawLayer(sharp) }
                drawLayer(sharp)
            },
            content = photo,
        )
        CompositionLocalProvider(LocalPhotoBehind provides behind) { content() }
    }
}

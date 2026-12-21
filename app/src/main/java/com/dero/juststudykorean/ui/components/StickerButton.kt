package com.dero.juststudykorean.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.draw.scale
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dero.juststudykorean.ui.theme.JustStudyColors
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.Motion
import com.dero.juststudykorean.ui.theme.Tokens

enum class StickerColor { Action, Go, Fix, Danger, Gray }
/**
 * design/polish.md P-01. Large: the action at the foot of a screen, full width (52 dp + 4 dp edge, 15 sp). Default: inside a card.
 * Small: secondary and row actions. Mini: Today's session only (design/dashboard.md): 32 dp + 3 dp edge, 11 sp, Korean 10 sp, 48 dp touch area.
 */
enum class StickerSize { Default, Small, Mini, Large }

private data class StickerPaint(val fill: Color, val pressed: Color, val edge: Color, val ink: Color)

private fun JustStudyColors.paint(color: StickerColor) = when (color) {
    StickerColor.Action -> StickerPaint(action, actionPressed, actionEdge, Color.White)
    StickerColor.Go -> StickerPaint(go, goPressed, goEdge, Color.White)
    StickerColor.Fix -> StickerPaint(fix, fixPressed, fixEdge, onFix)
    StickerColor.Danger -> StickerPaint(danger, dangerPressed, dangerEdge, Color.White)
    StickerColor.Gray -> StickerPaint(control, grayPressed, grayEdge, Color.White)
}

/**
 * Duolingo "sticker" button: solid fill and a solid edge below that sinks when pressed (90 ms). No ripple.
 * D0212-10: Action and Go are a soft pill instead (gradient, shine, light border, soft shadow; pressed: lower shadow, 0.98).
 * Buttons keep their colors in dark mode.
 */
@Composable
fun StickerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    ko: String? = null,
    color: StickerColor = StickerColor.Action,
    size: StickerSize = StickerSize.Default,
    enabled: Boolean = true,
    detail: String? = null,
    icon: Lucide? = null,
    shape: Shape? = null,
    koreanOnly: Boolean = false,
    flat: Boolean = false,
    iconSize: Dp = 20.dp,
) = StickerButton(text, onClick, modifier, ko, color, size, enabled, forcePressed = false, detail = detail, icon = icon, shape = shape, koreanOnly = koreanOnly, flat = flat, iconSize = iconSize)

/** [forcePressed] only for screenshot tests of the pressed state. */
@Composable
internal fun StickerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    ko: String?,
    color: StickerColor,
    size: StickerSize,
    enabled: Boolean,
    forcePressed: Boolean,
    detail: String? = null,
    icon: Lucide? = null,
    shape: Shape? = null,
    koreanOnly: Boolean = false, // D0212-11: [ko] alone where the English goes (Korean button type); TalkBack still says [text]
    flat: Boolean = false, // D0212-13: a flat pill, no edge, no shadow (Details, Delete)
    iconSize: Dp = 20.dp,
) {
    val colors = JustStudyTheme.colors
    val paint = colors.paint(color)
    val source = remember { MutableInteractionSource() }
    val pressed = enabled && (forcePressed || source.collectIsPressedAsState().value)
    val edge = if (size == StickerSize.Default || size == StickerSize.Large) Tokens.EdgeLg else Tokens.EdgeMd
    val height = when (size) { StickerSize.Large -> Tokens.ButtonLgH; StickerSize.Default -> Tokens.ButtonH; StickerSize.Small -> Tokens.ButtonSmH; StickerSize.Mini -> 32.dp }
    val sink by animateDpAsState(if (pressed) edge else 0.dp, tween(Motion.Press, easing = Motion.EaseOut), label = "sink")
    val fill by animateColorAsState(
        when { !enabled -> colors.disabledFill; pressed -> paint.pressed; else -> paint.fill },
        tween(Motion.Press, easing = Motion.EaseOut), label = "fill",
    )
    val ink = if (enabled) paint.ink else colors.disabledInk
    // D0212-10: blue and green get the soft pill (gradient, fine light border, top shine, soft outer shadow), no edge.
    val soft = !flat && (color == StickerColor.Action || color == StickerColor.Go)
    // A custom [shape] (the Quiz stepper's circles, D021-12) gets an 8 dp side padding, so its 32 dp face keeps the icon at 16 dp.
    val custom = shape != null
    val shape = shape ?: if (soft || flat) CircleShape else MaterialTheme.shapes.medium
    val label = when (size) { StickerSize.Large -> MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp); StickerSize.Default -> MaterialTheme.typography.labelLarge; StickerSize.Small -> JustStudyTheme.korean.buttonSm; StickerSize.Mini -> JustStudyTheme.korean.buttonSm.copy(fontSize = 11.sp) }

    val pill = soft || flat // no edge: the face takes the edge's height too, so nothing around it moves
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val lift by animateFloatAsState(if (pressed) 0f else 1f, tween(Motion.Press, easing = Motion.EaseOut), label = "lift")
    val face = when {
        !soft -> Modifier.offset { IntOffset(0, sink.roundToPx()) }.background(fill, shape)
        !enabled -> Modifier.background(fill, shape)
        else -> Modifier
            .scale(0.98f + 0.02f * lift)
            .dropShadow(
                shape,
                Shadow(
                    radius = 6.dp + ((if (dark) 12.dp else 14.dp) - 6.dp) * lift,
                    color = paint.fill.copy(alpha = if (dark) 0.45f else 0.35f),
                    offset = DpOffset(0.dp, 1.dp + ((if (dark) 3.dp else 4.dp) - 1.dp) * lift),
                ),
            )
            .background(Brush.verticalGradient(listOf(lerp(fill, Color.White, 0.10f), fill)), shape)
            .innerShadow(shape, Shadow(radius = 2.dp, color = Color.White.copy(alpha = 0.25f), offset = DpOffset(0.dp, 1.dp)))
            .border(1.dp, Color.White.copy(alpha = 0.20f), shape)
    }
    Box(
        modifier
            .then(if (size == StickerSize.Small || size == StickerSize.Mini) Modifier.minimumInteractiveComponentSize() else Modifier)
            .clickable(source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .then(if (pill) Modifier else Modifier.padding(bottom = edge)), // room for the edge: the button is height + edge tall
        propagateMinConstraints = true, // fillMaxWidth() on the button stretches the face
    ) {
        // Edge: the same shape, `edge` dp lower; hidden while pressed and when disabled.
        if (!pill && enabled && !pressed) Box(Modifier.matchParentSize().offset(y = edge).background(paint.edge, shape))
        Column(
            Modifier
                .then(if (flat) Modifier.background(fill, shape) else face)
                .heightIn(min = if (pill) height + edge else height)
                .padding(horizontal = if (custom) Tokens.Space2 else when (size) { StickerSize.Default, StickerSize.Large -> Tokens.Space4; StickerSize.Small -> Tokens.Space3; StickerSize.Mini -> 10.dp }, vertical = if (size == StickerSize.Mini) Tokens.Space1 else Tokens.Space2),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // With an [icon], the face shows only the 20 dp icon and [text] is what TalkBack reads.
            if (icon != null) LucideIcon(icon, contentDescription = text, size = iconSize, tint = ink)
            else if (koreanOnly && ko != null) Text(ko, Modifier.clearAndSetSemantics { contentDescription = text }, color = ink, style = label, textAlign = TextAlign.Center)
            else Text(text.uppercase(), color = ink, style = label, textAlign = TextAlign.Center)
            if (ko != null && !koreanOnly) {
                Spacer(Modifier.height(1.dp))
                Text(ko, color = ink, style = if (size == StickerSize.Mini) JustStudyTheme.korean.koBelow.copy(fontSize = 10.sp) else JustStudyTheme.korean.koBelow, modifier = Modifier.alpha(0.85f), textAlign = TextAlign.Center)
            }
            if (detail != null) { // a third line: the rating's next interval ("10 min"), 12 sp, no caps
                Text(detail, color = ink, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
            }
        }
    }
}

package com.dero.juststudykorean.ui.components

import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.Tokens
import com.dero.juststudykorean.ui.theme.reduceMotion

enum class StickerColor { Action, Go, Fix, Danger, Gray }
/**
 * design/polish.md P-01. Large: the action at the foot of a screen, full width (56 dp, 15 sp). Default (48 dp): inside a card.
 * Small (39 dp): secondary and row actions, 48 dp touch area. The heights count the edge.
 */
enum class StickerSize { Default, Small, Large }

/**
 * A button (design/botones.md): [look] says which of the three. It shows [text], [ko] alone ([koreanOnly]) or both; the
 * table of the design decides, and TalkBack always says [text]. With an [icon] only the icon is seen. [beside] follows
 * [text] on its line, without capitals ("STUDY ALL · 12 due"); [caps] false: nor has [text] (Teacher's two, as approved).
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
    koreanOnly: Boolean = false,
    beside: String? = null,
    caps: Boolean = true,
    look: ButtonLook,
) = StickerButton(text, onClick, modifier, ko, color, size, enabled, forcePressed = false, detail = detail, icon = icon, koreanOnly = koreanOnly, beside = beside, caps = caps, look = look)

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
    koreanOnly: Boolean = false,
    beside: String? = null,
    caps: Boolean = true,
    look: ButtonLook,
) {
    val paint = buttonPaint(color)
    val source = remember { MutableInteractionSource() }
    val press = rememberButtonPress(look, source, forcePressed)
    val height = when (size) { StickerSize.Large -> Tokens.ButtonLgH; StickerSize.Default -> Tokens.ButtonH; StickerSize.Small -> Tokens.ButtonSmH }
    val oldEdge = if (size == StickerSize.Small) Tokens.EdgeMd else Tokens.EdgeLg
    val edge = if (look == ButtonLook.Soft) 0.dp else ButtonEdge
    // The whole button is as tall as before botones.md: the blue and green ones had no edge under their text's padding.
    val air = Tokens.Space2 * 2 + (if (color == StickerColor.Action || color == StickerColor.Go) 0.dp else oldEdge) - edge
    val ink = if (enabled) paint.ink else JustStudyTheme.colors.disabledInk
    val label = when (size) { StickerSize.Large -> MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp); StickerSize.Default -> MaterialTheme.typography.labelLarge; StickerSize.Small -> JustStudyTheme.korean.buttonSm }
    Box(
        modifier
            .then(if (size == StickerSize.Small) Modifier.minimumInteractiveComponentSize() else Modifier)
            .clickable(source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(bottom = edge),
        propagateMinConstraints = true, // fillMaxWidth() on the button stretches the face
    ) {
        ButtonFace(look, paint, press, enabled = enabled, small = size == StickerSize.Small) {
            Column(
                Modifier.heightIn(min = height + oldEdge - edge).padding(horizontal = if (size == StickerSize.Small) Tokens.Space3 else Tokens.Space4, vertical = air / 2),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                if (icon != null) LucideIcon(icon, contentDescription = text, size = 20.dp, tint = ink)
                else if (koreanOnly && ko != null && detail != null) OneLine(ko, ink, label, Modifier.clearAndSetSemantics { contentDescription = text })
                else if (koreanOnly && ko != null) Text(ko, Modifier.clearAndSetSemantics { contentDescription = text }, color = ink, style = label, textAlign = TextAlign.Center)
                else if (detail != null) OneLine(if (caps) text.uppercase() else text, ink, label)
                else Text((if (caps) text.uppercase() else text) + beside?.let { " · $it" }.orEmpty(), color = ink, style = label, textAlign = TextAlign.Center)
                if (ko != null && !koreanOnly && icon == null) {
                    Spacer(Modifier.height(1.dp))
                    Text(ko, color = ink, style = JustStudyTheme.korean.koBelow, modifier = Modifier.alpha(0.85f).clearAndSetSemantics {}, textAlign = TextAlign.Center)
                }
                if (detail != null) { // a third line: the rating's next interval ("10 min"), 12 sp, no caps
                    OneLine(detail, ink, MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

/** design/botones.md 3: just the icon, without face, edge or shadow; 48 dp to touch or more, and it shrinks when pressed. */
@Composable
fun IconAction(icon: Lucide, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 22.dp, color: StickerColor = StickerColor.Gray, enabled: Boolean = true) {
    val source = remember { MutableInteractionSource() }
    val pressed = enabled && source.collectIsPressedAsState().value && !reduceMotion()
    val scale by animateFloatAsState(if (pressed) 0.86f else 1f, tween(150), label = "icon")
    Box(
        modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).clickable(source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        LucideIcon(icon, contentDescription = label, size = size, tint = if (enabled) buttonPaint(color).ink else JustStudyTheme.colors.faint, modifier = Modifier.graphicsLayer { scaleX = scale; scaleY = scale })
    }
}

/** The four ratings share the width: with large text a word gets smaller before it breaks ("AGAI/N", D0233-2). */
@Composable
private fun OneLine(text: String, color: Color, style: TextStyle, modifier: Modifier = Modifier) =
    BasicText(text, modifier, style = style.copy(color = color, textAlign = TextAlign.Center), maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 7.sp, maxFontSize = style.fontSize))

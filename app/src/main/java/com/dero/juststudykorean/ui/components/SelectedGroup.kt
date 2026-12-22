package com.dero.juststudykorean.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.Tokens

/** Buttons where one is chosen: Small, equal widths, 1B (design/botones.md). The chosen one is solid `action` with white letters. */
@Composable
fun SelectedGroup(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, ko: List<String>? = null, checkChosen: Boolean = false) {
    Row(modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(Tokens.Space2)) {
        options.forEachIndexed { i, label ->
            val chosen = i == selected
            val source = remember { MutableInteractionSource() }
            val press = rememberButtonPress(ButtonLook.Soft, source)
            val paint = buttonPaint(StickerColor.Gray, chosen)
            Box(
                Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .selectable(chosen, source, indication = null, role = Role.Tab) { onSelect(i) }, // R1-23: Tab exposes "selected" (RadioButton only "checked")
                propagateMinConstraints = true,
            ) {
                ButtonFace(ButtonLook.Soft, paint, press) {
                    Box(
                        Modifier
                            .heightIn(min = Tokens.ButtonSmH + Tokens.EdgeMd) // the height it had with its edge
                            .padding(horizontal = Tokens.Space3, vertical = if (ko != null) Tokens.Space1 + Tokens.EdgeMd / 2 else 0.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // P-38: the chosen one also carries a check, so the state is not only blue against gray.
                                if (checkChosen && chosen) { LucideIcon(Lucide.Check, contentDescription = null, size = 14.dp, tint = paint.ink); Spacer(Modifier.width(Tokens.Space1)) }
                                Text(label.uppercase(), color = paint.ink, style = JustStudyTheme.korean.buttonSm, textAlign = TextAlign.Center, maxLines = if (checkChosen) 2 else 1)
                            }
                            if (ko != null) Text(ko[i], color = paint.ink, style = JustStudyTheme.korean.koBelow, modifier = Modifier.alpha(0.85f), maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

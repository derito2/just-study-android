package com.dero.juststudykorean.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.Tokens

/** FilterPill (design/botones.md): 1B, or 8B as a pill in the session; the chosen one is solid `action` with white text. */
@Composable
fun FilterPill(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, look: ButtonLook = ButtonLook.Soft) {
    val source = remember { MutableInteractionSource() }
    val press = rememberButtonPress(look, source)
    val paint = buttonPaint(StickerColor.Gray, selected)
    val edge = if (look == ButtonLook.Soft) 0.dp else ButtonEdge // inside the height it had
    Box(
        modifier
            .minimumInteractiveComponentSize()
            .selectable(selected, source, indication = null, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        ButtonFace(look, paint, press, Modifier.padding(bottom = edge)) {
            Text(
                text, Modifier.heightIn(min = 32.dp - edge).padding(horizontal = Tokens.Space3, vertical = 6.dp - edge / 2),
                style = JustStudyTheme.korean.bodyBold, color = paint.ink, maxLines = 1,
            )
        }
    }
}

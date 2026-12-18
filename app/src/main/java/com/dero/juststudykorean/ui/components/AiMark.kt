package com.dero.juststudykorean.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dero.juststudykorean.ui.theme.JustStudyTheme

/**
 * AiMark (design/shell.md): on everything that doesn't come from your notes. [short]: only "GNano" (D0202-5) (the quiz judge and
 * Words detected). [fromNotes]: the model wrote it from your notes and cites them (R1-11). [claude]: "AI (Claude)", what
 * phase 13 brings (D0202-10). [dictionary]: an answer from 한국어기초사전 (D021-16). Not animated, no new colors.
 */
@Composable
fun AiMark(modifier: Modifier = Modifier, short: Boolean = false, fromNotes: Boolean = false, claude: Boolean = false, dictionary: Boolean = false) {
    val label = if (fromNotes) "from your notes" else "not from your notes"
    val text = when {
        dictionary -> "Dictionary · not from your notes"
        claude -> "AI (Claude)"
        short -> "GNano"
        else -> "GNano · $label"
    }
    val colors = JustStudyTheme.colors
    Row(
        modifier
            .clearAndSetSemantics { contentDescription = if (claude || dictionary) text else "Gemini Nano, $label" }
            .background(colors.canvas, CircleShape)
            .border(1.dp, colors.line, CircleShape)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LucideIcon(if (dictionary) Lucide.BookText else Lucide.Sparkles, contentDescription = null, size = 12.dp, tint = colors.muted)
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold), color = colors.muted)
    }
}

package com.dero.juststudykorean.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * `ko-side` (design/shell.md, as in the web): Korean next to an English text, [ratio] of its size (0.75, or 0.55
 * in the page title), weight 700, 0.45 em after it, no tracking, system font.
 */
@Composable
internal fun KoSide(text: String, baseSize: TextUnit, modifier: Modifier = Modifier, ratio: Float = 0.75f, color: Color = LocalContentColor.current, below: Boolean = false, space: androidx.compose.ui.unit.Dp? = null) {
    val size = (baseSize.value * ratio).sp
    val gap = space ?: with(LocalDensity.current) { (size * 0.45f).toDp() }
    Text(
        text,
        if (below) modifier else modifier.padding(start = gap),
        color = color,
        maxLines = 1,
        style = TextStyle(fontFamily = FontFamily.Default, fontSize = size, fontWeight = FontWeight.Bold, letterSpacing = 0.em),
    )
}

/** GA-02: inside Games every text's Korean goes on its own line under the English; everywhere else, beside it. */
val LocalKoBelow = staticCompositionLocalOf { false }

/** A [title] with its [ko]: beside it ([KoSide]) or, under [LocalKoBelow], on the next line, aligned as the title ([align]). */
@Composable
internal fun TitleKo(ko: String?, baseSize: TextUnit, color: Color, modifier: Modifier = Modifier, align: Alignment.Horizontal = Alignment.Start, title: @Composable (Modifier) -> Unit) {
    if (ko != null && LocalKoBelow.current) Column(modifier, horizontalAlignment = align) {
        title(Modifier)
        KoSide(ko, baseSize, color = color, below = true)
    } else Row(modifier, verticalAlignment = Alignment.Bottom) {
        title(Modifier.alignByBaseline())
        if (ko != null) KoSide(ko, baseSize, Modifier.alignByBaseline(), color = color)
    }
}

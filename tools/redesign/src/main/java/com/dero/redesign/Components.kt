package com.dero.redesign

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val pal: Palette @Composable get() = LocalPalette.current

// ---- buttons: one "pressable" style everywhere: a 4 dp edge below that the face sinks into when pressed ----

enum class BtnKind { Action, Go, Warm, Gold, Quiet }

data class BtnColors(val face: Color, val edge: Color, val text: Color)

@Composable
fun btnColors(kind: BtnKind): BtnColors = when (kind) {
    BtnKind.Action -> BtnColors(Fixed.Action, Fixed.ActionEdge, Color.White)
    BtnKind.Go -> BtnColors(Accent.Jade, Accent.JadeEdge, Color.White)
    BtnKind.Warm -> BtnColors(Accent.FlagRed, Accent.FlagRedEdge, Color.White)
    BtnKind.Gold -> BtnColors(Accent.Gold, Accent.GoldEdge, Color(0xFF1B2333))
    BtnKind.Quiet -> BtnColors(pal.surface, pal.line, pal.ink)
}

@Composable
fun Btn(
    text: String,
    kind: BtnKind = BtnKind.Action,
    modifier: Modifier = Modifier,
    ko: String? = null,
    pressed: Boolean = false,
    enabled: Boolean = true,
    small: Boolean = false,
    icon: Glyph? = null,
) {
    val c = if (enabled) btnColors(kind) else BtnColors(pal.line, pal.line, pal.muted)
    val h = if (small) 40.dp else 52.dp
    val edge = if (pressed || !enabled) 0.dp else Space.edge
    Box(modifier.height(h + Space.edge)) {
        Box(Modifier.fillMaxWidth().height(h).offset(y = Space.edge).clip(RoundedCornerShape(Space.radius)).background(c.edge))
        Box(
            Modifier.fillMaxWidth().height(h).offset(y = Space.edge - edge).clip(RoundedCornerShape(Space.radius)).background(c.face)
                .then(if (kind == BtnKind.Quiet) Modifier.border(2.dp, pal.line, RoundedCornerShape(Space.radius)) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (icon != null) GlyphIcon(icon, c.text, 18.dp)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text.uppercase(), style = Type.button.copy(fontSize = if (small) 12.5.sp else 14.sp), color = c.text)
                    if (ko != null && !small) Text(ko, style = Type.caption.copy(fontSize = 11.sp, lineHeight = 13.sp), color = c.text.copy(alpha = 0.82f))
                }
            }
        }
    }
}

// ---- cards, chips, pills, fields ----

@Composable
fun Card(modifier: Modifier = Modifier, padding: Dp = Space.s4, color: Color = pal.surface, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(Space.radiusLg)).background(color)
            .border(1.5.dp, pal.line, RoundedCornerShape(Space.radiusLg)).padding(padding),
        content = content,
    )
}

@Composable
fun Chip(text: String, selected: Boolean = false, modifier: Modifier = Modifier) {
    val bg = if (selected) Fixed.Action else pal.surface
    Box(
        modifier.clip(CircleShape).background(bg)
            .then(if (selected) Modifier else Modifier.border(1.5.dp, pal.line, CircleShape))
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) { Text(text, style = Type.bodyBold.copy(fontSize = 13.sp, lineHeight = 16.sp), color = if (selected) Color.White else pal.ink) }
}

@Composable
fun Pill(text: String, bg: Color, fg: Color, modifier: Modifier = Modifier) {
    Box(modifier.clip(CircleShape).background(bg).padding(horizontal = 10.dp, vertical = 4.dp)) {
        Text(text, style = Type.label.copy(fontSize = 11.sp), color = fg)
    }
}

@Composable
fun Field(placeholder: String, value: String? = null, focused: Boolean = false, error: String? = null, modifier: Modifier = Modifier) {
    val border = when { error != null -> pal.wrongInk; focused -> Fixed.Brand; else -> pal.line }
    Column(modifier) {
        Box(
            Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(Space.radius)).background(pal.surface)
                .border(if (focused || error != null) 2.dp else 1.5.dp, border, RoundedCornerShape(Space.radius)).padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart,
        ) { Text(value ?: placeholder, style = Type.body, color = if (value == null) pal.muted else pal.ink) }
        if (error != null) Text(error, style = Type.caption, color = pal.wrongInk, modifier = Modifier.padding(top = 4.dp, start = 4.dp))
    }
}

@Composable
fun SectionTitle(text: String, ko: String? = null, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text, style = Type.section, color = pal.ink)
        if (ko != null) Text(ko, style = Type.caption, color = pal.muted, modifier = Modifier.padding(bottom = 2.dp))
    }
}

@Composable
fun Progress(fraction: Float, color: Color = Fixed.Brand, modifier: Modifier = Modifier, height: Dp = 8.dp) {
    Box(modifier.fillMaxWidth().height(height).clip(CircleShape).background(pal.raised)) {
        Box(Modifier.fillMaxWidth(fraction).height(height).clip(CircleShape).background(color))
    }
}

/** Where the proposal adds motion: a numbered marker on the mockup (proposals list in docs/poc/10-visual.md). */
@Composable
fun BoxScope.AnimMark(n: Int, alignment: Alignment, dx: Dp = 0.dp, dy: Dp = 0.dp) {
    Box(
        Modifier.align(alignment).offset(dx, dy).size(30.dp).clip(CircleShape).background(Color(0xFFFF2D87))
            .border(2.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center,
    ) { Text("$n", style = TextStyle(fontSize = 15.sp, color = Color.White, fontFamily = Poppins), textAlign = TextAlign.Center) }
}

// ---- screen frame: title row and the bottom bar ----

enum class Tab(val label: String, val glyph: Glyph) {
    Dash("Home", Glyph.Home), Library("Library", Glyph.Book), Cards("Cards", Glyph.Cards),
    Quiz("Quiz", Glyph.Quiz), Teacher("Teacher", Glyph.Cap), Games("Games", Glyph.Pad)
}

@Composable
fun Screen(tab: Tab?, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().background(pal.background)) {
        Column(modifier.weight(1f).fillMaxWidth().padding(horizontal = Space.s4), content = content)
        if (tab != null) BottomBar(tab)
    }
}

@Composable
fun TitleRow(title: String, ko: String, sub: String? = null) {
    Spacer(Modifier.height(28.dp))
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = Type.pageTitle, color = pal.ink)
        Text(ko, style = Type.koSide, color = pal.muted, modifier = Modifier.padding(bottom = 5.dp))
        Spacer(Modifier.weight(1f))
        Box(Modifier.padding(bottom = 6.dp).size(40.dp).clip(CircleShape).background(pal.surface).border(1.5.dp, pal.line, CircleShape), contentAlignment = Alignment.Center) {
            GlyphIcon(Glyph.Gear, pal.muted, 20.dp)
        }
    }
    if (sub != null) Text(sub, style = Type.body.copy(fontSize = 14.sp), color = pal.muted, modifier = Modifier.padding(top = 2.dp))
    Spacer(Modifier.height(Space.s4))
}

@Composable
fun BottomBar(active: Tab) {
    Row(
        Modifier.fillMaxWidth().background(pal.navBar).border(1.dp, pal.line).padding(top = 8.dp, bottom = 22.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        Tab.entries.forEach { t ->
            val on = t == active
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(64.dp)) {
                Box(
                    Modifier.width(52.dp).height(32.dp).clip(CircleShape).background(if (on) Fixed.NavActive.copy(alpha = if (pal.dark) 0.32f else 0.14f) else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) { GlyphIcon(t.glyph, if (on) (if (pal.dark) Fixed.SkyLight else Fixed.NavActive) else pal.navIdle, 22.dp, strong = on) }
                Text(t.label, style = Type.label.copy(fontSize = 11.sp, letterSpacing = 0.sp), color = if (on) (if (pal.dark) Fixed.SkyLight else Fixed.NavActive) else pal.navIdle, modifier = Modifier.padding(top = 3.dp))
            }
        }
    }
}

@Composable
fun RowScope.Kpi(label: String, value: String, hint: String? = null, hintGood: Boolean = true, accent: Color? = null) {
    Card(Modifier.weight(1f), padding = 14.dp) {
        Text(label.uppercase(), style = Type.label, color = accent ?: pal.muted)
        Text(value, style = Type.stat, color = pal.ink, modifier = Modifier.padding(top = 4.dp))
        if (hint != null) Text(hint, style = Type.caption.copy(fontSize = 12.sp), color = if (hintGood) pal.correctInk else pal.wrongInk)
    }
}

// ---- icons: drawn, a few strokes each (Lucide-like), so the mockups need no icon library ----

enum class Glyph { Home, Book, Cards, Quiz, Cap, Pad, Gear, Flame, Star, Check, Cross, Mic, Speaker, Send, Chevron, Upload, Search, Bulb, Back, Trophy, Clock }

@Composable
fun GlyphIcon(g: Glyph, color: Color, size: Dp, strong: Boolean = false) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val st = Stroke(width = w * (if (strong) 0.105f else 0.085f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun p(vararg pts: Pair<Float, Float>) = Path().apply { pts.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x * w, y * w) else lineTo(x * w, y * w) } }
        when (g) {
            Glyph.Home -> { drawPath(p(.15f to .45f, .5f to .15f, .85f to .45f), color, style = st); drawRoundRect(color, Offset(.25f * w, .42f * w), Size(.5f * w, .42f * w), CornerRadius(.06f * w), style = st) }
            Glyph.Book -> { drawRoundRect(color, Offset(.2f * w, .14f * w), Size(.6f * w, .72f * w), CornerRadius(.08f * w), style = st); drawLine(color, Offset(.35f * w, .14f * w), Offset(.35f * w, .86f * w), st.width, StrokeCap.Round) }
            Glyph.Cards -> { drawRoundRect(color, Offset(.28f * w, .12f * w), Size(.52f * w, .62f * w), CornerRadius(.08f * w), style = st); drawPath(p(.2f to .3f, .2f to .86f, .64f to .86f), color, style = st) }
            Glyph.Quiz -> { drawCircle(color, .36f * w, Offset(.5f * w, .5f * w), style = st); drawPath(p(.34f to .5f, .46f to .62f, .67f to .4f), color, style = st) }
            Glyph.Cap -> { drawPath(p(.08f to .4f, .5f to .2f, .92f to .4f, .5f to .6f, .08f to .4f), color, style = st); drawPath(p(.25f to .5f, .25f to .72f, .5f to .82f, .75f to .72f, .75f to .5f), color, style = st) }
            Glyph.Pad -> { drawRoundRect(color, Offset(.1f * w, .28f * w), Size(.8f * w, .46f * w), CornerRadius(.22f * w), style = st); drawLine(color, Offset(.3f * w, .51f * w), Offset(.42f * w, .51f * w), st.width, StrokeCap.Round); drawLine(color, Offset(.36f * w, .45f * w), Offset(.36f * w, .57f * w), st.width, StrokeCap.Round); drawCircle(color, .04f * w, Offset(.66f * w, .48f * w)) }
            Glyph.Gear -> { drawCircle(color, .32f * w, Offset(.5f * w, .5f * w), style = st); drawCircle(color, .12f * w, Offset(.5f * w, .5f * w), style = st) }
            Glyph.Flame -> drawPath(Path().apply { moveTo(.5f * w, .08f * w); cubicTo(.82f * w, .38f * w, .86f * w, .62f * w, .72f * w, .8f * w); cubicTo(.6f * w, .94f * w, .4f * w, .94f * w, .28f * w, .8f * w); cubicTo(.14f * w, .62f * w, .26f * w, .44f * w, .38f * w, .36f * w); cubicTo(.4f * w, .5f * w, .46f * w, .54f * w, .5f * w, .56f * w); cubicTo(.44f * w, .36f * w, .46f * w, .2f * w, .5f * w, .08f * w); close() }, color)
            Glyph.Star -> drawPath(star(w), color)
            Glyph.Check -> drawPath(p(.2f to .52f, .42f to .72f, .8f to .3f), color, style = st)
            Glyph.Cross -> { drawLine(color, Offset(.25f * w, .25f * w), Offset(.75f * w, .75f * w), st.width, StrokeCap.Round); drawLine(color, Offset(.75f * w, .25f * w), Offset(.25f * w, .75f * w), st.width, StrokeCap.Round) }
            Glyph.Mic -> { drawRoundRect(color, Offset(.36f * w, .1f * w), Size(.28f * w, .48f * w), CornerRadius(.14f * w), style = st); drawPath(Path().apply { moveTo(.22f * w, .46f * w); cubicTo(.22f * w, .82f * w, .78f * w, .82f * w, .78f * w, .46f * w) }, color, style = st); drawLine(color, Offset(.5f * w, .74f * w), Offset(.5f * w, .9f * w), st.width, StrokeCap.Round) }
            Glyph.Speaker -> { drawPath(p(.14f to .38f, .3f to .38f, .5f to .2f, .5f to .8f, .3f to .62f, .14f to .62f, .14f to .38f), color, style = st); drawArc(color, -50f, 100f, false, Offset(.46f * w, .3f * w), Size(.3f * w, .4f * w), style = st) }
            Glyph.Send -> drawPath(p(.12f to .5f, .88f to .14f, .64f to .88f, .48f to .54f, .12f to .5f), color, style = st)
            Glyph.Chevron -> drawPath(p(.3f to .4f, .5f to .6f, .7f to .4f), color, style = st)
            Glyph.Upload -> { drawPath(p(.3f to .36f, .5f to .16f, .7f to .36f), color, style = st); drawLine(color, Offset(.5f * w, .16f * w), Offset(.5f * w, .62f * w), st.width, StrokeCap.Round); drawPath(p(.18f to .66f, .18f to .84f, .82f to .84f, .82f to .66f), color, style = st) }
            Glyph.Search -> { drawCircle(color, .26f * w, Offset(.44f * w, .44f * w), style = st); drawLine(color, Offset(.63f * w, .63f * w), Offset(.84f * w, .84f * w), st.width, StrokeCap.Round) }
            Glyph.Bulb -> { drawCircle(color, .26f * w, Offset(.5f * w, .4f * w), style = st); drawLine(color, Offset(.4f * w, .8f * w), Offset(.6f * w, .8f * w), st.width, StrokeCap.Round) }
            Glyph.Back -> drawPath(p(.6f to .2f, .3f to .5f, .6f to .8f), color, style = st)
            Glyph.Trophy -> { drawPath(p(.28f to .14f, .72f to .14f, .7f to .44f, .5f to .6f, .3f to .44f, .28f to .14f), color, style = st); drawLine(color, Offset(.5f * w, .6f * w), Offset(.5f * w, .8f * w), st.width); drawLine(color, Offset(.32f * w, .84f * w), Offset(.68f * w, .84f * w), st.width, StrokeCap.Round) }
            Glyph.Clock -> { drawCircle(color, .36f * w, Offset(.5f * w, .5f * w), style = st); drawPath(p(.5f to .3f, .5f to .5f, .64f to .6f), color, style = st) }
        }
    }
}

fun star(w: Float, cx: Float = .5f, cy: Float = .52f, r: Float = .42f): Path = Path().apply {
    for (i in 0 until 10) {
        val a = Math.PI / 2 + i * Math.PI / 5
        val rr = if (i % 2 == 0) r else r * 0.45f
        val x = (cx + rr * kotlin.math.cos(a).toFloat()) * w
        val y = (cy - rr * kotlin.math.sin(a).toFloat()) * w
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

fun DrawScope.ring(fraction: Float, color: Color, track: Color, width: Float) {
    val inset = width / 2
    drawArc(track, -90f, 360f, false, Offset(inset, inset), Size(size.width - width, size.height - width), style = Stroke(width, cap = StrokeCap.Round))
    drawArc(color, -90f, 360f * fraction, false, Offset(inset, inset), Size(size.width - width, size.height - width), style = Stroke(width, cap = StrokeCap.Round))
}

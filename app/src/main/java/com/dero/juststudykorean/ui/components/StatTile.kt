package com.dero.juststudykorean.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.Motion
import com.dero.juststudykorean.ui.theme.Tokens

enum class TrendDirection { Up, Down, Same, None, New }

/** Change against last week: arrow and "+12%" (the web's wordsTrend / accuracyTrend). */
data class Trend(val direction: TrendDirection, val label: String)

/** Two columns 12 dp apart and rows 24 dp apart (the tags hang there): every card as tall as the tallest one needs, and at least 80 dp. */
@Composable
fun KpiGrid(modifier: Modifier = Modifier, tiles: @Composable () -> Unit) = Layout(tiles, modifier.fillMaxWidth()) { cards, constraints ->
    val gap = Tokens.Space3.roundToPx()
    val rowGap = Tokens.Space6.roundToPx()
    val width = (constraints.maxWidth - gap) / 2
    val height = maxOf(80.dp.roundToPx(), cards.maxOf { it.minIntrinsicHeight(width) })
    val placed = cards.map { it.measure(Constraints.fixed(width, height)) }
    val rows = (cards.size + 1) / 2
    layout(constraints.maxWidth, rows * height + (rows - 1) * rowGap) {
        placed.forEachIndexed { i, card -> card.placeRelative((i % 2) * (width + gap), (i / 2) * (height + rowGap)) }
    }
}

/**
 * A KPI (design/kpis-etiqueta.md 1): its card with, over the bottom edge, a tag with the [trend] or the time of this [week].
 * With neither (loading) there is no tag and the card measures the same.
 */
@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    trend: Trend? = null,
    week: String? = null,
    spoken: String = label,
    clock: () -> Float = { KpiEntry.End },
) {
    val colors = JustStudyTheme.colors
    val trendText = trend?.let {
        when (it.direction) {
            TrendDirection.None, TrendDirection.New -> it.label
            else -> "${if (it.direction == TrendDirection.Up) "Up" else if (it.direction == TrendDirection.Down) "Down" else "Same"} vs last week: ${it.label}"
        }
    }
    KpiCard(label, value, modifier, spoken = listOfNotNull(spoken, value, trendText, week), clock = clock) {
        val tag = Modifier.align(Alignment.BottomCenter).offset(y = 13.dp)
        when {
            week != null -> KpiTag(Lucide.Clock, week, colors.kpiBlue, colors.kpiBlueInk, clock, tag)
            trend != null -> when (trend.direction) {
                TrendDirection.Up -> KpiTag(Lucide.TrendingUp, trend.label, colors.correctDeco, colors.kpiGreenInk, clock, tag, hop = -3)
                TrendDirection.New -> KpiTag(Lucide.Sparkles, trend.label, colors.correctDeco, colors.kpiGreenInk, clock, tag)
                TrendDirection.Down -> KpiTag(Lucide.TrendingDown, trend.label, colors.kpiRed, colors.kpiRedInk, clock, tag, hop = 3)
                TrendDirection.Same, TrendDirection.None -> KpiTag(Lucide.Minus, trend.label, colors.kpiGray, colors.kpiGrayInk, clock, tag)
            }
        }
    }
}

/**
 * The card of a KPI: flat, no border; `label-caps` title and the figure, always centered. [spoken] is what TalkBack reads. [bump]
 * makes the figure jump once (scale 1.15, 280 ms, spring). [clock]: see [rememberKpiClock]. [titleRoom] (a title of one line, that
 * shrinks to fit) and [figureRoom] are the free space at the sides, and [bottom], under the figure. [behind] goes under the text and [over], on top of it.
 */
@Composable
internal fun KpiCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    spoken: List<String> = listOf(label, value),
    titleColor: Color = JustStudyTheme.colors.kpiGrayInk,
    bump: Boolean = false,
    clock: () -> Float,
    titleRoom: Dp? = null,
    figureRoom: Dp = Tokens.Space3,
    bottom: Dp = 22.dp,
    behind: @Composable BoxScope.() -> Unit = {},
    over: @Composable BoxScope.() -> Unit,
) {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(bump) {
        if (bump) {
            scale.animateTo(1.15f, tween(140, easing = Motion.Spring))
            scale.animateTo(1f, tween(140, easing = Motion.Spring))
        }
    }
    Box(
        modifier
            .background(JustStudyTheme.colors.kpiFace, RoundedCornerShape(18.dp))
            .clearAndSetSemantics { contentDescription = spoken.joinToString(". ") },
    ) {
        behind()
        // The bottom is the tag's: 13 dp inside the card, 4 of ring and some air. The 3 dp between the title and the figure are
        // already in the title: Poppins is taller than its line.
        Column(Modifier.fillMaxWidth().padding(top = Tokens.Space3, bottom = bottom), horizontalAlignment = Alignment.CenterHorizontally) {
            val style = MaterialTheme.typography.labelMedium.copy(lineHeightStyle = Tight, color = titleColor, textAlign = TextAlign.Center)
            if (titleRoom == null) Text(label.uppercase(), Modifier.padding(horizontal = Tokens.Space3), style = style)
            else {
                // As tall as without shrinking, so the card measures the same in every scene.
                val measurer = rememberTextMeasurer()
                val tall = with(LocalDensity.current) { remember(measurer, label, style) { measurer.measure(label.uppercase(), style, maxLines = 1).size.height }.toDp() }
                BasicText(
                    label.uppercase(), Modifier.padding(horizontal = titleRoom).height(tall).wrapContentHeight(), style = style, maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 7.sp, maxFontSize = style.fontSize),
                )
            }
            KpiFigure(value, clock, Modifier.padding(horizontal = figureRoom).graphicsLayer { scaleX = scale.value; scaleY = scale.value })
        }
        over()
    }
}

// Poppins is taller than the line height of the sheet: without this the first and last line keep their own height.
private val Tight = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)
private val NumberAndUnit = Regex("""(\d+)([^\d%]*)""")

/**
 * "6 h 40 min": the numbers at 24 sp and their units at 14 sp on the same baseline (`%` is as big as its number), smaller if it
 * does not fit. While the [clock] runs, each digit rolls from 0 to its value. All of it is drawn: nothing recomposes.
 */
@Composable
private fun KpiFigure(value: String, clock: () -> Float, modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.titleLarge.copy(fontSize = 24.sp, lineHeight = 28.8.sp, lineHeightStyle = Tight, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
    val numbers = remember(value) { NumberAndUnit.findAll(value).toList() }
    val line = remember(measurer, value, style) { measurer.measure(kpiText(value, numbers, null), style, softWrap = false, maxLines = 1) }
    // Only while it rolls: the line without its digits (they keep their place), and 0..9.
    val still = remember(measurer, value, style) { lazy { measurer.measure(kpiText(value, numbers, Color.Transparent), style, softWrap = false, maxLines = 1) } }
    val digits = remember(measurer, style) { lazy { List(10) { measurer.measure("$it", style) } } }
    // The line height, not the line's own: with two sizes in it, it rounds to one pixel more than the "—" of loading.
    val size = with(LocalDensity.current) { DpSize(line.size.width.toDp(), style.lineHeight.toDp()) }
    Spacer(modifier.size(size).drawBehind {
        val fit = minOf(1f, this.size.width / line.size.width)
        val ms = clock()
        scale(fit, pivot = Offset(0f, this.size.height / 2)) {
            if (ms >= KpiEntry.End) { drawText(line); return@scale }
            drawText(still.value)
            val step = digits.value[0].size.height.toFloat()
            val top = line.firstBaseline - digits.value[0].firstBaseline
            numbers.forEach { number ->
                number.groups[1]!!.range.forEachIndexed { i, at ->
                    val cell = line.getBoundingBox(at)
                    val shown = value[at].digitToInt() * KpiEntry.roll(ms, i)
                    clipRect(cell.left - 2.dp.toPx(), top, cell.right + 2.dp.toPx(), top + step) {
                        for (d in shown.toInt()..minOf(9, shown.toInt() + 1)) {
                            drawText(digits.value[d], topLeft = Offset(cell.center.x - digits.value[d].size.width / 2f, top + (d - shown) * step))
                        }
                    }
                }
            }
        }
    })
}

private fun kpiText(value: String, numbers: List<MatchResult>, digits: Color?) = buildAnnotatedString {
    append(value)
    numbers.forEach { n ->
        val (number, unit) = n.groups[1]!!.range to n.groups[2]!!.range
        if (digits != null) addStyle(SpanStyle(color = digits), number.first, number.last + 1)
        if (!unit.isEmpty()) addStyle(SpanStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold), unit.first, unit.last + 1)
    }
}

/** The round tag over a KPI's bottom edge: 26 dp tall, with a 4 dp ring of the screen's background. Its text shrinks (to 9 sp) to stay inside the card. */
@Composable
internal fun KpiTag(icon: Lucide, text: String, base: Color, ink: Color, clock: () -> Float, modifier: Modifier = Modifier, hop: Int = 0) {
    val background = MaterialTheme.colorScheme.background
    val fill = base.copy(alpha = 0.26f).compositeOver(background)
    Row(
        modifier.height(26.dp)
            .graphicsLayer { val s = KpiEntry.tag(clock()); scaleX = s; scaleY = s }
            .drawBehind {
                val ring = 4.dp.toPx()
                drawRoundRect(background, Offset(-ring, -ring), Size(size.width + 2 * ring, size.height + 2 * ring), CornerRadius(size.height))
                drawRoundRect(fill, cornerRadius = CornerRadius(size.height))
            }
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(Tokens.Space1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LucideIcon(icon, contentDescription = null, Modifier.graphicsLayer { translationY = hop.dp.toPx() * KpiEntry.arrow(clock()) }, size = 15.dp, strokeWidth = 2.4f, tint = ink)
        BasicText(
            text, maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = JustStudyTheme.korean.trend.copy(fontSize = 11.5.sp, lineHeight = TextUnit.Unspecified, fontWeight = FontWeight.Bold, color = ink),
            autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 11.5.sp),
        )
    }
}

/** The web's wordsTrend: words that moved to Learning this week against last week. */
fun wordsTrend(thisWeek: Int, lastWeek: Int?): Trend {
    if (thisWeek == 0) return Trend(TrendDirection.None, "none yet this week")
    if (lastWeek == null || lastWeek == 0) return Trend(TrendDirection.New, "new this week")
    if (thisWeek == lastWeek) return Trend(TrendDirection.Same, "0%")
    val change = Math.round((thisWeek - lastWeek).toDouble() / lastWeek * 100).toInt()
    return Trend(if (change > 0) TrendDirection.Up else TrendDirection.Down, "${if (change > 0) "+" else ""}$change%")
}

/** The web's accuracyTrend: points of accuracy against last week. */
fun accuracyTrend(thisWeek: Double?, lastWeek: Double?): Trend {
    if (thisWeek == null) return Trend(TrendDirection.None, "none yet this week")
    if (lastWeek == null) return Trend(TrendDirection.New, "new this week")
    val points = Math.round((thisWeek - lastWeek) * 100).toInt()
    if (points == 0) return Trend(TrendDirection.Same, "0%")
    return Trend(if (points > 0) TrendDirection.Up else TrendDirection.Down, "${if (points > 0) "+" else ""}$points%")
}

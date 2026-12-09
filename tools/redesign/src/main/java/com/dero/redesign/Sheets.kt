package com.dero.redesign

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

/** WCAG contrast ratio, as the app's ContrastTest computes it. */
fun contrast(a: Color, b: Color): Double {
    val l1 = a.luminance() + 0.05; val l2 = b.luminance() + 0.05
    return (maxOf(l1, l2) / minOf(l1, l2)).toDouble()
}

private fun r(v: Double) = String.format(Locale.US, "%.1f:1", v)

@Composable
private fun Swatch(name: String, c: Color, on: Color = if (c.luminance() > 0.4f) Color(0xFF1B2333) else Color.White, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(c).border(1.dp, pal.line, RoundedCornerShape(12.dp)).padding(10.dp)) {
        Text(name, style = Type.label.copy(fontSize = 10.5.sp), color = on)
        Text("#" + Integer.toHexString(c.value.toLong().shr(32).toInt()).takeLast(6).uppercase(), style = Type.caption.copy(fontSize = 11.sp), color = on.copy(alpha = 0.85f))
        Text("text " + r(contrast(on, c)), style = Type.caption.copy(fontSize = 10.5.sp), color = on.copy(alpha = 0.85f))
    }
}

@Composable
fun DesignSystemSheet() = Box(Modifier.fillMaxSize().background(pal.background).padding(16.dp)) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Design system", style = Type.pageTitle.copy(fontSize = 26.sp), color = pal.ink)
        Text("FIXED BLUES", style = Type.label, color = pal.muted)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Swatch("Brand", Fixed.Brand, modifier = Modifier.weight(1f)); Swatch("Action", Fixed.Action, modifier = Modifier.weight(1f))
            Swatch("NavActive", Fixed.NavActive, modifier = Modifier.weight(1f)); Swatch("Night", Fixed.Night, modifier = Modifier.weight(1f))
        }
        Text("ACCENTS (PROPOSED)", style = Type.label, color = pal.muted)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Swatch("Jade", Accent.Jade, modifier = Modifier.weight(1f)); Swatch("Flag red", Accent.FlagRed, modifier = Modifier.weight(1f))
            Swatch("Gold", Accent.Gold, modifier = Modifier.weight(1f)); Swatch("Surface", pal.surface, pal.ink, Modifier.weight(1f))
        }
        Text("TYPE", style = Type.label, color = pal.muted)
        Card(Modifier.fillMaxWidth(), padding = 12.dp) {
            Text("Page title · Poppins 30", style = Type.pageTitle.copy(fontSize = 24.sp), color = pal.ink)
            Text("Section · Poppins Bold 17", style = Type.section, color = pal.ink)
            Text("Body · Pretendard 15. 학교에 가요.", style = Type.body, color = pal.ink)
            Text("Caption · Pretendard 12.5 · muted " + r(contrast(pal.muted, pal.surface)), style = Type.caption, color = pal.muted)
            Text("시간 · 근처 · 도서관", style = Type.koPrompt, color = pal.ink)
        }
        Text("BUTTONS: ONE PRESSABLE STYLE (4 dp edge, radius 14, sinks when pressed)", style = Type.label, color = pal.muted)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Btn("Action", BtnKind.Action, Modifier.weight(1f), small = true); Btn("Pressed", BtnKind.Action, Modifier.weight(1f), small = true, pressed = true)
            Btn("Off", BtnKind.Action, Modifier.weight(1f), small = true, enabled = false)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Btn("Go", BtnKind.Go, Modifier.weight(1f), small = true); Btn("Warm", BtnKind.Warm, Modifier.weight(1f), small = true)
            Btn("Gold", BtnKind.Gold, Modifier.weight(1f), small = true); Btn("Quiet", BtnKind.Quiet, Modifier.weight(1f), small = true)
        }
        Text("FIELDS, CHIPS, STATES", style = Type.label, color = pal.muted)
        Field("Search in Korean or English")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Field("", value = "학교", focused = true, modifier = Modifier.weight(1f)); Field("", value = "hakgyo", error = "Type it in Hangul", modifier = Modifier.weight(1f)) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Chip("All", true); Chip("Particles")
            Pill("CORRECT", pal.correctFill, pal.correctInk); Pill("WRONG", pal.wrongFill, pal.wrongInk); Pill("DUE", pal.warnFill, pal.warnInk)
        }
        Spacer(Modifier.weight(1f))
    }
    Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 0.dp)) { BottomBar(Tab.Dash) }
}

@Composable
fun GreenProposal() = Box(Modifier.fillMaxSize().background(pal.background).padding(16.dp)) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Our own green", style = Type.pageTitle.copy(fontSize = 26.sp), color = pal.ink)
        Text("Today #58CC02 is Duolingo's green, and white on it is 2.1:1. Three options that sit with the blues; white text on each:", style = Type.body, color = pal.muted)
        listOf("Today · #58CC02" to Color(0xFF58CC02), "A · Jade #0B7A55 (proposed)" to Accent.Jade, "B · Teal #00796B" to Accent.Teal, "C · Emerald #15803D" to Accent.Emerald).forEach { (n, c) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.width(170.dp)) { Box(Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(14.dp)).background(c), contentAlignment = Alignment.Center) { Text("NEXT QUESTION", style = Type.button, color = Color.White) } }
                Column { Text(n, style = Type.bodyBold, color = pal.ink); Text("white text " + r(contrast(Color.White, c)) + if (contrast(Color.White, c) >= 4.5) " · AA" else " · below AA", style = Type.caption, color = pal.muted) }
            }
        }
        Text("Next to the fixed blues", style = Type.section, color = pal.ink)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Btn("Check", BtnKind.Action, Modifier.weight(1f), small = true); Btn("Next", BtnKind.Go, Modifier.weight(1f), small = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("CORRECT", pal.correctFill, pal.correctInk); Text("correct ink on its fill " + r(contrast(pal.correctInk, pal.correctFill)), style = Type.caption, color = pal.muted)
        }
    }
}

@Composable
fun WarmProposal() = Box(Modifier.fillMaxSize().background(pal.background).padding(16.dp)) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Warm accent", style = Type.pageTitle.copy(fontSize = 26.sp), color = pal.ink)
        Text("The flag's red #CD2E3A for streaks and the gold #F2B53A for rewards. Used only there, so they still mean something.", style = Type.body, color = pal.muted)
        Card(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlyphIcon(Glyph.Flame, Accent.FlagRed, 40.dp)
                Column { Text("18-day streak", style = Type.section, color = pal.ink); Text("Red: the streak and its flame", style = Type.caption, color = pal.muted) }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Row { listOf(true, true, true).forEach { GlyphIcon(Glyph.Star, Accent.Gold, 32.dp) } }
                Column { Text("Perfect round", style = Type.section, color = pal.ink); Text("Gold: stars, rewards, the session summary", style = Type.caption, color = pal.muted) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Btn("Practice", BtnKind.Gold, Modifier.weight(1f), small = true); Btn("Again", BtnKind.Warm, Modifier.weight(1f), small = true) }
        Text("Gold carries dark text (ink on gold " + r(contrast(Color(0xFF1B2333), Accent.Gold)) + "); red carries white (" + r(contrast(Color.White, Accent.FlagRed)) + ").", style = Type.caption, color = pal.muted)
    }
}

@Composable
fun TypeProposal() = Box(Modifier.fillMaxSize().background(pal.background).padding(16.dp)) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Pretendard for text and Hangul", style = Type.pageTitle.copy(fontSize = 24.sp), color = pal.ink)
        Text("Poppins stays for titles. Today, body text and Hangul fall back to the system font (left); Pretendard (right) matches Latin and Hangul in weight and height.", style = Type.body, color = pal.muted)
        val sys = FontFamily.Default
        listOf(
            Triple("학교 근처에 살아요.", 15, FontWeight.Normal), Triple("비가 와서 집에 있어요.", 15, FontWeight.Normal),
            Triple("시간", 40, FontWeight.Bold), Triple("Week 3 · 도서관 library", 15, FontWeight.Normal),
        ).forEach { (s, size, w) ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(Modifier.weight(1f), padding = 10.dp) { Text("system", style = Type.label.copy(fontSize = 10.sp), color = pal.muted); Text(s, style = TextStyle(fontFamily = sys, fontWeight = w, fontSize = size.sp), color = pal.ink) }
                Card(Modifier.weight(1f), padding = 10.dp) { Text("Pretendard", style = Type.label.copy(fontSize = 10.sp), color = pal.muted); Text(s, style = TextStyle(fontFamily = Pretendard, fontWeight = w, fontSize = size.sp), color = pal.ink) }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Text("Weight in the APK (OTF, one weight)", style = Type.bodyBold, color = pal.ink)
            Text("· KS X 1001 subset (2,350 syllables + Latin): ~370 KB", style = Type.caption, color = pal.ink)
            Text("· all 11,172 syllables: ~1.29 MB", style = Type.caption, color = pal.ink)
            Text("· proposed: Regular + SemiBold + Bold subsets ≈ 1.1 MB; a rare syllable outside the subset falls back to the system font.", style = Type.caption, color = pal.ink)
        }
    }
}

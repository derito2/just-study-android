package com.dero.redesign

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// The redesigned screens. All content is invented (common words); nothing comes from the owner's notes or PDFs.

@Composable
fun DashboardScreen(marks: Boolean = false) = Screen(Tab.Dash) {
    TitleRow("Home", "홈", "Good evening. 15 minutes keeps the streak alive.")
    Box {
        Card(Modifier.fillMaxWidth(), padding = 18.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                    val track = if (pal_dark) Color(0xFF26335E) else Color(0xFFE7EEF8)
                    Canvas(Modifier.fillMaxSize()) { ring(0.68f, Fixed.Brand, track, 11.dp.toPx()) }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("10", style = Type.stat, color = pal.ink)
                        Text("of 15 min", style = Type.caption, color = pal.muted)
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text("TODAY'S GOAL", style = Type.label, color = pal.muted)
                    Text("5 minutes to go", style = Type.section, color = pal.ink)
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GlyphIcon(Glyph.Flame, Accent.FlagRed, 22.dp)
                        Text("18-day streak", style = Type.bodyBold, color = pal.ink)
                    }
                    Text("Best: 24 days", style = Type.caption, color = pal.muted)
                }
            }
        }
        if (marks) { AnimMark(3, Alignment.TopStart, (-6).dp, (-6).dp) }
    }
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Kpi("Words this week", "37", "▲ 12%")
        Kpi("Quiz accuracy", "84%", "▼ 5%", hintGood = false)
    }
    Spacer(Modifier.height(12.dp))
    Card(Modifier.fillMaxWidth(), color = Fixed.Night) {
        Text("FIX THIS NEXT", style = Type.label, color = Fixed.SkyLight)
        Text("-아서/어서", style = Type.koPrompt, color = Color.White, modifier = Modifier.padding(top = 2.dp))
        Text("Mastery 40% · 3 cards due · last seen 25 days ago", style = Type.caption, color = Fixed.SkyLight)
        Spacer(Modifier.height(12.dp))
        Btn("Practice this", BtnKind.Go, Modifier.fillMaxWidth(), ko = "연습하기")
    }
    Spacer(Modifier.height(12.dp))
    Card(Modifier.fillMaxWidth()) {
        SectionTitle("This week", "이번 주")
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("M" to 1f, "T" to .7f, "W" to 1f, "T" to .4f, "F" to 1f, "S" to .9f, "S" to .68f).forEachIndexed { i, (d, f) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(34.dp).clip(CircleShape).background(if (f >= 1f) pal.correctFill else pal.raised).then(if (i == 6) Modifier.border(2.dp, Fixed.Brand, CircleShape) else Modifier), contentAlignment = Alignment.Center) {
                        if (f >= 1f) GlyphIcon(Glyph.Check, pal.correctInk, 16.dp, strong = true) else Text("${(f * 15).toInt()}", style = Type.caption, color = pal.muted)
                    }
                    Text(d, style = Type.caption, color = pal.muted, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

private val pal_dark: Boolean @Composable get() = pal.dark

@Composable
fun LibraryScreen(marks: Boolean = false) = Screen(Tab.Library) {
    TitleRow("Library", "자료실", "Your study PDFs, read on the phone.")
    Card(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(pal.tint), contentAlignment = Alignment.Center) { GlyphIcon(Glyph.Upload, Fixed.Brand, 24.dp) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Add a PDF", style = Type.section, color = pal.ink)
                Text("Digital PDFs, one or several at once", style = Type.caption, color = pal.muted)
            }
        }
        Spacer(Modifier.height(12.dp))
        Btn("Choose files", BtnKind.Action, Modifier.fillMaxWidth(), ko = "파일 선택")
    }
    Spacer(Modifier.height(12.dp))
    Box {
        Card(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("week_15_verbs.pdf", style = Type.bodyBold, color = pal.ink, modifier = Modifier.weight(1f))
                Pill("READING", pal.tint, pal.brandText)
            }
            Text("Page 3 of 8 · finding words", style = Type.caption, color = pal.muted, modifier = Modifier.padding(vertical = 6.dp))
            Progress(0.38f)
        }
        if (marks) AnimMark(6, Alignment.TopEnd, 6.dp, (-8).dp)
    }
    Spacer(Modifier.height(12.dp))
    listOf(Triple("food_and_cafe.pdf", "3 pages · 214 words", "READY"), Triple("particles_review.pdf", "5 pages · 388 words", "READY")).forEach { (n, s, st) ->
        Card(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(n, style = Type.bodyBold, color = pal.ink, modifier = Modifier.weight(1f))
                Pill(st, pal.correctFill, pal.correctInk)
            }
            Text(s, style = Type.caption, color = pal.muted, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Btn("Details", BtnKind.Quiet, Modifier.weight(1f), small = true)
                Btn("Study", BtnKind.Action, Modifier.weight(1f), small = true)
            }
        }
    }
}

@Composable
fun DecksScreen() = Screen(Tab.Cards) {
    TitleRow("Flashcards", "단어 카드", "Words from your own notes, before you forget them.")
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Kpi("New", "48"); Kpi("Due", "12", accent = Accent.FlagRed); Kpi("Learned", "305")
    }
    Spacer(Modifier.height(16.dp))
    SectionTitle("Your decks", "덱")
    Spacer(Modifier.height(10.dp))
    listOf(Triple("Unit 3 · At school", "도서관", listOf(12, 5, 8)), Triple("Lesson 5 · Verbs", "바쁘다", listOf(30, 2, 4)), Triple("Café and food", "메뉴판", listOf(0, 0, 0))).forEach { (t, w, n) ->
        Card(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(t, style = Type.bodyBold, color = pal.ink)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 4.dp)) {
                        Text("${n[0]} new", style = Type.caption, color = pal.brandText)
                        Text("${n[1]} learning", style = Type.caption, color = pal.warnInk)
                        Text("${n[2]} due", style = Type.caption, color = pal.wrongInk)
                    }
                }
                Text(w, style = Type.koPrompt.copy(fontSize = 22.sp), color = pal.ink)
            }
            Spacer(Modifier.height(12.dp))
            if (n.sum() > 0) Btn("Continue", BtnKind.Action, Modifier.fillMaxWidth(), small = true)
            else Btn("Nothing due", BtnKind.Quiet, Modifier.fillMaxWidth(), small = true, enabled = false)
        }
    }
}

@Composable
private fun StudyFrame(content: @Composable () -> Unit) = Screen(null) {
    Spacer(Modifier.height(24.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        GlyphIcon(Glyph.Back, pal.ink, 22.dp)
        Spacer(Modifier.width(10.dp))
        Text("Unit 3 · At school", style = Type.bodyBold, color = pal.ink, modifier = Modifier.weight(1f))
        Text("12 left", style = Type.caption, color = pal.muted)
    }
    Spacer(Modifier.height(10.dp))
    Progress(0.4f)
    Spacer(Modifier.height(16.dp))
    content()
}

@Composable
fun FlashFrontScreen(marks: Boolean = false) = StudyFrame {
    Box(Modifier.fillMaxWidth().height(560.dp)) {
        Card(Modifier.fillMaxSize(), padding = 24.dp) {
            Row { Pill("NEW", pal.tint, pal.brandText); Spacer(Modifier.weight(1f)); GlyphIcon(Glyph.Speaker, pal.muted, 22.dp) }
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("학교", style = Type.koHero.copy(fontSize = 56.sp, lineHeight = 70.sp), color = pal.ink)
                    Text("hak-gyo", style = Type.body, color = pal.muted)
                }
            }
            Text("Tap to flip", style = Type.caption, color = pal.muted, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
        if (marks) AnimMark(2, Alignment.TopEnd, 4.dp, (-10).dp)
    }
    Spacer(Modifier.height(16.dp))
    Btn("Show answer", BtnKind.Action, Modifier.fillMaxWidth(), ko = "정답 보기")
}

@Composable
fun FlashBackScreen(marks: Boolean = false) = StudyFrame {
    Box(Modifier.fillMaxWidth().height(500.dp)) {
        Card(Modifier.fillMaxSize(), padding = 24.dp) {
            Text("학교", style = Type.koHero, color = pal.ink, modifier = Modifier.align(Alignment.CenterHorizontally))
            Text("school", style = Type.section.copy(fontSize = 22.sp), color = pal.brandText, modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(20.dp))
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(Space.radius)).background(pal.raised).padding(14.dp)) {
                Column {
                    Text("학교에 가요.", style = Type.koBody, color = pal.ink)
                    Text("I go to school.", style = Type.caption, color = pal.muted)
                    Spacer(Modifier.height(8.dp))
                    Text("학교가 커요.", style = Type.koBody, color = pal.ink)
                    Text("The school is big.", style = Type.caption, color = pal.muted)
                }
            }
        }
        if (marks) AnimMark(2, Alignment.TopEnd, 4.dp, (-10).dp)
    }
    Spacer(Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Btn("Again", BtnKind.Warm, Modifier.weight(1f), small = true)
        Btn("Hard", BtnKind.Quiet, Modifier.weight(1f), small = true)
        Btn("Good", BtnKind.Action, Modifier.weight(1f), small = true)
        Btn("Easy", BtnKind.Go, Modifier.weight(1f), small = true)
    }
}

@Composable
fun QuizHomeScreen() = Screen(Tab.Quiz) {
    TitleRow("Quiz", "퀴즈", "Questions built only from your own notes.")
    Card(Modifier.fillMaxWidth()) {
        SectionTitle("New quiz", "새 퀴즈")
        Spacer(Modifier.height(12.dp))
        Text("Questions", style = Type.bodyBold, color = pal.ink)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("5", "10", "15", "20").forEachIndexed { i, s -> Chip(s, selected = i == 1) } }
        Spacer(Modifier.height(14.dp))
        Text("Question types", style = Type.bodyBold, color = pal.ink)
        Spacer(Modifier.height(8.dp))
        listOf("Korean → English" to true, "English → Korean" to true, "Fill in the blank" to true, "Grammar selection" to false, "Say it in Korean" to false).forEach { (t, on) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(24.dp).clip(RoundedCornerShape(7.dp)).background(if (on) Fixed.Brand else pal.surface).border(2.dp, if (on) Fixed.Brand else pal.line, RoundedCornerShape(7.dp)), contentAlignment = Alignment.Center) {
                    if (on) GlyphIcon(Glyph.Check, Color.White, 16.dp, strong = true)
                }
                Spacer(Modifier.width(10.dp))
                Text(t, style = Type.body, color = pal.ink)
            }
        }
        Spacer(Modifier.height(14.dp))
        Btn("Generate quiz", BtnKind.Go, Modifier.fillMaxWidth(), ko = "퀴즈 만들기")
    }
    Spacer(Modifier.height(12.dp))
    Card(Modifier.fillMaxWidth(), color = Fixed.Night) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("FIX THESE WEAKNESSES", style = Type.label, color = Fixed.SkyLight)
                Text("7 saved mistakes", style = Type.section, color = Color.White)
            }
            Btn("Practice", BtnKind.Gold, Modifier.width(130.dp), small = true)
        }
    }
}

@Composable
private fun QuestionFrame(state: Int, marks: Boolean, content: @Composable () -> Unit = {}) = Screen(null) {
    Spacer(Modifier.height(24.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        GlyphIcon(Glyph.Cross, pal.ink, 22.dp)
        Spacer(Modifier.width(12.dp))
        Progress(0.4f, modifier = Modifier.weight(1f), height = 10.dp)
        Spacer(Modifier.width(12.dp))
        GlyphIcon(Glyph.Flame, Accent.FlagRed, 20.dp)
        Text("4", style = Type.bodyBold, color = Accent.FlagRed)
    }
    Spacer(Modifier.height(24.dp))
    Text("WHAT DOES THIS MEAN?", style = Type.label, color = pal.muted)
    Text("시간", style = Type.koHero, color = pal.ink, modifier = Modifier.padding(top = 4.dp, bottom = 16.dp))
    val options = listOf("time", "school", "weather", "friend")
    Box {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            options.forEachIndexed { i, o ->
                val chosen = when (state) { 0 -> i == 0; 1 -> i == 0; else -> i == 2 }
                val right = i == 0
                val bg = when { state == 1 && right -> pal.correctFill; state == 2 && right -> pal.correctFill; state == 2 && chosen -> pal.wrongFill; chosen -> pal.tint; else -> pal.surface }
                val bd = when { state >= 1 && right -> pal.correctInk; state == 2 && chosen -> pal.wrongInk; chosen -> Fixed.Brand; else -> pal.line }
                Row(
                    Modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(Space.radius)).background(bg).border(2.dp, bd, RoundedCornerShape(Space.radius)).padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).border(1.5.dp, pal.line, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) { Text("${i + 1}", style = Type.caption, color = pal.muted) }
                    Spacer(Modifier.width(12.dp))
                    Text(o, style = Type.body.copy(fontSize = 16.sp), color = pal.ink, modifier = Modifier.weight(1f))
                    if (state >= 1 && right) GlyphIcon(Glyph.Check, pal.correctInk, 22.dp, strong = true)
                    if (state == 2 && chosen) GlyphIcon(Glyph.Cross, pal.wrongInk, 22.dp, strong = true)
                }
            }
        }
        if (marks && state == 2) AnimMark(1, Alignment.CenterEnd, 8.dp, 30.dp)
    }
    Spacer(Modifier.weight(1f))
    content()
}

@Composable
fun QuestionScreen() = QuestionFrame(0, false) { Btn("Check", BtnKind.Action, Modifier.fillMaxWidth().padding(bottom = 24.dp), ko = "확인") }

@Composable
fun QuestionCorrectScreen(marks: Boolean = false) = QuestionFrame(1, marks) {
    Box {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).background(pal.correctFill).padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(34.dp).clip(CircleShape).background(Accent.Jade), contentAlignment = Alignment.Center) { GlyphIcon(Glyph.Check, Color.White, 20.dp, strong = true) }
                Spacer(Modifier.width(10.dp))
                Text("Correct!", style = Type.section.copy(fontSize = 20.sp), color = pal.correctInk)
            }
            Text("시간 = time. 시간이 없어요. = I don't have time.", style = Type.body, color = pal.ink, modifier = Modifier.padding(vertical = 10.dp))
            Btn("Next question", BtnKind.Go, Modifier.fillMaxWidth())
        }
        if (marks) AnimMark(1, Alignment.TopEnd, (-12).dp, (-12).dp)
    }
}

@Composable
fun QuestionWrongScreen(marks: Boolean = false) = QuestionFrame(2, marks) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).background(pal.wrongFill).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(34.dp).clip(CircleShape).background(Accent.FlagRed), contentAlignment = Alignment.Center) { GlyphIcon(Glyph.Cross, Color.White, 18.dp, strong = true) }
            Spacer(Modifier.width(10.dp))
            Text("Not quite", style = Type.section.copy(fontSize = 20.sp), color = pal.wrongInk)
        }
        Text("시간 means time. 날씨 is weather.", style = Type.body, color = pal.ink, modifier = Modifier.padding(vertical = 10.dp))
        Btn("Got it", BtnKind.Warm, Modifier.fillMaxWidth())
    }
}

@Composable
fun QuizResultsScreen(marks: Boolean = false) = Screen(null) {
    Spacer(Modifier.height(48.dp))
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.size(190.dp), contentAlignment = Alignment.Center) {
            val track = if (pal_dark) Color(0xFF26335E) else Color(0xFFE7EEF8)
            Canvas(Modifier.fillMaxSize()) { ring(0.8f, Accent.Jade, track, 16.dp.toPx()) }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("8/10", style = Type.stat.copy(fontSize = 40.sp, lineHeight = 46.sp), color = pal.ink)
                Text("80% correct", style = Type.caption, color = pal.muted)
            }
        }
        Row(Modifier.align(Alignment.TopCenter).offset(y = (-30).dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(true, true, false).forEachIndexed { i, on -> Box(Modifier.offset(y = if (i == 1) (-10).dp else 0.dp)) { GlyphIcon(Glyph.Star, if (on) Accent.Gold else pal.line, if (i == 1) 44.dp else 34.dp) } }
        }
        if (marks) AnimMark(1, Alignment.TopEnd, (-60).dp, 0.dp)
    }
    Spacer(Modifier.height(18.dp))
    Text("Great work!", style = Type.pageTitle.copy(fontSize = 26.sp), color = pal.ink, modifier = Modifier.align(Alignment.CenterHorizontally))
    Text("2 mistakes saved for practice.", style = Type.body, color = pal.muted, modifier = Modifier.align(Alignment.CenterHorizontally))
    Spacer(Modifier.height(18.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Kpi("Time", "3:40"); Kpi("Streak", "+1", accent = Accent.FlagRed); Kpi("New words", "4") }
    Spacer(Modifier.weight(1f))
    Btn("Review mistakes", BtnKind.Warm, Modifier.fillMaxWidth())
    Spacer(Modifier.height(10.dp))
    Btn("Done", BtnKind.Action, Modifier.fillMaxWidth().padding(bottom = 24.dp))
}

@Composable
fun GrammarScreen() = Screen(Tab.Teacher) {
    TitleRow("Grammar", "문법", "Clear explanations with examples.")
    Field("Search in Korean or English")
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Chip("All", true); Chip("Particles"); Chip("Endings"); Chip("Tenses") }
    Spacer(Modifier.height(12.dp))
    Card(Modifier.fillMaxWidth(), color = pal.tint) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("-아서/어서", style = Type.koPrompt.copy(fontSize = 20.sp), color = pal.ink)
                Text("because, so (reason)", style = Type.body, color = pal.muted)
            }
            Box(Modifier.size(20.dp).offset(y = 0.dp)) { GlyphIcon(Glyph.Chevron, pal.muted, 20.dp) }
        }
        Spacer(Modifier.height(10.dp))
        Text("Joins a reason to its result. The tense goes on the last verb only.", style = Type.body, color = pal.ink)
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(Space.radius)).background(pal.surface).padding(12.dp)) {
            Column {
                Text("비가 와서 집에 있어요.", style = Type.koBody, color = pal.ink)
                Text("It's raining, so I'm at home.", style = Type.caption, color = pal.muted)
            }
        }
        Spacer(Modifier.height(12.dp))
        Btn("Practice", BtnKind.Go, Modifier.fillMaxWidth(), small = true)
    }
    Spacer(Modifier.height(10.dp))
    listOf("에서" to "at, in (place of an action)", "-고 싶다" to "to want to", "-았/었-" to "past tense").forEach { (k, e) ->
        Card(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(k, style = Type.koPrompt.copy(fontSize = 20.sp), color = pal.ink)
                    Text(e, style = Type.body, color = pal.muted)
                }
                GlyphIcon(Glyph.Chevron, pal.muted, 20.dp)
            }
        }
    }
}

@Composable
fun TeacherScreen(marks: Boolean = false) = Screen(Tab.Teacher) {
    TitleRow("Teacher", "선생님", "Answers from your own notes first.")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Chip("Ask my notes", true); Chip("What should I study?") }
    Spacer(Modifier.height(16.dp))
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        Box(Modifier.clip(RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp)).background(Fixed.Brand).padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text("What does 근처 mean?", style = Type.body, color = Color.White)
        }
    }
    Spacer(Modifier.height(12.dp))
    Card(Modifier.fillMaxWidth()) {
        Text("근처 = nearby [1]", style = Type.bodyBold, color = pal.ink)
        Text("학교 근처에 살아요. = I live near the school.", style = Type.koBody, color = pal.ink, modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(1.5.dp).background(pal.line))
        Spacer(Modifier.height(8.dp))
        Text("SOURCES FROM YOUR NOTES", style = Type.label, color = pal.muted)
        Text("[1] places_and_directions.pdf · page 2", style = Type.caption, color = pal.brandText, modifier = Modifier.padding(top = 4.dp))
    }
    Spacer(Modifier.height(12.dp))
    Box(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.beom_think), null, Modifier.size(64.dp))
            Spacer(Modifier.width(8.dp))
            Box(Modifier.clip(RoundedCornerShape(18.dp)).background(pal.surface).border(1.5.dp, pal.line, RoundedCornerShape(18.dp)).padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text("Beom is reading your notes…", style = Type.caption, color = pal.muted)
            }
        }
        if (marks) AnimMark(5, Alignment.TopStart, (-6).dp, (-8).dp)
    }
    Spacer(Modifier.weight(1f))
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
        Field("Ask something about your notes", modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Box(Modifier.size(52.dp).clip(CircleShape).background(Fixed.Action), contentAlignment = Alignment.Center) { GlyphIcon(Glyph.Send, Color.White, 22.dp) }
    }
}

@Composable
fun GamesBoardScreen() = Screen(Tab.Games) {
    Box(Modifier.fillMaxWidth().weight(1f).offset(x = (-16).dp).width(411.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.verticalGradient(listOf(Fixed.NightDeep, Fixed.Night, Color(0xFF002F75))))
            drawCircle(Fixed.SkyLight.copy(alpha = 0.18f), 120f, Offset(size.width * 0.8f, 260f))
            drawCircle(Fixed.SkyLight, 64f, Offset(size.width * 0.8f, 260f))
            for (i in 0 until 40) drawCircle(Color.White.copy(alpha = 0.6f), 2.2f, Offset((i * 97 % 1000) / 1000f * size.width, (i * 53 % 500).toFloat() + 40f))
            val ridge = Path().apply { moveTo(0f, 700f); cubicTo(size.width * .3f, 600f, size.width * .6f, 760f, size.width, 640f); lineTo(size.width, size.height); lineTo(0f, size.height); close() }
            drawPath(ridge, Fixed.NightShade)
        }
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(24.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Word Match", style = Type.section, color = Color.White, modifier = Modifier.weight(1f))
                Pill("LEVEL 2", Color.White.copy(alpha = 0.14f), Color.White)
                Spacer(Modifier.width(8.dp))
                GlyphIcon(Glyph.Flame, Accent.Gold, 20.dp); Text("4", style = Type.bodyBold, color = Color.White)
            }
            Spacer(Modifier.height(140.dp))
            Image(painterResource(R.drawable.beom_idle), null, Modifier.size(110.dp).offset(x = 8.dp))
            Spacer(Modifier.weight(1f))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(pal.surface).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("학교" to "school", "친구" to "friend", "시간" to "time").forEachIndexed { i, (k, e) ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(Space.radius)).background(if (i == 0) pal.correctFill else pal.raised).border(2.dp, if (i == 0) pal.correctInk else pal.line, RoundedCornerShape(Space.radius)), contentAlignment = Alignment.Center) { Text(k, style = Type.koPrompt.copy(fontSize = 20.sp), color = pal.ink) }
                        Box(Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(Space.radius)).background(if (i == 0) pal.correctFill else pal.raised).border(2.dp, if (i == 0) pal.correctInk else pal.line, RoundedCornerShape(Space.radius)), contentAlignment = Alignment.Center) { Text(listOf("school", "time", "friend")[i], style = Type.body.copy(fontSize = 16.sp), color = pal.ink) }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun SettingsScreen() = Screen(null) {
    Spacer(Modifier.height(24.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        GlyphIcon(Glyph.Back, pal.ink, 22.dp); Spacer(Modifier.width(10.dp))
        Text("Settings", style = Type.pageTitle.copy(fontSize = 26.sp), color = pal.ink)
    }
    Spacer(Modifier.height(16.dp))
    @Composable fun Group(title: String, rows: List<Pair<String, String?>>) {
        Text(title.uppercase(), style = Type.label, color = pal.muted, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        Card(Modifier.fillMaxWidth().padding(bottom = 16.dp), padding = 0.dp) {
            rows.forEachIndexed { i, (t, v) ->
                Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(t, style = Type.body, color = pal.ink, modifier = Modifier.weight(1f))
                    when (v) {
                        "on", "off" -> Box(Modifier.width(48.dp).height(28.dp).clip(CircleShape).background(if (v == "on") Fixed.NavActive else pal.line), contentAlignment = if (v == "on") Alignment.CenterEnd else Alignment.CenterStart) { Box(Modifier.padding(3.dp).size(22.dp).clip(CircleShape).background(Color.White)) }
                        null -> GlyphIcon(Glyph.Chevron, pal.muted, 18.dp)
                        else -> Text(v, style = Type.body, color = pal.muted)
                    }
                }
                if (i < rows.lastIndex) Box(Modifier.fillMaxWidth().padding(start = 16.dp).height(1.dp).background(pal.line))
            }
        }
    }
    Group("Appearance", listOf("Theme" to "System", "Reduce motion" to "off"))
    Group("Study", listOf("Daily goal" to "15 min", "Reminder" to "on", "Reminder time" to "20:30"))
    Group("Voice", listOf("Speak it practice" to "on", "Voice speed" to "Normal"))
    Group("Your data", listOf("Back up now" to null, "Restore a backup" to null))
}

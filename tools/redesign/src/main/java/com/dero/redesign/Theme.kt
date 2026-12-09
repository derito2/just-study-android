package com.dero.redesign

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Phase 19A proposal (docs/poc/10-visual.md). The four blues are fixed by the owner: Brand #116EEE,
// Action #0047A0 (the flag's blue), NavActive #1E6FD9 and the splash navy. Everything else is a proposal.

object Fixed {
    val Brand = Color(0xFF116EEE)
    val Action = Color(0xFF0047A0)
    val ActionPressed = Color(0xFF003D8A)
    val ActionEdge = Color(0xFF002E6B)
    val NavActive = Color(0xFF1E6FD9)
    val Night = Color(0xFF00143E)
    val NightDeep = Color(0xFF000E2C)
    val NightShade = Color(0xFF002864)
    val SkyLight = Color(0xFFBFD9FF)
}

/** Proposed accents, shown as options in proposals_*.png. */
object Accent {
    // Our own green for "correct" and the main action, instead of Duolingo's #58CC02 (white on it: 2.1:1).
    val Jade = Color(0xFF0B7A55)       // fill; white text 5.3:1
    val JadeEdge = Color(0xFF075A3E)
    val JadePressed = Color(0xFF096A4A)
    val JadeDeco = Color(0xFF2BC48A)   // decoration only (rings, confetti)
    val JadeFillLight = Color(0xFFE3F6EE)
    val JadeFillDark = Color(0xFF173A35)
    val JadeInkDark = Color(0xFF52D6A0)
    // Warm accent for streaks and rewards: the flag's red, and a gold.
    val FlagRed = Color(0xFFCD2E3A)    // white 5.3:1
    val FlagRedEdge = Color(0xFF8C1E28)
    val Gold = Color(0xFFF2B53A)       // with ink text
    val GoldEdge = Color(0xFFC98A12)
    val GoldInk = Color(0xFF8A5A00)
    val Petal = Color(0xFFF58FB0)
    // Alternatives for the green, compared in proposals_green.png.
    val Teal = Color(0xFF00796B)
    val Emerald = Color(0xFF15803D)
}

data class Palette(
    val dark: Boolean,
    val background: Color,
    val surface: Color,
    val raised: Color,      // soft boxes inside a card
    val line: Color,
    val ink: Color,
    val muted: Color,
    val tint: Color,
    val brandText: Color,
    val correctFill: Color,
    val correctInk: Color,
    val wrongFill: Color,
    val wrongInk: Color,
    val warnFill: Color,
    val warnInk: Color,
    val navBar: Color,
    val navIdle: Color,
)

val LightPalette = Palette(
    dark = false,
    background = Color(0xFFF5F8FD),
    surface = Color(0xFFFFFFFF),
    raised = Color(0xFFF0F4FA),
    line = Color(0xFFDFE6F0),
    ink = Color(0xFF1B2333),
    muted = Color(0xFF5B6578),
    tint = Color(0xFFE7F0FE),
    brandText = Color(0xFF0D5CC9),
    correctFill = Accent.JadeFillLight,
    correctInk = Accent.Jade,
    wrongFill = Color(0xFFFDEEEF),
    wrongInk = Color(0xFFB3202C),
    warnFill = Color(0xFFFFF5DC),
    warnInk = Color(0xFF7A4F00),
    navBar = Color(0xFFFFFFFF),
    navIdle = Color(0xFF5B6578),
)

val DarkPalette = Palette(
    dark = true,
    background = Color(0xFF0B1229),
    surface = Color(0xFF121B39),
    raised = Color(0xFF19244A),
    line = Color(0xFF26335E),
    ink = Color(0xFFEEF3FB),
    muted = Color(0xFF9DABC6),
    tint = Color(0xFF1A2B5C),
    brandText = Color(0xFF8AB8FF),
    correctFill = Accent.JadeFillDark,
    correctInk = Accent.JadeInkDark,
    wrongFill = Color(0xFF431E33),
    wrongInk = Color(0xFFFF8A8F),
    warnFill = Color(0xFF3A3122),
    warnInk = Color(0xFFF7C35A),
    navBar = Color(0xFF0F1734),
    navIdle = Color(0xFF9DABC6),
)

val Poppins = FontFamily(
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_bold, FontWeight.Bold),
    Font(R.font.poppins_extrabold, FontWeight.ExtraBold),
)

/** Pretendard (OFL), subset to KS X 1001's 2,350 syllables + Latin; a syllable outside falls back to the system font. */
val Pretendard = FontFamily(
    Font(R.font.pretendard_regular, FontWeight.Normal),
    Font(R.font.pretendard_semibold, FontWeight.SemiBold),
    Font(R.font.pretendard_bold, FontWeight.Bold),
)

object Type {
    val pageTitle = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp, lineHeight = 36.sp)
    val koSide = TextStyle(fontFamily = Pretendard, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    val section = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 24.sp)
    val stat = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, lineHeight = 28.sp)
    val body = TextStyle(fontFamily = Pretendard, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp)
    val bodyBold = body.copy(fontWeight = FontWeight.SemiBold)
    val caption = TextStyle(fontFamily = Pretendard, fontWeight = FontWeight.Normal, fontSize = 12.5.sp, lineHeight = 17.sp)
    val label = TextStyle(fontFamily = Pretendard, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, letterSpacing = 0.6.sp)
    val button = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Bold, fontSize = 14.sp, letterSpacing = 0.4.sp)
    val koHero = TextStyle(fontFamily = Pretendard, fontWeight = FontWeight.Bold, fontSize = 40.sp, lineHeight = 52.sp)
    val koPrompt = TextStyle(fontFamily = Pretendard, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 34.sp)
    val koBody = TextStyle(fontFamily = Pretendard, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 24.sp)
}

object Space {
    val s1 = 4.dp; val s2 = 8.dp; val s3 = 12.dp; val s4 = 16.dp; val s5 = 20.dp; val s6 = 24.dp
    val radiusSm = 10.dp; val radius = 14.dp; val radiusLg = 20.dp
    val edge = 4.dp
}

val LocalPalette = staticCompositionLocalOf { LightPalette }

@Composable
fun RedesignTheme(dark: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalPalette provides if (dark) DarkPalette else LightPalette, content = content)
}

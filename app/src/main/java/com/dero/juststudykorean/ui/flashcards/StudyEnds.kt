package com.dero.juststudykorean.ui.flashcards

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dero.juststudykorean.R
import com.dero.juststudykorean.korean.Rating
import com.dero.juststudykorean.ui.components.ButtonLook
import com.dero.juststudykorean.ui.components.FaceLot
import com.dero.juststudykorean.ui.components.KoSide
import com.dero.juststudykorean.ui.components.StickerButton
import com.dero.juststudykorean.ui.components.StickerColor
import com.dero.juststudykorean.ui.components.StickerSize
import com.dero.juststudykorean.ui.components.buttonPaint
import com.dero.juststudykorean.ui.components.ratingLooks
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import com.dero.juststudykorean.ui.theme.Tokens

@Composable
private fun Modifier.endBox() = this
    .fillMaxWidth()
    .background(MaterialTheme.colorScheme.background, MaterialTheme.shapes.large) // opaque: it covers Beom's lower half
    .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.large)
    .border(Tokens.Border, JustStudyTheme.colors.line, MaterialTheme.shapes.large)

@Composable
private fun BackToDecks(onBack: () -> Unit) =
    StickerButton("Back to decks", onBack, Modifier.widthIn(min = 190.dp), color = StickerColor.Go, size = StickerSize.Large, ko = "덱으로 돌아가기", koreanOnly = true, look = ButtonLook.JellyRound)

/**
 * D0230-5: the queue is empty after rating at least one card. [ratings] is each card's first one, so the four figures add
 * up to the cards. Beom peeks from behind the box: 120 dp of him show; with less room he is smaller, and under 48 dp he
 * doesn't come out. The box never moves for him to fit.
 */
@Composable
internal fun SessionDone(ratings: Collection<Rating>, back: Pair<Int, String>?, onBack: () -> Unit) {
    val colors = JustStudyTheme.colors
    val ink = MaterialTheme.colorScheme.onSurface
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val room = constraints.maxHeight
        Layout(
            {
                Image(painterResource(R.drawable.beom_lengua), contentDescription = null)
                Column(Modifier.endBox().padding(start = 12.dp, top = Tokens.Space6, end = 12.dp, bottom = 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.semantics(mergeDescendants = true) { heading() }) {
                        Text("Session done", Modifier.alignByBaseline(), style = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp), color = ink)
                        KoSide("복습 끝", 26.sp, Modifier.alignByBaseline(), ratio = 0.7f, color = colors.muted)
                    }
                    Text("Don't get comfortable.", Modifier.padding(top = Tokens.Space2), style = MaterialTheme.typography.bodyMedium.copy(fontSize = 16.sp), color = colors.muted, textAlign = TextAlign.Center)
                    Text("${ratings.size} ${if (ratings.size == 1) "card" else "cards"}", Modifier.padding(top = Tokens.Space6), style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp, lineHeight = 28.sp), color = ink)
                    Text("How you rated them", Modifier.padding(top = Tokens.Space1), style = MaterialTheme.typography.bodyMedium, color = colors.muted)
                    Row(Modifier.fillMaxWidth().padding(top = Tokens.Space6), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        ratingLooks.forEach { (rating, ko, color) ->
                            val paint = buttonPaint(color)
                            val n = ratings.count { it == rating }
                            Column(
                                Modifier.weight(1f).background(paint.face, MaterialTheme.shapes.large).padding(vertical = 9.dp)
                                    .clearAndSetSemantics { contentDescription = "${rating.name}: $n" },
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text("$n", style = MaterialTheme.typography.headlineSmall, color = paint.ink)
                                Text(ko, style = JustStudyTheme.korean.koBody.copy(fontSize = 13.sp), color = paint.ink, maxLines = 1)
                            }
                        }
                    }
                    if (back != null) {
                        val (n, time) = back
                        Text("$n ${if (n == 1) "card comes" else "cards come"} back in $time.", Modifier.padding(top = Tokens.Space5), style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp), color = ink, textAlign = TextAlign.Center)
                    }
                    Spacer(Modifier.height(Tokens.Space6))
                    BackToDecks(onBack)
                }
            },
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 4.dp), // the screen gives 12 more
        ) { (beom, box), c ->
            val boxP = box.measure(Constraints.fixedWidth(c.maxWidth))
            val free = (room - boxP.height).coerceAtLeast(0)
            val top = minOf(free, 152.dp.roundToPx())
            val shown = minOf(120.dp.roundToPx(), top)
            val beomP = if (shown >= 48.dp.roundToPx()) beom.measure(Constraints.fixed(shown * 127 / 120, shown * 169 / 120)) else null
            layout(c.maxWidth, top + boxP.height) {
                beomP?.place((c.maxWidth - beomP.width) / 2, top - shown)
                boxP.place(0, top)
            }
        }
    }
}

private val deungFaces = listOf(
    R.drawable.deung_me_da_igual, R.drawable.deung_adormilado, R.drawable.deung_sin_palabras, R.drawable.deung_ojos_en_blanco,
    R.drawable.deung_que, R.drawable.deung_se_aguanta, R.drawable.deung_molido, R.drawable.deung_harto,
)
private val deungLot = FaceLot(deungFaces.size)

/** D0230-6: you came in and there was nothing to study. Deung, with another face each time you enter (a rotation keeps it). */
@Composable
internal fun NoCardsDue(onBack: () -> Unit) {
    val frozen = LocalFrozenMotion.current
    val face by rememberSaveable { mutableIntStateOf(if (frozen) 0 else deungLot.next()) }
    Column(Modifier.verticalScroll(rememberScrollState()).endBox().padding(Tokens.Space4), horizontalAlignment = Alignment.CenterHorizontally) {
        val deung = painterResource(deungFaces[face])
        // The room of the tallest face (162 dp), so the text stays with any of them. They are drawn at 3.26 px per dp.
        Box(Modifier.padding(top = 14.dp).height(162.dp), contentAlignment = Alignment.Center) {
            Image(deung, contentDescription = null, Modifier.size((deung.intrinsicSize.width / 3.26f).dp, (deung.intrinsicSize.height / 3.26f).dp))
        }
        Text(
            "No cards due in this deck.\nDon't get comfortable.", Modifier.padding(top = Tokens.Space1),
            style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(Tokens.Space6))
        BackToDecks(onBack)
        Spacer(Modifier.height(Tokens.Space2))
    }
}

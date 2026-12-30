package com.dero.juststudykorean.ui.teacher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.dero.juststudykorean.R
import com.dero.juststudykorean.ui.components.ButtonLook
import com.dero.juststudykorean.ui.components.StickerButton
import com.dero.juststudykorean.ui.components.StickerSize
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.Tokens

private const val BEOM_WIDE = 407 / 3.5f
private const val BEOM_TALL = 623 / 3.5f

/** Under this he isn't painted. */
private const val BEOM_LEAST = 48f

/**
 * D0232-1: Teacher with no conversation: two ways to start and Beom in his hanbok leaning on their card, 34 dp from its left and
 * with his hands 7 dp over its edge. He is painted over it with no size of his own: smaller if the space over the card is short.
 * [top]: what the title covers.
 */
@Composable
internal fun EmptyTeacher(top: PaddingValues, mistakes: Boolean, onCoach: () -> Unit, onMistakes: () -> Unit) {
    val c = JustStudyTheme.colors
    val beom = painterResource(R.drawable.beom_hanbok)
    var above by remember { mutableFloatStateOf(0f) }
    BoxWithConstraints(Modifier.fillMaxSize().padding(top).testTag("emptyTeacher")) {
        Box(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(Tokens.Space4), contentAlignment = Alignment.BottomCenter) {
            Column(
                Modifier.fillMaxWidth()
                    .onGloballyPositioned { above = it.positionInParent().y }
                    .drawWithContent {
                        drawContent()
                        val tall = minOf(BEOM_TALL, above / density + 7f)
                        if (tall >= BEOM_LEAST) translate(34.dp.toPx(), (7f - tall).dp.toPx()) { with(beom) { draw(Size((BEOM_WIDE * tall / BEOM_TALL).dp.toPx(), tall.dp.toPx())) } }
                    }
                    .border(Tokens.Border, c.line, MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.large)
                    .padding(start = Tokens.Space4, end = Tokens.Space4, top = 36.dp, bottom = Tokens.Space4),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StickerButton("What should I study?", onCoach, Modifier.fillMaxWidth(), size = StickerSize.Large, ko = "뭘 공부할까요?", caps = false, look = ButtonLook.JellyRound)
                if (mistakes) StickerButton("Quiz on my mistakes", onMistakes, Modifier.fillMaxWidth(), size = StickerSize.Large, ko = "틀린 것으로 퀴즈", caps = false, look = ButtonLook.JellyRound)
            }
        }
    }
}

package com.dero.juststudykorean.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.dero.juststudykorean.korean.Rating
import com.dero.juststudykorean.ui.theme.Tokens

/** Each rating with its Korean and its colour. */
internal val ratingLooks = listOf(
    Triple(Rating.Again, "다시", StickerColor.Danger), Triple(Rating.Hard, "어려움", StickerColor.Gray),
    Triple(Rating.Good, "알맞음", StickerColor.Fix), Triple(Rating.Easy, "쉬움", StickerColor.Go),
)

/** P-28: Again · Hard · Good · Easy in one row (8 dp apart), each with the interval it would give ([next]). All in one language ([korean]). */
@Composable
fun RatingButtons(next: Map<Rating, String>, onRate: (Rating) -> Unit, korean: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Row(modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(Tokens.Space2)) {
        ratingLooks.forEach { (rating, ko, color) ->
            val interval = next[rating].orEmpty()
            val said = "${rating.name}, next review in $interval"
            StickerButton(
                if (korean) said else rating.name, { onRate(rating) },
                Modifier.weight(1f).fillMaxHeight().then(if (korean) Modifier else Modifier.semantics { contentDescription = said }),
                ko = ko.takeIf { korean }, koreanOnly = korean, color = color, enabled = enabled, detail = interval.replace(" ", ""), look = ButtonLook.Jelly,
            )
        }
    }
}

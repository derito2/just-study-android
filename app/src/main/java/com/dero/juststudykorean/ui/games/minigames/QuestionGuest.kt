package com.dero.juststudykorean.ui.games.minigames

import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.dero.juststudykorean.R
import kotlin.random.Random

/** Where a character of the question card goes (D0232-3). */
internal enum class Spot { Above, BeomInside, DeungInside }

/** A fixed drawing (never Rive) and its size in dp. */
internal enum class Guest(val image: Int, val spot: Spot, val w: Float, val h: Float) {
    BeomAburrido(R.drawable.beom_aburrido, Spot.Above, 407 / 3.5f, 542 / 3.5f),
    BeomNoTeCree(R.drawable.beom_no_te_cree, Spot.Above, 405 / 3.5f, 554 / 3.5f),
    BeomQueAsco(R.drawable.beom_que_asco, Spot.Above, 408 / 3.5f, 540 / 3.5f),
    BeomSospecha(R.drawable.beom_sospecha, Spot.Above, 405 / 3.5f, 553 / 3.5f),
    BeomPerdido(R.drawable.beom_perdido, Spot.Above, 407 / 3.5f, 533 / 3.5f),
    BeomSonrisa(R.drawable.beom_sonrisa, Spot.Above, 407 / 3.5f, 543 / 3.5f),
    BeomCurioso(R.drawable.beom_curioso, Spot.BeomInside, 309 / 4.6f, 389 / 4.6f),
    DeungAdormilado(R.drawable.deung_adormilado_lado, Spot.DeungInside, 351 / DEUNG, 352 / DEUNG),
    DeungHarto(R.drawable.deung_harto_lado, Spot.DeungInside, 351 / DEUNG, 352 / DEUNG),
    DeungMeDaIgual(R.drawable.deung_me_da_igual_lado, Spot.DeungInside, 329 / DEUNG, 370 / DEUNG),
    DeungMolido(R.drawable.deung_molido_lado, Spot.DeungInside, 367 / DEUNG, 323 / DEUNG),
    DeungOjosEnBlanco(R.drawable.deung_ojos_en_blanco_lado, Spot.DeungInside, 351 / DEUNG, 352 / DEUNG),
    DeungQue(R.drawable.deung_que_lado, Spot.DeungInside, 351 / DEUNG, 359 / DEUNG),
    DeungSeAguanta(R.drawable.deung_se_aguanta_lado, Spot.DeungInside, 384 / DEUNG, 334 / DEUNG),
    DeungSinPalabras(R.drawable.deung_sin_palabras_lado, Spot.DeungInside, 329 / DEUNG, 370 / DEUNG),
}

private const val DEUNG = 3.77f

/** Who comes out ([first]) and who does if there is no room for that one ([second], of the other kind of place). */
internal data class GuestPair(val first: Guest, val second: Guest) {
    companion object { val Saver = listSaver<GuestPair, String>({ listOf(it.first.name, it.second.name) }, { GuestPair(Guest.valueOf(it[0]), Guest.valueOf(it[1])) }) }
}

/** One question's draw: Beom or Deung, half and half; then any of his faces, never one of the question before. */
internal class GuestLot(private val random: Random = Random.Default) {
    private val beoms = Guest.entries.filter { it.spot != Spot.DeungInside }
    private val deungs = Guest.entries - beoms.toSet()
    private var before = emptySet<Guest>()

    fun next(): GuestPair {
        val first = ((if (random.nextBoolean()) beoms else deungs) - before).random(random)
        val others = if (first.spot == Spot.Above) deungs + Guest.BeomCurioso else beoms - Guest.BeomCurioso
        return GuestPair(first, (others - before).random(random)).also { before = setOf(it.first, it.second) }
    }
}

/** The app's own; a test puts one with its seed. */
internal var guestLot = GuestLot()

/** Who comes with question [index] of the round: drawn once, the same after turning the phone and after answering. */
@Composable
internal fun rememberGuests(index: Int): GuestPair = rememberSaveable(index, saver = GuestPair.Saver) { guestLot.next() }

/**
 * Who is painted and where, in px of the card ([width] wide, [above] free over it, the first option at [optionsTop]); null: nobody
 * fits. [texts]: the card's words, which nobody covers. On top he is as tall as the room, 110 dp or more; inside he shrinks down to
 * 48 dp until he touches no word.
 */
internal fun placeGuest(pair: GuestPair, width: Float, above: Float, texts: Collection<Rect>, optionsTop: Float, density: Float): Pair<Guest, Rect>? {
    fun Guest.at(): Rect? {
        val heights = if (spot == Spot.Above) minOf(h, above / density) downTo 110f else h downTo 48f
        return heights.firstNotNullOfOrNull { tall ->
            val size = Size(w * tall / h * density, tall * density)
            val spotAt = when (spot) {
                Spot.Above -> Offset(50 * density, HAND * density - size.height)
                Spot.BeomInside -> Offset(20 * density, optionsTop - 6 * density - size.height)
                Spot.DeungInside -> Offset(width - 75 * density - size.width / 2, optionsTop - size.height)
            }
            Rect(spotAt, size).takeIf { r -> spot == Spot.Above || (r.top >= 0f && texts.none(r::overlaps)) }
        }
    }
    return listOf(pair.first, pair.second).firstNotNullOfOrNull { g -> g.at()?.let { g to it } }
}

/** How far his hand comes down over the card's edge. */
private const val HAND = 7f

/** From this height to [least], dp by dp. */
private infix fun Float.downTo(least: Float): Sequence<Float> = generateSequence(this) { h -> if (h <= least) null else maxOf(h - 1f, least) }.filter { it >= least }

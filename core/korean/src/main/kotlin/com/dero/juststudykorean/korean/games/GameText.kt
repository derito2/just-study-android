package com.dero.juststudykorean.korean.games

import com.dero.juststudykorean.korean.hangul.blocks
import java.text.Normalizer

// FASE_8_PLAN 4.3: Korean is always compared normalized (NFC, without spaces).

internal fun flat(text: String): String = flatKorean(text)

/** NFC, without spaces: how Games compares Korean. */
fun flatKorean(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFC).replace(" ", "").trim()

internal val HANGUL_ONLY = Regex("^[가-힣]+$")
private val NOT_A_SENTENCE = Regex("->|→|=|[A-Za-z]|[0-9]")
private val END_SIGN = Regex("[.?!]+$")

/** The syllable blocks of a Korean text, without spaces or signs. */
internal fun syllables(text: String): List<String> = blocks(text).filter { it.single() in '가'..'힣' }

/** A Korean sentence Games can use: no arrows, "=", Latin letters or digits in it. */
internal fun usableSentence(korean: String): Boolean = korean.isNotBlank() && !NOT_A_SENTENCE.containsMatchIn(korean) && syllables(korean).isNotEmpty()

/** The words of a sentence, the final sign apart: "학교에 가요." → ([학교에, 가요], "."). */
internal fun sentenceTiles(korean: String): Pair<List<String>, String> {
    val text = Normalizer.normalize(korean.trim(), Normalizer.Form.NFC)
    val sign = END_SIGN.find(text)?.value.orEmpty()
    return text.removeSuffix(sign).trim().split(Regex("\\s+")).filter { it.isNotEmpty() } to sign
}

/**
 * GA-14, Hangul Typing's tip: the first 30 % of [item]'s blocks, rounded up, at least one and never all of them (as
 * written, spaces included); a single block gives only its initial consonant.
 */
fun typingStart(item: GameItem): String {
    val blocks = item.blocks.size
    if (blocks <= 1) return item.korean.firstOrNull { it in '가'..'힣' }?.let { com.dero.juststudykorean.korean.hangul.decompose(it)?.lead?.toString() } ?: ""
    val n = ((blocks * 3 + 9) / 10).coerceIn(1, blocks - 1) // 30 %, rounded up, in whole numbers (10 × 0.3 is not 3 in floating point)
    var seen = 0
    val end = item.korean.indexOfFirst { if (it in '가'..'힣') seen++; seen == n }
    return item.korean.substring(0, end + 1)
}

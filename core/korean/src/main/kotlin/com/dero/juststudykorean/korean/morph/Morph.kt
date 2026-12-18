package com.dero.juststudykorean.korean.morph

import com.dero.juststudykorean.korean.grammar.WordKind

// D021-15 (0.21.0 PR C): what a morphological analyzer (Kiwi, in :app) adds to the rules. The rules always go first;
// the analyzer answers only where they find nothing, and while it loads or if it failed it answers nothing.

/** One reading of a word: its dictionary form (춥다, 학교), its type if it is a verb or adjective, and whether its stem is irregular. */
data class Reading(val lemma: String, val kind: WordKind? = null, val irregular: Boolean = false)

interface Morph {
    /** Starts loading the analyzer in the background (a screen that will need it). */
    fun warmUp() {}

    /** Up to 3 readings of the word at [start, end) of [text], best first; empty if the analyzer is not ready. */
    fun readings(text: String, start: Int = 0, end: Int = text.length): List<Reading>
}

/** Today's behaviour: the rules alone. */
object RulesMorph : Morph {
    override fun readings(text: String, start: Int, end: Int) = emptyList<Reading>()
}

/** A dictionary form chosen for a word; [related]: plain verbs an honorific stands for (계시다 -> 있다). */
data class DictionaryForm(val lemma: String, val related: List<String> = emptyList(), val kind: WordKind? = null, val irregular: Boolean = false)

/**
 * The dictionary form of the word at [start, end): the first reading (or honorific of the table, or what it stands
 * for) that [known] has (your notes); else the analyzer's first verb reading; else the table's honorific; else the
 * analyzer's first reading. Null when neither knows the word.
 */
fun Morph.dictionaryForm(text: String, start: Int = 0, end: Int = text.length, known: (String) -> Boolean): DictionaryForm? {
    val readings = readings(text, start, end)
    val word = text.substring(start, end).trim(' ', '.', ',', '!', '?')
    val h = honorific(word)
    readings.firstOrNull { known(it.lemma) }?.let { return DictionaryForm(it.lemma, kind = it.kind, irregular = it.irregular) }
    if (h != null && (known(h.lemma) || h.related.any(known))) return h
    readings.firstOrNull { it.lemma.endsWith("다") }?.let { return DictionaryForm(it.lemma, kind = it.kind, irregular = it.irregular) }
    if (h != null) return h
    return readings.firstOrNull()?.let { DictionaryForm(it.lemma, kind = it.kind, irregular = it.irregular) }
}

// Honorific verbs Kiwi does not always read (계세요 is a noun to it): stem -> the plain verbs they stand for.
private val HONORIFICS = linkedMapOf(
    "계시" to listOf("있다"), "드시" to listOf("먹다", "마시다"), "주무시" to listOf("자다"),
    "잡수시" to listOf("먹다"), "말씀하시" to listOf("말하다"),
)

/** The usual forms of an X시다 honorific: 계시다 -> 계세요, 계십니다, 계셨어요, 계신, 계셔서… */
private fun formsOf(stem: String): List<String> {
    val base = stem.dropLast(1) // 계시 -> 계
    return listOf("세요", "십니다", "셨어요", "셨습니다", "셨다", "셨어", "신", "실", "셔서", "셔요", "셔", "십시오", "세").map { base + it } +
        listOf("다", "고", "는", "면", "죠", "지요", "네요", "니까", "지만", "는데", "던").map { stem + it }
}

private val HONORIFIC_FORMS: Map<String, DictionaryForm> =
    HONORIFICS.flatMap { (stem, related) -> formsOf(stem).map { it to DictionaryForm(stem + "다", related, WordKind.Verb) } }.toMap()

/** 계세요 -> 계시다 (related: 있다); null if [word] is not a usual form of the table's honorifics. */
fun honorific(word: String): DictionaryForm? = HONORIFIC_FORMS[word.trim(' ', '.', ',', '!', '?')]

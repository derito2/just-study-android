package com.dero.juststudykorean.korean.music

// Music Study's editor (design/music.md §3.2): split, merge and delete lines by hand. No romanization detection (D12-9).

/** One line of a song. [stanzaBreak]: an empty gap comes before it (never on the first line). */
data class LyricLine(val text: String, val stanzaBreak: Boolean = false)

/** Splits line [i] at character [at]; an empty part means nothing to split. The second part never starts a stanza. */
fun splitLine(lines: List<LyricLine>, i: Int, at: Int): List<LyricLine> {
    val line = lines[i]
    val first = line.text.take(at).trim()
    val second = line.text.drop(at).trim()
    if (first.isEmpty() || second.isEmpty()) return lines
    return lines.take(i) + line.copy(text = first) + LyricLine(second) + lines.drop(i + 1)
}

/** Joins line [i] and the next with a space; the break before [i] stays, the next one's goes. */
fun mergeWithNext(lines: List<LyricLine>, i: Int): List<LyricLine> {
    if (i + 1 >= lines.size) return lines
    return lines.take(i) + lines[i].copy(text = lines[i].text + " " + lines[i + 1].text) + lines.drop(i + 2)
}

/** Deletes line [i]; its stanza break moves to the line after it, and the first line never keeps one. */
fun deleteLine(lines: List<LyricLine>, i: Int): List<LyricLine> {
    val rest = lines.toMutableList().apply { removeAt(i) }
    if (lines[i].stanzaBreak && i < rest.size) rest[i] = rest[i].copy(stanzaBreak = true)
    if (rest.isNotEmpty()) rest[0] = rest[0].copy(stanzaBreak = false)
    return rest
}

/** Adds or removes the stanza break before line [i] (not before the first). */
fun toggleBreak(lines: List<LyricLine>, i: Int): List<LyricLine> =
    if (i == 0) lines else lines.mapIndexed { j, l -> if (j == i) l.copy(stanzaBreak = !l.stanzaBreak) else l }

private val ENGLISH = Regex("[A-Za-z][A-Za-z0-9'’ .,!?-]*")

/** The English parts of a line (shown in italics): from a Latin letter up to the next Korean, without trailing spaces. */
fun englishRanges(text: String): List<IntRange> = ENGLISH.findAll(text).map { m ->
    IntRange(m.range.first, m.range.first + m.value.trimEnd().length - 1)
}.toList()

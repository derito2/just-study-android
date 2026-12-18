package com.dero.juststudykorean.korean.reader

import com.dero.juststudykorean.korean.grammar.WordKind
import com.dero.juststudykorean.korean.grammar.conjugate
import com.dero.juststudykorean.korean.grammar.endingOf
import com.dero.juststudykorean.korean.hangul.decompose
import com.dero.juststudykorean.korean.hasForm
import com.dero.juststudykorean.korean.lemmas
import com.dero.juststudykorean.korean.morph.DictionaryForm
import com.dero.juststudykorean.korean.morph.Morph
import com.dero.juststudykorean.korean.morph.RulesMorph
import com.dero.juststudykorean.korean.morph.dictionaryForm
import com.dero.juststudykorean.korean.teacher.MAX_EXAMPLES
import com.dero.juststudykorean.korean.teacher.patternForms

// F8 (FASE_11_PLAN PR 8, PLAN_FUNCIONES_ESTUDIO F8): what a tapped word of the Reader is, by your notes only. Pure.

/** A tappable word of a line: [start] until [end] (exclusive). */
data class Token(val text: String, val start: Int, val end: Int)

private val HANGUL_WORDS = Regex("[가-힣]+")

/** The Hangul words of [line] (as Teacher splits them). */
fun tokens(line: String): List<Token> = HANGUL_WORDS.findAll(line).map { Token(it.value, it.range.first, it.range.last + 1) }.toList()

/** As the notes reader (Reference.kt): a line this long filled the page width; if it didn't end, the next one continues it. */
private const val WRAPPED_LINE = 70
private val ENDED = Regex("[.!?:)\\]\"”]$")

/**
 * The Reader shows the lines the PDF cut as one (beta round B-16): (text, heading) pairs, display only. A heading
 * never joins, nor a list item ("2. …"); "native-" + "like" is "native-like".
 */
fun joinWrapped(lines: List<Pair<String, Boolean>>): List<Pair<String, Boolean>> {
    val out = mutableListOf<Pair<String, Boolean>>()
    var previous: Pair<String, Boolean>? = null // the line as the PDF gave it: a joined one is long, but that says nothing
    for (line in lines) {
        val p = previous
        if (p != null && !p.second && !line.second && !LIST_MARK.containsMatchIn(line.first) && p.first.codePointCount(0, p.first.length) >= WRAPPED_LINE && !ENDED.containsMatchIn(p.first)) {
            val last = out.last().first
            out[out.lastIndex] = (if (last.endsWith("-")) last + line.first else "$last ${line.first}") to false
        } else out += line
        previous = line
    }
    return out
}

private val LIST_MARK = Regex("^\\s*(\\d{1,3}[.)]|[-•*])\\s+")

/** What Hear sentence says: the line without its list mark and, in "Korean = English", only the Korean. */
fun spokenPart(line: String): String {
    val bare = line.replace(LIST_MARK, "")
    val before = bare.substringBefore("=").trim()
    return if ('=' in bare && HANGUL_WORDS.containsMatchIn(before)) before else bare.trim()
}

sealed interface Gloss {
    data class Entry(val korean: String, val english: String, val source: String, val examples: List<Pair<String, String>>) : Gloss
    /** 학교에서 → 학교 + 에서; 먹었어요 → 먹다. [entry]: the base form's entry, if your notes have one. */
    data class Inflected(val surface: String, val lemma: String, val entry: Entry?, val particle: String?) : Gloss
    data class Grammar(val pattern: String, val meaning: String) : Gloss
    /** Not in your notes: the sentences of your notes where it appears (as Teacher, R1-01). */
    data class NotFound(val surface: String, val sentences: List<String>) : Gloss
}

/** What Lookup reads: your words by their Korean, your verbs, your grammar points (pattern, meaning) and sentences. */
class ReaderNotes(
    val words: Map<String, Gloss.Entry>,
    verbs: Set<String>,
    val grammar: List<Pair<String, String>>,
    val sentences: List<String>,
    /** Each grammar point's pattern → the Hangul words of its own examples in your notes. */
    val examples: Map<String, Set<String>> = emptyMap(),
) {
    val verbs: Set<String> = verbs + words.keys.filter { it.length >= 2 && it.endsWith("다") && ' ' !in it }
    /**
     * Each point's written forms: whole, without spaces ("-ㄹ 지" → ㄹ지) and per spaced piece, as a tap is one word
     * (올까 of "-(으)ㄹ까 봐", 동안 of "-는 동안").
     */
    internal val forms: List<Pair<Pair<String, String>, Set<String>>> by lazy {
        grammar.map { g -> g to (listOf(g.first, g.first.replace(" ", "")) + g.first.split(' ')).flatMap(::patternForms).filter { it.length >= 2 }.toSet() }
    }
}

internal val PARTICLES = listOf("에서", "에게", "한테", "까지", "부터", "처럼", "으로", "이랑", "은", "는", "이", "가", "을", "를", "에", "의", "도", "만", "와", "과", "로", "랑")

/**
 * The point's letters ending a word are not enough (PoC 7: 간달까 is not -(으)ㄹ까 봐, 해 is not -기로 하다): a verb of your
 * notes + the point's ending must rebuild the word (whole, or one spaced piece of it: 자는 of 자는 동안), or the word is
 * one of that point's own examples. Better no point than a false one.
 */
private fun fitsStem(surface: String, pattern: String, notes: ReaderNotes): Boolean {
    if (surface in notes.examples[pattern].orEmpty()) return true
    val ending = endingOf(pattern) ?: return false
    return notes.verbs.any { v -> WordKind.entries.any { k -> conjugate(v, ending, k).any { f -> f == surface || surface in f.split(' ') } } }
}

/**
 * In order: the word; without its particle; a conjugated verb of your notes; then (D021-15) the analyzer's dictionary
 * form if your notes have it; a grammar point that ends it; the analyzer's dictionary form even if not yours; else not
 * found. The rules go first: where they answer, [morph] changes nothing.
 */
fun lookup(surface: String, notes: ReaderNotes, morph: Morph = RulesMorph): Gloss {
    notes.words[surface]?.let { return it }
    for (p in PARTICLES) {
        if (surface.length <= p.length || !surface.endsWith(p)) continue
        val stem = surface.dropLast(p.length)
        notes.words[stem]?.let { return Gloss.Inflected(surface, stem, it, p) }
    }
    val verbs = lemmas(surface, notes.verbs)
    (verbs.firstOrNull { it in notes.words } ?: verbs.firstOrNull())?.let { return Gloss.Inflected(surface, it, notes.words[it], null) }
    val form = morph.dictionaryForm(surface) { it in notes.words || it in notes.verbs }?.takeIf { it.lemma != surface }
    if (form != null && (form.lemma in notes.words || form.lemma in notes.verbs || form.related.any { it in notes.words })) return inflected(surface, form, notes)
    // The form must close the word: 할게요 ends in -(으)ㄹ게요 (hasForm reads the ㄹ inside 할); 보세요 is 보다 of -아/어 보다 conjugated.
    for ((point, forms) in notes.forms) {
        val ends = forms.any { f ->
            surface.endsWith(f) || (hasForm(surface, f) && surface.endsWith(f.drop(1))) ||
                (f.endsWith("다") && lemmas(surface, setOf(f)).isNotEmpty())
        }
        // A word that is one of the point's whole forms (거예요 after 읽는) needs no stem.
        if (ends && (surface in patternForms(point.first) || fitsStem(surface, point.first, notes))) return Gloss.Grammar(point.first, point.second)
    }
    if (form != null) return inflected(surface, form, notes)
    return Gloss.NotFound(surface, notes.sentences.filter { surface in it }.take(MAX_EXAMPLES))
}

/** 계세요 -> 계시다 with 있다's entry if that is the one you have; 아버지께서 -> 아버지 + 께서. */
private fun inflected(surface: String, form: DictionaryForm, notes: ReaderNotes): Gloss.Inflected {
    val entry = notes.words[form.lemma] ?: form.related.firstNotNullOfOrNull { notes.words[it] }
    val particle = if (!form.lemma.endsWith("다") && surface.length > form.lemma.length && surface.startsWith(form.lemma)) surface.drop(form.lemma.length) else null
    return Gloss.Inflected(surface, form.lemma, entry, particle)
}

/** A point's items: "-거야, -거예요", "-는 것 vs -기" (as Teacher's patternForms splits them). */
private val POINT_ITEMS = Regex(",|\\s+vs\\.?\\s+")

/**
 * The points of your notes in a sentence, for Explain this sentence (beta round B-14): each word's own point (Lookup) and
 * a point of two words (-는 것: 읽는 것을) when a word with a stem ends in its first piece and the next word is its second,
 * alone or with a particle. Order of the sentence, each point once.
 */
fun pointsIn(sentence: String, notes: ReaderNotes): List<Pair<String, String>> {
    val words = tokens(sentence).map { it.text }
    val found = linkedSetOf<Pair<String, String>>()
    for ((i, w) in words.withIndex()) {
        (lookup(w, notes) as? Gloss.Grammar)?.let { found += it.pattern to it.meaning }
        val next = words.getOrNull(i + 1) ?: continue
        for (point in notes.grammar) for (item in point.first.split(POINT_ITEMS)) {
            val pieces = item.trim().split(Regex("\\s+"))
            if (pieces.size != 2) continue
            for (first in patternForms(pieces[0])) for (second in patternForms(pieces[1])) {
            if (first.isEmpty() || second.isEmpty()) continue
            val ends = (w.endsWith(first) && w.length > first.length) || (first.length == 1 && decompose(w.last())?.tail == first) // ㄴ 것: the ㄴ of 간
            if (ends && (next == second || (next.startsWith(second) && next.drop(second.length) in PARTICLES))) found += point
            }
        }
    }
    return found.toList()
}

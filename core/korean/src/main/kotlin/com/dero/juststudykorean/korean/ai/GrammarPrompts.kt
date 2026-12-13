package com.dero.juststudykorean.korean.ai

import com.dero.juststudykorean.korean.VocabPair
import com.dero.juststudykorean.korean.hasForm
import com.dero.juststudykorean.korean.lemmas
import com.dero.juststudykorean.korean.teacher.patternForms

// Phase 6, task 6: Grammar (use 7: a simpler explanation and a practice sentence).

const val SIMPLER_VERSION = "grammar.simpler.v3"
const val PRACTICE_VERSION = "grammar.practice.v3"

private val HANGUL_WORD = Regex("[가-힣]+")

/** 7a, GS-2 (grammar.simpler.v3): labelled lines that say what the meaning, already on the card, doesn't. */
fun simplerPrompt(point: String, meaning: String) =
    "The learner already sees this meaning on the card: \"$meaning\". Do not repeat it. Using only the grammar point " +
        "below, write for a beginner in simple English 2 or 3 short lines, each starting with its label:\n" +
        "When: the situation it is used in, what it is for when speaking.\n" +
        "How: how it attaches to the word, in simple words from its Structure.\n" +
        "Watch out: a difference or a common mistake, only if the point mentions one; otherwise leave this line out.\n" +
        "Keep every use it lists. You may quote one of its examples exactly. Quote Korean only from the point below; " +
        "write no other Korean.\n\nGrammar point:\n$point"

private val SIMPLER_LABEL = Regex("^(When|How|Watch out):\\s*(.+)$", RegexOption.IGNORE_CASE)
private val SIMPLER_STOP = "the a an to of and or in on at for with is are be it its you your that this what when how".split(" ").toSet()

/**
 * GS-3: When: and How: (Watch out: only if the point has an Explanation or Notes, [watchOut]); lines up to 160
 * characters and 420 in all; When: not mostly the [meaning]; Korean only from the point; no hedges.
 */
fun validSimpler(output: String, point: String, meaning: String, watchOut: Boolean): String? {
    val text = output.trim()
    if (text.length !in 10..420 || !isEnglish(text, minWords = 5) || !koreanOnlyFrom(text, point)) return null
    if (Regex("\\b(maybe|probably|i think)\\b", RegexOption.IGNORE_CASE).containsMatchIn(text)) return null
    val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
    if (lines.any { it.length > 160 }) return null
    val labelled = lines.mapNotNull { SIMPLER_LABEL.find(it) }.associate { it.groupValues[1].lowercase() to it.groupValues[2] }
    val whenLine = labelled["when"] ?: return null
    if ("how" !in labelled || ("watch out" in labelled && !watchOut)) return null
    fun words(t: String) = t.lowercase().split(Regex("[^a-z]+")).filter { it.length >= 2 && it !in SIMPLER_STOP }
    val content = words(whenLine)
    val inMeaning = words(meaning).toSet()
    if (content.isEmpty() || content.count { it in inMeaning } * 10 > content.size * 6) return null
    return text
}

/** 7b (D0202-10): ONE short sentence with the pattern and only [words] of your notes, and its literal English. */
fun practicePrompt(pattern: String, words: List<String>) =
    "Write ONE short Korean sentence for a beginner that uses the grammar pattern $pattern and only these Korean words " +
        "(you may conjugate them): ${words.joinToString(", ")}. Then translate exactly that sentence into simple, natural English, " +
        "adding no other action. Answer in exactly this format and nothing else:\nKOREAN: <sentence>\nENGLISH: <translation>"

/**
 * The practice sentence if every Korean word is in [notes] (as written, or a conjugation of one of its words) and it
 * uses the pattern; else null (the examples of your notes are shown instead). A translation, if any, is ignored.
 */
fun validPractice(output: String, pattern: String, notes: String): String? {
    val ko = output.lines().firstOrNull { it.trim().startsWith("KOREAN:", true) }?.substringAfter(":")?.trim() ?: return null
    if (ko.isEmpty() || ko.length > 80 || HANGUL_WORD.findAll(ko).none()) return null
    if (!koreanOnlyFrom(ko, "$pattern\n$notes")) return null
    if (patternForms(pattern).filter { it.length >= 1 && HANGUL_WORD.containsMatchIn(it) }.none { hasForm(ko, it) }) return null
    return ko
}

/** One line of "How it's built": [label] (Grammar, Word, Verb, Particle, Watch out), then [bold] and [rest]. */
data class Built(val label: String, val bold: String, val rest: String)

/** D0202-10: the sentence (Nano), its English (Nano, null if it failed its check) and how it's built (the rules). */
data class PracticeSentence(val korean: String, val english: String?, val built: List<Built>)

/** Watch out: the first line of the point's Notes, else of its Explanation; none if it has neither. Never written by Nano. */
fun watchOut(notes: List<String>, explanation: List<String>): String? =
    (notes.firstOrNull { it.isNotBlank() } ?: explanation.firstOrNull { it.isNotBlank() })?.trim()

/** The v3 practice sentence from Nano's [output], or null (the examples of your notes are shown instead). */
fun practiceSentence(output: String, pattern: String, meaning: String, allowed: String, pairs: List<VocabPair>, watchOut: String?): PracticeSentence? {
    val ko = validPractice(output, pattern, allowed) ?: return null
    val pieces = pieces(ko, pairs)
    val en = output.lines().firstOrNull { it.trim().startsWith("ENGLISH:", true) }?.substringAfter(":")?.trim()
        ?.takeIf { validEnglish(it, pieces.mapNotNull { p -> p.pair }.distinct(), pairs) }
    val built = buildList {
        grammarLine(ko, pattern, meaning)?.let(::add)
        for (p in pieces) {
            val pair = p.pair ?: continue
            add(Built(if (pair.korean.endsWith("다")) "Verb" else "Word", p.word, " ← ${pair.korean} · ${pair.english}"))
            p.particle?.let { add(Built("Particle", it, " → ${particleMeaning(it, pairs)}")) }
        }
        watchOut?.let { add(Built("Watch out", "", it)) }
    }
    return PracticeSentence(ko, en, built)
}

private class Piece(val word: String, val pair: VocabPair?, val particle: String?)

// shortcut: a fixed list for particles your notes don't explain; extend it if a common one shows up without a meaning.
private val PARTICLES = linkedMapOf(
    "에서" to "place of action/from", "에게" to "to", "한테" to "to", "까지" to "until", "부터" to "from", "하고" to "and/with",
    "으로" to "by/toward", "은" to "topic", "는" to "topic", "이" to "subject", "가" to "subject", "을" to "object", "를" to "object",
    "에" to "time/place", "도" to "also", "와" to "and/with", "과" to "and/with", "의" to "of", "로" to "by/toward",
)

/** Each word of the sentence with the word of your notes it comes from (verbs first, so 가다 is never 가 + a particle). */
private fun pieces(ko: String, pairs: List<VocabPair>): List<Piece> {
    val verbs = pairs.map { it.korean }.filter { it.endsWith("다") && it.length >= 2 }.toSet()
    return ko.split(" ").map { it.trim('.', ',', '!', '?', '"', ' ') }.filter { it.isNotEmpty() }.map { w ->
        // A stem of 2+ syllables with an ending the conjugation rules don't list (마시러) is still that verb.
        val verb = verbs.firstOrNull { it == w } ?: lemmas(w, verbs).firstOrNull()
            ?: verbs.filter { it.length >= 3 && w.startsWith(it.dropLast(1)) }.maxByOrNull { it.length }
        if (verb != null) return@map Piece(w, pairs.first { it.korean == verb }, null)
        val noun = pairs.filter { !it.korean.endsWith("다") && w.startsWith(it.korean) }.maxByOrNull { it.korean.length }
        val rest = noun?.let { w.removePrefix(it.korean) }
        when {
            noun == null -> Piece(w, null, null)
            rest!!.isEmpty() -> Piece(w, noun, null)
            rest in PARTICLES -> Piece(w, noun, rest)
            else -> Piece(w, null, null) // the rest is not a particle: don't split the word
        }
    }
}

private fun grammarLine(ko: String, pattern: String, meaning: String): Built? {
    val form = patternForms(pattern).filter { HANGUL_WORD.containsMatchIn(it) && hasForm(ko, it) }.maxByOrNull { it.length } ?: return null
    val word = ko.split(" ").map { it.trim('.', ',', '!', '?') }.firstOrNull { hasForm(it, form) } ?: form
    return Built("Grammar", word, " ($pattern) → $meaning")
}

/** The particle's job from your notes' table ("은/는 = topic marker"), else the fixed list. */
private fun particleMeaning(particle: String, pairs: List<VocabPair>): String {
    for (p in pairs) {
        val forms = p.korean.split("/").flatMap { f ->
            val bare = f.replace(Regex("[-~\\s]"), "")
            listOf(bare.replace(Regex("\\([^)]*\\)"), ""), bare.replace("(", "").replace(")", ""))
        }
        if (particle in forms && !HANGUL_WORD.containsMatchIn(p.english)) return p.english
    }
    return PARTICLES.getValue(particle)
}

private val STOP = "to a an the be is are am of and or for in on at with by something someone sb sth do it one".split(" ").toSet()
private val HEDGES = Regex("\\b(maybe|probably|i think)\\b", RegexOption.IGNORE_CASE)
private val IRREGULAR = mapOf(
    "go" to "went gone", "eat" to "ate eaten", "do" to "did done", "see" to "saw seen", "come" to "came", "have" to "had",
    "make" to "made", "buy" to "bought", "drink" to "drank drunk", "sleep" to "slept", "meet" to "met", "write" to "wrote written",
    "take" to "took taken", "give" to "gave given", "sit" to "sat", "run" to "ran", "say" to "said", "know" to "knew known",
    "teach" to "taught", "think" to "thought", "find" to "found", "feel" to "felt", "leave" to "left", "get" to "got", "sell" to "sold",
)

private fun contentWords(meaning: String) = meaning.lowercase().split(Regex("[^a-z]+")).filter { it.length >= 2 && it !in STOP }

private fun says(tokens: List<String>, w: String) = tokens.any { t ->
    t == w || t.startsWith(w) || (w.length >= 4 && t.startsWith(w.dropLast(1))) || t in IRREGULAR[w].orEmpty().split(" ")
}

/**
 * The English is shown only if it is English (no hangul), 3 to 20 words and at most 140 characters, without hedges; says
 * something of the meaning of every word of your notes the sentence uses; and (R1-18) brings in no other verb of your notes.
 */
fun validEnglish(en: String, used: List<VocabPair>, pairs: List<VocabPair>): Boolean {
    if (en.isEmpty() || en.length > 140 || HANGUL_WORD.containsMatchIn(en) || HEDGES.containsMatchIn(en)) return false
    val tokens = en.lowercase().split(Regex("[^a-z']+")).filter { it.isNotEmpty() }
    if (tokens.size !in 3..20) return false
    if (used.any { u -> contentWords(u.english).none { says(tokens, it) } }) return false
    val usedWords = used.flatMap { contentWords(it.english) }.toSet()
    return pairs.filter { it !in used && it.korean.endsWith("다") }.none { other ->
        contentWords(other.english).filter { it !in usedWords }.let { ws -> ws.isNotEmpty() && ws.all { says(tokens, it) } }
    }
}

package com.dero.juststudykorean.korean.ai

// Phase 11 (FASE_11_PLAN PR 3, B5; PLAN_FUNCIONES_ESTUDIO F8): the Reader's "Explain this sentence".

import com.dero.juststudykorean.korean.reader.ReaderNotes
import com.dero.juststudykorean.korean.reader.pointsIn

const val SENTENCE_EXPLAIN_VERSION = "reader.sentence.v2" // v2: the rules' grammar facts (beta round B-14)
private const val MAX_SENTENCES = 3
private val SENTENCE_END = Regex("[.!?](?=\\s|$)")

/**
 * What the rules find in the sentence (beta round B-14): the grammar points of your notes (Lookup, and -는 것 over two
 * words) and each word's ending (EndingMatch). A point's meaning that is a question (B-12) is left out.
 */
fun sentenceFacts(sentence: String, notes: ReaderNotes): List<String> =
    pointsIn(sentence, notes).map { (pattern, meaning) ->
        "grammar point of the learner's notes: $pattern" + if (meaning.isBlank() || meaning.trim().endsWith("?")) "" else " = ${meaning.trim()}"
    } + ruleRows(sentence, notes).mapNotNull { r -> r.ending?.let { "${r.surface}: ending $it" } }

/** The sentence, its translation from your notes (if any), the glosses of its words ("word = meaning") and [facts]. */
fun sentenceExplainPrompt(sentence: String, translation: String?, glosses: List<String>, facts: List<String> = emptyList()) = buildString {
    append("Explain in English the grammar and word order of this Korean sentence for a learner, in at most 3 short sentences. ")
    append("Quote Korean only from the sentence itself; write no other Korean.\n\nSentence: ").append(sentence)
    if (translation != null) append("\nTranslation: ").append(translation)
    if (glosses.isNotEmpty()) append("\nWords from the learner's notes:\n").append(glosses.joinToString("\n"))
    if (facts.isNotEmpty()) append("\nGrammar the rules found in it (trust these and mention each one):\n").append(facts.joinToString("\n") { "- $it" })
}

/** English, Korean only from [sentence] (and [facts]), at most 3 sentences and 600 characters; else null (the glosses are shown instead). */
fun validSentenceExplain(output: String, sentence: String, facts: List<String> = emptyList()): String? = output.trim().takeIf {
    // The facts' Korean (a pattern like -는 것) comes from the rules and your notes, not from the model.
    it.length in 10..600 && isEnglish(it, minWords = 5) && koreanOnlyFrom(it, (listOf(sentence) + facts).joinToString("\n")) && SENTENCE_END.findAll(it).count() <= MAX_SENTENCES
}

package com.dero.juststudykorean.korean.meaning

import kotlin.math.sqrt

// D021-5 (0.21.0 PR E, PoC): search by meaning with EmbeddingGemma 2, beside today's FTS. Pure: the model is in :app.

/** D021-17 (measured in the PoC, docs/poc/14-embeddings.md): 768 dimensions. */
const val MEANING_DIMS = 768

/** D021-17: Teacher takes a fragment by meaning only this alike or more (fixed threshold, measured on new queries). */
const val TEACHER_MIN_SIMILARITY = 0.64f

/** D021-17: All vocabulary's "Similar meaning": this many words, without a threshold. */
const val SIMILAR_WORDS = 5

/** EmbeddingGemma 2's text for a search query (its model card: SearchQuery). */
fun queryText(query: String) = "task: search result | query: ${query.trim()}"

/** EmbeddingGemma 2's text for a document: `title: {title} | text: {content}`, `none` without a title. */
fun documentText(text: String, title: String? = null) = "title: ${title?.trim()?.ifEmpty { null } ?: "none"} | text: ${text.trim()}"

/** Cosine similarity; 0 when either vector is all zeros. */
fun cosine(a: FloatArray, b: FloatArray): Float {
    require(a.size == b.size) { "${a.size} != ${b.size}" }
    var dot = 0f; var na = 0f; var nb = 0f
    for (i in a.indices) { dot += a[i] * b[i]; na += a[i] * a[i]; nb += b[i] * b[i] }
    return if (na == 0f || nb == 0f) 0f else dot / (sqrt(na) * sqrt(nb))
}

/** The ids of [vectors] at least [threshold] alike to [query], the most alike first, at most [k]. */
fun nearest(query: FloatArray, vectors: Map<String, FloatArray>, threshold: Float, k: Int): List<Pair<String, Float>> =
    vectors.map { (id, v) -> id to cosine(query, v) }.filter { it.second >= threshold }.sortedByDescending { it.second }.take(k)

/**
 * Reciprocal rank fusion: each id scores the sum of 1 / ([k] + rank) over the [rankings] it is in (rank from 1), best first;
 * a tie keeps the order of the first ranking that has it. k = 60 as in the RRF paper.
 */
fun rrf(rankings: List<List<String>>, k: Int = 60): List<String> {
    val score = LinkedHashMap<String, Double>()
    for (ranking in rankings) ranking.distinct().forEachIndexed { i, id -> score[id] = (score[id] ?: 0.0) + 1.0 / (k + i + 1) }
    return score.entries.sortedByDescending { it.value }.map { it.key }
}

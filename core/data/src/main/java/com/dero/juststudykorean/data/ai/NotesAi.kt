package com.dero.juststudykorean.data.ai

import com.dero.juststudykorean.ai.AiRequest
import com.dero.juststudykorean.ai.AiUse
import com.dero.juststudykorean.ai.NanoGate
import com.dero.juststudykorean.korean.ai.hasHangul
import com.dero.juststudykorean.korean.notes.NoteKind
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject
import javax.inject.Singleton

// FASE_14_PLAN PR 4 (D14-2…D14-4): Nano only proposes, in English, what the rules can't give. It never writes Korean.

const val NOTES_VERSION = "notes-v1"
/** PoC 8, second round: Grammar asks for one main meaning (v1 gave alternatives such as "…, or because"). */
const val NOTES_GRAMMAR_VERSION = "notes-v2"
const val MAX_MEANING = 80
const val MAX_CONTEXT = 200
const val MAX_EXPLANATION = 500

private val DOUBT = Regex("\\b(i think|maybe|probably|perhaps|i'm not sure|not sure)\\b", RegexOption.IGNORE_CASE)
private val OTHER_SCRIPTS = Regex("[\\u3040-\\u30ff\\u3400-\\u4dbf\\u4e00-\\u9fff]")
private val OR_WORD = Regex("\\bor\\b", RegexOption.IGNORE_CASE)

/** What Nano proposes; a field that failed its check is null (the others still show). */
data class NotesSuggestion(val kind: NoteKind? = null, val meaning: String? = null, val context: String? = null, val explanation: String? = null)

/** The validator's verdict: what shows, and why each asked field didn't ("meaning:or", "json"…: rule names, never text). */
data class NotesCheck(val suggestion: NotesSuggestion?, val rejected: List<String>)

fun notesVersion(kind: NoteKind?) = if (kind == NoteKind.Grammar) NOTES_GRAMMAR_VERSION else NOTES_VERSION

/** The Korean, the kind (null: the rules didn't decide) and your meaning; asks only for what's missing. */
fun notesPrompt(korean: String, kind: NoteKind?, meaning: String, version: String = notesVersion(kind)): String {
    val what = when (kind) { NoteKind.Word -> "word"; NoteKind.Sentence -> "sentence"; NoteKind.Grammar -> "grammar pattern"; null -> "piece of Korean" }
    val keys = buildList {
        if (kind == null) add("\"kind\": \"word\", \"sentence\" or \"grammar\" (a grammar pattern or ending)")
        if (meaning.isBlank()) add(
            when {
                kind == NoteKind.Sentence -> "\"meaning\": its English translation, at most 80 characters"
                kind == NoteKind.Grammar && version == NOTES_GRAMMAR_VERSION ->
                    "\"meaning\": its one main meaning in English, a short phrase, at most 80 characters: no alternatives with \"or\", no lists"
                else -> "\"meaning\": what it means in English, at most 80 characters"
            },
        )
        add("\"context\": one short English sentence on when or where it is usually used, at most 200 characters")
        if (kind == NoteKind.Grammar) add("\"explanation\": how the pattern is used, in plain English, at most 3 sentences")
    }
    return "A student of Korean wrote down a $what they found: \"$korean\"." +
        (if (meaning.isNotBlank()) " They say it means: \"$meaning\"." else "") +
        " Answer with one JSON object and nothing else, with only these keys:\n" + keys.joinToString("\n") { "- $it" } +
        "\nWrite only English: never write Korean letters. If you are not sure of a value, leave its key out."
}

/** The first rule [v] breaks; null when it passes. [grammarMeaning]: a grammar point's meaning can't offer alternatives. */
private fun broken(v: String, max: Int, grammarMeaning: Boolean = false): String? = when {
    v.isEmpty() -> "empty"
    v.length > max -> "too_long"
    hasHangul(v) -> "hangul"
    OTHER_SCRIPTS.containsMatchIn(v) -> "other_script"
    DOUBT.containsMatchIn(v) -> "doubt"
    grammarMeaning && OR_WORD.containsMatchIn(v) -> "or"
    else -> null
}

/**
 * The validator: valid JSON, no Hangul (or kana/Han), caps, no doubt, [kind] from the enum and, for [grammar], a meaning
 * without " or ". Each field on its own: one that fails isn't shown, the others are.
 */
fun checkNotes(output: String, askKind: Boolean, askMeaning: Boolean, grammar: Boolean): NotesCheck {
    val start = output.indexOf('{')
    val end = output.lastIndexOf('}')
    val o = if (start < 0 || end <= start) null else runCatching { Json.parseToJsonElement(output.substring(start, end + 1)).jsonObject }.getOrNull()
    if (o == null) return NotesCheck(null, listOf("json"))
    val rejected = mutableListOf<String>()
    fun take(key: String, max: Int, grammarMeaning: Boolean = false): String? {
        val v = o[key]?.let { runCatching { it.jsonPrimitive.contentOrNull }.getOrNull() }?.trim() ?: return null.also { rejected += "$key:missing" }
        val rule = broken(v, max, grammarMeaning) ?: return v
        rejected += "$key:$rule"
        return null
    }
    val s = NotesSuggestion(
        kind = if (askKind) take("kind", 10)?.lowercase()?.let { k -> NoteKind.entries.firstOrNull { it.name.lowercase() == k } ?: null.also { rejected += "kind:enum" } } else null,
        meaning = if (askMeaning) take("meaning", MAX_MEANING, grammarMeaning = grammar) else null,
        context = take("context", MAX_CONTEXT),
        explanation = if (grammar) take("explanation", MAX_EXPLANATION) else null,
    )
    return NotesCheck(s.takeIf { it != NotesSuggestion() }, rejected)
}

fun parseNotesSuggestion(output: String, askKind: Boolean, askMeaning: Boolean, grammar: Boolean): NotesSuggestion? =
    checkNotes(output, askKind, askMeaning, grammar).suggestion

/** design/notes.md 4.2: through [NanoGate] only; nothing is kept unless you Keep or Edit it (D14-3). */
@Singleton
class NotesAi @Inject constructor(private val gate: NanoGate) {
    fun ready() = gate.ready()

    /** The gate's last result (ok, rejected, busy…), for the measurement; never any text. */
    val lastResult get() = gate.lastResult

    /** Why the last answer's fields were dropped (rule names only), for the measurement. */
    @Volatile var lastRejected: List<String> = emptyList()
        private set

    suspend fun suggest(korean: String, kind: NoteKind?, meaning: String, version: String = notesVersion(kind)): NotesSuggestion? {
        lastRejected = emptyList()
        val prompt = notesPrompt(korean, kind, meaning, version)
        return gate.ask(AiRequest(AiUse.Notes, version, prompt, prompt, 256, cache = true)) {
            checkNotes(it, kind == null, meaning.isBlank(), kind == NoteKind.Grammar).also { c -> lastRejected = c.rejected }.suggestion
        }
    }
}

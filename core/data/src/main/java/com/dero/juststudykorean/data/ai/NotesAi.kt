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
const val MAX_MEANING = 80
const val MAX_CONTEXT = 200
const val MAX_EXPLANATION = 500

private val DOUBT = Regex("\\b(i think|maybe|probably|perhaps|i'm not sure|not sure)\\b", RegexOption.IGNORE_CASE)
private val OTHER_SCRIPTS = Regex("[\\u3040-\\u30ff\\u3400-\\u4dbf\\u4e00-\\u9fff]")

/** What Nano proposes; a field that failed its check is null (the others still show). */
data class NotesSuggestion(val kind: NoteKind? = null, val meaning: String? = null, val context: String? = null, val explanation: String? = null)

/** notes-v1: the Korean, the kind (null: the rules didn't decide) and your meaning; asks only for what's missing. */
fun notesPrompt(korean: String, kind: NoteKind?, meaning: String): String {
    val what = when (kind) { NoteKind.Word -> "word"; NoteKind.Sentence -> "sentence"; NoteKind.Grammar -> "grammar pattern"; null -> "piece of Korean" }
    val keys = buildList {
        if (kind == null) add("\"kind\": \"word\", \"sentence\" or \"grammar\" (a grammar pattern or ending)")
        if (meaning.isBlank()) add(if (kind == NoteKind.Sentence) "\"meaning\": its English translation, at most 80 characters" else "\"meaning\": what it means in English, at most 80 characters")
        add("\"context\": one short English sentence on when or where it is usually used, at most 200 characters")
        if (kind == NoteKind.Grammar) add("\"explanation\": how the pattern is used, in plain English, at most 3 sentences")
    }
    return "A student of Korean wrote down a $what they found: \"$korean\"." +
        (if (meaning.isNotBlank()) " They say it means: \"$meaning\"." else "") +
        " Answer with one JSON object and nothing else, with only these keys:\n" + keys.joinToString("\n") { "- $it" } +
        "\nWrite only English: never write Korean letters. If you are not sure of a value, leave its key out."
}

private fun field(o: JsonObject, key: String, max: Int): String? =
    o[key]?.let { runCatching { it.jsonPrimitive.contentOrNull }.getOrNull() }?.trim()
        ?.takeIf { it.isNotEmpty() && it.length <= max && !hasHangul(it) && !OTHER_SCRIPTS.containsMatchIn(it) && !DOUBT.containsMatchIn(it) }

/** The validator: valid JSON, no Hangul (or kana/Han), caps, no doubt; [kind] only from the enum. Null: nothing usable. */
fun parseNotesSuggestion(output: String, askKind: Boolean, askMeaning: Boolean, askExplanation: Boolean): NotesSuggestion? {
    val start = output.indexOf('{')
    val end = output.lastIndexOf('}')
    if (start < 0 || end <= start) return null
    val o = runCatching { Json.parseToJsonElement(output.substring(start, end + 1)).jsonObject }.getOrNull() ?: return null
    val s = NotesSuggestion(
        kind = if (askKind) field(o, "kind", 10)?.lowercase()?.let { k -> NoteKind.entries.firstOrNull { it.name.lowercase() == k } } else null,
        meaning = if (askMeaning) field(o, "meaning", MAX_MEANING) else null,
        context = field(o, "context", MAX_CONTEXT),
        explanation = if (askExplanation) field(o, "explanation", MAX_EXPLANATION) else null,
    )
    return s.takeIf { it != NotesSuggestion() }
}

/** design/notes.md 4.2: through [NanoGate] only; nothing is kept unless you Keep or Edit it (D14-3). */
@Singleton
class NotesAi @Inject constructor(private val gate: NanoGate) {
    fun ready() = gate.ready()

    /** The gate's last result (ok, rejected, busy…), for the measurement; never any text. */
    val lastResult get() = gate.lastResult

    suspend fun suggest(korean: String, kind: NoteKind?, meaning: String): NotesSuggestion? {
        val prompt = notesPrompt(korean, kind, meaning)
        return gate.ask(AiRequest(AiUse.Notes, NOTES_VERSION, prompt, prompt, 256, cache = true)) {
            parseNotesSuggestion(it, kind == null, meaning.isBlank(), kind == NoteKind.Grammar)
        }
    }
}

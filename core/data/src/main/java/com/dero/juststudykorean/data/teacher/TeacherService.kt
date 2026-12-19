package com.dero.juststudykorean.data.teacher

import android.util.Log
import com.dero.juststudykorean.ai.AiRequest
import com.dero.juststudykorean.ai.AiUse
import com.dero.juststudykorean.ai.NanoGate
import com.dero.juststudykorean.data.db.JustStudyDatabase
import com.dero.juststudykorean.korean.morph.Morph
import com.dero.juststudykorean.korean.morph.RulesMorph
import com.dero.juststudykorean.korean.ai.AI_MODEL
import com.dero.juststudykorean.korean.ai.TEACHER_AI_NO_SOURCES_VERSION
import com.dero.juststudykorean.korean.ai.TEACHER_AI_SOURCES
import com.dero.juststudykorean.korean.ai.TEACHER_AI_VERSION
import com.dero.juststudykorean.korean.ai.teacherNoSourcesPrompt
import com.dero.juststudykorean.korean.ai.teacherPrompt
import com.dero.juststudykorean.korean.ai.validNoSources
import com.dero.juststudykorean.korean.ai.validTeacher
import com.dero.juststudykorean.korean.teacher.NotesIndex
import com.dero.juststudykorean.korean.teacher.Teacher
import com.dero.juststudykorean.korean.teacher.TeacherAnswer
import com.dero.juststudykorean.korean.teacher.formatSources
import com.dero.juststudykorean.korean.teacher.askedPhrase
import com.dero.juststudykorean.korean.teacher.askedWord
import com.dero.juststudykorean.korean.teacher.hasHangul
import com.dero.juststudykorean.korean.teacher.isGrammarWord
import com.dero.juststudykorean.data.dictionary.Dictionary
import com.dero.juststudykorean.data.dictionary.line
import com.dero.juststudykorean.data.meaning.MeaningIndex
import com.dero.juststudykorean.korean.meaning.TEACHER_MIN_SIMILARITY
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** The web's tutor.schemas: a question has 2 to 500 characters. */
const val QUESTION_MIN = 2
const val QUESTION_MAX = 500

/** The rules' "your notes don't cover this" and "nothing close enough": where the model may answer (use 4). */
private val MODEL_STATUSES = setOf("not_found", "no_context")

/** D021-17: how many fragments by meaning a question may bring (then fused with the word hits). */
private const val MEANING_K = 10

/** D021-16: an answer from 한국어기초사전 (Dictionary · not from your notes). */
const val DICTIONARY_MODEL = "dictionary"
const val DICTIONARY_VERSION = "dictionary.v1"

/**
 * Teacher over your notes (notes_fts), one question at a time, its index rebuilt when a PDF is added or removed. Phase 6
 * (use 4): when the rules have no answer, Gemini Nano explains from at most 4 fragments with valid citations, or, with
 * none, on its own (no Korean, no sources). Without the model, the web's messages.
 */
@Singleton
class TeacherService @Inject constructor(
    db: JustStudyDatabase,
    private val gate: NanoGate? = null,
    private val morph: Morph = RulesMorph,
    private val dictionary: Dictionary? = null,
    meaning: MeaningIndex? = null,
) {
    // D021-17: the question's vector, started when the search by words starts (in parallel with it); used only when the
    // rules did not answer from your notes by words alone (then fused), else dropped. Both under [lock].
    private val vectors = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var near: Deferred<List<Pair<String, Float>>>? = null
    private var fuse = false

    // D021-15: Kiwi adds roots. D021-17: fragments by meaning, only at TEACHER_MIN_SIMILARITY or more (never waits for the model).
    private val search = NotesSearch(
        db, morph,
        meaning?.let { { _ -> if (fuse) near?.let { runBlocking { it.await() } }.orEmpty() else emptyList() } },
        meaning?.let { m -> { q -> if (near == null) near = vectors.async { runCatching { m.near(q, MEANING_K, TEACHER_MIN_SIMILARITY) }.getOrDefault(emptyList()) } } },
    )
    private val teacher = Teacher(search)
    private val lock = Mutex()
    private var seen = -1L

    /**
     * Round 1, point 6: the first Korean question built the notes' index and the verb forms of every sentence inside
     * it (~1.8 s on the OPPO). Teacher's screen calls this when it opens, so the first question finds them ready.
     */
    suspend fun warmUp() = lock.withLock {
        withContext(Dispatchers.Default) {
            val version = search.version()
            if (version != seen) { teacher.invalidate(); seen = version }
            val start = System.nanoTime()
            teacher.warm()
            Log.i("JustStudy", "teacher_warm ms=${(System.nanoTime() - start) / 1_000_000}")
        }
    }

    /** F8: the Reader reads the same cached index of your notes (verbs, grammar points and sentences). */
    suspend fun index(): NotesIndex = lock.withLock {
        withContext(Dispatchers.Default) {
            val version = search.version()
            if (version != seen) { teacher.invalidate(); seen = version }
            teacher.index()
        }
    }

    suspend fun ask(question: String): TeacherAnswer {
        morph.warmUp() // D021-15: a question needs Kiwi; this one goes with the rules if it is not loaded yet
        val asked = question.take(QUESTION_MAX)
        val rules = lock.withLock {
            withContext(Dispatchers.Default) {
                val version = search.version()
                val start = System.nanoTime()
                val cold = version != seen
                if (cold) { teacher.invalidate(); seen = version }
                near = null; fuse = false
                var answer = teacher.ask(asked)
                val pending = near
                // 0: no vector; 1: computed and dropped (the words answered, or nothing alike); 2: fused
                var vector = if (pending == null) 0 else 1
                if (pending != null && answer.status in MODEL_STATUSES && pending.await().isNotEmpty()) { fuse = true; answer = teacher.ask(asked); vector = 2 }
                else pending?.cancel()
                near = null; fuse = false
                answer.also {
                    // times and paths only, never the question or the answer
                    Log.i("JustStudy", "teacher_answer ms=${(System.nanoTime() - start) / 1_000_000} index=$cold status=${it.status} path=${it.promptVersion} vector=$vector")
                }
            }
        }
        if (rules.status !in MODEL_STATUSES) return rules
        // D021-8: your notes, then the dictionary, then GNano.
        dictionaryAnswer(asked)?.let { return it }
        if (gate?.ready() != true) return rules
        val start = System.nanoTime()
        return (modelAnswer(asked, rules, gate) ?: rules).also {
            Log.i("JustStudy", "teacher_model ms=${(System.nanoTime() - start) / 1_000_000} path=${it.promptVersion}") // never the text
        }
    }

    /** A word question ("How do I say school?", "What does 사세요 mean?"): up to 3 entries, each with its level. */
    private suspend fun dictionaryAnswer(question: String): TeacherAnswer? {
        val dictionary = dictionary ?: return null
        val word = askedWord(question)?.takeIf { !isGrammarWord(it) } ?: askedPhrase(question) ?: return null
        val start = System.nanoTime()
        val found = runCatching { if (hasHangul(word)) dictionary.korean(word, morph) else dictionary.english(word) }
            .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }.getOrDefault(emptyList())
        Log.i("JustStudy", "teacher_dictionary ms=${(System.nanoTime() - start) / 1_000_000} found=${found.size}") // never the word
        if (found.isEmpty()) return null
        val text = found.joinToString("\n") { e -> e.line() + (e.level?.let { " ($it)" } ?: "") }
        return TeacherAnswer("answered", text, emptyList(), DICTIONARY_VERSION, DICTIONARY_MODEL)
    }

    private suspend fun modelAnswer(question: String, rules: TeacherAnswer, gate: NanoGate): TeacherAnswer? {
        val sources = rules.sources.take(TEACHER_AI_SOURCES)
        if (sources.isEmpty()) {
            val text = gate.ask(AiRequest(AiUse.Teacher, TEACHER_AI_NO_SOURCES_VERSION, teacherNoSourcesPrompt(question), question, 200, cache = true)) { validNoSources(it, question) }
                ?: return null
            return TeacherAnswer("answered", text, emptyList(), TEACHER_AI_NO_SOURCES_VERSION, AI_MODEL)
        }
        val request = AiRequest(AiUse.Teacher, TEACHER_AI_VERSION, teacherPrompt(question, sources), question + "\n" + formatSources(sources), 256, cache = true)
        val answer = gate.ask(request) { validTeacher(it, sources) } ?: return null
        return TeacherAnswer("answered", answer.text, sources.map { it.copy(cited = it.n in answer.cited) }, TEACHER_AI_VERSION, AI_MODEL)
    }
}

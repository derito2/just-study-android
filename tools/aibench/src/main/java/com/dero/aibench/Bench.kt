package com.dero.aibench

import com.dero.juststudykorean.korean.ai.SYSTEM_PROMPT
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import java.io.File
import kotlinx.coroutines.runBlocking

/** One answer: times in ms from the call ([ttftMs]: first chunk), [chunks] of text streamed, the app's check. */
class Row(val case: Case, val ttftMs: Long, val totalMs: Long, val chunks: Int, val ok: Boolean, val output: String, val error: String?)

/**
 * Runs [cases] on one `.litertlm` model, one fresh conversation per call (the app keeps no history), on the caller's
 * thread (the activity's single bench thread). The app's system instruction; temperature 0 → greedy (topK 1).
 */
class Bench(private val model: File, private val gpu: Boolean, private val cacheDir: File) {
    var loadMs = 0L
        private set

    fun run(cases: List<Case>, onRow: (Row) -> Unit) {
        val start = System.nanoTime()
        val engine = Engine(EngineConfig(modelPath = model.absolutePath, backend = if (gpu) Backend.GPU() else Backend.CPU(), cacheDir = cacheDir.path))
        try {
            engine.initialize()
            loadMs = (System.nanoTime() - start) / 1_000_000
            for (c in cases) onRow(answer(engine, c))
        } finally {
            engine.close()
        }
    }

    private fun answer(engine: Engine, c: Case): Row {
        val sampler = if (c.temperature == 0f) SamplerConfig(topK = 1, topP = 1.0, temperature = 0.0) else null
        val config = ConversationConfig(systemInstruction = Contents.of(SYSTEM_PROMPT), samplerConfig = sampler)
        val text = StringBuilder()
        var chunks = 0
        var first = -1L
        val t0 = System.nanoTime()
        val error = runCatching {
            engine.createConversation(config).use { conv ->
                runBlocking {
                    conv.sendMessageAsync(c.prompt).collect { m ->
                        if (first < 0) first = System.nanoTime()
                        text.append(m.toString())
                        // The app's output limit (maxTokens): a chunk is about one token.
                        if (++chunks == c.maxTokens) conv.cancelProcess()
                    }
                }
            }
        }.exceptionOrNull()
        val total = (System.nanoTime() - t0) / 1_000_000
        val out = text.toString()
        return Row(c, if (first < 0) -1 else (first - t0) / 1_000_000, total, chunks, error == null && c.check(out), out, error?.javaClass?.simpleName)
    }
}

private fun csv(v: Any?): String = "\"" + v.toString().replace("\"", "\"\"") + "\""

const val CSV_HEADER = "model,backend,load_ms,use,id,ttft_ms,total_ms,chunks,ok,error,output"

fun Row.csv(model: String, gpu: Boolean, loadMs: Long): String =
    listOf(model, if (gpu) "gpu" else "cpu", loadMs, case.use, case.id, ttftMs, totalMs, chunks, ok, error ?: "", output).joinToString(",") { csv(it) }

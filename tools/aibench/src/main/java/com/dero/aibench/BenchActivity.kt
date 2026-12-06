package com.dero.aibench

import android.app.Activity
import android.os.Bundle
import android.util.Log
import android.widget.TextView
import java.io.File
import java.util.concurrent.Executors

/**
 * Phase 18: `adb shell am start -n com.dero.aibench/.BenchActivity --es model gemma-4-E2B-it.litertlm [--es use teacher]
 * [--ez gpu true] [--ei repeat 1]`, or `--es model nano` (the reference: the app's Gemini Nano). The model must be in this app's private files (D18-4). Writes
 * files/<model>_<backend>.csv; the log carries only counts and times, never a prompt or an answer.
 */
class BenchActivity : Activity() {
    private val thread = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val status = TextView(this).apply { setPadding(48, 96, 48, 48) }
        setContentView(status)
        val name = intent.getStringExtra("model")?.takeIf { (it == NANO || it.endsWith(".litertlm")) && '/' !in it }
        val use = intent.getStringExtra("use")
        val gpu = intent.getBooleanExtra("gpu", false)
        val repeat = intent.getIntExtra("repeat", 1).coerceIn(1, 10)
        val model = name?.let { File(filesDir, it) }
        if (model == null || (name != NANO && !model.isFile)) {
            status.text = "No model: --es model <file>.litertlm (in this app's files) or --es model nano"
            return
        }
        val cases = cases().filter { use == null || it.use == use }.let { list -> (1..repeat).flatMap { list } }
        val out = File(filesDir, "${model.nameWithoutExtension}_${if (gpu) "gpu" else "cpu"}${use?.let { "_$it" } ?: ""}.csv")
        status.text = "Running ${cases.size} calls on ${model.name}…"
        thread.execute {
            val bench: Runner = if (name == NANO) NanoBench() else Bench(model, gpu, cacheDir)
            var done = 0
            var ok = 0
            val result = runCatching {
                out.printWriter().use { w ->
                    w.println(CSV_HEADER)
                    bench.run(cases) { row ->
                        w.println(row.csv(model.name, gpu, bench.loadMs)); w.flush()
                        done++; if (row.ok) ok++
                        Log.i(TAG, "${row.case.use} ${row.case.id} ok=${row.ok} ttft=${row.ttftMs} total=${row.totalMs} chunks=${row.chunks} err=${row.error ?: "-"}")
                        runOnUiThread { status.text = "${model.name}: $done/${cases.size} (ok $ok), load ${bench.loadMs} ms" }
                    }
                }
            }
            val end = result.exceptionOrNull()?.let { "FAILED ${it.javaClass.simpleName}" } ?: "DONE"
            Log.i(TAG, "$end $done/${cases.size} ok=$ok load=${bench.loadMs}")
            runOnUiThread { status.text = "$end: $done/${cases.size} (ok $ok), load ${bench.loadMs} ms → ${out.name}" }
        }
    }

    override fun onDestroy() {
        thread.shutdown()
        super.onDestroy()
    }

    private companion object {
        const val TAG = "AiBench"
        const val NANO = "nano" // Gemini Nano, the app's model (the reference)
    }
}

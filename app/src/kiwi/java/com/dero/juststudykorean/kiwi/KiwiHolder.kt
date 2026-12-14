package com.dero.juststudykorean.kiwi

import android.content.Context
import android.content.res.AssetManager
import android.os.SystemClock
import android.util.Log
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread
import kr.pe.bab2min.Kiwi
import kr.pe.bab2min.KiwiBuilder

/**
 * Kiwi PoC (0.21.0 PR C, part 1): Kiwi is built once, on a low-priority thread, from the base model in assets. Until it
 * is ready, or if it fails, [kiwi] is null and everything goes on with the rules. The log carries no text, only counts.
 */
object KiwiHolder {
    const val MODEL_DIR = "kiwi_model"

    @Volatile var kiwi: Kiwi? = null
        private set
    @Volatile var failure: Throwable? = null
        private set
    @Volatile var loadMs = -1L
        private set
    private val started = AtomicBoolean()
    private val done = CountDownLatch(1)

    fun warmUp(context: Context) {
        if (!started.compareAndSet(false, true)) return
        val assets = context.applicationContext.assets
        thread(name = "kiwi-load", priority = Thread.MIN_PRIORITY) {
            val t0 = SystemClock.elapsedRealtime()
            try { kiwi = build(assets) } catch (t: Throwable) { failure = t }
            loadMs = SystemClock.elapsedRealtime() - t0
            Log.i("JustStudy", "kiwi_loaded ok=${kiwi != null} ms=$loadMs")
            done.countDown()
        }
    }

    /** For tests: waits until the warm-up ends (ready or failed). */
    fun await(timeoutMs: Long): Boolean = done.await(timeoutMs, TimeUnit.MILLISECONDS)

    fun build(assets: AssetManager, dir: String = MODEL_DIR): Kiwi =
        KiwiBuilder({ name -> assets.open("$dir/$name") }, 1, KiwiBuilder.BuildOption.default_, KiwiBuilder.ModelType.none).use { it.build() }
}

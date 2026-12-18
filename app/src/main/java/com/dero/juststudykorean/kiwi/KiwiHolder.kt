package com.dero.juststudykorean.kiwi

import android.content.Context
import android.content.res.AssetManager
import android.os.SystemClock
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.concurrent.thread
import kr.pe.bab2min.Kiwi
import kr.pe.bab2min.KiwiBuilder

/**
 * D021-15: Kiwi (v0.26.0, base model in assets/kiwi_model). Never at start: it loads on a low-priority thread the first
 * time a screen needs it, and nothing waits for it (until it is ready, or if it failed, the rules answer). [release]
 * closes it and frees its model (the app after 1 minute in the background, or onTrimMemory); it loads again when needed.
 * The log carries counts and times only, never text.
 */
@Singleton
class KiwiHolder @Inject constructor(@ApplicationContext private val context: Context) {
    private val lock = Any()
    private var kiwi: Kiwi? = null
    private var loading = false
    private var failed = false
    private var generation = 0

    /** For tests and the log: how long the last load took, and how many loads have finished. */
    @Volatile var lastLoadMs = -1L
        private set
    @Volatile var loads = 0
        private set

    val ready: Boolean get() = synchronized(lock) { kiwi != null }

    fun warmUp() = synchronized(lock) { startIfIdle() }

    /** [block] with Kiwi if it is ready (an exception in it is null); otherwise null at once, and Kiwi starts loading. */
    fun <T> withKiwi(block: (Kiwi) -> T): T? = synchronized(lock) {
        val k = kiwi
        if (k == null) { startIfIdle(); null } else try { block(k) } catch (e: Exception) { null }
    }

    private fun startIfIdle() { // under lock
        if (kiwi != null || loading || failed) return
        loading = true
        val gen = generation
        thread(name = "kiwi-load", priority = Thread.MIN_PRIORITY) {
            val t0 = SystemClock.elapsedRealtime()
            val built = try { build(context.assets) } catch (t: Throwable) { null }
            val ms = SystemClock.elapsedRealtime() - t0
            val kept = synchronized(lock) {
                loading = false
                when {
                    gen != generation -> false // released while it loaded
                    built == null -> { failed = true; false }
                    else -> { kiwi = built; lastLoadMs = ms; loads++; true }
                }
            }
            if (!kept) built?.let { runCatching { it.close() } }
            Log.i("JustStudy", "kiwi_loaded ok=${built != null} kept=$kept ms=$ms")
        }
    }

    /** Closes Kiwi and frees its model; a load in progress is dropped when it ends. A failure may be retried after this. */
    fun release() {
        val k = synchronized(lock) { generation++; failed = false; kiwi.also { kiwi = null } }
        k?.let { runCatching { it.close() } }
        if (k != null) Log.i("JustStudy", "kiwi_released")
    }

    companion object {
        const val MODEL_DIR = "kiwi_model"
        /** D021-15, measured: the default dictionary only (no typo or multi-word dictionaries; same goldens, lighter). */
        const val BUILD_OPTIONS = KiwiBuilder.BuildOption.integrateAllomorph or KiwiBuilder.BuildOption.loadDefaultDict

        fun build(assets: AssetManager, options: Int = BUILD_OPTIONS, dir: String = MODEL_DIR): Kiwi =
            KiwiBuilder({ name -> assets.open("$dir/$name") }, 1, options, KiwiBuilder.ModelType.none).use { it.build() }
    }
}

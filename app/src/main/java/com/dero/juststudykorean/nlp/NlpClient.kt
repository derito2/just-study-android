package com.dero.juststudykorean.nlp

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import javax.inject.Inject
import javax.inject.Singleton

/**
 * D021-17: the app's side of the :nlp process. Binds on the first use and never waits for it on a screen's path (not
 * connected yet: nothing, as when Kiwi or the model is still loading). Unbinds, which ends the process, after 1 minute
 * unused, when the app goes to the background ([release]) and when indexing is over ([indexed]). If the process dies or
 * a call fails, the call is null and the app goes on with the rules and the text search.
 */
@Singleton
class NlpClient @Inject constructor(@ApplicationContext private val context: Context) {
    private val lock = Any()
    private val main = Handler(Looper.getMainLooper())
    @Volatile private var nlp: INlp? = null
    private var bound = false
    private var wantKiwi = false
    private var wantMeaning = false
    @Volatile private var lastUse = 0L
    @Volatile private var lastQuery = 0L

    /** For tests and the log: how many times the process was bound. */
    @Volatile var binds = 0
        private set

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val n = INlp.Stub.asInterface(service)
            val (k, m) = synchronized(lock) { nlp = n; wantKiwi to wantMeaning }
            runCatching { if (k) n.warmKiwi(); if (m) n.warmMeaning() }
        }

        // the process died: Android starts it again while we stay bound; until then, nothing
        override fun onServiceDisconnected(name: ComponentName?) { nlp = null }

        override fun onBindingDied(name: ComponentName?) { release() }
    }

    private val idle = object : Runnable {
        override fun run() {
            if (SystemClock.elapsedRealtime() - lastUse >= IDLE_MS) release() else main.postDelayed(this, IDLE_MS)
        }
    }

    private fun touch(query: Boolean) {
        val now = SystemClock.elapsedRealtime()
        lastUse = now
        if (query) lastQuery = now
    }

    private fun connect() = synchronized(lock) {
        if (bound) return@synchronized
        bound = context.bindService(Intent(context, NlpService::class.java), connection, Context.BIND_AUTO_CREATE)
        if (bound) { binds++; main.postDelayed(idle, IDLE_MS) }
    }

    /** Kiwi or the model will be needed soon: the process starts and loads it, in the background. */
    fun warmKiwi() { touch(true); synchronized(lock) { wantKiwi = true }; connect(); runCatching { nlp?.warmKiwi() } }

    fun warmMeaning() { touch(true); synchronized(lock) { wantMeaning = true }; connect(); runCatching { nlp?.warmMeaning() } }

    /** [block] on the process if it is connected; else null at once (and it starts). Any failure is null. */
    fun <T> now(block: (INlp) -> T): T? {
        touch(true)
        val n = nlp ?: run { connect(); return null }
        return try { block(n) } catch (e: Exception) { Log.w("JustStudy", "nlp_call failed=${e.javaClass.simpleName}"); null }
    }

    /** [block] on the process if it is connected, without starting it or counting as a use. */
    fun <T> peek(block: (INlp) -> T): T? = nlp?.let { n -> runCatching { block(n) }.getOrNull() }

    /** For indexing: waits up to [ms] for the process, then [block]; null if it is not there or fails. */
    suspend fun <T> waiting(ms: Long, block: (INlp) -> T): T? {
        touch(false)
        connect()
        var left = ms
        while (nlp == null && left > 0) { delay(50); left -= 50 }
        val n = nlp ?: return null
        touch(false)
        return try { block(n) } catch (e: Exception) { Log.w("JustStudy", "nlp_call failed=${e.javaClass.simpleName}"); null }
    }

    /** Indexing is over: the process ends unless a screen used it in the last seconds (then the idle minute does). */
    fun indexed() { if (SystemClock.elapsedRealtime() - lastQuery > QUERY_GRACE_MS) release() }

    /** Unbinds: the service ends and so does the :nlp process, with all its memory. */
    fun release() {
        val was = synchronized(lock) {
            main.removeCallbacks(idle)
            val b = bound
            bound = false; nlp = null; wantKiwi = false; wantMeaning = false
            b
        }
        if (was) { runCatching { context.unbindService(connection) }; Log.i("JustStudy", "nlp_released") }
    }

    private companion object {
        const val IDLE_MS = 60_000L
        const val QUERY_GRACE_MS = 5_000L
    }
}

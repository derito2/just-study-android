package com.dero.juststudykorean.nlp

import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import android.os.Parcel
import android.os.Process
import android.util.Log
import com.dero.juststudykorean.kiwi.KiwiHolder
import com.dero.juststudykorean.kiwi.KiwiMorph
import com.dero.juststudykorean.meaning.MeaningModel
import kotlinx.coroutines.runBlocking

/**
 * D021-17: the :nlp process (manifest: android:process=":nlp", not exported, no permissions). Kiwi and the meaning model
 * live here because neither gives its native memory back when it is closed (LiteRT-LM keeps ~0.5–1 MB per new text;
 * Kiwi its ~200 MB): when the app unbinds (1 minute unused, the app in the background, indexing done) the service ends
 * and its process with it, so Android takes all of it back. Only the app binds to it. The log carries no text.
 */
class NlpService : Service() {
    private val kiwi by lazy { KiwiHolder(applicationContext) }
    private val meaning by lazy { MeaningModel(applicationContext) }

    private val binder = object : INlp.Stub() {
        // Not exported, so only this app can bind; still, any call from another UID is refused (defense in depth).
        override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean =
            if (Binder.getCallingUid() != Process.myUid()) false else super.onTransact(code, data, reply, flags)

        override fun state(): Int =
            (if (kiwi.ready) 1 else 0) or (if (meaning.loaded) 4 else 0) or (if (meaning.failed) 8 else 0)

        override fun warmKiwi() = kiwi.warmUp()

        override fun warmMeaning() = meaning.warmUp()

        override fun readings(text: String, start: Int, end: Int): String =
            KiwiMorph.analyze(kiwi, text, start, end).joinToString(RECORD) { r -> listOf(r.lemma, r.kind?.name.orEmpty(), r.irregular.toString()).joinToString(FIELD) }

        override fun embed(texts: Array<String>, dims: Int): FloatArray? = runBlocking {
            meaning.embedAll(texts.toList(), dims)?.let { vs -> FloatArray(vs.size * dims).also { out -> vs.forEachIndexed { i, v -> v.copyInto(out, i * dims) } } }
        }
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onDestroy() {
        Log.i("JustStudy", "nlp_end kiwi_loads=${kiwi.loads} meaning_loads=${meaning.loads}")
        Process.killProcess(Process.myPid()) // the whole process, so its native memory goes back to Android
    }

    companion object {
        const val FIELD = "\u001f"
        const val RECORD = "\u001e"
    }
}

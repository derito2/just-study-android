package com.dero.juststudykorean.nlp

import android.content.Context
import com.dero.juststudykorean.data.meaning.MeaningEmbedder
import com.dero.juststudykorean.korean.meaning.MEANING_DIMS
import com.dero.juststudykorean.meaning.MEANING_VERSION
import com.dero.juststudykorean.meaning.MeaningModel
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** D021-17: the meaning model in the :nlp process, over Binder, in batches well below Binder's ~500 KB a transaction. */
@Singleton
class RemoteMeaning @Inject constructor(@ApplicationContext private val context: Context, private val nlp: NlpClient) : MeaningEmbedder {
    override val version: String? by lazy { if (MeaningModel.inApk(context)) MEANING_VERSION else null }

    override val loaded: Boolean get() = (nlp.peek { it.state() } ?: 0) and LOADED != 0

    override fun warmUp() = nlp.warmMeaning()

    override suspend fun embed(texts: List<String>): List<FloatArray>? = withContext(Dispatchers.IO) {
        val out = ArrayList<FloatArray>(texts.size)
        for (batch in batches(texts)) {
            val flat = nlp.waiting(CONNECT_MS) { it.embed(batch.toTypedArray(), MEANING_DIMS) } ?: return@withContext null
            if (flat.size != batch.size * MEANING_DIMS) return@withContext null
            for (i in batch.indices) out += flat.copyOfRange(i * MEANING_DIMS, (i + 1) * MEANING_DIMS)
        }
        out
    }

    override fun indexed() = nlp.indexed()

    companion object {
        private const val LOADED = 4
        private const val CONNECT_MS = 10_000L
        /** Bytes a transaction may carry, each way: far below Binder's ~500 KB (the buffer is 1 MB for the whole process). */
        const val MAX_BYTES = 200_000

        /** Consecutive batches whose text (2 bytes a char) and vectors (4 bytes a float) both fit in [MAX_BYTES]. */
        fun batches(texts: List<String>, dims: Int = MEANING_DIMS): List<List<String>> {
            val out = mutableListOf<List<String>>()
            var cur = mutableListOf<String>()
            var chars = 0
            for (t in texts) {
                val full = cur.isNotEmpty() && ((chars + t.length) * 2 > MAX_BYTES || (cur.size + 1) * dims * 4 > MAX_BYTES)
                if (full) { out += cur; cur = mutableListOf(); chars = 0 }
                cur += t; chars += t.length
            }
            if (cur.isNotEmpty()) out += cur
            return out
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class NlpModule {
    @Binds abstract fun embedder(remote: RemoteMeaning): MeaningEmbedder
}

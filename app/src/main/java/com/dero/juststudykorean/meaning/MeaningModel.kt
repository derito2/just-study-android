package com.dero.juststudykorean.meaning

import android.content.Context
import android.os.SystemClock
import android.util.Log
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.EmbeddingEngine
import com.google.ai.edge.litertlm.EmbeddingEngineConfig
import com.google.ai.edge.litertlm.EmbeddingOptions
import com.google.ai.edge.litertlm.InputData
import dagger.hilt.android.qualifiers.ApplicationContext
import com.dero.juststudykorean.data.meaning.MeaningEmbedder
import com.dero.juststudykorean.korean.meaning.MEANING_DIMS
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** The model's file name in the APK's assets/models (tools/models/models.sha256). */
const val MEANING_MODEL = "embeddinggemma-2-text-270m.litertlm"

/** Which model and size write the vectors: a new one indexes your notes again (D021-17). */
const val MEANING_VERSION = "embeddinggemma-2-270m.768"

/**
 * D021-4/D021-5/D021-17: EmbeddingGemma 2 on LiteRT-LM, CPU. Never at start (like Kiwi, D021-15): the first use copies the
 * model from the APK to the app's private no-backup folder (once per install) and loads it, in the background. [release]
 * frees it (1 minute in the background, onTrimMemory) and the next use loads it again. No model in the APK (a clone
 * without models/), or any failure: null, and the text search goes on. The log carries times only, never text.
 */
@Singleton
class MeaningModel internal constructor(private val modelFile: () -> File?, private val cacheDir: File, private val hasModel: () -> Boolean = { true }) : MeaningEmbedder {
    @Inject constructor(@ApplicationContext context: Context) : this({ installedModel(context) }, context.cacheDir, { inApk(context) })

    private val single = Dispatchers.IO.limitedParallelism(1) // LiteRT-LM's engine is used from one thread
    private val scope = CoroutineScope(SupervisorJob() + single)
    @Volatile private var engine: EmbeddingEngine? = null
    @Volatile private var failed = false

    override val version: String? by lazy { if (hasModel()) MEANING_VERSION else null }
    override val loaded: Boolean get() = engine != null

    /** For tests and the log: how many loads have finished. */
    @Volatile var loads = 0
        private set

    override fun warmUp() { if (engine == null && !failed && version != null) scope.launch { open() } }

    override suspend fun embed(texts: List<String>): List<FloatArray>? = embedAll(texts, MEANING_DIMS)

    /** For the PoC's report: how long the copy and the load took (-1: not yet). */
    @Volatile var loadMs = -1L
        private set

    /** The vector of [text] ([dims]: 128, 256, 512 or 768; unit length), or null: no model, or it failed. */
    suspend fun embed(text: String, dims: Int): FloatArray? = embedAll(listOf(text), dims)?.firstOrNull()

    /** The vectors of [texts], in order, or null (as [embed]). */
    suspend fun embedAll(texts: List<String>, dims: Int): List<FloatArray>? = withContext(single) {
        val e = open() ?: return@withContext null
        runCatching {
            val options = EmbeddingOptions(normalize = true, outputSize = dims)
            e.computeEmbeddingBatch(texts.map { listOf(InputData.Text(it)) }, options).map { it.embedding }
        }.onFailure { Log.w("JustStudy", "meaning_embed failed=${it.javaClass.simpleName}") }.getOrNull()
    }

    /** Frees the model; the next use loads it again (a failure may be retried after this). */
    suspend fun release() = withContext(single) {
        val e = engine ?: run { failed = false; return@withContext }
        engine = null
        failed = false
        runCatching { e.close() }
        Log.i("JustStudy", "meaning_released")
    }

    private fun open(): EmbeddingEngine? {
        engine?.let { return it }
        if (failed) return null
        val start = SystemClock.elapsedRealtime()
        return runCatching {
            val file = modelFile() ?: return null
            EmbeddingEngine(EmbeddingEngineConfig(modelPath = file.path, backend = Backend.CPU(), cacheDir = cacheDir.path)).also { it.initialize() }
        }.onSuccess {
            engine = it
            loads++
            loadMs = SystemClock.elapsedRealtime() - start
            Log.i("JustStudy", "meaning_load ms=$loadMs")
        }.onFailure {
            failed = true
            Log.w("JustStudy", "meaning_load failed=${it.javaClass.simpleName}")
        }.getOrNull()
    }

    companion object {
        /** The model is in this APK's assets (it may still fail to load). Cheap: it lists, it does not copy. */
        fun inApk(context: Context): Boolean = runCatching { context.assets.list("models")?.contains(MEANING_MODEL) == true }.getOrDefault(false)

        /** The model as a private file (LiteRT-LM reads a path), copied from the APK the first time; null if the APK has none. */
        fun installedModel(context: Context): File? {
            if (!inApk(context)) return null
            val dir = File(context.noBackupFilesDir, "models").apply { mkdirs() }
            val target = File(dir, "${context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime}-$MEANING_MODEL")
            if (target.exists()) return target
            dir.listFiles()?.forEach { it.delete() } // an older install's copy
            val tmp = File(dir, "$MEANING_MODEL.tmp")
            context.assets.open("models/$MEANING_MODEL").use { input -> tmp.outputStream().use { input.copyTo(it, 1 shl 20) } }
            return if (tmp.renameTo(target)) target else null
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class MeaningModule {
    @Binds abstract fun embedder(model: MeaningModel): MeaningEmbedder
}

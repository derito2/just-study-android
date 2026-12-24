package com.dero.juststudykorean.ui.splash

import android.content.Context
import app.rive.Artboard
import app.rive.Fit
import app.rive.Rive
import app.rive.RiveFile
import app.rive.RiveFileSource
import app.rive.RivePointerInputMode
import app.rive.StateMachine
import app.rive.core.RiveWorker
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dero.juststudykorean.ui.theme.Motion
import com.dero.juststudykorean.ui.theme.Poppins
import com.dero.juststudykorean.ui.theme.reduceMotion
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** The SVG fallback (only flash1–3) when the Rive runtime cannot start: one at random; a broken file is skipped. null if none can be read. */
internal fun loadScene(context: Context): SceneData? {
    val files = context.assets.list("splash").orEmpty().filter { it.endsWith(".svg") }.shuffled()
    for (name in files) readScene(context.assets.open("splash/$name"))?.let { return it }
    return null
}

/** design/splash.md §5: the centre of the title block in each Rive scene, as a fraction of the height. */
private val RiveTitleY = mapOf(
    "flash1" to 0.76f, "flash2" to 0.56f, "flash3" to 0.56f,
    "photo_01" to 0.74f, "photo_02" to 0.74f, "photo_03" to 0.76f, "photo_04" to 0.76f,
    "photo_06" to 0.76f, "photo_07" to 0.72f, "photo_08" to 0.74f, "photo_09" to 0.78f, "photo_10" to 0.76f,
)

/** One Rive scene ready to draw: its file, its artboard (named like the file) and the `Splash` state machine. */
internal class RiveScene(val name: String, val file: RiveFile, val artboard: Artboard, val stateMachine: StateMachine) : AutoCloseable {
    val titleY get() = RiveTitleY[name] ?: 0.5f
    override fun close() { stateMachine.close(); artboard.close(); file.close() }
}

/** The scene names in assets/splash/ (`<name>.riv`), shuffled. */
internal fun riveSceneNames(context: Context): List<String> =
    context.assets.list("splash").orEmpty().filter { it.endsWith(".riv") }.map { it.removeSuffix(".riv") }.shuffled()

/** Tries [names] in order: a scene that does not load (broken file, no artboard or state machine) is skipped for the next. null if none loads. */
internal suspend fun loadRiveScene(context: Context, worker: RiveWorker, names: List<String>): RiveScene? {
    for (name in names) {
        var file: RiveFile? = null
        var artboard: Artboard? = null
        try {
            val bytes = withContext(Dispatchers.IO) { context.assets.open("splash/$name.riv").use { it.readBytes() } }
            file = RiveFile.load(RiveFileSource.Bytes(bytes), worker)
            artboard = Artboard.create(file, name)
            return RiveScene(name, file, artboard, StateMachine.create(artboard, "Splash"))
        } catch (e: CancellationException) {
            artboard?.close(); file?.close()
            throw e
        } catch (_: Exception) {
            artboard?.close(); file?.close()
        }
    }
    return null
}

private val riveLock = Any()
private var riveLoaded = false

/**
 * Starts the Rive runtime (call it off the main thread): its native library once per process, then a worker. null if it cannot
 * start (a library that does not load is an Error, not an Exception): the splash then draws the SVG fallback.
 */
internal fun startRive(context: Context): RiveWorker? = try {
    synchronized(riveLock) {
        if (!riveLoaded) { app.rive.runtime.kotlin.core.Rive.init(context.applicationContext); riveLoaded = true }
    }
    RiveWorker()
} catch (_: Throwable) {
    null
}

/** QA/debug builds only (never release, which is not debuggable): `--es splash_scene photo_06` forces that scene, to measure each one. */
private fun forcedScene(activity: android.app.Activity): String? {
    if (activity.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE == 0) return null
    return activity.intent?.getStringExtra("splash_scene")?.takeIf { it in RiveTitleY }
}

/** The Rive runtime and one scene, ready to draw. [worker] null: Rive cannot start (SVG fallback). [scene] null: no scene loads (`night`). */
internal class PreparedSplash(val worker: RiveWorker?, val scene: RiveScene?) : AutoCloseable {
    override fun close() { scene?.close(); worker?.release("splash", "gone") }
}

private suspend fun prepareSplash(context: Context, forced: String?): PreparedSplash {
    val worker = startRive(context) ?: return PreparedSplash(null, null)
    val names = riveSceneNames(context).let { all -> forced?.let { listOf(it) + (all - it) } ?: all }
    return PreparedSplash(worker, loadRiveScene(context, worker, names))
}

/**
 * Started in MainActivity.onCreate, before the first frame: the Rive runtime and a scene load off the main thread while the app
 * composes (measured on the OPPO, QA build: the scene's first frame came ~130 ms sooner than loading it from the splash's own effect).
 * The worker answers on the main thread, so the load still ends only once the main thread is free after the first frame.
 * Main thread only.
 */
object SplashPreload {
    private var pending: Deferred<PreparedSplash>? = null

    @OptIn(DelicateCoroutinesApi::class) // one short load per launch; the splash closes what it returns
    fun start(activity: android.app.Activity) {
        if (pending != null) return
        val context = activity.applicationContext
        val forced = forcedScene(activity)
        pending = GlobalScope.async(Dispatchers.Default) { prepareSplash(context, forced) }
    }

    internal fun take(): Deferred<PreparedSplash>? = pending.also { pending = null }
}

private const val TotalMs = 1700 // D19-23 (was 1500)
private const val EntranceMs = 1500 // the Rive scenes' entrance
private const val FadeFrom = 1430f / TotalMs // the splash fades out by itself from here: the same ~270 ms fade as before
private const val SceneFadeMs = 120

private fun ramp(t: Float, from: Float, to: Float) = ((t - from) / (to - from)).coerceIn(0f, 1f)

/** Whether the splash is over the app: what the owner should see come in waits for it to go (the Dashboard's KPIs). */
var splashCovers by mutableStateOf(false)
    private set

/** One scene at random each time the app opens, over the app for a moment: parallax, title in, fade out. A tap closes it. */
@OptIn(DelicateCoroutinesApi::class, ExperimentalCoroutinesApi::class) // a short load without a scope of its own; read only once it completed
@Composable
fun SplashOverlay() {
    var visible by rememberSaveable { mutableStateOf(true) } // not again after a rotation
    if (!visible) return
    DisposableEffect(Unit) { splashCovers = true; onDispose { splashCovers = false } }
    val context = LocalContext.current
    var scene by remember { mutableStateOf<SceneData?>(null) }
    var rive by remember { mutableStateOf<RiveScene?>(null) }
    val sceneAlpha = remember { Animatable(0f) }
    val still = reduceMotion()
    val time = remember { Animatable(0f) } // 0..1 over the whole splash, read only in the draw phase
    val exit = remember { Animatable(1f) } // 1 -> 0 after a tap
    var tapped by remember { mutableStateOf(false) }
    // Loaded off the main thread (SplashPreload); meanwhile the plain `night` shows, and the scene comes in with a 120 ms fade. The title does not wait.
    val prepared = remember { SplashPreload.take() ?: GlobalScope.async(Dispatchers.Default) { prepareSplash(context, null) } }
    LaunchedEffect(Unit) {
        val p = prepared.await()
        if (p.worker != null) {
            val loaded = p.scene ?: return@LaunchedEffect // none loads: `night` with the text
            // "Remove animations": the last frame of the entrance, no entrance and no motion.
            // The first advance only enters the layers' states; the second plays the whole entrance.
            if (still) loaded.stateMachine.run { advance(Duration.ZERO); advance(EntranceMs.milliseconds) }
            rive = loaded
        } else {
            // The Rive runtime cannot start: the SVG scenes (flash1–3) are the fallback.
            scene = withContext(Dispatchers.Default) { loadScene(context) }
            if (scene == null) return@LaunchedEffect
        }
        if (still) sceneAlpha.snapTo(1f) else sceneAlpha.animateTo(1f, tween(SceneFadeMs))
    }
    // Closed when the splash goes, also if it goes before the load ends.
    DisposableEffect(Unit) { onDispose { prepared.invokeOnCompletion { if (it == null) prepared.getCompleted().close() } } }
    LaunchedEffect(Unit) {
        // "Remove animations" ends animateTo at once: hold the still picture for the same time instead.
        if (still) delay(TotalMs.toLong()) else time.animateTo(1f, tween(TotalMs, easing = LinearEasing))
        visible = false
    }
    LaunchedEffect(tapped) {
        if (!tapped) return@LaunchedEffect
        exit.animateTo(0f, tween(Motion.Fast, easing = Motion.EaseOut)) // at once with "Remove animations"
        visible = false
    }
    val r = rive
    SplashContent(
        scene, still,
        Modifier
            .graphicsLayer { alpha = exit.value }
            // Every touch stops here, also during the fade; a tap while it is already fading by itself does nothing.
            .pointerInput(Unit) { detectTapGestures { if (time.value < FadeFrom) tapped = true } },
        sceneAlpha = { sceneAlpha.value },
        titleY = r?.titleY ?: scene?.titleY ?: 0.5f,
        art = r?.let {
            {
                Rive(
                    file = it.file, modifier = Modifier.fillMaxSize(), playing = !still, artboard = it.artboard, stateMachine = it.stateMachine,
                    fit = Fit.Cover(), pointerInputMode = RivePointerInputMode.PassThrough, // the tap is the splash's
                )
            }
        },
    ) { if (still) 0.6f else time.value }
}

/** The splash at moment [t] (0..1): the Rive scene [art] if there is one, else the SVG [scene]; neither: only `night` and the text. */
@Composable
internal fun SplashContent(
    scene: SceneData?,
    still: Boolean = false,
    modifier: Modifier = Modifier,
    sceneAlpha: () -> Float = { 1f },
    titleY: Float = scene?.titleY ?: 0.5f,
    art: (@Composable () -> Unit)? = null,
    t: () -> Float,
) {
    Box(
        Modifier
            .fillMaxSize()
            .then(modifier)
            .graphicsLayer { alpha = 1f - ramp(t(), FadeFrom, 1f) }
            .background(com.dero.juststudykorean.ui.theme.Tokens.Night),
    ) {
        if (art != null) Box(Modifier.fillMaxSize().graphicsLayer { alpha = sceneAlpha() }) { art() }
        else if (scene != null) SplashScene(scene, t, still, Modifier.graphicsLayer { alpha = sceneAlpha() })
        Column(
            Modifier.align(BiasAlignment(0f, 2f * titleY - 1f)).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "Just Study Korean",
                color = Color.White,
                fontFamily = Poppins,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 34.sp,
                lineHeight = 40.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    val a = ramp(t(), 75f / TotalMs, 480f / TotalMs) // 75–480 ms
                    alpha = a
                    translationY = (1f - a) * 14.dp.toPx()
                },
            )
            Text(
                "by DERO",
                color = Color(0xFFBFD9FF),
                fontFamily = Poppins,
                fontSize = 16.sp,
                letterSpacing = 3.sp,
                // 180–520 ms: the subtitle used to enter at 330–750 and was nearly invisible in the ~0.5 s captures.
                modifier = Modifier.padding(top = 10.dp).graphicsLayer { alpha = ramp(t(), 180f / TotalMs, 520f / TotalMs) },
            )
        }
    }
}

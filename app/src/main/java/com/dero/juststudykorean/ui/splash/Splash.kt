package com.dero.juststudykorean.ui.splash

import android.content.Context
import app.rive.Artboard
import app.rive.Fit
import app.rive.Rive
import app.rive.RiveFile
import app.rive.RiveFileSource
import app.rive.RivePointerInputMode
import app.rive.StateMachine
import app.rive.ViewModelInstance
import app.rive.ViewModelSource
import app.rive.core.RiveWorker
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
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
import kotlinx.coroutines.withTimeoutOrNull

/** design/splash.md: the scenes, `assets/splash/<name>.riv`, and how long each one plays (it stays on its last frame). */
internal val SplashScenes = mapOf(
    "1_acecho" to 2317, "2_pelota" to 2783, "3_carrera" to 2367, "4_te_huele" to 2900, "5_pinata" to 2583, "6_cohete" to 2300, "7_foto" to 2283,
)

/** One Rive scene ready to draw: its file, its artboard (named like the file), the `Splash` state machine and its colours for each theme. */
internal class RiveScene(
    val name: String, val file: RiveFile, val artboard: Artboard, val stateMachine: StateMachine,
    private val light: ViewModelInstance, private val dark: ViewModelInstance,
) : AutoCloseable {
    val millis get() = SplashScenes.getValue(name)
    fun colors(dark: Boolean) = if (dark) this.dark else light

    /** "Remove animations": the last frame at once. The first advance only enters the machine's state. */
    fun settle() { stateMachine.advance(Duration.ZERO); stateMachine.advance(millis.milliseconds) }

    override fun close() { light.close(); dark.close(); stateMachine.close(); artboard.close(); file.close() }
}

/** Tries [names] in order: a scene that does not load (broken file, no artboard or state machine) is skipped for the next. null if none loads. */
internal suspend fun loadRiveScene(context: Context, worker: RiveWorker, names: List<String>): RiveScene? {
    for (name in names) {
        val opened = mutableListOf<AutoCloseable>()
        try {
            val bytes = withContext(Dispatchers.IO) { context.assets.open("splash/$name.riv").use { it.readBytes() } }
            val file = RiveFile.load(RiveFileSource.Bytes(bytes), worker).also(opened::add)
            val artboard = Artboard.create(file, name).also(opened::add)
            val machine = StateMachine.create(artboard, "Splash").also(opened::add)
            // Both themes: the load starts before the app's theme is known.
            val (light, dark) = listOf("Claro", "Oscuro").map { ViewModelInstance.create(file, ViewModelSource.Named("Splash").namedInstance(it)).also(opened::add) }
            return RiveScene(name, file, artboard, machine, light, dark)
        } catch (e: CancellationException) {
            opened.asReversed().forEach { it.close() }
            throw e
        } catch (_: Exception) {
            opened.asReversed().forEach { it.close() }
        }
    }
    return null
}

private val riveLock = Any()
private var riveLoaded = false

/**
 * Starts the Rive runtime (call it off the main thread): its native library once per process, then a worker. null if it cannot
 * start (a library that does not load is an Error, not an Exception): the splash then shows the still title.
 */
internal fun startRive(context: Context): RiveWorker? = try {
    synchronized(riveLock) {
        if (!riveLoaded) { app.rive.runtime.kotlin.core.Rive.init(context.applicationContext); riveLoaded = true }
    }
    RiveWorker()
} catch (_: Throwable) {
    null
}

/** Test builds only (debug, StudyQA, benchmark; never the release): `--es splash_scene 2_pelota` forces that scene, to see and measure each one. */
private fun forcedScene(activity: android.app.Activity): String? {
    val debuggable = activity.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0
    if (!debuggable && !activity.packageName.endsWith(".qa") && !activity.packageName.endsWith(".benchmark")) return null
    return activity.intent?.getStringExtra("splash_scene")?.takeIf { it in SplashScenes }
}

/** The Rive runtime and one scene, ready to draw. [scene] null: Rive cannot start or no scene loads (the still title). */
internal class PreparedSplash(val worker: RiveWorker?, val scene: RiveScene?) : AutoCloseable {
    override fun close() { scene?.close(); worker?.release("splash", "gone") }
}

private suspend fun prepareSplash(context: Context, forced: String?): PreparedSplash {
    val worker = startRive(context) ?: return PreparedSplash(null, null)
    val names = SplashScenes.keys.shuffled().let { all -> forced?.let { listOf(it) + (all - it) } ?: all }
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

private const val StillMs = 1700L // the still picture: "Remove animations", or the title without Rive
private const val FadeMs = 200 // into the app, after the scene
private const val LoadMs = 2000L // a scene that takes longer never holds the app back

/** The canvas is 411 × 905. Cover crops it, and a title ends 62 units from the bottom edge: outside these width/height ratios the whole canvas is fitted. */
private val CoverRatios = 0.41f..0.51f

/** Whether the splash is over the app: what the owner should see come in waits for it to go (the Dashboard's KPIs). */
var splashCovers by mutableStateOf(false)
    private set

/**
 * Whether the scene is still moving: what the app loads behind it waits (the Dashboard's data, the screen beside it). Each of those
 * held the main thread 40-50 ms on the OPPO, seen as a jerk; they run on the scene's last frame, which is still.
 */
var splashPlays by mutableStateOf(false)
    private set

private const val SettleFrames = 4 // on the last frame, for what waited

/** One scene at random each time the app opens, over the app, on the app theme's background. A tap closes it. */
@OptIn(DelicateCoroutinesApi::class, ExperimentalCoroutinesApi::class) // a short load without a scope of its own; read only once it completed
@Composable
fun SplashOverlay(dark: Boolean) {
    var visible by rememberSaveable { mutableStateOf(true) } // not again after a rotation
    if (!visible) return
    DisposableEffect(Unit) { splashCovers = true; splashPlays = true; onDispose { splashCovers = false; splashPlays = false } }
    val context = LocalContext.current
    val still = reduceMotion()
    var scene by remember { mutableStateOf<RiveScene?>(null) }
    var noScene by remember { mutableStateOf(false) }
    var settled by remember { mutableStateOf(!still) }
    val fade = remember { Animatable(1f) } // 1 -> 0 at the end of the scene
    val exit = remember { Animatable(1f) } // 1 -> 0 after a tap
    var tapped by remember { mutableStateOf(false) }
    // Loaded off the main thread (SplashPreload); meanwhile the plain background shows.
    val prepared = remember { SplashPreload.take() ?: GlobalScope.async(Dispatchers.Default) { prepareSplash(context, null) } }
    LaunchedEffect(Unit) {
        val loaded = withTimeoutOrNull(LoadMs) { prepared.await() }?.scene
        scene = loaded
        noScene = loaded == null
        if (loaded != null && still) {
            repeat(2) { withFrameNanos { } } // the Rive view binds the colours in its first frame, still invisible
            loaded.settle()
            settled = true
        }
        delay(if (loaded == null || still) StillMs else loaded.millis.toLong())
        splashPlays = false
        repeat(SettleFrames) { withFrameNanos { } }
        fade.animateTo(0f, tween(FadeMs, easing = LinearEasing)) // at once with "Remove animations"
        visible = false
    }
    // Closed when the splash goes, also if it goes before the load ends.
    DisposableEffect(Unit) { onDispose { prepared.invokeOnCompletion { if (it == null) prepared.getCompleted().close() } } }
    LaunchedEffect(tapped) {
        if (!tapped) return@LaunchedEffect
        splashPlays = false
        repeat(SettleFrames) { withFrameNanos { } }
        exit.animateTo(0f, tween(Motion.Fast, easing = Motion.EaseOut)) // at once with "Remove animations"
        visible = false
    }
    SplashContent(
        dark, title = noScene,
        Modifier
            .graphicsLayer { alpha = exit.value * fade.value }
            .pointerInput(Unit) { detectTapGestures { tapped = true } }, // every touch stops here, also during the fade
    ) {
        scene?.let {
            Rive(
                file = it.file, modifier = Modifier.fillMaxSize().graphicsLayer { alpha = if (settled) 1f else 0f }, playing = !still,
                artboard = it.artboard, stateMachine = it.stateMachine, viewModelInstance = it.colors(dark),
                fit = if (maxWidth / maxHeight in CoverRatios) Fit.Cover() else Fit.Contain(),
                backgroundColor = if (settled) 0 else 1, // both fully transparent: a new value redraws the fixed frame when motion is off
                pointerInputMode = RivePointerInputMode.PassThrough, // the tap is the splash's
            )
        }
    }
}

/** The plain background of the app's theme with the scene [art] over it; [title]: no scene, the still title instead. The scenes carry their own title. */
@Composable
internal fun SplashContent(dark: Boolean, title: Boolean, modifier: Modifier = Modifier, art: @Composable BoxWithConstraintsScope.() -> Unit = {}) {
    BoxWithConstraints(
        Modifier.fillMaxSize().then(modifier).background(if (dark) Color(0xFF1E203B) else Color.White)
            .clearAndSetSemantics { contentDescription = "Just Study Korean, by DERO" },
    ) {
        art()
        if (title) Column(
            Modifier.align(BiasAlignment(0f, 0.56f)).padding(horizontal = 24.dp), // where the scenes end theirs
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "Just Study Korean", color = if (dark) Color.White else Color(0xFF0047A0),
                fontFamily = Poppins, fontWeight = FontWeight.ExtraBold, fontSize = 34.sp, lineHeight = 40.sp, textAlign = TextAlign.Center,
            )
            Text(
                "by DERO", color = if (dark) Color(0xFFBFD9FF) else Color(0xFF5C7299),
                fontFamily = Poppins, fontSize = 16.sp, letterSpacing = 3.sp, modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

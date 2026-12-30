package com.dero.juststudykorean.ui.games.stage

import android.content.Context
import android.util.Log
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import app.rive.Alignment
import com.dero.juststudykorean.ui.theme.Motion
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import app.rive.Artboard
import app.rive.ExperimentalRiveGlobalViewModels
import app.rive.Fit
import app.rive.Rive
import app.rive.RiveFile
import app.rive.RiveFileSource
import app.rive.RivePointerInputMode
import app.rive.StateMachine
import app.rive.ViewModelInstance
import app.rive.ViewModelSource
import app.rive.core.RiveWorker
import com.dero.juststudykorean.ui.splash.startRive
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import com.dero.juststudykorean.ui.theme.reduceMotion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** One write to the Games scene's view model (design/rive/beom/art/scene.rml, docs/poc/10-visual.md §7–9, §12). */
internal sealed interface RiveInput {
    val path: String
    data class Num(override val path: String, val value: Float) : RiveInput
    data class Flag(override val path: String, val value: Boolean) : RiveInput
    data class Fire(override val path: String) : RiveInput
}

/**
 * Phase 19C (D19-24): what an event writes to the Rive scene. [StageDirector] decides what happens; this only translates.
 * [still]: motion is off: no gestures, only what changes the fixed frame (the campfire, A14's still laugh, the buildings).
 * A new event cuts the tails (D19-9) inside the .riv; `dal/settle` cuts the laugh's tail.
 */
internal fun riveInputs(e: StageEvent, still: Boolean): List<RiveInput> = when (e) {
    StageEvent.PieceCorrect -> if (still) emptyList() else listOf(RiveInput.Fire("dal/settle")) // Deung only holds his laugh when the round is won (D0218-3)
    StageEvent.RoundWon -> if (still) emptyList() else listOf(RiveInput.Fire("beom/correct"), RiveInput.Fire("deung/correct"), RiveInput.Fire("dal/settle"))
    StageEvent.RoundLost -> if (still) emptyList() else listOf(RiveInput.Fire("beom/wrong"), RiveInput.Fire("deung/wrong"))
    StageEvent.NextRound -> if (still) listOf(RiveInput.Fire("dal/settle")) else listOf(RiveInput.Fire("beom/next"))
    is StageEvent.Touch -> if (still) emptyList() else listOf(RiveInput.Flag("beom/attention", true), RiveInput.Flag("deung/attention", true)) + riveLook(e.xFrac)
    StageEvent.Release -> if (still) emptyList() else listOf(RiveInput.Flag("beom/attention", false), RiveInput.Flag("deung/attention", false))
    is StageEvent.Streak -> if (still || e.n < 5) emptyList() else listOf(RiveInput.Fire("beom/streak"), RiveInput.Fire("dal/settle"))
    StageEvent.DalLaughs -> if (still) listOf(RiveInput.Fire("dal/laugh"))
        else listOf(RiveInput.Fire("dal/laugh"), RiveInput.Fire("deung/defend")) // Beom's glance comes with the streak (RiveSink.streak)
    StageEvent.Paused -> listOf(RiveInput.Num("dal/mood", 2f))
    StageEvent.Resumed -> listOf(RiveInput.Num("dal/mood", 0f))
    else -> emptyList() // the 16 and the wet embers come with the streak (riveStreak); the opening's cast (riveCast) and the end (riveFull) are state
}

/** D19-16: which A10 the summary gets: 1 won (≥ 60 % of the rounds), 2 fewer, 3 no rounds (*See you next time*). */
internal fun ending(rounds: Int, won: Int): Int = when {
    rounds <= 0 -> 3
    won * 10 >= rounds * 6 -> 1
    else -> 2
}

/** A10 (19A-4 §9.4): Beom and Deung play their ending and stay in its quiet tail; Dal is proud, or says bye with no rounds. */
internal fun riveEnding(ending: Int, still: Boolean): List<RiveInput> = buildList {
    val dal = if (ending == 3) RiveInput.Fire("dal/bye") else RiveInput.Num("dal/mood", 3f)
    if (still) { if (dal is RiveInput.Num) add(dal); return@buildList }
    for (who in listOf("beom", "deung")) { add(RiveInput.Num("$who/ending", ending.toFloat())); add(RiveInput.Fire("$who/sessionEnd")) }
    add(dal)
}

/** D19-20: how the cast comes on in the opening: A8 when the session was ready within [OPENING_WAIT_MS], asleep (then awake) if not. */
internal enum class Opening { Enter, Asleep }

internal const val OPENING_WAIT_MS = 300L

/** [readyMs]: when the session was ready since the screen opened (null: not yet); [nowMs]: now. Null: too soon to say. Never both. */
internal fun opening(readyMs: Long?, nowMs: Long): Opening? = when {
    readyMs != null && readyMs <= OPENING_WAIT_MS -> Opening.Enter
    readyMs != null || nowMs >= OPENING_WAIT_MS -> Opening.Asleep
    else -> null
}

/**
 * The cast in the opening. [entering]: the opening is on (A8 brings them in when it ends). Asleep: on the scene and asleep until the
 * board is [ready], then Wake (600 ms). Undecided: on the scene and awake (it is not shown yet). Outside the opening everyone is there and awake.
 */
internal fun riveCast(cast: Opening?, entering: Boolean, ready: Boolean): List<RiveInput> {
    val present = !entering || cast != Opening.Enter // undecided (the scene is not shown yet): on stage, so asleep never needs A8
    val awake = cast != Opening.Asleep || ready
    return listOf("beom", "deung").flatMap { listOf(RiveInput.Flag("$it/present", present), RiveInput.Flag("$it/awake", awake)) } +
        RiveInput.Flag("dal/awake", awake)
}

/**
 * `scene/full`: 0 the game, 1 the opening, 2 the summary (the Tall artboard, 19A-4 §9.3). In the summary, A10's [ending] (written as state,
 * so a scene that loads with the summary open still plays it); out of it the endings rest and Dal is calm.
 */
internal fun riveFull(mode: Int, ending: Int = 0, still: Boolean = false): List<RiveInput> = buildList {
    add(RiveInput.Num("full", mode.toFloat()))
    if (mode == 2 && ending > 0) addAll(riveEnding(ending, still))
    if (mode != 2) { add(RiveInput.Num("beom/ending", 0f)); add(RiveInput.Num("deung/ending", 0f)); add(RiveInput.Num("dal/mood", 0f)) }
}

/** A1: the eyes follow the finger: Beom's ±2 dp as on Canvas ([StageDirector.lookX]), in the artboard's units (×4); Deung's, −1 to 1. */
internal fun riveLook(xFrac: Float) = listOf(RiveInput.Num("beom/look", (xFrac - 0.5f) * 16f), RiveInput.Num("deung/mirada", (xFrac - 0.5f) * 2f))

/**
 * The streak went from [prev] to [n]. The douse first, then the numbers (the machine cannot guess the old streak): `fire/lost`
 * below 16 (Deung shouts from 3: `deung/lost`), and at 16 or more `fire/lostBig` + `deung/lostBig` + `beom/lost`. The .riv keeps the embers wet and Beom sooty until
 * the streak is 3 ([StageDirector.wet]).
 */
internal fun riveStreak(prev: Int, n: Int, lost: Boolean): List<RiveInput> = buildList {
    if (n == 0 && lost && prev >= 16) { add(RiveInput.Fire("fire/lostBig")); add(RiveInput.Fire("deung/lostBig")); add(RiveInput.Fire("beom/lost")) }
    else if (n == 0 && lost && prev >= 2) { add(RiveInput.Fire("fire/lost")); if (prev >= 3) add(RiveInput.Fire("deung/lost")) }
    for (p in listOf("beom/fire", "deung/fire", "dal/fire", "fire/streak")) add(RiveInput.Num(p, n.toFloat()))
    add(RiveInput.Flag("deung/streakFlame", n >= 3))
}

/** The three chances are three buildings, the first [lit] lit (D0221). With one left Deung is nervous, and Beom worries once when they go out down to it
 * ([before]: how many were lit), unless [still]. [still]: they go straight to their last frame. Without chances they leave as they are, lit or dark. */
internal fun riveLanterns(lanterns: Pair<Int, Int>?, before: Int, still: Boolean): List<RiveInput> {
    val (total, lit) = lanterns ?: (0 to 0)
    val last = total > 1 && lit == 1
    return buildList {
        for (i in 1..3) add(RiveInput.Flag("l$i/still", still)) // before `lit`: it decides how they change
        add(RiveInput.Num("lanterns", total.toFloat()))
        if (total > 0) for (i in 1..3) add(RiveInput.Flag("l$i/lit", i <= lit))
        add(RiveInput.Flag("deung/nervous", last))
        if (last && before > 1 && !still) add(RiveInput.Fire("beom/lastLife"))
    }
}

/** The colours of the global `Palette` (palette.rml); the app copies `PaletteDusk` into it in the light theme. */
internal val PaletteColors = listOf(
    "fireOut", "fireMid", "fireCore", "ember", "smoke", "halo", "sticks", "stickTip", "moonCore", "moonEdge", "moonHalo", "crater",
    "dalFace", "lanternHalo", "skyTop", "skyMid", "skyLow", "hillFar", "hillMid", "ridge", "grass", "window", "horizonGlow", "stars",
    "laughK", "cityMid", "towerLit", "towerGlow", "beacon", "windowNight", "cityGlow", "towerShade",
)

/** The campfire's own colours (`Fogata`, its instances `Oscuro` and `Claro`): the app copies the theme's into `scene/fire`. */
internal val FireColors = listOf(
    "fireOutTop", "fireOutBase", "fireMidTop", "fireMidBase", "fireCoreTop", "fireCoreBase", "fireEdge", "sparkHot", "sparkMid", "sparkCold",
    "haloIn", "haloMid", "haloOut", "ember", "smoke", "logBody", "logShade", "logCut", "stoneFace", "stoneEdge",
)

/** Deung's and his water's own colours (`Deung`, its instances `Noche` and `Atardecer`): the app copies the theme's into `scene/deung`. */
internal val DeungColors = listOf(
    "cord", "tassel", "fireOutTop", "fireOutBase", "fireMidTop", "fireMidBase", "fireCoreTop", "fireCoreBase", "fireEdge",
    "sparkMid", "sparkCold", "haloIn", "haloOut", "waterDark", "waterMid", "waterLight", "waterShine", "smoke", "smokeEdge",
)

private suspend fun ViewModelInstance.colors(names: List<String>) = names.associateWith { getColorFlow(it).first() }

/** The loaded Games scene (the Tall artboard: the whole screen, the game's scene at its bottom); closed by its owner (GamesContent). */
internal class GamesRive(
    val worker: RiveWorker,
    val file: RiveFile,
    val artboard: Artboard,
    val stateMachine: StateMachine,
    /** The Tall instance: every input is under `scene/`. */
    val vm: ViewModelInstance,
    val palette: ViewModelInstance,
    private val night: Map<String, Int>,
    private val dusk: Map<String, Int>,
    /** The campfire's and Deung's colours, by their path under `scene/`. */
    private val castNight: Map<String, Int>,
    private val castDusk: Map<String, Int>,
) : AutoCloseable {
    fun write(inputs: List<RiveInput>) = inputs.forEach {
        when (it) {
            is RiveInput.Num -> vm.setNumber("scene/${it.path}", it.value)
            is RiveInput.Flag -> vm.setBoolean("scene/${it.path}", it.value)
            is RiveInput.Fire -> vm.fireTrigger("scene/${it.path}")
        }
    }

    /** Light ↔ dark without a reload: the global palette's, the campfire's and Deung's values change in place. */
    fun theme(dusk: Boolean) {
        (if (dusk) this.dusk else night).forEach { (name, color) -> palette.setColor(name, color) }
        palette.setNumber("dusk", if (dusk) 1f else 0f)
        (if (dusk) castDusk else castNight).forEach { (path, color) -> vm.setColor("scene/$path", color) }
    }

    /** Motion off: a single fixed frame after each change. [time]: 2 s, the campfire's longest change (its flare at 16; the big douse's smoke takes 1.1 s). */
    fun settle(time: Duration = 2.seconds) { stateMachine.advance(Duration.ZERO); stateMachine.advance(time) }

    override fun close() {
        vm.close(); palette.close(); stateMachine.close(); artboard.close(); file.close()
        worker.release("games", "gone")
    }
}

/** The scene on screen, for the games that show its cast in a card (Memory Flip); null until it loads, or on Canvas. */
internal val LocalGamesRive = compositionLocalOf<GamesRive?> { null }

/** Loads assets/games/scene.riv; null when Rive cannot start or the file is broken (the Canvas scene stays). */
internal suspend fun loadGamesRive(context: Context, asset: String = "games/scene.riv"): GamesRive? {
    val worker = startRive(context) ?: return null
    var file: RiveFile? = null
    val opened = mutableListOf<AutoCloseable>()
    return try {
        val bytes = withContext(Dispatchers.IO) { context.assets.open(asset).use { it.readBytes() } }
        // Each animation is read when it first plays, not all of them here: about 30 MB less with Games just opened (D0223). Compare the drawing again when Rive is updated.
        file = RiveFile.load(RiveFileSource.Bytes(bytes), worker, deferDecoding = true)
        val artboard = Artboard.create(file, "Tall").also(opened::add)
        val sm = StateMachine.create(artboard, "Tall").also(opened::add)
        val scene = ViewModelInstance.create(file, ViewModelSource.Named("Tall").defaultInstance()).also(opened::add)
        val palette = ViewModelInstance.create(file, ViewModelSource.Named("Palette").defaultInstance()).also(opened::add)
        val night = palette.colors(PaletteColors)
        val dusk = ViewModelInstance.create(file, ViewModelSource.Named("PaletteDusk").defaultInstance()).use { it.colors(PaletteColors) }
        suspend fun own(model: String, instance: String, path: String, names: List<String>) =
            ViewModelInstance.create(file, ViewModelSource.Named(model).namedInstance(instance)).use { it.colors(names) }.mapKeys { "$path/${it.key}" }
        val castNight = own("Fogata", "Oscuro", "fire", FireColors) + own("Deung", "Noche", "deung", DeungColors)
        val castDusk = own("Fogata", "Claro", "fire", FireColors) + own("Deung", "Atardecer", "deung", DeungColors)
        GamesRive(worker, file, artboard, sm, scene, palette, night, dusk, castNight, castDusk)
    } catch (e: CancellationException) {
        opened.asReversed().forEach { it.close() }; file?.close(); worker.release("games", "cancelled")
        throw e
    } catch (e: Throwable) {
        Log.w("JustStudy", "Games scene: Rive did not load (${e.javaClass.simpleName}), drawing the Canvas scene")
        opened.asReversed().forEach { runCatching { it.close() } }; runCatching { file?.close() }; worker.release("games", "failed")
        null
    }
}

/**
 * Phase 19C (D19-24, D19-15, D19-16): the Games scene drawn by Rive on the whole screen ([height]): the Tall artboard, FitWidth at the
 * bottom. In the game ([full] 0) it is lifted so its scene (196 dp of the design) sits at the top, under the status bar; in the opening
 * and the summary ([full] 1) it fills the screen; a surface of each size, one after the other ([rememberSurfaces]). It only draws: [StageScope.send], the
 * streak and [cast] bring the inputs. [mode]: `scene/full`. [shown]: the opening has decided how the cast comes on (it fades in).
 * [strip]: the near ground behind the board's corners. [burst]: the petals (7.3); [game]: a new one sways the hills. The moon's clock
 * (4.1) is drawn on top, as on Canvas.
 */
@OptIn(ExperimentalRiveGlobalViewModels::class)
@Composable
internal fun RiveGameStage(
    scope: StageScope,
    rive: GamesRive,
    height: Dp,
    strip: Dp,
    full: () -> Float = { 0f },
    mode: Int = 0,
    ending: Int = 0,
    cast: List<RiveInput> = emptyList(),
    shown: Boolean = true,
    burst: Int = 0,
    game: Any? = null,
    modifier: Modifier = Modifier,
) {
    val still = LocalFrozenMotion.current || reduceMotion()
    val pal = scenePalette()
    val dusk = pal.dusk
    var frame by remember { mutableIntStateOf(0) }
    val sink = remember(rive, still) {
        RiveSink(still) { inputs -> rive.write(inputs); if (still) { rive.settle(); frame++ } }
    }
    DisposableEffect(scope, sink) {
        sink.write(riveStreak(scope.fire, scope.fire, lost = false))
        scope.rive = sink
        onDispose { if (scope.rive === sink) scope.rive = null }
    }
    LaunchedEffect(sink, cast) { sink.write(cast) }
    LaunchedEffect(sink, mode, ending) { sink.write(riveFull(mode, ending, still)) }
    LaunchedEffect(sink, burst) { if (!still && burst > 0) sink.write(listOf(RiveInput.Fire("petals"))) }
    LaunchedEffect(sink, game) { if (!still && game != null) sink.write(listOf(RiveInput.Fire("backdrop/sway"))) }
    LaunchedEffect(rive, dusk) { rive.theme(dusk); if (still) { rive.settle(); frame++ } }
    LaunchedEffect(sink) { var before = 0; snapshotFlow { scope.lanterns }.collect { sink.write(riveLanterns(it, before, still)); before = it?.second ?: 0 } }
    val summary by rememberUpdatedState(mode == 2)
    LaunchedEffect(sink) { // Dal is nervous in the last quarter of the clock (not in the summary: Dal is proud there)
        snapshotFlow { scope.timer?.invoke()?.let { it in 0.0001f..0.25f } == true }
            .collect { if (!summary) sink.write(listOf(RiveInput.Num("dal/mood", if (it) 1f else 0f))) }
    }
    // Once the Rive view has bound the view model (its first frame, still invisible), the machine settles in its mode and cast:
    // no blend from the game's layout (two moons) as the opening fades in.
    val now by rememberUpdatedState(riveFull(mode) + cast) // the ending is not repeated: its own effect fired it once
    // With motion on it skips only that blend, or it would eat the start of the ending.
    LaunchedEffect(sink) { withFrameNanos { }; rive.write(now); if (still) rive.settle() else rive.settle(400.milliseconds); frame++ }
    val alpha by animateFloatAsState(if (shown) 1f else 0f, if (still) snap() else tween(Motion.Base), label = "scene")
    // GA-33: TalkBack hears the streak from the scene.
    Box(modifier.fillMaxWidth().height(height).clearAndSetSemantics { if (scope.fire >= 2) contentDescription = "Streak ${scope.fire}" }) {
        Box(Modifier.fillMaxWidth().height(strip).graphicsLayer { this.alpha = 1f - full() }.background(pal.near))
        val surfaces = rememberSurfaces(full) { if (still) frame++ } // motion off: the new surface draws the fixed frame too
        @Composable
        fun surface(on: Boolean, modifier: Modifier) {
            val drawn = remember { intArrayOf(frame) }
            if (!(surfaces.strip && surfaces.whole && on)) drawn[0] = frame // the one that leaves is not drawn again: it keeps its last picture
            Rive(
                file = rive.file, modifier = modifier,
                playing = !still && on, artboard = rive.artboard, stateMachine = rive.stateMachine, // one of the two at most moves the machine
                viewModelInstance = rive.vm, fit = Fit.FitWidth(Alignment.BottomCenter),
                backgroundColor = drawn[0] % 2, // both fully transparent: a new value redraws the fixed frame when motion is off
                pointerInputMode = RivePointerInputMode.PassThrough, // the board's touches are the game's
                globalViewModelInstances = mapOf("Palette" to rive.palette),
            )
        }
        // The scene's top (Tall y 1418 of 1810, FitWidth at the bottom) is at the screen's top in the game: both draw it in the same place.
        // Motion off: neither moves, the new one is drawn over the old one.
        if (surfaces.strip) key("strip") {
            surface(surfaces.stripPlays, Modifier.fillMaxWidth().aspectRatio(1f / SCENE_IN_TALL).graphicsLayer {
                this.alpha = alpha
                if (!still) translationY = full() * (height.toPx() - size.height)
            })
        }
        if (surfaces.whole) key("whole") {
            surface(!surfaces.stripPlays, Modifier.fillMaxSize().graphicsLayer {
                this.alpha = alpha
                if (!still) translationY = -(1f - full()) * (size.height - size.width * SCENE_IN_TALL)
            })
        }
        Canvas(Modifier.fillMaxWidth().height(STAGE_DP.dp).graphicsLayer { this.alpha = 1f - full() }) {
            val left = scope.timer?.invoke() ?: return@Canvas
            val u = size.width / W
            drawMoonClock(u, Offset(262f * u, 74f * u), left)
        }
    }
}

/** Which of the scene's two surfaces are on screen, and which one plays. */
internal data class Surfaces(val strip: Boolean, val whole: Boolean, val stripPlays: Boolean)

/** Frames the new surface has to draw its first one before the old one goes (D0225-1): without them a torn frame is seen. */
private const val HANDOVER_FRAMES = 4

/**
 * D0225-1: in the game ([full] 0) the scene has a surface of its strip's size, half the memory of the whole screen's. The other one
 * takes over as [full] leaves or reaches 0, [HANDOVER_FRAMES] later; if it turns back before, the first one never stopped.
 * [onReady]: the new one is on screen, still under or over the old one.
 */
@Composable
internal fun rememberSurfaces(full: () -> Float, onReady: () -> Unit): Surfaces {
    val now by rememberUpdatedState(full)
    val small by remember { derivedStateOf { now() == 0f } }
    var stripPlays by remember { mutableStateOf(small) }
    val ready by rememberUpdatedState(onReady)
    LaunchedEffect(small) {
        if (small == stripPlays) return@LaunchedEffect
        withFrameNanos { }
        ready()
        repeat(HANDOVER_FRAMES - 1) { withFrameNanos { } }
        stripPlays = small
    }
    return Surfaces(strip = small || stripPlays, whole = !small || !stripPlays, stripPlays)
}

/** The game's scene in the Tall artboard: (1810 − 1418) / 822 of its width tall. */
private const val SCENE_IN_TALL = 392f / 822f

/** Beom reacts this much after Deung flies off to douse him; the water itself waits for Beom to be back in his place (the .riv does it: D0219-3). */
internal const val DOUSE_MS = 300L

/** Where [StageScope] sends the Rive inputs while the Rive scene is on screen. */
internal class RiveSink(val still: Boolean, val write: (List<RiveInput>) -> Unit) {
    fun event(e: StageEvent) = riveInputs(e, still).takeIf { it.isNotEmpty() }?.let(write)

    /**
     * [riveStreak]; in the big douse Beom hears it [DOUSE_MS] later (D0218-4): he runs back to his place, brakes and gets wet there.
     * In the others (from 2, as Dal laughs) he glances at Dal; soaked, the glance would hide his wet face.
     */
    suspend fun streak(prev: Int, n: Int, lost: Boolean) {
        val inputs = riveStreak(prev, n, lost)
        val big = !still && RiveInput.Fire("beom/lost") in inputs
        val (beom, rest) = inputs.partition { big && it.path.startsWith("beom/") } // `lost` before `fire`, or the .riv soaks him at once
        write(rest)
        if (!still && n == 0 && lost && prev in 2..15) write(listOf(RiveInput.Fire("beom/glance")))
        if (big) { delay(DOUSE_MS); write(beom) }
    }
}

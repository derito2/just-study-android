package com.dero.juststudykorean.ui.games.stage

import android.content.Context
import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** One write to the Games scene's view model (design/rive/beom/art/scene.rml, docs/poc/10-visual.md §7–9, §12). */
internal sealed interface RiveInput {
    val path: String
    data class Num(override val path: String, val value: Float) : RiveInput
    data class Flag(override val path: String, val value: Boolean) : RiveInput
    data class Fire(override val path: String) : RiveInput
}

/**
 * Phase 19C (D19-24): what an event writes to the Rive scene. [StageDirector] decides what happens; this only translates.
 * [still]: motion is off: no gestures, only what changes the fixed frame (the campfire, A14's still laugh, the lanterns).
 * A new event cuts the tails (D19-9) inside the .riv; `dal/settle` cuts the laugh's tail.
 */
internal fun riveInputs(e: StageEvent, still: Boolean): List<RiveInput> = when (e) {
    StageEvent.PieceCorrect -> if (still) emptyList() else listOf(RiveInput.Fire("deung/correct"), RiveInput.Fire("dal/settle"))
    StageEvent.RoundWon -> if (still) emptyList() else listOf(RiveInput.Fire("beom/correct"), RiveInput.Fire("deung/correct"), RiveInput.Fire("dal/settle"))
    StageEvent.RoundLost -> if (still) emptyList() else listOf(RiveInput.Fire("beom/wrong"), RiveInput.Fire("deung/wrong"))
    StageEvent.NextRound -> if (still) listOf(RiveInput.Fire("dal/settle")) else listOf(RiveInput.Fire("beom/next"))
    is StageEvent.Touch -> if (still) emptyList() else listOf(RiveInput.Flag("beom/attention", true), RiveInput.Flag("deung/attention", true), riveLook(e.xFrac))
    StageEvent.Release -> if (still) emptyList() else listOf(RiveInput.Flag("beom/attention", false), RiveInput.Flag("deung/attention", false))
    is StageEvent.Streak -> if (still || e.n < 5) emptyList() else listOf(RiveInput.Fire("beom/streak"), RiveInput.Fire("dal/settle"))
    StageEvent.DalLaughs -> if (still) listOf(RiveInput.Fire("dal/laugh"))
        else listOf(RiveInput.Fire("dal/laugh"), RiveInput.Fire("beom/glance"), RiveInput.Fire("deung/defend"))
    StageEvent.Paused -> listOf(RiveInput.Num("dal/mood", 2f))
    StageEvent.Resumed -> listOf(RiveInput.Num("dal/mood", 0f))
    else -> emptyList() // the 16 and the wet embers come with the streak (riveStreak); the opening and the end stay on Canvas (19C-2)
}

/** A1: the eyes follow the finger, ±2 dp as on Canvas ([StageDirector.lookX]), in the artboard's units (×4). */
internal fun riveLook(xFrac: Float) = RiveInput.Num("beom/look", (xFrac - 0.5f) * 16f)

/**
 * The streak went from [prev] to [n]. The douse first, then the numbers (the machine cannot guess the old streak): `fire/lost`
 * below 16, and at 16 or more `fire/lostBig` + `deung/lostBig` + `beom/lost`. The .riv keeps the embers wet and Beom sooty until
 * the streak is 3 ([StageDirector.wet]).
 */
internal fun riveStreak(prev: Int, n: Int, lost: Boolean): List<RiveInput> = buildList {
    if (n == 0 && lost && prev >= 16) { add(RiveInput.Fire("fire/lostBig")); add(RiveInput.Fire("deung/lostBig")); add(RiveInput.Fire("beom/lost")) }
    else if (n == 0 && lost && prev >= 2) add(RiveInput.Fire("fire/lost"))
    for (p in listOf("beom/fire", "deung/fire", "dal/fire", "fire/streak")) add(RiveInput.Num(p, n.toFloat()))
    add(RiveInput.Flag("deung/streakFlame", n >= 3))
}

/** Hangman and Word Recall: 3 to 5 lanterns on the rope, the first [lit] lit; the last one lit trembles and Deung is nervous. */
internal fun riveLanterns(lanterns: Pair<Int, Int>?): List<RiveInput> {
    val (total, lit) = lanterns ?: (0 to 0)
    val last = total > 1 && lit == 1
    return buildList {
        add(RiveInput.Num("lanterns", if (total <= 0) 0f else total.coerceIn(3, 5).toFloat()))
        for (i in 0 until 5) { add(RiveInput.Flag("l${i + 1}/lit", i < lit)); add(RiveInput.Flag("l${i + 1}/last", last && i == 0)) }
        add(RiveInput.Flag("deung/nervous", last))
    }
}

/** The colours of the global `Palette` (palette.rml); the app copies `PaletteDusk` into it in the light theme. */
internal val PaletteColors = listOf(
    "fireOut", "fireMid", "fireCore", "ember", "smoke", "halo", "sticks", "stickTip", "moonCore", "moonEdge", "moonHalo", "crater",
    "dalFace", "lanternHalo", "skyTop", "skyMid", "skyLow", "hillFar", "hillMid", "ridge", "grass", "window", "horizonGlow", "stars",
    "laughK", "cityMid", "towerLit", "towerGlow", "beacon", "windowNight", "cityGlow", "towerShade",
)

/** The loaded Games scene; closed by its owner (GamesContent). */
internal class GamesRive(
    private val worker: RiveWorker,
    val file: RiveFile,
    val artboard: Artboard,
    val stateMachine: StateMachine,
    val scene: ViewModelInstance,
    val palette: ViewModelInstance,
    private val night: Map<String, Int>,
    private val dusk: Map<String, Int>,
) : AutoCloseable {
    fun write(inputs: List<RiveInput>) = inputs.forEach {
        when (it) {
            is RiveInput.Num -> scene.setNumber(it.path, it.value)
            is RiveInput.Flag -> scene.setBoolean(it.path, it.value)
            is RiveInput.Fire -> scene.fireTrigger(it.path)
        }
    }

    /** Light ↔ dark without a reload: the global palette's values change in place. */
    fun theme(dusk: Boolean) {
        (if (dusk) this.dusk else night).forEach { (name, color) -> palette.setColor(name, color) }
        palette.setNumber("dusk", if (dusk) 1f else 0f)
    }

    /** Motion off: a single fixed frame after each change (the blends are at most 300 ms). */
    fun settle() { stateMachine.advance(Duration.ZERO); stateMachine.advance(400.milliseconds) }

    override fun close() {
        scene.close(); palette.close(); stateMachine.close(); artboard.close(); file.close()
        worker.release("games", "gone")
    }
}

/** Loads assets/games/scene.riv; null when Rive cannot start or the file is broken (the Canvas scene stays). */
internal suspend fun loadGamesRive(context: Context, asset: String = "games/scene.riv"): GamesRive? {
    val worker = startRive(context) ?: return null
    var file: RiveFile? = null
    val opened = mutableListOf<AutoCloseable>()
    return try {
        val bytes = withContext(Dispatchers.IO) { context.assets.open(asset).use { it.readBytes() } }
        file = RiveFile.load(RiveFileSource.Bytes(bytes), worker)
        val artboard = Artboard.create(file, "Scene").also(opened::add)
        val sm = StateMachine.create(artboard, "Scene").also(opened::add)
        val scene = ViewModelInstance.create(file, ViewModelSource.Named("Scene").defaultInstance()).also(opened::add)
        val palette = ViewModelInstance.create(file, ViewModelSource.Named("Palette").defaultInstance()).also(opened::add)
        val duskVm = ViewModelInstance.create(file, ViewModelSource.Named("PaletteDusk").defaultInstance())
        val night = PaletteColors.associateWith { palette.getColorFlow(it).first() }
        val dusk = duskVm.use { d -> PaletteColors.associateWith { d.getColorFlow(it).first() } }
        GamesRive(worker, file, artboard, sm, scene, palette, night, dusk)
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
 * Phase 19C (D19-24): the scene above the board, drawn by Rive: the cast, the campfire 2–16, the lanterns and both themes. It only
 * draws: [StageScope.send] and the streak bring the inputs. The moon's clock (4.1) is drawn on top, as on Canvas.
 */
@OptIn(ExperimentalRiveGlobalViewModels::class)
@Composable
internal fun RiveGameStage(scope: StageScope, rive: GamesRive, modifier: Modifier = Modifier) {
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
    LaunchedEffect(rive, dusk) { rive.theme(dusk); if (still) { rive.settle(); frame++ } }
    LaunchedEffect(sink) { snapshotFlow { scope.lanterns }.collect { sink.write(riveLanterns(it)) } }
    LaunchedEffect(sink) { // Dal is nervous in the last quarter of the clock
        snapshotFlow { scope.timer?.invoke()?.let { it in 0.0001f..0.25f } == true }.collect { sink.write(listOf(RiveInput.Num("dal/mood", if (it) 1f else 0f))) }
    }
    Box(modifier.background(pal.near)) { // under the board's corners when the status bar is tall
        val scene = Modifier.fillMaxWidth().height(STAGE_DP.dp)
        Rive(
            file = rive.file, modifier = scene, playing = !still, artboard = rive.artboard, stateMachine = rive.stateMachine,
            viewModelInstance = rive.scene, fit = Fit.Cover(),
            backgroundColor = frame % 2, // both fully transparent: a new value redraws the fixed frame when motion is off
            pointerInputMode = RivePointerInputMode.PassThrough, // the board's touches are the game's
            globalViewModelInstances = mapOf("Palette" to rive.palette),
        )
        Canvas(scene) {
            val left = scope.timer?.invoke() ?: return@Canvas
            val u = size.width / W
            drawMoonClock(u, Offset(262f * u, 74f * u), left)
        }
    }
}

/** Where [StageScope] sends the Rive inputs while the Rive scene is on screen. */
internal class RiveSink(val still: Boolean, val write: (List<RiveInput>) -> Unit) {
    fun event(e: StageEvent) = riveInputs(e, still).takeIf { it.isNotEmpty() }?.let(write)
}

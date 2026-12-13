package com.dero.juststudykorean.ui.teacher

import android.content.Context
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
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
import kotlinx.coroutines.withContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** Beom's `teacher` number in the Games .riv (the Mode layer): rest, listen, think, answer (19A-3, D19-11). */
enum class BeomMood { Rest, Listen, Think, Answer }

/** What Beom does in Teacher: thinking while an answer is on its way, listening while you type, answering for a moment after one lands. */
internal fun beomMood(pending: Boolean, typing: Boolean, justAnswered: Boolean): BeomMood = when {
    pending -> BeomMood.Think
    typing -> BeomMood.Listen
    justAnswered -> BeomMood.Answer
    else -> BeomMood.Rest
}

/** How long Beom keeps answering after the answer lands. */
internal const val BEOM_ANSWER_MS = 3_000L

/** Beom's box in Teacher (the figure is ~57 dp of it, as in the 19A-3 preview); the Beom artboard is 400 × 520, so it is [BEOM_DP] × 400/520 wide. */
internal const val BEOM_DP = 84

/** The artboard's empty margin under Beom's feet: it overlaps the answer's top edge by this much, so the feet stand on it (its padding: no text). */
internal const val BEOM_FEET_DP = 9

/** Beom alone (the Beom artboard of assets/games/scene.riv), or another cast artboard of it (Deung, D0201-11); closed by its owner. */
internal class BeomRive(
    private val worker: RiveWorker,
    private val tag: String,
    val file: RiveFile,
    val artboard: Artboard,
    val stateMachine: StateMachine,
    val vm: ViewModelInstance,
    val palette: ViewModelInstance,
) : AutoCloseable {
    fun mood(m: BeomMood) = vm.setNumber("teacher", m.ordinal.toFloat())

    /** Motion off: a single fixed frame after each change. */
    fun settle() { stateMachine.advance(Duration.ZERO); stateMachine.advance(400.milliseconds) }

    override fun close() {
        vm.close(); palette.close(); stateMachine.close(); artboard.close(); file.close()
        worker.release(tag, "gone")
    }
}

/** Null when Rive cannot start or the file is broken: Teacher looks as it did before (no Beom). [name]: the artboard, its machine and view model. */
internal suspend fun loadBeomRive(context: Context, asset: String = "games/scene.riv", name: String = "Beom", tag: String = "teacher"): BeomRive? {
    val worker = startRive(context) ?: return null
    var file: RiveFile? = null
    val opened = mutableListOf<AutoCloseable>()
    return try {
        val bytes = withContext(Dispatchers.IO) { context.assets.open(asset).use { it.readBytes() } }
        file = RiveFile.load(RiveFileSource.Bytes(bytes), worker)
        val artboard = Artboard.create(file, name).also(opened::add)
        val sm = StateMachine.create(artboard, name).also(opened::add)
        val vm = ViewModelInstance.create(file, ViewModelSource.Named(name).defaultInstance()).also(opened::add)
        val palette = ViewModelInstance.create(file, ViewModelSource.Named("Palette").defaultInstance()).also(opened::add)
        BeomRive(worker, tag, file, artboard, sm, vm, palette)
    } catch (e: CancellationException) {
        opened.asReversed().forEach { it.close() }; file?.close(); worker.release(tag, "cancelled")
        throw e
    } catch (e: Throwable) {
        Log.w("JustStudy", "$tag: Rive did not load (${e.javaClass.simpleName}), no $name")
        opened.asReversed().forEach { runCatching { it.close() } }; runCatching { file?.close() }; worker.release(tag, "failed")
        null
    }
}

/** Loads Beom for the screen's life; null until it loads, and if it cannot. */
@Composable
internal fun rememberBeomRive(name: String = "Beom", tag: String = "teacher"): BeomRive? {
    val context = LocalContext.current
    val beom by produceState<BeomRive?>(null) { value = loadBeomRive(context, name = name, tag = tag) }
    val loaded = beom // this effect closes its own value, not the one that replaces it
    DisposableEffect(loaded) { onDispose { loaded?.close() } }
    return loaded
}

/** Beom in Teacher, [BEOM_DP] tall. Decoration: TalkBack does not hear it. */
@OptIn(ExperimentalRiveGlobalViewModels::class)
@Composable
internal fun TeacherBeom(rive: BeomRive, mood: BeomMood, modifier: Modifier = Modifier) {
    val still = LocalFrozenMotion.current || reduceMotion()
    var frame by remember { mutableIntStateOf(0) }
    LaunchedEffect(rive, mood) { rive.mood(mood); if (still) { rive.settle(); frame++ } }
    Box(modifier.size((BEOM_DP * 400 / 520).dp, BEOM_DP.dp).clearAndSetSemantics { }) {
        Rive(
            file = rive.file, modifier = Modifier.size((BEOM_DP * 400 / 520).dp, BEOM_DP.dp),
            playing = !still, artboard = rive.artboard, stateMachine = rive.stateMachine, viewModelInstance = rive.vm,
            fit = Fit.Contain(), backgroundColor = frame % 2, // both transparent: a new value redraws the fixed frame with motion off
            pointerInputMode = RivePointerInputMode.PassThrough, globalViewModelInstances = mapOf("Palette" to rive.palette),
        )
    }
}

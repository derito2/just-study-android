package com.dero.juststudykorean.ui.teacher

import android.content.Context
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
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
import com.dero.juststudykorean.ui.splash.startRive
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import com.dero.juststudykorean.ui.theme.reduceMotion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.time.Duration

/** What Teacher's Beom can be doing (see [beomMood]). */
enum class BeomMood { Rest, Listen, Think, Answer }

/** What Beom does in Teacher: he thinks while an answer is on its way, talks while it is written, and then stays looking at you (D0220). */
internal fun beomMood(stage: Stage): BeomMood = when (stage) {
    Stage.Thinking -> BeomMood.Think
    Stage.Writing -> BeomMood.Answer
    Stage.Done -> BeomMood.Rest
}

/** Teacher's Beom, 85 dp tall (1 unit of the drawing = 0.2738 dp): his canvas, and where the bubble's top left corner is in it. */
private const val UNIT = 0.273798f
internal const val BEOM_W = 380 * UNIT
internal const val BEOM_H = 356 * UNIT
internal const val BEOM_X = 245 * UNIT - 49.07f
internal const val BEOM_EDGE = 322 * UNIT

/** From your question to the bubble's edge: Beom's own row. */
internal const val BEOM_ROW = 82

/** What [load] gives, closed when it is replaced or the screen goes; null until then. */
@Composable
private fun <T : AutoCloseable> rememberClosing(vararg keys: Any?, load: suspend () -> T?): T? {
    val value by produceState<T?>(null, *keys) { value = load() }
    val loaded = value // this effect closes its own value, not the one that replaces it
    DisposableEffect(loaded) { onDispose { loaded?.close() } }
    return loaded
}

/** assets/teacher/teacher.riv (D0220): one file for the screen's life; each question opens its own [TeacherActor] of it. */
internal class TeacherRive(val worker: RiveWorker, val file: RiveFile) : AutoCloseable {
    override fun close() { file.close(); worker.release("teacher", "gone") }
}

/** Null when Rive cannot start or the file is broken: Teacher without Beom, and its bubble without a tail. */
internal suspend fun loadTeacherRive(context: Context): TeacherRive? {
    val worker = startRive(context) ?: return null
    return try {
        TeacherRive(worker, RiveFile.load(RiveFileSource.Bytes(withContext(Dispatchers.IO) { context.assets.open("teacher/teacher.riv").use { it.readBytes() } }), worker))
    } catch (e: CancellationException) {
        worker.release("teacher", "cancelled")
        throw e
    } catch (e: Throwable) {
        Log.w("JustStudy", "teacher: Rive did not load (${e.javaClass.simpleName}), no Beom")
        worker.release("teacher", "failed")
        null
    }
}

/** Beom for one question, already with its face. */
internal class TeacherActor(val artboard: Artboard, val stateMachine: StateMachine, val vm: ViewModelInstance) : AutoCloseable {
    /** Thinking is how he starts; talking and staying ("listo", which wins) come after. */
    fun mood(m: BeomMood) { vm.setBoolean("habla", m == BeomMood.Answer); vm.setBoolean("listo", m == BeomMood.Rest) }

    override fun close() { vm.close(); stateMachine.close(); artboard.close() }
}

/** [face] (1 to 7) and what he does first are read once, when the machine starts: they are written before it moves. [peek]: he comes up from behind the bubble. */
internal suspend fun openTeacherActor(rive: TeacherRive, face: Int, mood: BeomMood, peek: Boolean): TeacherActor? {
    val opened = mutableListOf<AutoCloseable>()
    return try {
        val artboard = Artboard.create(rive.file, "Beom").also(opened::add)
        val sm = StateMachine.create(artboard, "Beom").also(opened::add)
        val vm = ViewModelInstance.create(rive.file, ViewModelSource.Named("Beom").defaultInstance()).also(opened::add)
        vm.setNumber("cara", face.toFloat())
        vm.setBoolean("piensa", peek)
        TeacherActor(artboard, sm, vm).apply { mood(mood) }
    } catch (e: CancellationException) {
        opened.asReversed().forEach { it.close() }
        throw e
    } catch (e: Throwable) {
        Log.w("JustStudy", "teacher: Beom did not open (${e.javaClass.simpleName})")
        opened.asReversed().forEach { runCatching { it.close() } }
        null
    }
}

/** Teacher's Beom file for the screen's life. [failed]: there will be no Beom, so no room is kept for him. */
internal class TeacherBeomState(val rive: TeacherRive?, val failed: Boolean)

@Composable
internal fun rememberTeacherRive(): TeacherBeomState {
    val context = LocalContext.current
    var failed by remember { mutableStateOf(false) }
    val rive = rememberClosing { loadTeacherRive(context).also { failed = it == null } }
    return TeacherBeomState(rive, failed)
}

/** Beom behind his bubble, with the [face] of this question. Decoration: TalkBack does not hear it. Motion off: the first frame of what he does. */
@Composable
internal fun TeacherBeom(rive: TeacherRive?, face: Int, mood: BeomMood, modifier: Modifier = Modifier) {
    val still = LocalFrozenMotion.current || reduceMotion()
    Box(modifier.requiredSize(BEOM_W.dp, BEOM_H.dp).clearAndSetSemantics { }) {
        // Motion off opens another one for each thing he does: a machine that starts there draws its first frame, not the way to it.
        val actor = rememberClosing(rive, still, mood.takeIf { still }) { rive?.let { openTeacherActor(it, face, mood, peek = mood == BeomMood.Think && !still) } }
        if (rive == null || actor == null) return@Box
        var frame by remember { mutableIntStateOf(0) }
        Rive(
            file = rive.file, modifier = Modifier.requiredSize(BEOM_W.dp, BEOM_H.dp),
            playing = !still, artboard = actor.artboard, stateMachine = actor.stateMachine, viewModelInstance = actor.vm,
            fit = Fit.Contain(), backgroundColor = frame % 2, // both transparent: a new value redraws the fixed frame with motion off
            pointerInputMode = RivePointerInputMode.PassThrough,
        )
        LaunchedEffect(actor, mood) { actor.mood(mood) }
        if (still) LaunchedEffect(actor) { repeat(2) { withFrameNanos { }; actor.stateMachine.advance(Duration.ZERO); frame++ } }
    }
}

package com.dero.juststudykorean.ui.games

import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.ScrollState
import androidx.compose.ui.unit.Dp

import androidx.compose.foundation.layout.FlowRow

import androidx.compose.ui.text.style.TextDecoration

import com.dero.juststudykorean.ui.components.ButtonLook
import com.dero.juststudykorean.ui.components.PillTone
import com.dero.juststudykorean.ui.components.Pill
import androidx.compose.runtime.produceState
import com.dero.juststudykorean.data.audio.VoiceState
import androidx.compose.ui.draw.alpha
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.snapshotFlow
import com.dero.juststudykorean.ui.games.stage.StageEvent
import com.dero.juststudykorean.ui.games.stage.streakEvents
import com.dero.juststudykorean.ui.games.stage.GamesRive
import com.dero.juststudykorean.ui.games.stage.RiveGameStage
import com.dero.juststudykorean.ui.games.stage.loadGamesRive
import com.dero.juststudykorean.ui.games.stage.riveLook
import com.dero.juststudykorean.ui.games.stage.riveCast
import com.dero.juststudykorean.ui.games.stage.Opening
import com.dero.juststudykorean.ui.games.stage.OPENING_WAIT_MS
import com.dero.juststudykorean.ui.games.stage.opening
import com.dero.juststudykorean.ui.games.stage.ending
import kotlinx.coroutines.flow.first
import com.dero.juststudykorean.ui.games.stage.scenePalette
import com.dero.juststudykorean.ui.components.SheetHeader
import com.dero.juststudykorean.ui.components.StatStrip
import com.dero.juststudykorean.ui.components.Stat
import com.dero.juststudykorean.ui.components.BannerTone
import com.dero.juststudykorean.ui.components.ResultBanner
import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import com.dero.juststudykorean.ui.components.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dero.juststudykorean.data.games.SessionState
import com.dero.juststudykorean.data.games.SessionSummary
import com.dero.juststudykorean.korean.games.GameItem
import com.dero.juststudykorean.korean.games.GameType
import com.dero.juststudykorean.korean.games.Outcome
import com.dero.juststudykorean.korean.games.RoundResult
import com.dero.juststudykorean.korean.games.RoundSpec
import com.dero.juststudykorean.ui.components.EmptyState
import com.dero.juststudykorean.ui.components.softBox
import com.dero.juststudykorean.ui.components.ErrorState
import com.dero.juststudykorean.ui.components.KoSide
import com.dero.juststudykorean.ui.components.LoadingState
import com.dero.juststudykorean.ui.components.Lucide
import com.dero.juststudykorean.ui.components.LucideIcon
import com.dero.juststudykorean.ui.components.StickerButton
import com.dero.juststudykorean.ui.components.StickerColor
import com.dero.juststudykorean.ui.components.StickerSize
import com.dero.juststudykorean.ui.components.ThemeSwitch
import com.dero.juststudykorean.ui.games.pieces.LocalKoreanVoice
import com.dero.juststudykorean.ui.games.pieces.GameName
import com.dero.juststudykorean.ui.games.pieces.Instruction
import com.dero.juststudykorean.ui.games.stage.boardTop
import com.dero.juststudykorean.ui.games.stage.GameStage
import com.dero.juststudykorean.ui.games.stage.STAGE_DP
import com.dero.juststudykorean.ui.games.stage.StageScope
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import com.dero.juststudykorean.ui.theme.Motion
import com.dero.juststudykorean.ui.theme.Poppins
import com.dero.juststudykorean.ui.theme.Tokens
import com.dero.juststudykorean.ui.theme.reduceMotion
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

/** TalkBack is on (no automatic advance, no clocks: games.md 12). Null: ask the system; tests set it. */
/** The height of the space under the instruction, for the games that fill it (Word Sort, G-2). */
val LocalGameArea = androidx.compose.runtime.compositionLocalOf { 0.dp }

/** D0201-11: the session's streak while a round is played (the round's result is not in it yet). */
val LocalStreak = androidx.compose.runtime.compositionLocalOf { 0 }

val LocalTalkBack = staticCompositionLocalOf<Boolean?> { null }

@Composable
fun talkBackOn(): Boolean {
    LocalTalkBack.current?.let { return it }
    val context = LocalContext.current
    return remember(context) { (context.getSystemService(AccessibilityManager::class.java))?.isTouchExplorationEnabled == true }
}

/**
 * The stage under the status bar is always night: in the light theme the system would draw dark clock and icons on it (found on the
 * OPPO, round 3). While Games is on screen they are light; the previous look comes back on leaving.
 */
@Composable
internal fun GamesStatusBarIcons() {
    val dusk = scenePalette().dusk
    val view = androidx.compose.ui.platform.LocalView.current
    if (view.isInEditMode) return
    DisposableEffect(view, dusk) {
        val window = generateSequence(view.context) { (it as? android.content.ContextWrapper)?.baseContext }.filterIsInstance<android.app.Activity>().firstOrNull()?.window
        val controller = window?.let { androidx.core.view.WindowCompat.getInsetsController(it, view) }
        val before = controller?.isAppearanceLightStatusBars
        // Phase 17: at dusk (light theme) the sky is light, so the system's dark clock and icons stay.
        if (!dusk) controller?.isAppearanceLightStatusBars = false
        onDispose { if (before != null) controller.isAppearanceLightStatusBars = before }
    }
}

/** Games (design/games.md): full screen, no catalogue; entering plays. */
@Composable
fun GamesScreen(onBack: () -> Unit, onLibrary: () -> Unit, vm: GamesViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val counts by vm.counts.collectAsStateWithLifecycle()
    val typingTimer by vm.typingTimer.collectAsStateWithLifecycle()
    val bank by vm.bank.collectAsStateWithLifecycle()
    val voiceMissing by vm.voiceMissing.collectAsStateWithLifecycle()
    LaunchedEffect(vm) { vm.start() }
    GamesStatusBarIcons()
    // 9: it pauses by itself when the screen loses the focus (a call, another app, the screen off).
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_PAUSE) vm.pause() }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    BackHandler { if (state is SessionState.Ended || state is SessionState.Empty || state is SessionState.Failed) onBack() else vm.pause() }
    val speakWord by vm.speakWord.collectAsStateWithLifecycle()
    val songLines by vm.songLines.collectAsStateWithLifecycle()
    CompositionLocalProvider(LocalGameBank provides bank, LocalSongLines provides songLines, LocalKoreanVoice provides vm.voice, com.dero.juststudykorean.ui.games.minigames.LocalGamesSpeech provides remember(vm) { com.dero.juststudykorean.ui.games.minigames.GamesSpeech(vm.speech, { vm.micDenied() }, { vm.micGranted() }) }, LocalSpeakWord provides SpeakWordSetting(speakWord, vm::setSpeakWord), LocalItemProgress provides vm::itemProgress) {
        GamesContent(
            state, counts, typingTimer,
            onResult = vm::submit, onFeedbackDone = { vm.feedbackDone() }, onPause = vm::pause, onResume = vm::resume,
            onEnd = { vm.end() }, onPlayAgain = vm::playAgain, onDone = onBack, onLibrary = onLibrary, onTypingTimer = { vm.setTypingTimer(it) }, voiceMissing = voiceMissing, onRetry = vm::retry,
        )
    }
}

/** The screen without its ViewModel (screenshot and behaviour tests). [openingAtStart]: false skips the opening. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GamesContent(
    state: SessionState,
    counts: SessionCounts,
    typingTimer: Boolean,
    onResult: (RoundResult) -> Unit,
    onFeedbackDone: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onEnd: () -> Unit,
    onPlayAgain: () -> Unit,
    onDone: () -> Unit,
    onLibrary: () -> Unit,
    onTypingTimer: (Boolean) -> Unit,
    openingAtStart: Boolean = true,
    pauseSheetInline: Boolean = false,
    voiceMissing: Boolean = false,
    onRetry: () -> Unit = {},
    riveScene: Boolean = true, // benchmark build only: false draws the Canvas scene, for the before/after (phase 19C)
) {
    val still = LocalFrozenMotion.current || reduceMotion()
    val stage = remember { StageScope() }
    // Phase 19C (D19-24, 19C-2): the whole scene in Rive, the opening and the summary too; the Canvas scene only if Rive cannot load.
    // Nothing is drawn while it loads (the night behind the title), so the scene never swaps from one to the other.
    val context = LocalContext.current
    var riveTried by remember { mutableStateOf(!riveScene) }
    val rive by produceState<GamesRive?>(null) { if (riveScene) value = loadGamesRive(context); riveTried = true; awaitDispose { value?.close() } }
    val density = LocalDensity.current
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // 8: the opening, once per screen (not after a pause or a rotation); a tap jumps to its step 2.
    var opened by rememberSaveable { mutableStateOf(!openingAtStart || still) }
    val full = remember { Animatable(if (opened) 0f else 1f) } // 1: the scene fills the screen
    val ended = state is SessionState.Ended
    LaunchedEffect(opened) {
        if (!opened) { delay(700); opened = true }
    }
    LaunchedEffect(opened, ended) {
        val target = if (opened && !ended) 0f else 1f
        if (still) full.snapTo(target) else full.animateTo(target, tween(Motion.Slow, easing = Motion.EaseInOut))
    }
    val round = when (state) {
        is SessionState.Playing -> state.round
        is SessionState.Paused -> state.round
        is SessionState.Feedback -> state.round
        else -> null
    }
    val game = round?.game
    LaunchedEffect(game) { if (round == null) stage.clear() }
    // F2: the game's events to the stage (games-characters.md 9). With motion off only the fixed pose changes.
    val feedback = state as? SessionState.Feedback
    LaunchedEffect(feedback?.result, counts.rounds) {
        when (feedback?.result?.outcome) {
            Outcome.WON -> stage.send(StageEvent.RoundWon)
            Outcome.LOST -> stage.send(StageEvent.RoundLost)
            else -> if (feedback == null) stage.send(StageEvent.NextRound)
        }
    }
    LaunchedEffect(state is SessionState.Paused) { if (state is SessionState.Paused) stage.send(StageEvent.Paused) else if (stage.director.playing == "A9") stage.send(StageEvent.Resumed) }
    LaunchedEffect(ended) { if (ended) stage.send(StageEvent.SessionEnded(counts.rounds, counts.won)) }
    // F2 part 2: streak (3: the flame lights, 5: double jump, 10 and every 10: somersault; a lost streak puts the flame out; A14: Dal laughs from 2).
    var prevStreak by remember { mutableIntStateOf(0) }
    LaunchedEffect(counts.streak) {
        val n = counts.streak
        stage.streak = n
        stage.fire = n
        val prev = prevStreak; val lost = counts.lostInARow > 0
        launch(start = CoroutineStart.UNDISPATCHED) { stage.rive?.streak(prev, n, lost) } // before the events; only Beom's part of the big douse waits
        streakEvents(prev, n, lost).forEach(stage::send)
        prevStreak = n
    }
    // A8: Beom is not on the scene during the opening and runs in when it ends.
    LaunchedEffect(Unit) { if (!opened) stage.entering = true }
    LaunchedEffect(opened) { if (opened && stage.entering) stage.send(StageEvent.Entered) }
    // D19-20 (Rive): a session ready within 300 ms gets A8; a slower one finds the cast asleep, and they wake when it is ready.
    val started = remember { android.os.SystemClock.uptimeMillis() }
    val ready = state !is SessionState.Preparing
    var readyMs by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(ready) { if (ready && readyMs == null) readyMs = android.os.SystemClock.uptimeMillis() - started }
    var cast by remember { mutableStateOf(if (opened) Opening.Enter else null) }
    LaunchedEffect(Unit) {
        if (cast != null) return@LaunchedEffect
        withTimeoutOrNull(OPENING_WAIT_MS) { snapshotFlow { readyMs }.first { it != null } }
        cast = opening(readyMs, android.os.SystemClock.uptimeMillis() - started)
    }
    // A1 / A12: a finger on the board (read without taking it from the game) and 8 s of nothing.
    var lastTouch by remember { mutableLongStateOf(System.nanoTime()) }
    LaunchedEffect(state is SessionState.Playing) {
        while (state is SessionState.Playing && !still) {
            delay(1000)
            if ((System.nanoTime() - lastTouch) / 1_000_000 >= 8000) { stage.send(StageEvent.Thinking); lastTouch = System.nanoTime() }
        }
    }
    // A13: a chance is lost, a building goes dark; Beom only startles.
    LaunchedEffect(stage) {
        var last: Int? = null
        snapshotFlow { stage.lanterns?.second }.collect { now -> val before = last; if (before != null && now != null && now < before) stage.send(StageEvent.LifeLost); last = now }
    }
    CompositionLocalProvider(com.dero.juststudykorean.ui.components.LocalKoBelow provides true) { // GA-02
    val keyboard = remember { KeyboardSlot() }
    BoxWithConstraints(Modifier.fillMaxSize().background(Tokens.Night)) {
        val maxH = maxHeight
        val boardY = boardTop(top)
        val loaded = rive
        if (loaded != null) RiveGameStage(
            stage, loaded, height = maxH, strip = maxOf(boardY + 24.dp, STAGE_DP.dp), full = { full.value },
            mode = if (ended) 2 else if (opened) 0 else 1, cast = riveCast(cast, stage.entering, ready), shown = cast != null,
            ending = (state as? SessionState.Ended)?.summary?.let { ending(it.rounds.toInt(), it.won.toInt()) } ?: 0,
            burst = counts.burst, game = game,
        )
        else if (riveTried) GameStage(
            stage, parallaxKey = game, burst = counts.burst,
            modifier = Modifier.fillMaxWidth().height(maxH),
            verticalScale = { 1f + full.value * ((maxH - top).value / STAGE_DP - 1f) },
        )
        // The opening's title, and the summary's lanterns, on the full scene.
        if (!opened || full.value > 0.01f && !ended) OpeningTitle({ full.value }, Modifier.align(Alignment.Center).clickable(remember { MutableInteractionSource() }, null) { opened = true })
        if (ended && !still) RisingLanterns(((state as SessionState.Ended).summary.won / 3).toInt().coerceAtMost(12), Modifier.fillMaxSize())
        if (!ended) {
            val ribbonMax = (maxH - boardY) * 0.4f
            val boardScroll = rememberScrollState()
            LaunchedEffect(round) { boardScroll.scrollTo(0) }
            GameTopBar(game, counts, onPause, Modifier.padding(top = top).graphicsLayer { alpha = 1f - full.value })
            // The board: from [boardTop] (GA-38), rising from below during the opening.
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(top = boardY)
                    .graphicsLayer { translationY = full.value * with(density) { (maxH - boardY).toPx() } }
                    .board()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val e = awaitPointerEvent(PointerEventPass.Initial) // looks, never consumes
                                val p = e.changes.firstOrNull() ?: continue
                                lastTouch = System.nanoTime()
                                when (e.type) {
                                    PointerEventType.Press -> stage.send(StageEvent.Touch(p.position.x / size.width))
                                    PointerEventType.Move -> {
                                        stage.director.lookX = (p.position.x / size.width - 0.5f) * 4f
                                        if (!still) stage.rive?.write(riveLook(p.position.x / size.width))
                                    }
                                    PointerEventType.Release -> stage.send(StageEvent.Release)
                                }
                            }
                        }
                    }
            ) {
                // GA-15: a game's keyboard (DockedKeyboard) sits on the screen's bottom edge, right above the gesture inset,
                // across the whole width with 4 dp at the sides; the board takes the space above it.
                val keys = keyboard.content
                Column(Modifier.weight(1f).padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = if (keys == null) 16.dp + bottom else 12.dp)) {
                    CompositionLocalProvider(LocalKeyboardSlot provides keyboard, LocalStreak provides counts.streak) { Board(state, round, stage, typingTimer, boardScroll, if (state is SessionState.Feedback) ribbonMax else 0.dp, onResult, onLibrary, onDone, onRetry) }
                }
                if (keys != null) Box(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = bottom + 16.dp)) { keys() } // GA-25: 16 dp above the inset
            }
            if (state is SessionState.Feedback) {
                // GA-03: the ribbon grows up to 40 % of the board's height.
                FeedbackRibbon(state.round, state.result, counts, onFeedbackDone, ribbonMax, boardScroll, Modifier.align(Alignment.BottomCenter).padding(start = 16.dp, end = 16.dp, bottom = 16.dp + bottom))
            }
            if (state is SessionState.Paused) {
                Box(Modifier.fillMaxSize().background(JustStudyTheme.colors.scrim).clickable(remember { MutableInteractionSource() }, null) { })
                if (pauseSheetInline) {
                    PauseSheetContent(counts, typingTimer, onTypingTimer, onResume, onEnd, voiceMissing, Modifier.align(Alignment.BottomCenter).background(MaterialTheme.colorScheme.surface, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)))
                } else {
                    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                    ModalBottomSheet(onDismissRequest = onResume, sheetState = sheet, containerColor = MaterialTheme.colorScheme.surface, dragHandle = null) {
                        PauseSheetContent(counts, typingTimer, onTypingTimer, onResume, onEnd, voiceMissing)
                    }
                }
            }
        } else {
            SessionSummaryCard((state as SessionState.Ended).summary, counts, onPlayAgain, onDone, Modifier.align(Alignment.Center).padding(16.dp))
        }
    }
    }
}

@Composable
private fun Modifier.board(): Modifier {
    val c = JustStudyTheme.colors
    val shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    return this.background(MaterialTheme.colorScheme.surface, shape).border(2.dp, c.line, shape)
}

/** The top bar's won pill, read by TalkBack: "1 round won", "2 rounds won". */
internal fun roundsWon(n: Int) = "${com.dero.juststudykorean.ui.components.plural(n, "round")} won"

/** 5: pause, the game's name (entering from below when it changes), the won rounds and the streak (≥ 2). */
@Composable
private fun GameTopBar(game: GameType?, counts: SessionCounts, onPause: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().height(56.dp).padding(end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        val ink = scenePalette().ink // phase 17: dark ink on the sunset (white is under 4.5:1 there)
        IconButton(onPause, Modifier.size(48.dp)) { LucideIcon(Lucide.Pause, contentDescription = "Pause game", tint = ink) }
        Box(Modifier.weight(1f)) {
            val text = game?.let { GAME_TEXTS.getValue(it) }
            if (text != null) GameName(text.name, text.ko, ink = ink, inkKo = scenePalette().inkKo)
        }
        Pill(Lucide.Check, counts.won.toString(), roundsWon(counts.won), ink) // GA-33: no streak pill, the campfire says it
    }
}

@Composable
private fun Pill(icon: Lucide, text: String, description: String, tint: Color) {
    Row(
        Modifier.height(28.dp).background(tint.copy(alpha = 0.12f), CircleShape).padding(horizontal = 10.dp).clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LucideIcon(icon, contentDescription = null, size = 14.dp, tint = tint)
        Spacer(Modifier.width(4.dp))
        Text(text, style = JustStudyTheme.korean.chip, color = tint)
    }
}

/** The board's content by state (11), and the round with its instruction, hint and origin (6). [under]: the room the result card covers, so what is behind it can be scrolled up (D0241-2). */
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.Board(state: SessionState, round: RoundSpec?, stage: StageScope, typingTimer: Boolean, scroll: ScrollState, under: Dp, onResult: (RoundResult) -> Unit, onLibrary: () -> Unit, onBack: () -> Unit, onRetry: () -> Unit) {
    when {
        state is SessionState.Empty -> EmptyState(
            Lucide.Gamepad2, "No notes to play with yet", "아직 노트가 없어요", "Add a PDF in Library and your words become games.",
            action = { StickerButton("Go to Library", onLibrary, color = StickerColor.Go, ko = "자료실로", look = ButtonLook.Jelly) },
        )
        state is SessionState.Failed -> ErrorState("Games couldn't start this time.", onRetry)
        round == null -> LoadingState()
        else -> {
            val paused = state is SessionState.Paused
            val answered = state is SessionState.Feedback
            val text = GAME_TEXTS.getValue(round.game)
            val (instruction, ko) = instructionOf(round, text)
            Instruction(instruction, ko, tipOf(round), tipKey = round)
            Spacer(Modifier.height(12.dp))
            // The game sits in the middle of the space under its instruction (H: most games left the lower half empty); one taller
            // than that fills it and scrolls, as before.
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().testTag("game-area")) {
                val area = maxHeight
                androidx.compose.runtime.CompositionLocalProvider(LocalGameArea provides area) {
                Box(Modifier.fillMaxWidth().verticalScroll(scroll).padding(bottom = under)) {
                    Box(Modifier.fillMaxWidth().heightIn(min = area), contentAlignment = Alignment.Center) {
                        Box(Modifier.fillMaxWidth().testTag("game-content")) {
                            // A new round starts from scratch; its state lives as long as the round. D0201-1: keyed by its text, whose
                            // hash is the same in a new process (the spec's enums' are not), so its saved state comes back.
                            val isAnswered by androidx.compose.runtime.rememberUpdatedState(answered)
                            androidx.compose.runtime.key(round.toString()) {
                                val clock = rememberRoundClock(paused || answered)
                                // A round restored after its result (the activity recreated) does not report it twice.
                                GameRound(round, paused || answered, stage, typingTimer && !talkBackOn()) { r -> if (!isAnswered) onResult(r.copy(responseMs = clock())) }
                            }
                        }
                    }
                }
                }
            }
        }
    }
}

/** GA-15: where a game's keyboard goes; GamesContent draws it under the board (see [DockedKeyboard]). */
internal class KeyboardSlot { var content by mutableStateOf<(@Composable () -> Unit)?>(null) }

internal val LocalKeyboardSlot = androidx.compose.runtime.staticCompositionLocalOf<KeyboardSlot?> { null }

/** A game's keyboard: drawn by GamesContent on the screen's bottom edge; a game shown alone (tests) draws it in place. */
@Composable
fun DockedKeyboard(content: @Composable () -> Unit) {
    val slot = LocalKeyboardSlot.current ?: return content()
    val latest by androidx.compose.runtime.rememberUpdatedState(content)
    DisposableEffect(slot) {
        val mine: @Composable () -> Unit = { latest() }
        slot.content = mine
        onDispose { if (slot.content === mine) slot.content = null }
    }
}

/** Milliseconds the round has been played, without its pauses. */
@Composable
private fun rememberRoundClock(paused: Boolean): () -> Long {
    val started = remember { System.nanoTime() }
    var pausedTotal by remember { mutableLongStateOf(0L) }
    var pausedAt by remember { mutableLongStateOf(0L) }
    LaunchedEffect(paused) { if (paused) pausedAt = System.nanoTime() else if (pausedAt != 0L) { pausedTotal += System.nanoTime() - pausedAt; pausedAt = 0L } }
    return { (System.nanoTime() - started - pausedTotal) / 1_000_000 }
}

/**
 * 7.2 and games-characters.md 6 (LearnCard): the card over the board's bottom. It names the word of the round, and 200 ms after it
 * appears the Korean voice says it once (never a notice if it cannot). GA-03: it stays until Next, which cuts the voice (D0201-2:
 * only the arrow moves on, and there is no voice button); a lost round lists every wrong piece ([RoundResult.errors]).
 */
@Composable
private fun FeedbackRibbon(round: RoundSpec, result: RoundResult, counts: SessionCounts, onDone: () -> Unit, maxHeight: Dp, boardScroll: ScrollState, modifier: Modifier = Modifier) {
    val c = JustStudyTheme.colors
    val talkBack = talkBackOn()
    val won = result.outcome == Outcome.WON
    val progressOf = LocalItemProgress.current
    val learnState = produceState(initialValue = learnOf(round, result), round, result) { value = learnOf(round, result, runCatching { progressOf() }.getOrDefault(emptyMap())) }
    // GA-31: Word Match won shows only the cheer (no word, meaning or voice); lost, every right pair instead.
    val wordMatch = round as? RoundSpec.WordMatch
    val learn = if (wordMatch != null) null else learnState.value
    val voice = LocalKoreanVoice.current
    val speakSetting = LocalSpeakWord.current.on
    val voiceState = voice?.state?.collectAsStateWithLifecycle()?.value
    var speaking by remember { mutableStateOf(false) }
    val still = LocalFrozenMotion.current || reduceMotion()
    // Each syllable block pops in turn while the word sounds (a block every 280 ms: this voice does not report ranges).
    var pop by remember { mutableIntStateOf(-1) }
    LaunchedEffect(speaking, learn?.korean) {
        val n = learn?.korean?.length ?: 0
        if (!speaking || still || learn?.sentence != false || n == 0) { pop = -1; return@LaunchedEffect }
        var i = 0
        while (true) { pop = i % n; delay(280); i++ }
    }
    // The voice does not sound if there is none offline, the media volume is 0, TalkBack reads the card, the setting is off, or (listening games) you just won.
    val canSpeak = learn != null && voice != null && speakSetting && !talkBack && voiceState == VoiceState.Ready && !voice.muted &&
        !(won && isListening(round)) && result.outcome != Outcome.NEUTRAL
    // GA-03: it says the word once and stays until Next or a tap on the ribbon (never on its own).
    LaunchedEffect(result) {
        if (talkBack || !canSpeak) return@LaunchedEffect
        delay(200)
        speaking = true
        runCatching { withTimeoutOrNull(if (won) 2300L else 3800L) { voice!!.speak(learn!!.korean) } }
        speaking = false
    }
    DisposableEffect(result) { onDispose { voice?.stop() } }
    val next = { voice?.stop(); onDone() }
    val (tone, _) = when {
        result.timedOut -> BannerTone.Wrong to Lucide.Clock
        won -> BannerTone.Correct to Lucide.Check
        result.outcome == Outcome.NEUTRAL -> BannerTone.Neutral to Lucide.Lightbulb
        wordMatch != null -> BannerTone.Warn to Lucide.X // GA-31: yellow
        else -> BannerTone.Wrong to Lucide.X
    }
    val (title, ko) = when {
        result.timedOut -> "Time's up" to "시간 종료"
        won -> when (counts.streak) { 3 -> "Three in a row!"; 5 -> "On fire!"; 10 -> "Unstoppable!"; else -> "Correct!" } to "정답!"
        result.outcome == Outcome.NEUTRAL -> neutralText(round, result) to null
        counts.lostInARow > 2 && wordMatch == null -> "Almost. Keep going." to "아쉬워요"
        else -> "Not quite!!" to "아쉬워요" // D0202-4
    }
    val answer = if (result.outcome == Outcome.WON) null else answerOf(round)
    // Neutral (Sentence Builder) shows the order of your notes under its text.
    // A tap outside the ribbon does nothing (the board can be looked at calmly); it is not passed to the board either, only a drag scrolls it.
    // D0201-2: a tap inside the ribbon (other than the arrow) does nothing either: it falls through to this box.
    Box(Modifier.fillMaxSize().scrollable(boardScroll, Orientation.Vertical, reverseDirection = true).clickable(remember { MutableInteractionSource() }, null) { })
    // D0201-2: every word of the round (several: two columns, scrolling inside the ribbon).
    val words = remember(round, result) { wordsOf(round, result) }
    // D0201-13: Hangul Typing shows the word with its meaning, and what you typed under it (not the Yours → Answer rows).
    val typed = (round as? RoundSpec.HangulTyping)?.let { result.errors.firstOrNull()?.first }
    ResultBanner(
        tone, title, modifier.heightIn(min = 64.dp, max = maxHeight).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        // GA-23: the title's Korean on its right (an exception to GA-02). Owner, after playing it: no ✓ / ✗ icon, and only the
        // arrow, without its circle, in the top-right corner.
        ko = ko, icon = null, cornerRadius = 16.dp, koBeside = 8.dp, actionOnTop = true,
        action = {
            run { // GA-37: the voice went to the bottom corner
                // GA-24: the arrow (24 dp, 48 dp to touch) in the ribbon's tone, instead of the Next button; TalkBack: Next. It sits
                // in the corner: 12 dp into the ribbon's padding, up and right.
                val arrowTint = when (tone) { BannerTone.Correct -> c.correctDeco; BannerTone.Wrong -> c.wrongBorder; BannerTone.Neutral -> c.tintBorder; BannerTone.Warn -> c.warn }
                Box(Modifier.offset(12.dp, (-12).dp).size(48.dp).clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = next).semantics { contentDescription = "Next" }, contentAlignment = Alignment.Center) {
                    LucideIcon(Lucide.ArrowRight, contentDescription = null, size = 24.dp, tint = arrowTint)
                }
            }
        },
        body = if (result.errors.isNotEmpty() && round !is RoundSpec.HangulTyping) ({
            // Every wrong piece, one row each; past 40 % of the board the list scrolls inside the ribbon.
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                result.errors.forEach { (yours, answer) -> ErrorRow(yours, answer) }
            }
        }) else when {
            result.outcome == Outcome.NEUTRAL -> if (answer == null) null else ({
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("Answer: ", fontSize = 14.sp, color = c.fillMuted)
                    Text(answer, style = JustStudyTheme.korean.koBody, color = MaterialTheme.colorScheme.onSurface)
                }
            })
            words.size > 1 -> ({
                // D0201-2/3: every word, two columns; a missed one only in the wrong colour (no ✗), TalkBack says "missed".
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    words.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            pair.forEach { w -> RoundWord(w, w.key != null && w.key in result.failedKeys, Modifier.weight(1f)) }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            })
            learn == null -> null
            else -> ({
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (!won) Text("Answer:", fontSize = 14.sp, color = c.fillMuted)
                    if (learn.sentence) Text(learn.korean, style = JustStudyTheme.korean.koBody.copy(fontSize = 20.sp), color = c.fillInk)
                    else Box { // a word: one block per syllable, so each can pop
                        Row {
                            learn.korean.forEachIndexed { i, ch ->
                                val s = androidx.compose.animation.core.animateFloatAsState(if (pop == i) 1.12f else 1f, androidx.compose.animation.core.tween(120), label = "pop").value
                                Text(ch.toString(), Modifier.graphicsLayer { scaleX = s; scaleY = s }, style = JustStudyTheme.korean.koBody.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold), color = c.fillInk)
                            }
                        }
                        if (learn.mastered && !still) MasteredSparkle(Modifier.matchParentSize())
                    }
                    Text(learn.meaning, fontSize = 14.sp, color = c.fillMuted)
                    if (typed != null) {
                        Text(typed, Modifier.semantics { contentDescription = "You typed $typed" }, style = JustStudyTheme.korean.koBody.copy(fontSize = 12.sp), color = c.wrongInk, maxLines = 1)
                    }
                    if (learn.mastered) Pill("★ Mastered", PillTone.Correct)
                }
            })
        },
    )
}

/** D0201-2: one word of the round in the result card: the Korean in bold, its meaning under it; a missed one in the wrong colour. */
@Composable
private fun RoundWord(word: Learn, missed: Boolean, modifier: Modifier = Modifier) {
    val c = JustStudyTheme.colors
    Column(modifier.semantics(mergeDescendants = true) { if (missed) contentDescription = "${word.korean}, ${word.meaning}, missed" }) {
        Text(word.korean, style = JustStudyTheme.korean.koBody.copy(fontWeight = FontWeight.Bold), color = if (missed) c.wrongInk else c.fillInk)
        Text(word.meaning, fontSize = 14.sp, color = if (missed) c.wrongInk else c.fillMuted)
    }
}

/** GA-03: one wrong piece in the ribbon: "Yours: …  →  Answer: …". */
@Composable
private fun ErrorRow(yours: String, answer: String) {
    val c = JustStudyTheme.colors
    FlowRow(verticalArrangement = Arrangement.Center, itemVerticalAlignment = Alignment.CenterVertically) {
        Text("Yours: ", fontSize = 14.sp, color = c.fillMuted)
        Text(yours, style = JustStudyTheme.korean.koBody, color = c.fillInk, textDecoration = TextDecoration.LineThrough)
        Text("  →  ", fontSize = 14.sp, color = c.fillMuted)
        Text("Answer: ", fontSize = 14.sp, color = c.fillMuted)
        Text(answer, style = JustStudyTheme.korean.koBody.copy(fontWeight = FontWeight.Bold), color = c.fillInk)
    }
}

/** A `lantern` sparkle at the corner of a word that has just been mastered: scale 0 → 1 → 0 in 500 ms. */
@Composable
private fun MasteredSparkle(modifier: Modifier = Modifier) {
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { t.animateTo(1f, tween(500, easing = LinearEasing)) }
    Box(
        modifier.clearAndSetSemantics { }.drawWithCache {
            onDrawBehind {
                val k = kotlin.math.sin(Math.PI * t.value).toFloat() // 0 → 1 → 0
                val r = 9.dp.toPx() * k
                val c = Offset(size.width, 0f)
                val p = androidx.compose.ui.graphics.Path().apply {
                    moveTo(c.x, c.y - r); quadraticTo(c.x, c.y, c.x + r, c.y); quadraticTo(c.x, c.y, c.x, c.y + r)
                    quadraticTo(c.x, c.y, c.x - r, c.y); quadraticTo(c.x, c.y, c.x, c.y - r); close()
                }
                drawPath(p, Tokens.Lantern)
            }
        },
    )
}

/** 9: the pause sheet's content: four figures, the typing timer, Resume and End session. */
@Composable
fun PauseSheetContent(counts: SessionCounts, typingTimer: Boolean, onTypingTimer: (Boolean) -> Unit, onResume: () -> Unit, onEnd: () -> Unit, voiceMissing: Boolean = false, modifier: Modifier = Modifier) {
    // Scrolls when it doesn't fit (a small screen, 130 % text, the no-voice notice).
    Column(modifier.fillMaxWidth()) {
        SheetHeader("Paused", "일시정지")
        PauseBody(counts, typingTimer, onTypingTimer, onResume, onEnd, voiceMissing)
    }
}

@Composable
private fun PauseBody(counts: SessionCounts, typingTimer: Boolean, onTypingTimer: (Boolean) -> Unit, onResume: () -> Unit, onEnd: () -> Unit, voiceMissing: Boolean) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Figures(counts.rounds.toLong(), counts.won.toLong(), counts.bestStreak.toLong(), counts.seconds)
        Row(Modifier.fillMaxWidth().clickable { onTypingTimer(!typingTimer) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Timer in typing games", style = JustStudyTheme.korean.bodyBold, color = MaterialTheme.colorScheme.onSurface)
                Text("타자 시간 제한", style = JustStudyTheme.korean.koBelow, color = JustStudyTheme.colors.muted)
            }
            ThemeSwitch(typingTimer, onTypingTimer)
        }
        val speak = LocalSpeakWord.current
        Row(Modifier.fillMaxWidth().clickable(enabled = !voiceMissing) { speak.set(!speak.on) }.padding(vertical = 4.dp).alpha(if (voiceMissing) 0.5f else 1f), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Say the word after each round", style = JustStudyTheme.korean.bodyBold, color = MaterialTheme.colorScheme.onSurface)
                Text("단어 읽어 주기", style = JustStudyTheme.korean.koBelow, color = JustStudyTheme.colors.muted)
                if (voiceMissing) Text("No offline Korean voice on this phone.", fontSize = 12.sp, color = JustStudyTheme.colors.muted)
            }
            ThemeSwitch(speak.on && !voiceMissing, { if (!voiceMissing) speak.set(it) })
        }
        // games.md 9: no button; the app never opens system settings.
        if (voiceMissing) Row(
            Modifier.fillMaxWidth().softBox().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.Volume2, contentDescription = null, size = 20.dp, tint = JustStudyTheme.colors.muted)
            Text("Listening games are off: no offline Korean voice on this phone. Install one in Android's text-to-speech settings.", fontSize = 12.sp, color = JustStudyTheme.colors.muted)
        }
        StickerButton("Resume", onResume, Modifier.fillMaxWidth(), color = StickerColor.Go, size = StickerSize.Large, ko = "계속하기", koreanOnly = true, look = ButtonLook.JellyRound)
        StickerButton("End session", onEnd, Modifier.fillMaxWidth().padding(top = 0.dp), color = StickerColor.Gray, size = StickerSize.Large, ko = "끝내기", koreanOnly = true, look = ButtonLook.JellyRound)
    }
}

/** Rounds · Won · Best streak · Time, in a row. */
@Composable
private fun Figures(rounds: Long, won: Long, best: Long, seconds: Long) {
    StatStrip(
        listOf(
            Stat("Rounds", rounds.toString(), "라운드"), Stat("Won", won.toString(), "정답", JustStudyTheme.colors.correctInk),
            Stat("Best streak", best.toString(), "최고 연속"), Stat("Time", "%d:%02d".format(seconds / 60, seconds % 60), "시간"),
        ),
    )
}

/** 10: the summary card over the full scene. */
@Composable
fun SessionSummaryCard(summary: SessionSummary, counts: SessionCounts, onPlayAgain: () -> Unit, onDone: () -> Unit, modifier: Modifier = Modifier) {
    val c = JustStudyTheme.colors
    Column(
        modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp)).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val (title, ko) = if (summary.rounds == 0L) "See you next time" to "다음에 봐요" else "Nice session" to "수고했어요"
        com.dero.juststudykorean.ui.components.TitleKo(ko, 24.sp, MaterialTheme.colorScheme.onSurface) {
            Text(title, it, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
        }
        val empty = summary.rounds == 0L
        if (empty) Text("No rounds this time.", fontSize = 14.sp, color = c.muted) // no figures, no "clean session": nothing was played
        else {
            Figures(summary.rounds, summary.won, summary.bestStreak, summary.durationSeconds)
            HorizontalDivider(thickness = Tokens.Border, color = c.line)
            Column {
                Text("WORDS TO REVIEW", style = MaterialTheme.typography.labelSmall, color = c.muted)
                Text("복습할 단어", style = JustStudyTheme.korean.koBelow, color = c.muted)
            }
        }
        val review = if (empty) emptyList() else counts.failed.takeLast(5)
        if (!empty && review.isEmpty()) Text("Nothing to review. Clean session.", style = MaterialTheme.typography.bodyMedium, color = c.muted)
        val voice = LocalKoreanVoice.current
        val scope = rememberCoroutineScope()
        val canSay = voice?.state?.collectAsStateWithLifecycle()?.value == VoiceState.Ready
        review.forEach { item: GameItem ->
            // A row says its word when tapped (the voice icon at its right): the same offline voice, no notice if there is none.
            Row(Modifier.fillMaxWidth().heightIn(min = 40.dp).clickable(enabled = canSay) { scope.launch { runCatching { voice!!.speak(item.korean) } } }, verticalAlignment = Alignment.CenterVertically) {
                Text(item.korean, style = JustStudyTheme.korean.koBody.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.width(8.dp))
                Text(item.meaning, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = c.muted)
                if (canSay) LucideIcon(Lucide.Volume2, contentDescription = "Say ${item.korean}", size = 16.dp, tint = c.muted)
            }
        }
        StickerButton(if (empty) "Play" else "Play again", onPlayAgain, Modifier.fillMaxWidth(), color = StickerColor.Go, size = StickerSize.Large, ko = if (empty) "시작" else "다시 하기", koreanOnly = true, look = ButtonLook.JellyRound)
        StickerButton("Done", onDone, Modifier.fillMaxWidth(), color = StickerColor.Action, size = StickerSize.Large, ko = "완료", koreanOnly = true, look = ButtonLook.JellyRound)
    }
}

/** 8: Games · 게임 on the full scene, entering as the splash's title. */
@Composable
private fun OpeningTitle(full: () -> Float, modifier: Modifier = Modifier) {
    Column(modifier.graphicsLayer { alpha = full(); val s = 0.8f + 0.2f * full(); scaleX = s; scaleY = s }, horizontalAlignment = Alignment.CenterHorizontally) {
        val pal = scenePalette()
        Text("Games", color = pal.ink, fontFamily = Poppins, fontWeight = FontWeight.ExtraBold, fontSize = 34.sp)
        Text("게임", color = pal.inkKo, fontSize = 18.sp)
    }
}

/** 10: one lantern per 3 rounds won (max 12) rising across the screen; none with "Remove animations". */
@Composable
private fun RisingLanterns(count: Int, modifier: Modifier = Modifier) {
    if (count == 0) return
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { t.animateTo(1f, tween(3600 + 180 * count, easing = LinearEasing)) }
    val seeds = remember(count) { val r = Random(count); List(count) { Triple(r.nextFloat(), 2600f + r.nextFloat() * 1000f, r.nextFloat() * 6f) } }
    Box(
        modifier.clearAndSetSemantics { }.drawWithCache {
            onDrawBehind {
                val total = 3600f + 180f * count
                seeds.forEachIndexed { i, (x, dur, phase) ->
                    val local = ((t.value * total - i * 180f) / dur).coerceIn(0f, 1f)
                    if (local <= 0f || local >= 1f) return@forEachIndexed
                    val u = 1.dp.toPx()
                    val cx = x * size.width + 12f * u * kotlin.math.sin(local * 6f + phase)
                    val cy = size.height * (1.05f - 1.1f * local)
                    val s = 1f - 0.3f * local
                    drawCircle(Tokens.Lantern.copy(alpha = 0.3f), 20f * u * s, Offset(cx, cy))
                    drawRoundRect(Tokens.LanternRed, Offset(cx - 9f * u * s, cy - 12f * u * s), Size(18f * u * s, 24f * u * s), CornerRadius(6f * u * s))
                    drawRoundRect(Tokens.Lantern, Offset(cx - 4f * u * s, cy - 7f * u * s), Size(8f * u * s, 14f * u * s), CornerRadius(3f * u * s))
                }
            }
        },
    )
}

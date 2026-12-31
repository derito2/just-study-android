package com.dero.juststudykorean.ui.navigation

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.delay
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.rememberLifecycleOwner
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.ui.NavDisplay
import androidx.navigation3.ui.defaultTransitionSpec
import com.dero.juststudykorean.ui.components.BarDestination
import com.dero.juststudykorean.ui.splash.splashPlays
import com.dero.juststudykorean.ui.theme.Tokens
import com.dero.juststudykorean.ui.theme.reduceMotion

/**
 * The app's screens. A destination's root is a [PagesScene]: it draws the current one, with its two neighbours waiting out of
 * sight at its sides; a slide moves them. NavDisplay knows nothing of the slide: the scene stays equal, so nothing pauses, resumes or is made again.
 */
@Composable
fun AppNavDisplay(nav: AppNavState, slide: PageSlide, modifier: Modifier = Modifier, screen: @Composable (Route) -> Unit) {
    // One decorator per tab stack, so a tab keeps its screens' state while another tab is shown.
    val entries = TopLevel.entries.associateWith { tab ->
        rememberDecoratedNavEntries(
            backStack = nav.stacks.getValue(tab),
            entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()),
            entryProvider = { route -> NavEntry(route, contentKey = "${route.tab}/${route.section}/${route.screen}") { screen(it) } },
        )
    }
    val roots = rememberUpdatedState(entries.mapValues { it.value.first() })
    // Movable: a slide may bring back the screen a tap has just left, which is still fading in its own scene.
    val screens = remember { TopLevel.entries.associateWith { tab -> movableContentOf { roots.value.getValue(tab).Content() } } }
    val pages = remember(nav, slide) {
        SceneStrategy<Route> { shown ->
            val tab = TopLevel.entries.firstOrNull { "$it/null/null" == shown.last().contentKey } ?: return@SceneStrategy null
            PagesScene(slide.keyOf(tab), shown.takeLast(1), shown.dropLast(1)) { Pages(it, nav, slide, screens) }
        }
    }
    val fade = remember { defaultTransitionSpec<Route>() }
    val coroutines = rememberCoroutineScope()
    val reduce = reduceMotion()
    CompositionLocalProvider(LocalPageSlide provides slide) {
        // Around NavDisplay: during a tap's fade the screen it leaves may be the one on top.
        Box(modifier.clipToBounds().onSizeChanged { slide.width = it.width }.pointerInput(slide, reduce) { slide.gestures(this, coroutines, reduce) }) {
            NavDisplay(
                entries = nav.visibleTabs.flatMap { entries.getValue(it) },
                sceneStrategies = listOf(pages),
                transitionSpec = { if (slide.intoGames) EnterTransition.None togetherWith ExitTransition.None else fade() },
                onBack = { nav.back() },
            )
        }
    }
}

private const val REST_MS = 400L // after the bubble's pop
private const val LOAD_MS = 2_000L

/** Equal by [key] alone: which screen it shows is read from the slide, so landing on the neighbour is no change of scene. */
private class PagesScene(
    override val key: Any,
    override val entries: List<NavEntry<Route>>,
    override val previousEntries: List<NavEntry<Route>>,
    pages: @Composable (Any) -> Unit,
) : Scene<Route> {
    override val content: @Composable () -> Unit = { pages(key) }
    override fun equals(other: Any?) = other is PagesScene && other.key == key
    override fun hashCode() = key.hashCode()
}

@Composable
private fun Pages(sceneKey: Any, nav: AppNavState, slide: PageSlide, screens: Map<TopLevel, @Composable () -> Unit>) {
    val tab = slide.tabOf(sceneKey) ?: return
    val shown = rememberUpdatedState(tab)
    DisposableEffect(slide) { onDispose { slide.left(shown.value) } }
    val peek = slide.peek
    val current = tab == nav.current
    if (!current && slide.holds(tab)) { // it is beside the current one: only one of the two scenes may draw it
        LaunchedEffect(tab) { slide.give(tab) } // Back's preview: from the next frame, here
        return
    }
    val scene = LocalLifecycleOwner.current.lifecycle
    val missing = if (current) slide.missing() else null
    LaunchedEffect(missing, tab) {
        if (missing == null) return@LaunchedEffect
        delay(REST_MS)
        scene.currentStateFlow.first { it == Lifecycle.State.RESUMED } // no fade under way
        snapshotFlow { slide.moving || splashPlays }.first { !it }
        slide.prepare(missing)
    }
    Box(Modifier.fillMaxSize()) {
        for ((page, side) in slide.beside(tab) + (tab to 0)) key(page) {
            val peeking = side != 0
            var settled by remember { mutableStateOf(false) }
            val inSight = peek?.target == page
            LaunchedEffect(Unit) { delay(LOAD_MS); settled = true }
            val owner = rememberLifecycleOwner(
                when {
                    // Out of sight it first loads what it shows, and then stops listening until the finger brings it.
                    peeking -> if (inSight || !settled) Lifecycle.State.STARTED else Lifecycle.State.CREATED
                    page == nav.current || page == TopLevel.Dashboard -> Lifecycle.State.RESUMED
                    else -> Lifecycle.State.CREATED // left by a tap: stopped while it fades, as NavDisplay does with its own
                },
            )
            CompositionLocalProvider(LocalLifecycleOwner provides owner, LocalPeeking provides peeking, LocalFrozenMotion provides (peeking || LocalFrozenMotion.current)) {
                Box(
                    Modifier.fillMaxSize().graphicsLayer {
                        translationX = if (peeking) slide.besideX(side) else slide.x(page)
                        // While they move, each screen is drawn once and its picture is moved, not painted again on every frame.
                        compositingStrategy = if (slide.moving && (!peeking || inSight)) CompositingStrategy.Offscreen else CompositingStrategy.Auto
                    }
                        .then(if (peeking) Modifier.clearAndSetSemantics {} else Modifier),
                ) { screens.getValue(page)() }
            }
        }
        // Games starts when the slide lands: until then, only the night its opening begins with.
        if (peek == BarDestination.Games && current) Box(Modifier.fillMaxSize().graphicsLayer { translationX = slide.besideX(if (slide.offset < 0f) 1 else -1) }.background(Tokens.Night))
    }
}

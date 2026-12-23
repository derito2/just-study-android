package com.dero.juststudykorean.ui.navigation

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
import com.dero.juststudykorean.ui.theme.Tokens
import com.dero.juststudykorean.ui.theme.reduceMotion

/**
 * The app's screens. A destination's root is a [PagesScene]: it draws the current one and, during a slide, its neighbour
 * beside it. NavDisplay knows nothing of the slide: the scene stays equal, so nothing pauses, resumes or is made again.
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
    if (tab != nav.current && peek?.target == tab) return // left by a tap and still fading: it is the neighbour now
    Box(Modifier.fillMaxSize()) {
        for (page in listOfNotNull(tab, peek?.target?.takeIf { tab == nav.current })) key(page) {
            val peeking = page != tab
            val owner = rememberLifecycleOwner(
                when {
                    peeking -> Lifecycle.State.STARTED
                    page == nav.current || page == TopLevel.Dashboard -> Lifecycle.State.RESUMED
                    else -> Lifecycle.State.CREATED // left by a tap: stopped while it fades, as NavDisplay does with its own
                },
            )
            CompositionLocalProvider(LocalLifecycleOwner provides owner, LocalPeeking provides peeking) {
                Box(
                    Modifier.fillMaxSize().graphicsLayer {
                        translationX = if (peeking) slide.peekX() else slide.x(page)
                        // While they move, each screen is drawn once and its picture is moved, not painted again on every frame.
                        compositingStrategy = if (slide.moving) CompositingStrategy.Offscreen else CompositingStrategy.Auto
                    }
                        .then(if (peeking) Modifier.clearAndSetSemantics {} else Modifier),
                ) { screens.getValue(page)() }
            }
        }
        // Games starts when the slide lands: until then, only the night its opening begins with.
        if (peek == BarDestination.Games && tab == nav.current) Box(Modifier.fillMaxSize().graphicsLayer { translationX = slide.peekX() }.background(Tokens.Night))
    }
}

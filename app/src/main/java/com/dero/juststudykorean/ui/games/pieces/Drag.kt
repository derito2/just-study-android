package com.dero.juststudykorean.ui.games.pieces

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import com.dero.juststudykorean.ui.theme.Motion
import com.dero.juststudykorean.ui.theme.reduceMotion
import kotlinx.coroutines.launch

/**
 * GA-04: the places a piece can be dropped on (a slot by its index, a bin, the tray: [TRAY]) and the one under the piece
 * being dragged ([over]), whose border turns `brand`. Tapping keeps working as before; dragging is only another way.
 */
class DragBoard {
    private val targets = mutableStateMapOf<Int, Rect>()
    var over by mutableStateOf<Int?>(null)
        private set

    internal fun place(key: Int, bounds: Rect) { targets[key] = bounds }
    internal fun hover(point: Offset?) { over = point?.let { p -> targets.entries.firstOrNull { it.value.contains(p) }?.key } }

    companion object { const val TRAY = -1 }
}

@Composable
fun rememberDragBoard() = remember { DragBoard() }

/** This layout is a drop place of [board] with [key]. */
fun Modifier.dropTarget(board: DragBoard, key: Int): Modifier = onGloballyPositioned { board.place(key, it.boundsInRoot()) }

/**
 * A piece that can be dragged: while dragged it grows to 1.06 with an 8 dp shadow and the place under its centre is
 * [DragBoard.over]; dropped there, [onDrop] gets that place; dropped anywhere else it flies back (`Fly`).
 */
@Composable
fun Modifier.draggablePiece(board: DragBoard, enabled: Boolean, onDrop: (target: Int) -> Unit): Modifier {
    val x = remember { Animatable(0f) }
    val y = remember { Animatable(0f) }
    var dragging by remember { mutableStateOf(false) }
    var home by remember { mutableStateOf(Rect.Zero) }
    val scope = rememberCoroutineScope()
    val still = LocalFrozenMotion.current || reduceMotion()
    fun back() = scope.launch {
        if (still) { x.snapTo(0f); y.snapTo(0f) } else { launch { x.animateTo(0f, Motion.Fly) }; y.animateTo(0f, Motion.Fly) }
    }
    return this
        .zIndex(if (dragging || x.value != 0f || y.value != 0f) 1f else 0f)
        .onGloballyPositioned { home = it.boundsInRoot() }
        .graphicsLayer {
            translationX = x.value; translationY = y.value
            if (dragging) { scaleX = 1.06f; scaleY = 1.06f; shadowElevation = 8.dp.toPx(); shape = RoundedCornerShape(12.dp) }
        }
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            detectDragGestures(
                onDragStart = { dragging = true },
                onDrag = { change, amount ->
                    change.consume()
                    scope.launch { x.snapTo(x.value + amount.x); y.snapTo(y.value + amount.y) }
                    board.hover(home.center + Offset(x.value + amount.x, y.value + amount.y))
                },
                onDragEnd = {
                    val target = board.over
                    board.hover(null)
                    dragging = false
                    if (target != null) { scope.launch { x.snapTo(0f); y.snapTo(0f) }; onDrop(target) } else back()
                },
                onDragCancel = { board.hover(null); dragging = false; back() },
            )
        }
}

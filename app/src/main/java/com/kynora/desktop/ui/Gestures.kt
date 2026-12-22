package com.kynora.desktop.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.*

private enum class Press { TAP, DRAG, CANCEL }

/**
 * Toque/clique, arraste, toque longo e botão direito num só detector.
 * onContext recebe a posição local, em pixels.
 */
@Composable
fun Modifier.desktopGestures(
    onTap: () -> Unit,
    onContext: (Offset) -> Unit,
    onDrag: ((Offset) -> Unit)? = null,
    onDragEnd: () -> Unit = {},
): Modifier {
    val tap by rememberUpdatedState(onTap)
    val context by rememberUpdatedState(onContext)
    val drag by rememberUpdatedState(onDrag)
    val dragEnd by rememberUpdatedState(onDragEnd)
    return pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown()
            down.consume()
            if (currentEvent.buttons.isSecondaryPressed) {
                context(down.position)
                waitForUpOrCancellation()?.consume()
                return@awaitEachGesture
            }
            var total = Offset.Zero
            val first = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                var result: Press? = null
                while (result == null) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                    if (change == null || (drag == null && change.isConsumed)) {
                        result = Press.CANCEL
                    } else {
                        total += change.positionChange()
                        if (drag != null || !change.pressed) change.consume()
                        if (!change.pressed) result = Press.TAP
                        else if (total.getDistance() > viewConfiguration.touchSlop) result = Press.DRAG
                    }
                }
                result
            }
            if (first == Press.TAP) tap()
            if (first == Press.TAP || first == Press.CANCEL) return@awaitEachGesture
            if (first == null) context(down.position)
            var dragging = first == Press.DRAG
            if (dragging) drag?.invoke(total)
            while (true) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                val delta = change.positionChange()
                if (drag != null || !change.pressed) change.consume()
                if (!change.pressed) break
                total += delta
                if (dragging) {
                    drag?.invoke(delta)
                } else if (drag != null && total.getDistance() > viewConfiguration.touchSlop) {
                    dragging = true
                    drag?.invoke(total)
                }
            }
            if (dragging) dragEnd()
        }
    }
}

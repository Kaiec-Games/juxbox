package com.kaiec.juxbox.games.arcade

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Fires on finger *down* (not on release like clickable), so reaction games feel instant.
 * Every zone gets its own pointer stream, so several players can press at the same time.
 */
fun Modifier.onTouchDown(key: Any = Unit, onDown: (Offset) -> Unit): Modifier = pointerInput(key) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        onDown(down.position)
    }
}

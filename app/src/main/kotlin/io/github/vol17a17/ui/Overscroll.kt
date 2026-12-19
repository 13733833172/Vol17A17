package io.github.vol17a17.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs
import kotlin.math.sign
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Owns the capsule's overscroll translation. Dragging directly writes [value]
 * from the pointer event loop (a restricted suspension context, so it must not
 * call other suspend functions there); release runs the AOSP spring-back.
 */
internal class OverscrollState(private val scope: CoroutineScope) {
    var value by mutableFloatStateOf(0f)
    private var job: Job? = null

    fun setDrag(offset: Float) {
        job?.cancel()
        job = null
        value = offset
    }

    fun release() {
        job?.cancel()
        job = scope.launch {
            animate(
                initialValue = value,
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.6f, stiffness = 800f),
            ) { current, _ -> value = current }
        }
    }
}

/**
 * Replicates AOSP VolumeDialogOverscrollViewModel: at the min/max volume, drag
 * movement beyond the limit translates the whole capsule, with a 3:1 finger
 * ratio and a 56dp maximum deviation, then springs back.
 */
internal fun Modifier.overscrollGestureModifier(
    enabled: Boolean,
    state: CapsuleState,
    overscroll: OverscrollState,
    maxDeviationPx: Float,
): Modifier {
    if (!enabled) return this
    val interpolator = CubicBezierEasing(0.15f, 0f, 0.20f, 1f)
    return pointerInput(maxDeviationPx) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var lastDirection = 0f
            var limitStartY: Float? = null
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id }
                if (change == null) {
                    overscroll.release()
                    break
                }
                if (!change.pressed) {
                    overscroll.release()
                    break
                }
                val direction = when {
                    state.volume <= state.min -> 1f
                    state.volume >= state.max -> -1f
                    else -> 0f
                }
                if (direction == 0f) {
                    lastDirection = 0f
                    limitStartY = null
                    if (overscroll.value != 0f) overscroll.setDrag(0f)
                    continue
                }
                if (limitStartY == null || direction != lastDirection) {
                    limitStartY = change.position.y
                    lastDirection = direction
                    if (overscroll.value != 0f) overscroll.setDrag(0f)
                    continue
                }
                val raw = (change.position.y - limitStartY) / 3f
                val sameDirection = (direction > 0f && raw > 0f) || (direction < 0f && raw < 0f)
                val target = if (sameDirection) {
                    sign(raw) * maxDeviationPx *
                        interpolator.transform((abs(raw) / maxDeviationPx).coerceIn(0f, 1f))
                } else {
                    0f
                }
                overscroll.setDrag(target)
            }
        }
    }
}

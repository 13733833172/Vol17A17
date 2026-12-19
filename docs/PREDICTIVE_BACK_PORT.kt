/*
 * Standalone port of the Android 17 SystemUI predictive-back physics for:
 *   1. the full (Compose) volume panel, which is a bottom sheet; and
 *   2. the media-output dialog, which is a separate floating SystemUIDialog.
 *
 * Source formulas/constants were read from AOSP android-17.0.0_r1 (Apache-2.0):
 *   packages/SystemUI/animation/src/com/android/systemui/animation/back/
 *       BottomsheetBackAnimationSpec.kt
 *       BackAnimationSpec.kt
 *       BackTransformation.kt
 *       OnBackAnimationCallbackExtension.kt
 *       FlingOnBackAnimationCallback.kt
 *   packages/SystemUI/compose/features/src/com/android/systemui/statusbar/phone/
 *       SystemUIDialogFactoryExt.kt
 *       EdgeToEdgeDialogDelegate.kt
 *   packages/SystemUI/src/com/android/systemui/util/Dialog.kt
 *   packages/SystemUI/src/com/android/systemui/statusbar/phone/DialogDelegate.kt
 *   packages/SystemUI/src/com/android/systemui/media/dialog/MediaOutputDialogDelegate.kt
 *   packages/SystemUI/src/com/android/systemui/volume/ui/navigation/VolumeNavigator.kt
 *
 * AOSP is licensed under Apache License 2.0. Keep this notice if you copy this into
 * the GPL-3.0 app and list AOSP in THIRD_PARTY_NOTICES.md.
 *
 * Optional dependency for the exact commit fling (without it replace flingProgress()
 * with a Compose spring/tween):
 *   implementation("androidx.dynamicanimation:dynamicanimation:1.0.0")
 *
 * Key AOSP facts reproduced here:
 *  - Bottom sheet: scale ONLY. minScale = 1 - 48dp / screenWidthPx.
 *    scale = 1 - BACK_GESTURE(progress) * (1 - minScale).
 *    Pivot is BOTTOM_CENTER. No translationX/Y, no alpha, no radius/dim animation,
 *    and swipeEdge is ignored (left and right edges behave identically).
 *  - Floating surface (media output): scale 0.9, 8dp margins, BACK_GESTURE for
 *    scale and X, LINEAR for Y, translationX sign mirrors the swipe edge
 *    (+1 for EDGE_LEFT, -1 for EDGE_RIGHT), translationY follows touchY delta.
 *    Pivot is the view default (center); no alpha/radius/dim animation.
 *  - Commit: SystemUI flings the progress with FlingAnimation, friction 6, from
 *    the release progress with the tracked velocity (progress * 100 scale), then
 *    calls dialog.dismiss(). With no progress event (e.g. hardware Back) it
 *    dismisses immediately.
 *  - Cancel: SystemUI's Dialog helper has no onBackCancelled override in r1.
 *    This port restores progress to 0 with a spring so the sheet cannot remain
 *    stuck half-scaled. Keep that restoration.
 */

package io.github.vol17a17.ui.back

import android.os.SystemClock
import android.util.DisplayMetrics
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.animation.Interpolator
import android.view.animation.PathInterpolator
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.dynamicanimation.animation.FlingAnimation
import androidx.dynamicanimation.animation.FloatValueHolder
import java.util.concurrent.CancellationException
import kotlin.coroutines.resume
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine

/** Exact values used by AOSP SystemUI. */
object SystemUiBackPhysics {
    /** com.android.app.animation.Interpolators.BACK_GESTURE */
    val BACK_GESTURE: Interpolator = PathInterpolator(0.1f, 0.1f, 0f, 1f)

    /** BottomsheetBackAnimationSpec.MAX_SCALE_DELTA_DP */
    const val BOTTOM_SHEET_MAX_SCALE_DELTA_DP = 48f

    /** BackAnimationSpecForSysUi.floatingSystemSurfacesForSysUi parameters. */
    const val FLOATING_MIN_SCALE = 0.9f
    const val FLOATING_MAX_MARGIN_DP = 8f

    fun bottomSheetMinScale(displayMetrics: DisplayMetrics): Float {
        val deltaPx = BOTTOM_SHEET_MAX_SCALE_DELTA_DP * displayMetrics.density
        return 1f - deltaPx / displayMetrics.widthPixels
    }

    /** AOSP: 1 - ratioScale * (1 - minScale), ratioScale = BACK_GESTURE(progress). */
    fun bottomSheetScale(progress: Float, displayMetrics: DisplayMetrics): Float {
        val p = progress.coerceIn(0f, 1f)
        val ratioScale = BACK_GESTURE.getInterpolation(p)
        return 1f - ratioScale * (1f - bottomSheetMinScale(displayMetrics))
    }

    fun floatingMaxTranslationX(displayMetrics: DisplayMetrics): Float {
        val byScale = (displayMetrics.widthPixels -
            displayMetrics.widthPixels * FLOATING_MIN_SCALE) / 2f
        return byScale - FLOATING_MAX_MARGIN_DP * displayMetrics.density
    }

    fun floatingMaxTranslationY(displayMetrics: DisplayMetrics): Float {
        val byScale = (displayMetrics.heightPixels -
            displayMetrics.heightPixels * FLOATING_MIN_SCALE) / 2f
        return byScale - FLOATING_MAX_MARGIN_DP * displayMetrics.density
    }

    /**
     * BackAnimationSpec.createFloatingSurfaceAnimationSpec().
     *
     * AOSP takes initialY from BackEvent.touchY in onBackStarted. Compose's
     * PredictiveBackHandler exposes only progress events, so the caller passes the
     * first progress event's touchY as initialTouchY (a negligible difference), or
     * use a platform OnBackAnimationCallback if the exact start Y is required.
     */
    fun floatingTransform(
        progress: Float,
        touchY: Float,
        initialTouchY: Float,
        swipeEdge: Int,
        displayMetrics: DisplayMetrics,
    ): BackTransform {
        val p = progress.coerceIn(0f, 1f)
        val ratioTranslateX = BACK_GESTURE.getInterpolation(p)
        val progressY = (touchY - initialTouchY) / displayMetrics.heightPixels
        val direction = when (swipeEdge) {
            BackEventCompat.EDGE_LEFT -> 1f
            BackEventCompat.EDGE_RIGHT -> -1f
            else -> 0f
        }
        return BackTransform(
            translationX = ratioTranslateX * direction *
                floatingMaxTranslationX(displayMetrics),
            translationY = progressY * floatingMaxTranslationY(displayMetrics),
            scale = 1f - ratioTranslateX * (1f - FLOATING_MIN_SCALE),
        )
    }
}

data class BackTransform(
    val translationX: Float = 0f,
    val translationY: Float = 0f,
    val scale: Float = 1f,
)

@Stable
class PredictiveBackState internal constructor() {
    var progress by mutableFloatStateOf(0f)
        internal set

    var touchY by mutableFloatStateOf(0f)
        internal set

    var initialTouchY by mutableFloatStateOf(Float.NaN)
        internal set

    var swipeEdge by mutableIntStateOf(BackEventCompat.EDGE_NONE)
        internal set
}

private const val VELOCITY_SCALE = 100f
private const val FLING_FRICTION = 6f

/**
 * Installs one predictive-back handler and keeps the raw progress plus the fields
 * needed by the floating spec. Only one of the two handlers in FullPanel should be
 * enabled at a time (bottom-sheet handler when the panel is showing; floating
 * handler while the media-output subpage is showing).
 */
@Composable
fun rememberPredictiveBackState(
    enabled: Boolean,
    onCommit: () -> Unit,
): PredictiveBackState {
    val state = remember { PredictiveBackState() }
    val scope = rememberCoroutineScope()
    val commit by rememberUpdatedState(onCommit)

    PredictiveBackHandler(enabled = enabled) { events ->
        state.initialTouchY = Float.NaN
        val velocityTracker = VelocityTracker.obtain()
        var downTime = 0L

        try {
            events.collect { event ->
                val time = if (event.frameTimeMillis > 0L) {
                    event.frameTimeMillis
                } else {
                    SystemClock.uptimeMillis()
                }
                if (state.initialTouchY.isNaN()) {
                    state.initialTouchY = event.touchY
                    downTime = time
                }
                state.touchY = event.touchY
                state.swipeEdge = event.swipeEdge
                state.progress = event.progress.coerceIn(0f, 1f)

                // FlingOnBackAnimationCallback feeds progress*100 into VelocityTracker.
                val movement = MotionEvent.obtain(
                    downTime,
                    time,
                    MotionEvent.ACTION_MOVE,
                    state.progress * VELOCITY_SCALE,
                    0f,
                    0,
                )
                velocityTracker.addMovement(movement)
                movement.recycle()
            }

            // Gesture committed: continue progress with the official fling, then dismiss.
            velocityTracker.computeCurrentVelocity(1000)
            val startVelocity = velocityTracker.xVelocity
            var lastProgress = state.progress
            if (lastProgress > 0f || startVelocity > 0f) {
                flingProgress(
                    from = lastProgress * VELOCITY_SCALE,
                    velocity = startVelocity,
                ) { value ->
                    lastProgress = (value / VELOCITY_SCALE).coerceIn(0f, 1f)
                    state.progress = lastProgress
                }
            }
            state.progress = lastProgress
            commit()
        } catch (cancelled: CancellationException) {
            // Gesture cancelled. SystemUI r1 has no onBackCancelled body here, but
            // restoring avoids leaving the sheet compensated forever.
            scope.launch {
                animate(
                    initialValue = state.progress,
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 1f, stiffness = 500f),
                ) { value, _ -> state.progress = value }
            }
            throw cancelled
        } finally {
            velocityTracker.recycle()
        }
    }

    return state
}

private suspend fun flingProgress(
    from: Float,
    velocity: Float,
    onUpdate: (Float) -> Unit,
) {
    suspendCancellableCoroutine<Unit> { continuation ->
        val fling = FlingAnimation(FloatValueHolder())
            .setStartValue(from)
            .setFriction(FLING_FRICTION)
            .setStartVelocity(velocity)
            .setMinValue(0f)
            .setMaxValue(VELOCITY_SCALE)
        fling.addUpdateListener { _, value, _ -> onUpdate(value) }
        fling.addEndListener { _, _, _, _ ->
            if (continuation.isActive) {
                continuation.resume(Unit)
            }
        }
        continuation.invokeOnCancellation { fling.cancel() }
        fling.start()
    }
}

/**
 * The full volume panel: scale only, bottom-center pivot, no alpha/translation.
 *
 * Usage:
 *   val back = rememberPredictiveBackState(enabled = !dismissing) { dismiss(false) }
 *   Box(Modifier.align(Alignment.BottomCenter).bottomSheetBackScale(back) ...)
 *
 * Delete any alpha/translationY driven by back progress for the panel. Keep the
 * ordinary show/exit animation separate (see report: AOSP uses the Material
 * "Animation.Design.BottomSheetDialog" window slide for normal show/dismiss).
 */
@Composable
fun Modifier.bottomSheetBackScale(state: PredictiveBackState): Modifier {
    val displayMetrics = LocalView.current.resources.displayMetrics
    return graphicsLayer {
        val scale = SystemUiBackPhysics.bottomSheetScale(state.progress, displayMetrics)
        // AOSP ScalePivotPosition.BOTTOM_CENTER: pivotX = width/2, pivotY = height.
        transformOrigin = TransformOrigin(0.5f, 1f)
        scaleX = scale
        scaleY = scale
    }
}

/**
 * The media-output subpage, if kept as an in-panel Compose overlay. The official
 * implementation is a separate centered SystemUIDialog and uses the floating spec.
 * No alpha fade, no dim fade, pivot stays at the default center.
 *
 *   val mediaBack = rememberPredictiveBackState(
 *       enabled = !dismissing && state.mediaOutputOpen,
 *   ) { state.mediaOutputOpen = false }
 *   MediaOutputPopup(modifier = Modifier.floatingBackTransform(mediaBack))
 */
@Composable
fun Modifier.floatingBackTransform(state: PredictiveBackState): Modifier {
    val displayMetrics = LocalView.current.resources.displayMetrics
    return graphicsLayer {
        val initialY = if (state.initialTouchY.isNaN()) {
            state.touchY
        } else {
            state.initialTouchY
        }
        val transform = SystemUiBackPhysics.floatingTransform(
            progress = state.progress,
            touchY = state.touchY,
            initialTouchY = initialY,
            swipeEdge = state.swipeEdge,
            displayMetrics = displayMetrics,
        )
        translationX = transform.translationX
        translationY = transform.translationY
        scaleX = transform.scale
        scaleY = transform.scale
    }
}

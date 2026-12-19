package io.github.vol17a17.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.ceil

/**
 * Hosts the compact capsule and its AOSP show/hide animation:
 * translationX = lerp(width, 0, fraction), alpha = ceil(fraction), with
 * SpringForce(stiffness = 700F, dampingRatio = 0.9F).
 */
@Composable
fun CapsuleOverlay(
    state: CapsuleState,
    visible: Boolean,
    onHidden: () -> Unit,
    onVolumeChange: (Int) -> Unit,
    onRingerModeChange: (Int) -> Unit,
    onOpenFullPanel: () -> Unit,
    onInteraction: () -> Unit = {},
    modifier: Modifier = Modifier,
    adaptive: Boolean = true,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        val spec = spring<Float>(
            dampingRatio = 0.9f,
            stiffness = 700f,
            visibilityThreshold = 0.01f,
        )
        if (visible) {
            progress.animateTo(1f, spec)
        } else {
            progress.animateTo(0f, spec)
            onHidden()
        }
    }
    Box(
        modifier
            .fillMaxSize()
            .graphicsLayer {
                translationX = (1f - progress.value) * size.width
                alpha = ceil(progress.value)
            }
    ) {
        VolumeCapsule(
            state = state,
            onVolumeChange = onVolumeChange,
            onRingerModeChange = onRingerModeChange,
            onOpenFullPanel = onOpenFullPanel,
            onInteraction = onInteraction,
            modifier = Modifier.fillMaxSize(),
            adaptive = adaptive,
        )
    }
}

package io.github.vol17a17.ui

import android.animation.Animator
import android.animation.ArgbEvaluator
import android.content.res.Configuration
import android.animation.AnimatorListenerAdapter
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.view.View
import android.widget.ImageView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import io.github.vol17a17.A17Haptics
import io.github.vol17a17.VolLog
import com.airbnb.lottie.LottieAnimationView
import com.airbnb.lottie.LottieDrawable
import com.airbnb.lottie.LottieProperty
import com.airbnb.lottie.SimpleColorFilter
import com.airbnb.lottie.model.KeyPath
import com.airbnb.lottie.value.LottieValueCallback
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalSlider
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.vol17a17.Prefs
import io.github.vol17a17.WorkshopStyleResolver
import io.github.vol17a17.R
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

private val OpenEasing = CubicBezierEasing(0.05f, 0.70f, 0.10f, 1.00f)
private val CloseEasing = CubicBezierEasing(0.20f, 0.00f, 0.00f, 1.00f)

/**
 * The Android 17 compact volume capsule, laid out for an 80dp x 466dp window:
 * the capsule itself is 60dp wide and the slider's vertical center sits at
 * 281dp from the window top, leaving room for the ringer drawer to expand
 * upward without moving the slider.
 */
@Composable
fun VolumeCapsule(
    state: CapsuleState,
    onVolumeChange: (Int) -> Unit,
    onRingerModeChange: (Int) -> Unit,
    onOpenFullPanel: () -> Unit,
    onInteraction: () -> Unit = {},
    modifier: Modifier = Modifier,
    adaptive: Boolean = true,
) {
    val cs = MaterialTheme.colorScheme
    val drawerProgress by animateFloatAsState(
        targetValue = if (state.drawerOpen) 1f else 0f,
        // A17 MotionLayout volume_dialog_ringer_open/close: 400ms, not a spring.
        animationSpec = tween(
            durationMillis = 400,
            easing = if (state.drawerOpen) {
                CubicBezierEasing(0.05f, 0.70f, 0.10f, 1f)
            } else {
                CubicBezierEasing(0.20f, 0f, 0f, 1f)
            },
        ),
        label = "ringerDrawer",
    )
    val landscapeConfig = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val topmostModeSelected = state.ringerModes.firstOrNull() == state.ringerMode
    val outerRadiusProgress = if (topmostModeSelected) 0f else drawerProgress
    val context = LocalContext.current
    val workshopStyle = remember(context) { WorkshopStyleResolver.activeStyle(context) }
    val capsuleWidth = workshopStyle?.shapes?.get("capsuleWidthDp") ?: 60f
    val capsuleCorner = workshopStyle?.shapes?.get("capsuleCornerRadiusDp") ?: 30f
    val sliderWidth = workshopStyle?.shapes?.get("sliderWidthDp") ?: 40f
    val sliderHeightToken = workshopStyle?.shapes?.get("sliderHeightDp") ?: 254f
    val drawerGrow = 48f * state.ringerModes.size + 12f - capsuleWidth
    val a17VolumeColors = LocalA17VolumeColors.current
    val backdrop = state.backdrop
    val useBackdrop = panelBlurEnabled(context) && backdrop != null
    val backdropImage = remember(backdrop) { if (useBackdrop) backdrop?.asImageBitmap() else null }
    val backdropOffset = IntOffset(-state.backdropOffsetX, -state.backdropOffsetY)
    // A17's compact capsule does blur, but the blurred wallpaper is mostly
    // covered by the pale/dark surfaceEffect0 tint (alpha .5): the color is
    // subtle, and more noticeable in dark UI. The capsule receives a stronger
    // blur snapshot than the full panel so it keeps that covered look instead
    // of showing saturated rainbow bands.
    val compactBackground = a17CompactVolumeBackground(
        colors = a17VolumeColors,
        surface = cs.surface,
        blurFeatureEnabled = Prefs.devBlur(context),
        blurRendered = useBackdrop,
    )
    // Live system blur (BackgroundBlurDrawable) uses the source-accurate
    // surfaceEffect0 alpha 0.5. Only the snapshot fallback needs an adaptive
    // alpha because it lacks A17's system backdrop darkening.
    var systemBlurActive by remember { mutableStateOf(false) }
    // A17 source uses surfaceEffect0 @ 0.50, but on saturated solid-color
    // backdrops the capsule outer tint was visibly too transparent in both
    // light and dark. Use one shared, stronger MD3 mask for both themes so
    // the capsule is equally legible in light and dark (no dark-only tweak).
    val maskAlpha = 0.80f
    val compactMask = if (useBackdrop) {
        compactBackground.copy(alpha = maskAlpha)
    } else {
        compactBackground
    }
    val overscrollEnabled = Prefs.devOverscroll(context)
    val overscrollScope = rememberCoroutineScope()
    val overscrollState = remember { OverscrollState(overscrollScope) }
    val density = LocalDensity.current
    val maxDeviationPx = with(density) { 56.dp.toPx() }
    val iconRes = streamIconRes(state.stream, state.volume, state.min, state.max, state.ringerMode)
    val sliderLabel = stringResource(streamLabelRes(state.stream))
    val tuneLabel = stringResource(R.string.volume_settings)
    val hapticContext = LocalContext.current
    val drawerScope = rememberCoroutineScope()
    var lastRingerClickMillis by remember { mutableLongStateOf(0L) }
    val onRingerButtonClick: (Int) -> Unit = { mode ->
        val now = System.currentTimeMillis()
        if (now - lastRingerClickMillis >= 400L) {
            lastRingerClickMillis = now
            VolLog.i(
                "Ringer",
                "click mode=$mode current=${state.ringerMode} drawer=${state.drawerOpen}",
            )
            // AOSP resets the dismiss timeout for every ringer click, including
            // clicking the already-selected mode.
            onInteraction()
            if (state.drawerOpen) {
                if (mode != state.ringerMode) {
                    A17Haptics.ringerMode(hapticContext, mode)
                    onRingerModeChange(mode)
                }
                // Same close timing for a new mode and the already-selected mode.
                drawerScope.launch {
                    delay(300L)
                    state.drawerOpen = false
                }
            } else {
                // A17 only changes ringer mode when clicking an unselected
                // button while the drawer is already open.
                state.drawerOpen = true
            }
        }
    }
    val sliderColors = SliderDefaults.colors(
        activeTickColor = cs.surfaceContainerHighest,
        inactiveTrackColor = cs.surfaceContainerHighest,
        disabledActiveTickColor = cs.surfaceContainerHighest,
        disabledInactiveTrackColor = cs.surfaceContainerHighest,
    )
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .graphicsLayer { translationY = overscrollState.value }
    ) {
        val availableHeight = maxHeight
        val sliderHeight: Dp
        val sliderTop: Dp
        if (adaptive) {
            val minSlider = 72.dp
            val verticalMargin = ((availableHeight - minSlider) / 2f).coerceIn(0.dp, 124.dp)
            sliderHeight = (availableHeight - verticalMargin * 2f)
                .coerceIn(minSlider, sliderHeightToken.dp)
            sliderTop = (availableHeight - sliderHeight) / 2f
        } else {
            sliderHeight = sliderHeightToken.dp
            sliderTop = 154.dp
        }
        val horizontalDrawer = if (adaptive) sliderTop < 154.dp else landscapeConfig
        // In landscape the ringer drawer background ends at sliderTop + 2dp.
        // Keep the slider's maximum (thumb/track top) below it instead of
        // changing the ringer layer order or geometry again.
        val maxVolumeTopInset = if (horizontalDrawer) 8.dp else 0.dp
        val liveBlur = useBackdrop && !horizontalDrawer && Prefs.useSystemBlur(context)
        if (liveBlur) {
            val unionTop = (sliderTop - 58.dp) - (drawerGrow * drawerProgress).dp
            val unionBottom = sliderTop + sliderHeight + 58.dp
            AndroidView(
                factory = { ctx ->
                    View(ctx).apply {
                        isClickable = false
                        isFocusable = false
                        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    }
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 8.dp)
                    .offset(y = unionTop)
                    .width(capsuleWidth.dp)
                    .height((unionBottom - unionTop).coerceAtLeast(1.dp)),
                update = { view ->
                    val ok = SystemBackdropBlur.attach(
                        view = view,
                        blurRadiusPx = with(density) {
                            panelBlurRadiusDp(context, 23f).dp.roundToPx()
                        },
                        topRadiusPx = with(density) {
                            (capsuleCorner - 18f * outerRadiusProgress)
                                .coerceAtLeast(0f).dp.toPx()
                        },
                        bottomRadiusPx = with(density) { capsuleCorner.dp.toPx() },
                        onResult = { systemBlurActive = it },
                    )
                    systemBlurActive = ok
                },
            )
        }

        // One unified capsule silhouette: the body, the ringer drawer and the
        // landscape ringer extension are clipped as a single union, so the
        // blurred snapshot and the A17 surfaceEffect0 tint are drawn exactly
        // once. Separate per-part backgrounds caused a doubled overlay where
        // they overlapped and left the ringer part unblurred when its own
        // local draw origin was used.
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    val right = size.width - 8.dp.toPx()
                    val left = right - capsuleWidth.dp.toPx()
                    val bodyRect = Rect(
                        left = left,
                        top = (sliderTop - 28.dp).toPx(),
                        right = right,
                        bottom = (sliderTop + sliderHeight + 58.dp).toPx(),
                    )
                    val bodyPath = Path().apply {
                        addRoundRect(
                            RoundRect(
                                rect = bodyRect,
                                topLeft = CornerRadius.Zero,
                                topRight = CornerRadius.Zero,
                                bottomRight = CornerRadius(capsuleCorner.dp.toPx()),
                                bottomLeft = CornerRadius(capsuleCorner.dp.toPx()),
                            )
                        )
                    }
                    val corner = CornerRadius(
                        (capsuleCorner - 18f * outerRadiusProgress)
                            .coerceAtLeast(0f).dp.toPx()
                    )
                    val ringerRect = if (horizontalDrawer) {
                        val width = (capsuleWidth + 96f * drawerProgress).dp.toPx()
                        Rect(
                            left = right - width,
                            top = (sliderTop - 58.dp).toPx(),
                            right = right,
                            bottom = (sliderTop + 2.dp).toPx(),
                        )
                    } else {
                        val height = (capsuleWidth + drawerGrow * drawerProgress).dp.toPx()
                        val top = (sliderTop - 58.dp).toPx() -
                            (drawerGrow * drawerProgress).dp.toPx()
                        Rect(
                            left = left,
                            top = top,
                            right = right,
                            bottom = top + height,
                        )
                    }
                    val ringerPath = Path().apply {
                        addRoundRect(
                            RoundRect(
                                rect = ringerRect,
                                topLeft = corner,
                                topRight = corner,
                                bottomRight = corner,
                                bottomLeft = corner,
                            )
                        )
                    }
                    val silhouette = Path()
                    silhouette.op(bodyPath, ringerPath, PathOperation.Union)
                    clipPath(silhouette) {
                        if (!(liveBlur && systemBlurActive)) {
                            backdropImage?.let { image ->
                                drawImage(
                                    image = image,
                                    dstOffset = backdropOffset,
                                    dstSize = IntSize(image.width, image.height),
                                    filterQuality = FilterQuality.Low,
                                )
                            }
                        }
                        drawRect(compactMask)
                    }
                }
        )

        Box(
            Modifier
                .align(Alignment.TopEnd)
                // AOSP volume_dialog_window_margin = 12dp.
                .padding(end = 8.dp)
                .width(capsuleWidth.dp)
                .fillMaxHeight()
        ) {
            if (!horizontalDrawer) {
                // Ringer drawer. Buttons are stacked bottom-up like MotionLayout does
                // in the Android 17 volume dialog.
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = sliderTop - 154.dp)
                        .width(capsuleWidth.dp)
                        .height(154.dp)
                ) {
                    Column(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        state.ringerModes.forEach { mode ->
                            val selected = mode == state.ringerMode
                            val h = if (selected) 48.dp else (47f * drawerProgress).dp
                            val buttonAlpha = if (selected) 1f else drawerProgress
                            RingerButton(
                                mode = mode,
                                selected = selected,
                                onClick = { onRingerButtonClick(mode) },
                                modifier = Modifier
                                    .width(48.dp)
                                    .height(h)
                                    .alpha(buttonAlpha),
                            )
                        }
                    }
                }
            }

        // Layer 1 ends here: capsule body and ringer remain in their original
        // scope and at their original size.
        }
        if (horizontalDrawer) {
            // Layer 2: the landscape ringer sits behind the slider. These are
            // the exact CHG-35 modifiers at parent scope, so size and position
            // are unchanged.
            Row(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 14.dp)
                    .offset(y = sliderTop - 52.dp)
                    .height(48.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                state.ringerModes.forEach { mode ->
                    val selected = mode == state.ringerMode
                    val w = if (selected) 48.dp else (47f * drawerProgress).dp
                    val buttonAlpha = if (selected) 1f else drawerProgress
                    RingerButton(
                        mode = mode,
                        selected = selected,
                        onClick = { onRingerButtonClick(mode) },
                        modifier = Modifier
                            .width(w)
                            .height(48.dp)
                            .alpha(buttonAlpha),
                    )
                }
            }
        }
        // Layer 3: slider and tune button. Same outer geometry as layer 1.
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(end = 8.dp)
                .width(capsuleWidth.dp)
                .fillMaxHeight()
        ) {
            // Vertical slider: AOSP max 254dp; shrinks with the available height.
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = sliderTop + maxVolumeTopInset)
                    .width(52.dp)
                    .height(sliderHeight - maxVolumeTopInset)
                    .overscrollGestureModifier(
                        enabled = overscrollEnabled,
                        state = state,
                        overscroll = overscrollState,
                        maxDeviationPx = maxDeviationPx,
                    )
            ) {
                VolumeSlider(
                    value = state.volume.toFloat(),
                    valueRange = state.min.toFloat()..state.max.toFloat(),
                    isEnabled = true,
                    isVertical = true,
                    colors = sliderColors,
                    iconRes = iconRes,
                    iconSize = 20.dp,
                    trackSize = sliderWidth.dp,
                    contentDescription = sliderLabel,
                    onValueChanged = { value ->
                        onVolumeChange(value.roundToInt().coerceIn(state.min, state.max))
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Tune button: opens the full volume panel.
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = sliderTop + sliderHeight + 4.dp)
                    .width(48.dp)
                    .height(48.dp)
                    .clip(CircleShape)
                    .clickable(
                        role = Role.Button,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onOpenFullPanel,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.semantics {
                        contentDescription = tuneLabel
                    }
                ) {
                    TuneIcon(mediaPlaying = state.mediaPlaying)
                }
            }
        }
    }
}

@Composable
private fun HorizontalLandscapeCapsule(
    state: CapsuleState,
    drawerProgress: Float,
    onRingerButtonClick: (Int) -> Unit,
    sliderColors: SliderColors,
    iconRes: Int,
    sliderLabel: String,
    tuneLabel: String,
    compactBackground: Color,
    onVolumeChange: (Int) -> Unit,
    onOpenFullPanel: () -> Unit,
) {
    val ringerWidth = 48f + (state.ringerModes.size - 1).coerceAtLeast(0) * 48f * drawerProgress
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 48.dp, end = 12.dp),
        contentAlignment = Alignment.TopEnd,
    ) {
        Row(
            modifier = Modifier.height(56.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .height(56.dp)
                    .width(ringerWidth.dp)
                    .clip(RoundedCornerShape(28.dp)),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    state.ringerModes.forEach { mode ->
                        val selected = mode == state.ringerMode
                        RingerButton(
                            mode = mode,
                            selected = selected,
                            onClick = { onRingerButtonClick(mode) },
                            modifier = Modifier
                                .width(if (selected) 48.dp else (47f * drawerProgress).dp)
                                .height(48.dp)
                                .alpha(if (selected) 1f else drawerProgress),
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Row(
                modifier = Modifier
                    .height(56.dp)
                    .clip(RoundedCornerShape(28.dp)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VolumeSlider(
                    value = state.volume.toFloat(),
                    valueRange = state.min.toFloat()..state.max.toFloat(),
                    isEnabled = true,
                    isVertical = false,
                    colors = sliderColors,
                    iconRes = iconRes,
                    iconSize = 20.dp,
                    contentDescription = sliderLabel,
                    onValueChanged = { value ->
                        onVolumeChange(value.roundToInt().coerceIn(state.min, state.max))
                    },
                    modifier = Modifier
                        .width(296.dp)
                        .height(40.dp),
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(
                            role = Role.Button,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onOpenFullPanel,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.semantics { contentDescription = tuneLabel }) {
                        TuneIcon(mediaPlaying = state.mediaPlaying)
                    }
                }
            }
        }
    }
}

@Composable
private fun TuneIcon(mediaPlaying: Boolean) {
    val tint = MaterialTheme.colorScheme.primary.toArgb()
    // Recreate the AndroidView when the dynamic primary changes; this also
    // applies the current tint to the idle ic_tuner drawable reliably.
    key(tint) {
        AndroidView(
            // A17: the compact tuner button is 48dp with 4dp padding, so the
            // waveform fills 40dp.
            modifier = Modifier.size(40.dp),
            factory = { ctx ->
                AudioBarsView(ctx, tint).apply { updateMediaPlaying(mediaPlaying) }
            },
            update = {
                it.updateTint(tint)
                it.updateMediaPlaying(mediaPlaying)
            },
        )
    }
}

/**
 * Tune icon that swaps to the AOSP audio-bars Lottie animation while media is
 * playing. Mirrors VolumeDialogSettingsButtonViewModel's in -> playing loop ->
 * out -> idle sequence.
 */
private class AudioBarsView(
    context: Context,
    tint: Int,
) : LottieAnimationView(context) {
    private var tint: Int = tint
        set(value) {
            if (field == value) return
            field = value
            VolLog.i("Waveform", "tint=#${Integer.toHexString(value)}")
            idle?.setTint(value)
            applyLottieColor(value)
            invalidate()
        }
    private val idle: Drawable? = ContextCompat.getDrawable(context, R.drawable.ic_tuner)
        ?.mutate()
        ?.apply { setTint(tint) }
    private var current: Boolean? = null

    init {
        // Idle ic_tuner stays 24dp (AOSP ImageButton 48dp - 4dp padding);
        // Lottie's 168px source scales down to the 40dp view.
        scaleType = ImageView.ScaleType.CENTER_INSIDE
        setImageDrawable(idle)
        applyLottieColor(tint)
    }

    private fun applyLottieColor(color: Int) {
        addValueCallback(
            KeyPath("**"),
            LottieProperty.COLOR_FILTER,
            LottieValueCallback(SimpleColorFilter(color)),
        )
    }

    fun updateTint(color: Int) {
        tint = color
    }

    fun updateMediaPlaying(playing: Boolean) {
        if (current == playing) return
        val wasPlaying = current
        current = playing
        VolLog.i(
            "Waveform",
            "playing=$playing was=$wasPlaying tint=#${Integer.toHexString(tint)}",
        )
        removeAllAnimatorListeners()
        cancelAnimation()
        if (playing) {
            setImageDrawable(null)
            setAnimation(R.raw.audio_bars_in)
            applyLottieColor(tint)
            repeatCount = 0
            addAnimatorListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (current == true) {
                        setAnimation(R.raw.audio_bars_playing)
                        applyLottieColor(tint)
                        repeatCount = LottieDrawable.INFINITE
                        playAnimation()
                    }
                }
            })
            playAnimation()
        } else if (wasPlaying == true) {
            setAnimation(R.raw.audio_bars_out)
            applyLottieColor(tint)
            repeatCount = 0
            addAnimatorListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (current == false) {
                        setImageDrawable(idle)
                    }
                }
            })
            playAnimation()
        } else {
            setImageDrawable(idle)
        }
    }

    override fun onDetachedFromWindow() {
        removeAllAnimatorListeners()
        cancelAnimation()
        super.onDetachedFromWindow()
    }
}

@Composable
private fun RingerButton(
    mode: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val label = stringResource(ringerLabelRes(mode))
    val desc = stringResource(
        if (selected) R.string.ringer_mode_selected else R.string.ringer_mode,
        label,
    )
    // AOSP RingerButtonUiModel animations: corner radius 12dp <-> 20dp with
    // SpringForce(800F, 0.6), color with SpringForce(3800F, 1.0F).
    val radius by animateFloatAsState(
        targetValue = if (selected) 20f else 12f,
        animationSpec = spring(
            dampingRatio = 0.6f,
            stiffness = 800f,
            visibilityThreshold = 0.05f,
        ),
        label = "ringerRadius",
    )
    val colorFraction by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 1f,
            stiffness = 3800f,
            visibilityThreshold = 0.05f,
        ),
        label = "ringerColor",
    )
    val argb = remember { ArgbEvaluator() }
    val backgroundColor = Color(
        argb.evaluate(
            colorFraction.coerceIn(0f, 1f),
            cs.surfaceContainerHighest.toArgb(),
            cs.primary.toArgb(),
        ) as Int
    )
    val tint = Color(
        argb.evaluate(
            colorFraction.coerceIn(0f, 1f),
            cs.onSurface.toArgb(),
            cs.onPrimary.toArgb(),
        ) as Int
    )
    Box(
        modifier
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .semantics { contentDescription = desc },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                // AOSP volume_ringer_button is 48dp with volume_ringer_item_bg
                // inset 4dp -> visible 40dp; 12dp unselected / 20dp selected
                // corners. This is the vertical volume dialog (the horizontal
                // feature-flag variant uses the separate 8dp-inset drawable).
                // See docs/AOSP-VOLUME-DIMENSIONS.md.
                .padding(4.dp)
                .size(40.dp)
                .clip(RoundedCornerShape(radius.dp))
                .background(backgroundColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(ringerIconRes(mode)),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun VolumeSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    isEnabled: Boolean,
    isVertical: Boolean,
    colors: SliderColors,
    iconRes: Int?,
    iconSize: Dp,
    trackSize: Dp = if (isVertical) 40.dp else 32.dp,
    thumbSize: DpSize = if (isVertical) DpSize(52.dp, 4.dp) else DpSize(3.dp, 40.dp),
    contentDescription: String,
    onValueChanged: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onValueChangeFinished: () -> Unit = {},
) {
    val sliderState = rememberSliderState(value = value, steps = 0, trackRange = valueRange)
    val interactionSource = remember { MutableInteractionSource() }
    val debouncedValue by debouncedValueState(
        incomingValue = value,
        sliderState = sliderState,
        debounceDurationMillis = 100L,
        interactionSource = interactionSource,
    )
    // AOSP Slider: preserve animation velocity when external values arrive
    // consecutively; only snap when no animation is running.
    val animatable = remember { Animatable(debouncedValue) }
    val coroutineScope = rememberCoroutineScope()
    SideEffect {
        if (sliderState.isDragging) return@SideEffect
        if (animatable.targetValue != debouncedValue && sliderState.value != debouncedValue) {
            coroutineScope.launch {
                if (!animatable.isRunning) {
                    animatable.snapTo(sliderState.value)
                }
                animatable.animateTo(
                    targetValue = debouncedValue,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                ) {
                    sliderState.value = this.value
                }
            }
        }
    }
    val iconPainter: Painter? = if (iconRes != null) painterResource(iconRes) else null
    val track: @Composable (SliderState) -> Unit = { state ->
        SliderTrack(
            sliderState = state,
            colors = colors,
            isEnabled = isEnabled,
            isVertical = isVertical,
            trackSize = trackSize,
            activeTrackEndIcon = { iconsState ->
                if (iconPainter != null) {
                    SliderIcon(
                        icon = {
                            Icon(
                                painter = iconPainter,
                                contentDescription = null,
                                tint = LocalContentColor.current,
                                modifier = Modifier.size(iconSize),
                            )
                        },
                        isVisible = !iconsState.isInactiveTrackEndIconVisible,
                    )
                }
            },
            inactiveTrackEndIcon = { iconsState ->
                if (iconPainter != null) {
                    SliderIcon(
                        icon = {
                            Icon(
                                painter = iconPainter,
                                contentDescription = null,
                                tint = LocalContentColor.current,
                                modifier = Modifier.size(iconSize),
                            )
                        },
                        isVisible = iconsState.isInactiveTrackEndIconVisible,
                    )
                }
            },
        )
    }
    val thumb: @Composable (SliderState) -> Unit = { _ ->
        SliderDefaults.Thumb(
            interactionSource = interactionSource,
            isVertical = isVertical,
            enabled = isEnabled,
            colors = colors,
            thumbSize = thumbSize,
        )
    }

    Box(modifier.semantics { this.contentDescription = contentDescription }) {
        if (isVertical) {
            VerticalSlider(
                state = sliderState,
                onValueChange = { value ->
                    if (sliderState.isDragging) {
                        sliderState.value = value
                        coroutineScope.launch { animatable.snapTo(value) }
                    }
                    onValueChanged(value)
                },
                enabled = isEnabled,
                onValueChangeFinished = { onValueChangeFinished() },
                topToBottom = false,
                colors = colors,
                interactionSource = interactionSource,
                track = track,
                thumb = thumb,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Slider(
                state = sliderState,
                onValueChange = { value ->
                    if (sliderState.isDragging) {
                        sliderState.value = value
                        coroutineScope.launch { animatable.snapTo(value) }
                    }
                    onValueChanged(value)
                },
                enabled = isEnabled,
                onValueChangeFinished = { onValueChangeFinished() },
                colors = colors,
                interactionSource = interactionSource,
                track = track,
                thumb = thumb,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * AOSP Slider's 100ms post-drag debounce. After a drag ends, incoming model
 * values are held for 100ms so rapid late updates do not jerk the slider;
 * the latest incoming value is then applied.
 */
@Composable
private fun debouncedValueState(
    incomingValue: Float,
    sliderState: SliderState,
    debounceDurationMillis: Long,
    interactionSource: MutableInteractionSource,
): FloatState {
    val valueState = remember { mutableFloatStateOf(incomingValue) }
    var debounceStartTimestamp by remember { mutableLongStateOf(0L) }
    var debouncedValue by remember { mutableFloatStateOf(incomingValue) }
    val currentTimestamp = System.currentTimeMillis()
    val shouldDebounce =
        currentTimestamp - debounceStartTimestamp < debounceDurationMillis
    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Stop) {
                debounceStartTimestamp = System.currentTimeMillis()
                debouncedValue = sliderState.value
            }
        }
    }
    LaunchedEffect(shouldDebounce) {
        if (shouldDebounce) {
            delay(debounceDurationMillis)
            valueState.floatValue = incomingValue
        }
    }
    valueState.floatValue = if (shouldDebounce) debouncedValue else incomingValue
    return valueState
}

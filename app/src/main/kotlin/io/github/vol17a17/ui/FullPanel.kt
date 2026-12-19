package io.github.vol17a17.ui

import android.accessibilityservice.AccessibilityService
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.graphics.Bitmap
import android.graphics.drawable.ColorDrawable
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentDialog
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.BackEventCompat
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import io.github.vol17a17.Prefs
import io.github.vol17a17.WorkshopStyleResolver
import io.github.vol17a17.R
import io.github.vol17a17.MediaPlaybackMonitor
import io.github.vol17a17.A17Haptics
import io.github.vol17a17.VolLog
import io.github.vol17a17.ui.mediaoutput.Vol17MediaOutputDialog
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

/** One volume stream row in the full volume panel. */
class PanelSliderRow(
    val stream: Int,
    @StringRes val labelRes: Int,
) {
    var value by mutableIntStateOf(0)
    var min by mutableIntStateOf(0)
    var max by mutableIntStateOf(0)
    var enabled by mutableStateOf(true)
}

/** One currently connected audio output shown in the media-output subpage. */
data class PanelOutputDevice(
    val id: Int,
    val name: String,
    val isBluetooth: Boolean,
    val isPhone: Boolean,
)

/** Observable state for the full volume panel. */
class FullPanelState {
    val rows: List<PanelSliderRow> = listOf(
        PanelSliderRow(AudioManager.STREAM_MUSIC, R.string.volume_label_media),
        PanelSliderRow(AudioManager.STREAM_VOICE_CALL, R.string.volume_label_call),
        PanelSliderRow(AudioManager.STREAM_RING, R.string.volume_label_ring),
        PanelSliderRow(AudioManager.STREAM_NOTIFICATION, R.string.volume_label_notification),
        PanelSliderRow(AudioManager.STREAM_ALARM, R.string.volume_label_alarm),
    )

    var ringerMode by mutableIntStateOf(AudioManager.RINGER_MODE_NORMAL)
    /** True while notification access / AudioManager reports active media. */
    var mediaActive by mutableStateOf(false)
    var mediaAppName by mutableStateOf("")
    var mediaAppPackage by mutableStateOf("")
    var mediaAppIcon by mutableStateOf<Bitmap?>(null)
    var mediaTitle by mutableStateOf("")
    var mediaArtist by mutableStateOf("")
    var mediaAlbumArt by mutableStateOf<Bitmap?>(null)
    var mediaOutputOpen by mutableStateOf(false)
    /** True while the separate media-output dialog is shown. */
    var mediaDialogOpen by mutableStateOf(false)
    var mediaDialogDismiss: (() -> Unit)? = null
    var deviceName by mutableStateOf("")
    var deviceIconRes by mutableIntStateOf(R.drawable.ic_phone_expressive)
    var outputDevices by mutableStateOf(emptyList<PanelOutputDevice>())
    /** Pre-panel screen snapshot used only to blur the panel's own backing area. */
    var backdrop by mutableStateOf<Bitmap?>(null)

    fun refresh(context: Context, am: AudioManager) {
        ringerMode = am.ringerMode
        val wasMediaActive = mediaActive
        val info = MediaPlaybackMonitor.refreshActiveInfo(context, am)
        mediaActive = info.playing
        if (wasMediaActive != mediaActive) {
            VolLog.i("Media", "active=$mediaActive app=${info.appLabel.orEmpty()}")
        }
        mediaAppName = info.appLabel.orEmpty()
        mediaAppPackage = info.appPackage.orEmpty()
        mediaAppIcon = info.appIcon
        mediaTitle = info.title.orEmpty()
        mediaArtist = info.artist.orEmpty()
        mediaAlbumArt = info.albumArt
        for (row in rows) {
            row.min = am.getStreamMinVolume(row.stream)
            row.max = am.getStreamMaxVolume(row.stream)
            row.value = am.getStreamVolume(row.stream)
            row.enabled = if (row.stream == AudioManager.STREAM_NOTIFICATION) {
                ringerMode != AudioManager.RINGER_MODE_SILENT
            } else {
                true
            }
        }
        val devices = runCatching { am.getDevices(AudioManager.GET_DEVICES_OUTPUTS) }
            .getOrNull()
            .orEmpty()
        val bluetoothTypes = setOf(
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_BLE_SPEAKER,
        )
        val wiredTypes = setOf(
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_USB_DEVICE,
        )
        val selected = devices.firstOrNull { it.type in bluetoothTypes }
            ?: devices.firstOrNull { it.type in wiredTypes }
        val productName = selected?.productName?.toString().orEmpty()
        deviceName = if (productName.isNotBlank()) productName
        else context.getString(R.string.this_phone)
        // The system UI uses a phone outline for "This phone". Device-specific
        // icons are refined in the media-output panel; keep the header stable here.
        deviceIconRes = R.drawable.ic_phone_expressive
        val listedTypes = bluetoothTypes + wiredTypes + setOf(
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER,
            AudioDeviceInfo.TYPE_HDMI,
            AudioDeviceInfo.TYPE_HDMI_ARC,
            AudioDeviceInfo.TYPE_HDMI_EARC,
            AudioDeviceInfo.TYPE_BLE_BROADCAST,
        )
        outputDevices = devices
            .filter { it.type in listedTypes }
            .map { device ->
                val phone = device.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
                PanelOutputDevice(
                    id = device.id,
                    name = if (phone) {
                        context.getString(R.string.this_phone)
                    } else {
                        device.productName?.toString().orEmpty().ifBlank {
                            context.getString(R.string.this_phone)
                        }
                    },
                    isBluetooth = device.type in bluetoothTypes ||
                        device.type == AudioDeviceInfo.TYPE_BLE_BROADCAST,
                    isPhone = phone,
                )
            }
            .distinctBy { it.id }
    }

    fun setVolume(am: AudioManager, row: PanelSliderRow, value: Int) {
        val target = value.coerceIn(row.min, row.max)
        am.setStreamVolume(row.stream, target, 0)
        row.value = am.getStreamVolume(row.stream)
        ringerMode = am.ringerMode
        rows.firstOrNull { it.stream == AudioManager.STREAM_NOTIFICATION }?.enabled =
            ringerMode != AudioManager.RINGER_MODE_SILENT
    }
}

@Composable
fun FullVolumePanelScreen(
    state: FullPanelState,
    onValueChange: (PanelSliderRow, Int) -> Unit,
    onDismissRequest: (openSettings: Boolean) -> Unit,
    onHeaderClick: () -> Unit,
    onConnectDevice: () -> Unit,
    manualBackGesture: Boolean = false,
) {
    val scope = rememberCoroutineScope()
    val enter = remember { Animatable(0f) }
    var backProgress by remember { mutableFloatStateOf(0f) }
    var backIndicatorVisible by remember { mutableStateOf(false) }
    var backIndicatorLeft by remember { mutableStateOf(true) }
    var backIndicatorY by remember { mutableFloatStateOf(0f) }
    var backHapticActive by remember { mutableStateOf(false) }
    var mediaBackProgress by remember { mutableFloatStateOf(0f) }
    var mediaBackFromLeft by remember { mutableStateOf(true) }
    var mediaBackStartY by remember { mutableFloatStateOf(0f) }
    var mediaBackCurrentY by remember { mutableFloatStateOf(0f) }
    var dismissing by remember { mutableStateOf(false) }
    var slidersExpanded by remember { mutableStateOf(!state.mediaActive) }

    LaunchedEffect(state.mediaActive) {
        // AOSP: active playback defaults the portrait panel to its single
        // media slider; inactive playback shows every slider (fixed layout).
        slidersExpanded = !state.mediaActive
    }

    LaunchedEffect(state.mediaOutputOpen) {
        if (state.mediaOutputOpen) mediaBackProgress = 0f
    }

    LaunchedEffect(Unit) {
        enter.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.9f, stiffness = 700f),
        )
    }

    val dismiss: (Boolean) -> Unit = { openSettings ->
        if (!dismissing) {
            dismissing = true
            scope.launch {
                enter.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.9f, stiffness = 700f),
                )
                onDismissRequest(openSettings)
            }
        }
    }

    PredictiveBackHandler(enabled = !dismissing && !manualBackGesture) { progress ->
        Log.d("VolPanelBack", "onBack start popup=${state.mediaOutputOpen} dismissing=$dismissing")
        if (state.mediaDialogOpen) {
            try {
                progress.collect { event -> mediaBackProgress = event.progress }
                state.mediaDialogOpen = false
                mediaBackProgress = 0f
                state.mediaDialogDismiss?.invoke()
                Log.d("VolPanelBack", "media dialog closed by back")
            } catch (e: CancellationException) {
                scope.launch {
                    animate(
                        initialValue = mediaBackProgress,
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = 1f, stiffness = 600f),
                    ) { value, _ -> mediaBackProgress = value }
                }
                throw e
            }
            return@PredictiveBackHandler
        }
        if (state.mediaOutputOpen) {
            try {
                var first = true
                progress.collect { event ->
                    mediaBackProgress = event.progress
                    if (first) {
                        mediaBackFromLeft = event.swipeEdge != BackEventCompat.EDGE_RIGHT
                        mediaBackStartY = event.touchY
                        first = false
                    }
                    mediaBackCurrentY = event.touchY
                }
                state.mediaOutputOpen = false
                mediaBackProgress = 0f
                Log.d("VolPanelBack", "popup closed by back")
            } catch (e: CancellationException) {
                scope.launch {
                    animate(
                        initialValue = mediaBackProgress,
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = 1f, stiffness = 600f),
                    ) { value, _ -> mediaBackProgress = value }
                }
                throw e
            }
            return@PredictiveBackHandler
        }
        try {
            progress.collect { event -> backProgress = event.progress }
            Log.d("VolPanelBack", "panel back commit")
            dismiss(false)
        } catch (e: CancellationException) {
            scope.launch {
                animate(
                    initialValue = backProgress,
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 1f, stiffness = 500f),
                ) { value, _ -> backProgress = value }
            }
            throw e
        }
    }

    val configuration = LocalConfiguration.current
    val isLargeScreen = configuration.smallestScreenWidthDp >= 600
    val isPortrait = configuration.orientation == Configuration.ORIENTATION_PORTRAIT
    val useHorizontal = !isPortrait && !isLargeScreen
    val context = LocalContext.current
    val hapticContext = LocalContext.current
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    val layoutDirection = LocalLayoutDirection.current
    val sidePadding = if (isPortrait) 0.dp else 48.dp
    val horizontalSafeInset = maxOf(
        insets.calculateLeftPadding(layoutDirection),
        insets.calculateRightPadding(layoutDirection),
    )
    val manualBackModifier = if (manualBackGesture) {
        Modifier.edgeBackGesture(
            onStart = { isLeft, y ->
                VolLog.i("Back", "start left=$isLeft y=$y")
                backIndicatorLeft = isLeft
                backIndicatorY = y
                backIndicatorVisible = true
                backHapticActive = false
                mediaBackFromLeft = isLeft
                mediaBackStartY = y
                mediaBackCurrentY = y
            },
            onProgress = { progress, y ->
                backIndicatorY = y
                mediaBackCurrentY = y
                if (!backHapticActive && progress >= 0.4f) {
                    A17Haptics.back(hapticContext)
                    backHapticActive = true
                } else if (backHapticActive && progress < 0.2f) {
                    A17Haptics.backCancel(hapticContext)
                    backHapticActive = false
                }
                if (state.mediaDialogOpen || state.mediaOutputOpen) {
                    mediaBackProgress = progress
                } else {
                    backProgress = progress
                }
            },
            onCommit = {
                VolLog.i(
                    "Back",
                    "commit subpage=${state.mediaOutputOpen || state.mediaDialogOpen}",
                )
                if (!backHapticActive) {
                    A17Haptics.back(hapticContext)
                    backHapticActive = true
                }
                if (state.mediaDialogOpen) {
                    state.mediaDialogOpen = false
                    mediaBackProgress = 0f
                    state.mediaDialogDismiss?.invoke()
                } else if (state.mediaOutputOpen) {
                    state.mediaOutputOpen = false
                    mediaBackProgress = 0f
                } else if (!dismissing) {
                    backProgress = 1f
                    dismiss(false)
                }
            },
            onCancel = {
                VolLog.i(
                    "Back",
                    "cancel subpage=${state.mediaOutputOpen || state.mediaDialogOpen}",
                )
                if (backHapticActive) {
                    A17Haptics.backCancel(hapticContext)
                    backHapticActive = false
                }
                if (state.mediaDialogOpen || state.mediaOutputOpen) {
                    scope.launch {
                        animate(
                            initialValue = mediaBackProgress,
                            targetValue = 0f,
                            animationSpec = spring(dampingRatio = 1f, stiffness = 600f),
                        ) { value, _ -> mediaBackProgress = value }
                    }
                } else {
                    scope.launch {
                        animate(
                            initialValue = backProgress,
                            targetValue = 0f,
                            animationSpec = spring(dampingRatio = 1f, stiffness = 500f),
                        ) { value, _ -> backProgress = value }
                    }
                }
            },
            onEnd = {
                backIndicatorVisible = false
                backHapticActive = false
            },
        )
    } else {
        Modifier
    }
    var navLiftPx by remember { mutableFloatStateOf(0f) }
    var navSidePx by remember { mutableFloatStateOf(0f) }
    var navHoldRecents by remember { mutableStateOf(false) }
    val navBarY = animateFloatAsState(
        targetValue = navLiftPx,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 650f),
        label = "navBarY",
    )
    val navBarX = animateFloatAsState(
        targetValue = navSidePx,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 650f),
        label = "navBarX",
    )
    val navBarWidth = animateDpAsState(
        targetValue = if (navHoldRecents) 132.dp else 108.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 700f),
        label = "navBarWidth",
    )
    val navBarHeight = animateDpAsState(
        targetValue = if (navHoldRecents) 3.dp else 4.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 700f),
        label = "navBarHeight",
    )
    val navHaptic = LocalHapticFeedback.current
    val navDensity = LocalDensity.current
    val bottomNavModifier = if (manualBackGesture) {
        Modifier.bottomNavigationGesture(
            timerScope = scope,
            zonePx = with(navDensity) {
                (insets.calculateBottomPadding() + 24.dp).toPx()
            },
            thresholdPx = with(navDensity) { 48.dp.toPx() },
            maxLiftPx = with(navDensity) { 28.dp.toPx() },
            maxSidePx = with(navDensity) { 12.dp.toPx() },
            onDrag = { lift, side, holding ->
                navLiftPx = lift
                navSidePx = side
                navHoldRecents = holding
            },
            onHoldRecents = {
                Log.d("Vol17Nav", "hold recents threshold reached")
                navHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
            },
            onFinish = { action ->
                Log.d("Vol17Nav", "finish action=$action")
                navLiftPx = 0f
                navSidePx = 0f
                navHoldRecents = false
                if (action != null) {
                    // Dismiss our accessibility overlay first, then hand the
                    // gesture to the system with the official global action.
                    val callback = FullPanelBridge.onGlobalAction
                    FullPanelBridge.dismiss()
                    callback?.invoke(action)
                }
            },
        )
    } else {
        Modifier
    }
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .then(manualBackModifier)
            .then(bottomNavModifier)
    ) {
        val popupTopPadding = maxHeight * 0.32f
        val screenWidthPx = constraints.maxWidth.toFloat()
        val panelDensity = LocalDensity.current
        Box(
            Modifier
                .matchParentSize()
                // A17 dims the wallpaper outside the panel by 0.6 (measured:
                // pure 255 wallpaper -> 102 at the top of the official
                // screenshots). This is a Compose scrim drawn *behind* the
                // panel: the panel's blurred snapshot is opaque and drawn on
                // top, so its own backdrop/tint is never dimmed.
                .background(Color.Black.copy(alpha = 0.6f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { dismiss(false) }
        )

        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    start = horizontalSafeInset + sidePadding,
                    top = insets.calculateTopPadding(),
                    end = horizontalSafeInset + sidePadding,
                )
                .widthIn(max = 800.dp)
                .graphicsLayer {
                    val p = backProgress
                    val e = enter.value
                    // A17 bottom-sheet spec: scale only, pivot bottom-center, no edge difference.
                    // minScale = 1 - 48dp / screenWidthPx; scale = 1 - BACK_GESTURE(p)*(1-minScale).
                    val minScale = if (screenWidthPx > 0f) 1f - 48.dp.toPx() / screenWidthPx else 1f
                    val backScale = 1f - CubicBezierEasing(0.1f, 0.1f, 0f, 1f)
                        .transform(p.coerceIn(0f, 1f)) * (1f - minScale)
                    scaleX = backScale
                    scaleY = backScale
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    translationY = (1f - e) * size.height
                    // Official predictive-back spec has no alpha change.
                    alpha = e
                }
        ) {
            VolumePanelSurface(
                state = state,
                onValueChange = onValueChange,
                onSettings = { dismiss(true) },
                onDone = { dismiss(false) },
                onHeaderClick = onHeaderClick,
                useHorizontal = useHorizontal,
                isLargeScreen = isLargeScreen,
                isPortrait = isPortrait,
                bottomInset = insets.calculateBottomPadding(),
                isExpanded = slidersExpanded,
                onExpandedChanged = { slidersExpanded = it },
                transformActive = { backProgress > 0.001f },
                backScale = {
                    val minScale = if (screenWidthPx > 0f) {
                        1f - with(panelDensity) { 48.dp.toPx() } / screenWidthPx
                    } else {
                        1f
                    }
                    1f - CubicBezierEasing(0.1f, 0.1f, 0f, 1f)
                        .transform(backProgress.coerceIn(0f, 1f)) * (1f - minScale)
                },
            )
        }

        AnimatedVisibility(
            visible = state.mediaOutputOpen,
            enter = fadeIn(tween(durationMillis = 220, easing = FastOutSlowInEasing)) +
                scaleIn(initialScale = 0.92f, animationSpec = tween(240, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(durationMillis = 160)) +
                scaleOut(targetScale = 0.92f, animationSpec = tween(180)),
            modifier = Modifier.matchParentSize(),
        ) {
            val popupWidthPx = constraints.maxWidth.toFloat()
            val popupHeightPx = constraints.maxHeight.toFloat()
            Box(Modifier.fillMaxSize()) {
                val dim = if (isSystemInDarkTheme()) 0.6f else 0.7f
                Box(
                    Modifier
                        .matchParentSize()
                        .background(Color.Black.copy(alpha = dim))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { state.mediaOutputOpen = false }
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(
                            top = insets.calculateTopPadding(),
                            bottom = insets.calculateBottomPadding(),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    MediaOutputDialogContent(
                        state = state,
                        onValueChange = onValueChange,
                        onConnectDevice = onConnectDevice,
                        onDone = { state.mediaOutputOpen = false },
                        modifier = Modifier
                            // AOSP SystemUIDialog side inset is 16dp; the card
                            // itself stays 20dp rounded with a 16dp cover radius.
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {}
                            .graphicsLayer {
                            val widthPx = popupWidthPx
                            val heightPx = popupHeightPx
                            val margin = 8.dp.toPx()
                            val maxTx = ((widthPx * 0.1f) / 2f - margin).coerceAtLeast(0f)
                            val maxTy = ((heightPx * 0.1f) / 2f - margin).coerceAtLeast(0f)
                            val eased = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)
                                .transform(mediaBackProgress.coerceIn(0f, 1f))
                            val progressY = if (heightPx > 0f) {
                                (mediaBackCurrentY - mediaBackStartY) / heightPx
                            } else {
                                0f
                            }
                            val direction = if (mediaBackFromLeft) 1f else -1f
                            scaleX = 1f - 0.1f * eased
                            scaleY = 1f - 0.1f * eased
                            translationX = eased * direction * maxTx
                            translationY = progressY * maxTy
                            },
                    )
                }
            }
        }
        if (manualBackGesture) {
            // AOSP 17 NavigationHandle: 108dp x 4dp pill, 2dp radius, 10dp above
            // the bottom edge; dark on light surfaces and white on dark ones.
            val handleColor = if (isSystemInDarkTheme()) {
                Color(0xEBFFFFFFL)
            } else {
                Color(0x99000000L)
            }
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
                    .graphicsLayer {
                        alpha = enter.value
                        translationX = navBarX.value
                        translationY = -navBarY.value
                    }
                    .width(navBarWidth.value)
                    .height(navBarHeight.value)
                    .background(handleColor, RoundedCornerShape(2.dp))
                    .clearAndSetSemantics {}
            )
        }
        if (manualBackGesture) {
            val density = LocalDensity.current
            val indicatorYDp = with(density) {
                (backIndicatorY - 24.dp.toPx()).coerceIn(
                    64.dp.toPx(),
                    (maxHeight.toPx() - 24.dp.toPx()).coerceAtLeast(64.dp.toPx()),
                ).toDp()
            }
            AnimatedVisibility(
                visible = backIndicatorVisible,
                enter = fadeIn(tween(150)) +
                    scaleIn(initialScale = 0.8f, animationSpec = tween(150)),
                exit = fadeOut(tween(150)) +
                    scaleOut(targetScale = 0.8f, animationSpec = tween(150)),
                modifier = Modifier
                    .align(
                        if (backIndicatorLeft) Alignment.TopStart else Alignment.TopEnd
                    )
                    .padding(horizontal = 14.dp)
                    .offset(y = indicatorYDp),
            ) {
                BackGestureIndicator(
                    progress = if (state.mediaDialogOpen || state.mediaOutputOpen) {
                        mediaBackProgress
                    } else {
                        backProgress
                    },
                    isLeft = backIndicatorLeft,
                )
            }
        }
    }
}

@Composable
private fun MediaOutputPopup(
    state: FullPanelState,
    onValueChange: (PanelSliderRow, Int) -> Unit,
    onConnectDevice: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val mediaRow = state.rows.firstOrNull { it.stream == AudioManager.STREAM_MUSIC } ?: return
    val colors = SliderDefaults.colors(
        activeTickColor = cs.surfaceContainerHigh,
        inactiveTrackColor = cs.surfaceContainerHigh,
        disabledActiveTickColor = cs.surfaceContainerHigh,
        disabledInactiveTrackColor = cs.surfaceContainerHigh,
    )
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {},
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainerHigh,
    ) {
        Column(Modifier.padding(20.dp)) {
            OutlinedButton(
                onClick = onConnectDevice,
                shape = RoundedCornerShape(percent = 50),
                contentPadding = PaddingValues(horizontal = 16.dp),
                modifier = Modifier.height(40.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.connect_device))
            }
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.this_phone),
                style = MaterialTheme.typography.titleMedium,
                color = cs.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            VolumeSlider(
                value = mediaRow.value.toFloat(),
                valueRange = mediaRow.min.toFloat()..mediaRow.max.toFloat(),
                isEnabled = mediaRow.enabled,
                isVertical = false,
                colors = colors,
                iconRes = state.deviceIconRes,
                iconSize = 24.dp,
                trackSize = 40.dp,
                thumbSize = DpSize(4.dp, 52.dp),
                contentDescription = stringResource(R.string.volume_media),
                onValueChanged = { value ->
                    onValueChange(mediaRow, value.roundToInt().coerceIn(mediaRow.min, mediaRow.max))
                },
                onValueChangeFinished = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Button(
                    onClick = onDone,
                    shape = RoundedCornerShape(percent = 50),
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    modifier = Modifier.height(40.dp),
                ) {
                    Text(stringResource(R.string.volume_panel_done))
                }
            }
        }
    }
}

@Composable
private fun VolumePanelSurface(
    state: FullPanelState,
    onValueChange: (PanelSliderRow, Int) -> Unit,
    onSettings: () -> Unit,
    onDone: () -> Unit,
    onHeaderClick: () -> Unit,
    useHorizontal: Boolean,
    isLargeScreen: Boolean,
    isPortrait: Boolean,
    bottomInset: Dp,
    isExpanded: Boolean,
    onExpandedChanged: (Boolean) -> Unit,
    transformActive: () -> Boolean,
    backScale: () -> Float,
) {
    val cs = MaterialTheme.colorScheme
    val a17Colors = LocalA17VolumeColors.current
    val sliderColors = SliderDefaults.colors(
        activeTickColor = cs.surfaceContainerHigh,
        inactiveTrackColor = cs.surfaceContainerHigh,
        disabledActiveTickColor = cs.surfaceContainerHigh,
        disabledInactiveTrackColor = cs.surfaceContainerHigh,
    )
    val paneTitleText = stringResource(R.string.accessibility_volume_settings)
    val buttonMinHeight = if (isLargeScreen) 54.dp else 48.dp
    val rootGap = when {
        isLargeScreen -> 20.dp
        isPortrait -> 24.dp
        else -> 4.dp
    }
    // AOSP AudioVolumeComponentViewModel: portrait + (ongoing call OR active
    // media playback) is expandable and shows the toggle button; with no
    // active playback the slider list is Fixed (all sliders, no button).
    val isExpandable = isPortrait && !isLargeScreen && state.mediaActive
    val context = LocalContext.current
    val panelDensity = LocalDensity.current
    val workshopStyle = remember(context) { WorkshopStyleResolver.activeStyle(context) }
    val panelCorner = workshopStyle?.shapes?.get("panelCornerRadiusDp") ?: 28f
    val panelShape = RoundedCornerShape(topStart = panelCorner.dp, topEnd = panelCorner.dp)
    val blurFeature = panelBlurEnabled(context)
    val systemBlurMode = Prefs.useSystemBlur(context)
    var systemBlurActive by remember { mutableStateOf(false) }
    val useBlur = blurFeature && (state.backdrop != null || (systemBlurMode && systemBlurActive))
    val backdropImage = remember(state.backdrop) { state.backdrop?.asImageBitmap() }
    var panelOffset by remember { mutableStateOf(IntOffset.Zero) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(panelShape)
            .onGloballyPositioned { coordinates ->
                // positionInWindow includes the predictive-back scale. Keep the
                // backdrop aligned in the panel's pre-transform coordinates so
                // the blurred area follows the panel while it shrinks.
                if (transformActive()) return@onGloballyPositioned
                val position = coordinates.positionInWindow()
                val offset = IntOffset(
                    position.x.roundToInt(),
                    position.y.roundToInt(),
                )
                if (offset != panelOffset) panelOffset = offset
            }
            .drawBehind {
                val image = backdropImage
                if (useBlur && !(systemBlurMode && systemBlurActive) && image != null) {
                    val scale = backScale()
                    if (scale != 1f) {
                        // Predictive back scales the panel. Inverse-scale the
                        // backdrop snapshot in panel space so the blurred
                        // image is not compressed; the panel clip still
                        // follows the predictive-back shape.
                        withTransform({
                            scale(
                                scaleX = 1f / scale,
                                scaleY = 1f / scale,
                                pivot = Offset(size.width / 2f, size.height),
                            )
                        }) {
                            drawImage(
                                image = image,
                                dstOffset = IntOffset(-panelOffset.x, -panelOffset.y),
                                dstSize = IntSize(image.width, image.height),
                                filterQuality = FilterQuality.Low,
                            )
                        }
                    } else {
                        drawImage(
                            image = image,
                            dstOffset = IntOffset(-panelOffset.x, -panelOffset.y),
                            dstSize = IntSize(image.width, image.height),
                            filterQuality = FilterQuality.Low,
                        )
                    }
                }
            },
    ) {
        if (blurFeature && systemBlurMode) {
            AndroidView(
                factory = { ctx ->
                    View(ctx).apply {
                        isClickable = false
                        isFocusable = false
                        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    }
                },
                modifier = Modifier.matchParentSize(),
                update = { view ->
                    val ok = SystemBackdropBlur.attach(
                        view = view,
                        blurRadiusPx = with(panelDensity) {
                            panelBlurRadiusDp(context, 30f).dp.roundToPx()
                        },
                        topRadiusPx = with(panelDensity) { panelCorner.dp.toPx() },
                        bottomRadiusPx = 0f,
                        onResult = { systemBlurActive = it },
                    )
                    systemBlurActive = ok
                },
            )
        }
        Surface(
            shape = panelShape,
            // A17's full-panel blurred background uses surfaceEffect1
            // (neutral tone 98 light / 6 dark, alpha 0.54); surfaceEffect0 is
            // the tinted compact-capsule role. Using SE0 here made the large
            // panel visibly too blue compared with A17.
            // Measured against A17 on the same wallpaper: its full-panel
            // backdrop is much more covered than our old near-white surface at
            // 0.54 alpha (stripe contrast ~1/3 and a gray tint). A17's effective
            // overlay is ~0.84 alpha with a neutral-gray tone in both themes.
            color = if (useBlur) {
                // Latest same-wallpaper measurement: app mean (197,185,187)
                // light / (86,78,81) dark vs A17 (179,167,173) /
                // (72,57,64). Contrast range now matches; the A17 tint is
                // ~12% darker than outlineVariant in both themes.
                if (isSystemInDarkTheme()) {
                    // Pure-white test: A17 dark panel (102,77,81), app
                    // (102,91,95) at alpha .84. The target tint
                    // (~73,43,48) matches a 50/50 primaryContainer +
                    // secondaryContainer blend at 72% brightness.
                    val a = cs.primaryContainer
                    val b = cs.secondaryContainer
                    Color(
                        red = ((a.red + b.red) / 2f) * 0.72f,
                        green = ((a.green + b.green) / 2f) * 0.72f,
                        blue = ((a.blue + b.blue) / 2f) * 0.72f,
                        alpha = 0.84f,
                    )
                } else {
                    val tint = cs.outlineVariant
                    tint.copy(
                        red = tint.red * 0.88f,
                        green = tint.green * 0.88f,
                        blue = tint.blue * 0.88f,
                        alpha = 0.84f,
                    )
                }
            } else {
                cs.surface
            },
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {}
                .semantics { paneTitle = paneTitleText },
        ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(
                    start = 24.dp,
                    top = 24.dp,
                    end = 24.dp,
                    bottom = 20.dp + bottomInset,
                ),
            verticalArrangement = Arrangement.spacedBy(rootGap),
        ) {
            if (useHorizontal) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 212.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Column(
                        Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        state.rows.forEach { row ->
                            PanelSlider(
                                row = row,
                                ringerMode = state.ringerMode,
                                colors = sliderColors,
                                onValueChange = { value -> onValueChange(row, value) },
                            )
                        }
                    }
                    Column(
                        Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        DeviceHeader(state = state, onClick = onHeaderClick)
                    }
                }
                BottomButtons(
                    onSettings = onSettings,
                    onDone = onDone,
                    minHeight = buttonMinHeight,
                )
            } else {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    DeviceHeader(state = state, onClick = onHeaderClick)
                    if (isLargeScreen) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            state.rows.chunked(2).forEach { pair ->
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                                ) {
                                    pair.forEach { row ->
                                        Box(Modifier.weight(1f)) {
                                            PanelSlider(
                                                row = row,
                                                ringerMode = state.ringerMode,
                                                colors = sliderColors,
                                                onValueChange = { value -> onValueChange(row, value) },
                                            )
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        val primaryRow = state.rows.first()
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            PanelSlider(
                                row = primaryRow,
                                ringerMode = state.ringerMode,
                                colors = sliderColors,
                                onValueChange = { value -> onValueChange(primaryRow, value) },
                                // AOSP: with no active playback the list is
                                // Fixed, so there is no expand button at all;
                                // do not reserve the 8dp spacer/button slot,
                                // otherwise the media slider is visibly shorter
                                // than the other rows.
                                trailingButton = if (isExpandable) {
                                    {
                                        ExpandSlidersButton(
                                            isExpanded = isExpanded,
                                            isExpandable = isExpandable,
                                            onExpandedChanged = onExpandedChanged,
                                        )
                                    }
                                } else {
                                    null
                                },
                            )
                            AnimatedVisibility(
                                visible = isExpanded || !isExpandable,
                                enter = expandVertically(
                                    animationSpec = tween(durationMillis = 500),
                                ),
                                exit = shrinkVertically(
                                    animationSpec = tween(durationMillis = 300),
                                ),
                            ) {
                                Box(
                                    Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.BottomCenter,
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        state.rows.drop(1).forEachIndexed { indexOffset, row ->
                                            val index = indexOffset + 1
                                            PanelSlider(
                                                row = row,
                                                ringerMode = state.ringerMode,
                                                colors = sliderColors,
                                                onValueChange = { value -> onValueChange(row, value) },
                                                modifier = Modifier
                                                    .animateEnterExit(
                                                        enter = secondarySliderEnter(
                                                            index = index,
                                                            totalCount = state.rows.size,
                                                        ),
                                                        exit = secondarySliderExit(
                                                            index = index,
                                                            totalCount = state.rows.size,
                                                        ),
                                                    )
                                                    .padding(top = 4.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                BottomButtons(
                    onSettings = onSettings,
                    onDone = onDone,
                    minHeight = buttonMinHeight,
                )
            }
        }
    }
}
}

@Composable
private fun BottomButtons(
    onSettings: () -> Unit,
    onDone: () -> Unit,
    minHeight: Dp,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedButton(
            onClick = onSettings,
            shape = RoundedCornerShape(percent = 50),
            contentPadding = PaddingValues(horizontal = 24.dp),
            modifier = Modifier.height(48.dp),
        ) {
            Text(stringResource(R.string.volume_panel_settings))
        }
        Button(
            onClick = onDone,
            shape = RoundedCornerShape(percent = 50),
            contentPadding = PaddingValues(horizontal = 24.dp),
            modifier = Modifier.height(48.dp),
        ) {
            Text(stringResource(R.string.volume_panel_done))
        }
    }
}

@Composable
private fun DeviceHeader(state: FullPanelState, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val playbackLabel = if (state.mediaActive && state.mediaAppName.isNotBlank()) {
        stringResource(R.string.media_output_position_app, state.mediaAppName)
    } else {
        stringResource(R.string.audio_playback_on)
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = playbackLabel,
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurfaceVariant,
            )
            Text(
                text = state.deviceName,
                style = MaterialTheme.typography.titleMedium,
                color = cs.onSurface,
            )
        }
        Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(state.deviceIconRes),
                contentDescription = stringResource(R.string.volume_panel_choose_device),
                tint = cs.primary,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun PanelSlider(
    row: PanelSliderRow,
    ringerMode: Int,
    colors: androidx.compose.material3.SliderColors,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    trailingButton: (@Composable () -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth()) {
        Text(
            text = stringResource(row.labelRes),
            style = MaterialTheme.typography.titleMedium,
            color = cs.onSurface,
            modifier = Modifier
                .fillMaxWidth()
                .clearAndSetSemantics {},
        )
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VolumeSlider(
                value = row.value.toFloat(),
                valueRange = row.min.toFloat()..row.max.toFloat(),
                isEnabled = row.enabled,
                isVertical = false,
                colors = colors,
                iconRes = streamIconRes(row.stream, row.value, row.min, row.max, ringerMode),
                iconSize = 24.dp,
                trackSize = 40.dp,
                thumbSize = DpSize(4.dp, 52.dp),
                contentDescription = stringResource(streamLabelRes(row.stream)),
                onValueChanged = { value ->
                    onValueChange(value.roundToInt().coerceIn(row.min, row.max))
                },
                onValueChangeFinished = {},
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
            )
            if (trailingButton != null) {
                Spacer(Modifier.width(8.dp))
                trailingButton()
            }
        }
        if (!row.enabled && row.stream == AudioManager.STREAM_NOTIFICATION) {
            Row(
                Modifier.padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_error_outline),
                    contentDescription = null,
                    tint = cs.onSurface,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.volume_panel_notification_disabled),
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurface,
                    modifier = Modifier.clearAndSetSemantics {},
                )
            }
        }
    }
}

@Composable
private fun ExpandSlidersButton(
    isExpanded: Boolean,
    isExpandable: Boolean,
    onExpandedChanged: (Boolean) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val stateDescriptionText = stringResource(
        if (isExpanded) R.string.volume_panel_expanded_sliders
        else R.string.volume_panel_collapsed_sliders
    )
    AnimatedVisibility(
        visible = isExpandable,
        enter = fadeIn(tween(350, delayMillis = 350)) +
            scaleIn(
                initialScale = 0.8f,
                animationSpec = tween(350, delayMillis = 350),
            ),
        exit = fadeOut(tween(350, delayMillis = 500)) +
            scaleOut(
                targetScale = 0.8f,
                animationSpec = tween(350, delayMillis = 500),
            ),
    ) {
        Surface(
            onClick = { onExpandedChanged(!isExpanded) },
            modifier = Modifier
                .size(40.dp)
                .semantics {
                    role = Role.Switch
                    stateDescription = stateDescriptionText
                },
            shape = RoundedCornerShape(12.dp),
            color = cs.surfaceContainerHighest,
            contentColor = cs.onSurface,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isExpanded) {
                        Icons.Rounded.KeyboardArrowDown
                    } else {
                        Icons.Rounded.KeyboardArrowUp
                    },
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

private fun secondarySliderEnter(index: Int, totalCount: Int): EnterTransition {
    val delay = ((totalCount - index + 1) * 10).coerceAtLeast(0)
    val duration = (500 - delay).coerceAtLeast(100)
    return scaleIn(
        initialScale = 0.9f,
        animationSpec = tween(durationMillis = duration, delayMillis = delay),
    ) +
        expandVertically(
            animationSpec = tween(durationMillis = duration, delayMillis = delay),
            initialHeight = { (it * 0.55f).toInt() },
            clip = false,
        ) +
        fadeIn(
            animationSpec = tween(durationMillis = duration, delayMillis = delay),
        )
}

private fun secondarySliderExit(index: Int, totalCount: Int): ExitTransition {
    val duration =
        (300 - (totalCount - index + 1) * 10).coerceAtLeast(100)
    return scaleOut(
        targetScale = 0.9f,
        animationSpec = tween(durationMillis = duration),
    ) +
        shrinkVertically(
            animationSpec = tween(durationMillis = duration),
            targetHeight = { (it * 0.55f).toInt() },
            clip = false,
        ) +
        fadeOut(animationSpec = tween(durationMillis = duration))
}

/**
 * Full-screen dialog hosting the Android 17 full volume panel. It is also used
 * from the accessibility service, in which case its window is an accessibility
 * overlay. The ComponentDialog provides the back dispatcher and predictive back.
 */
class VolumePanelDialog(
    context: Context,
    private val state: FullPanelState,
    private val onDismissed: (() -> Unit)? = null,
) : ComponentDialog(context, R.style.VolumePanelDialogTheme) {

    private val overlayWindow = context !is Activity
    private var mediaDialog: Vol17MediaOutputDialog? = null

    init {
        setCancelable(true)
        setCanceledOnTouchOutside(false)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            onBackPressedDispatcher.setOnBackInvokedDispatcher(onBackInvokedDispatcher)
        }
        val am = context.getSystemService(AudioManager::class.java) ?: return
        state.refresh(context, am)
        state.mediaOutputOpen = false
        val window = window ?: return
        window.setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))
        window.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
        )
        window.setGravity(Gravity.FILL)
        window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN)
        if (overlayWindow) {
            window.setType(WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY)
        }
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        val composeView = ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                CompositionLocalProvider(LocalIndication provides NoIndication) {
                    AppTheme {
                        FullVolumePanelScreen(
                        state = state,
                        onValueChange = { row, value -> state.setVolume(am, row, value) },
                        onDismissRequest = { openSettings ->
                            if (openSettings) openSoundSettings()
                            dismiss()
                        },
                        onHeaderClick = {
                            if (Prefs.devDeviceSwitcher(context) &&
                                openSystemOutputSwitcher(context)
                            ) {
                                // Official AndroidX path opens SystemUI's
                                // MediaOutputDialog; close our panel so it does
                                // not cover the system dialog on overlay hosts.
                                FullPanelBridge.dismiss()
                            } else if (overlayWindow) {
                                // Overlay host: keep the subpage in this window so
                                // the custom global back arrow/gesture works over it.
                                state.mediaOutputOpen = true
                            } else {
                                showMediaOutputDialog(am)
                            }
                        },
                        onConnectDevice = {
                            openBluetoothSettings()
                            dismiss()
                        },
                        manualBackGesture = overlayWindow,
                    )
                    }
                }
            }
        }
        setContentView(composeView)
        setOnDismissListener {
            mediaDialog?.dismiss()
            mediaDialog = null
            onDismissed?.invoke()
        }
    }

    private fun showMediaOutputDialog(am: AudioManager) {
        if (mediaDialog?.isShowing == true) return
        val dialog = Vol17MediaOutputDialog(context) {
            AppTheme {
                MediaOutputDialogContent(
                    state = state,
                    onValueChange = { row, value -> state.setVolume(am, row, value) },
                    onConnectDevice = {
                        mediaDialog?.dismiss()
                        openBluetoothSettings()
                        dismiss()
                    },
                    onDone = { mediaDialog?.dismiss() },
                )
            }
        }
        dialog.setOnDismissListener {
            if (mediaDialog === dialog) {
                mediaDialog = null
                state.mediaDialogOpen = false
                state.mediaDialogDismiss = null
            }
        }
        mediaDialog = dialog
        state.mediaDialogDismiss = {
            if (mediaDialog?.isShowing == true) mediaDialog?.dismiss()
        }
        state.mediaDialogOpen = true
        dialog.show()
    }

    private fun openSoundSettings() {
        try {
            context.startActivity(
                Intent(Settings.ACTION_SOUND_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (t: Throwable) {
            Log.w("VolPanel", "Unable to open sound settings", t)
        }
    }

    private fun openBluetoothSettings() {
        val intents = listOf(
            Intent(Settings.ACTION_BLUETOOTH_SETTINGS),
            Intent(Settings.ACTION_WIRELESS_SETTINGS),
        )
        for (intent in intents) {
            try {
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (t: Throwable) {
                Log.w("VolPanel", "Unable to open Bluetooth settings ${intent.action}", t)
            }
        }
    }
}

/**
 * Bottom home/recents gesture for the accessibility-overlay full panel, which
 * sits above the system navigation window and therefore does not receive the
 * platform's own gesture. Quick swipe up -> HOME; hold after the threshold ->
 * RECENTS. The actual transition is performed by
 * AccessibilityService.performGlobalAction via FullPanelBridge.
 */
private fun Modifier.bottomNavigationGesture(
    timerScope: kotlinx.coroutines.CoroutineScope,
    zonePx: Float,
    thresholdPx: Float,
    maxLiftPx: Float,
    maxSidePx: Float,
    onDrag: (Float, Float, Boolean) -> Unit,
    onHoldRecents: () -> Unit,
    onFinish: (Int?) -> Unit,
): Modifier = pointerInput(zonePx, thresholdPx, maxLiftPx) {
    awaitEachGesture {
        val down = awaitFirstDown(
            requireUnconsumed = false,
            pass = PointerEventPass.Initial,
        )
        if (down.position.y < size.height - zonePx) return@awaitEachGesture
        var dy = 0f
        var dx = 0f
        var recents = false
        var holdJob: Job? = null
        var currentLift = 0f
        var currentSide = 0f
        var currentRawLift = 0f
        down.consume()
        var active = true
        while (active) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            dy += change.positionChange().y
            dx += change.positionChange().x
            val rawLift = (-dy).coerceAtLeast(0f)
            // Rubber-band damping: the farther the finger goes, the less the
            // handle follows, saturating at maxLift rather than running away.
            val lift = maxLiftPx * (
                1f - kotlin.math.exp(-rawLift / (maxLiftPx * 1.2f))
                )
            val side = maxSidePx * (
                dx / (kotlin.math.abs(dx) + maxSidePx * 2f)
                )
            currentLift = lift
            currentSide = side
            currentRawLift = rawLift
            if (recents && rawLift < thresholdPx * 0.5f) {
                // Pulling the finger back below the cancel zone cancels the
                // pending recents state and restores the normal handle.
                recents = false
                holdJob?.cancel()
                holdJob = null
            }
            if (rawLift >= thresholdPx && holdJob == null && !recents) {
                holdJob = timerScope.launch {
                    delay(320)
                    if (currentRawLift >= thresholdPx) {
                        recents = true
                        onHoldRecents()
                        onDrag(currentLift, currentSide, true)
                    }
                }
            }
            onDrag(lift, side, recents)
            change.consume()
            active = change.pressed
        }
        holdJob?.cancel()
        if (recents && currentRawLift >= thresholdPx * 0.5f) {
            onFinish(AccessibilityService.GLOBAL_ACTION_RECENTS)
        } else if (currentRawLift >= thresholdPx) {
            onFinish(
                AccessibilityService.GLOBAL_ACTION_HOME
            )
        } else {
            onFinish(null)
        }
    }
}

/**
 * Edge-swipe back for windows that cannot receive system predictive-back
 * gestures (the accessibility-overlay host). The panel itself still uses the
 * A17 bottom-sheet scale spec; this only synthesises the gesture progress.
 */
private fun Modifier.edgeBackGesture(
    onStart: (Boolean, Float) -> Unit,
    onProgress: (Float, Float) -> Unit,
    onCommit: () -> Unit,
    onCancel: () -> Unit,
    onEnd: () -> Unit,
): Modifier = pointerInput(Unit) {
    val edgeWidth = 24.dp.toPx()
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val width = size.width.toFloat()
        val fromLeft = down.position.x <= edgeWidth
        val fromRight = down.position.x >= width - edgeWidth
        if (!fromLeft && !fromRight) return@awaitEachGesture
        onStart(fromLeft, down.position.y)
        val sign = if (fromLeft) 1f else -1f
        var dx = 0f
        down.consume()
        var active = true
        while (active) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            dx += change.positionChange().x * sign
            onProgress(
                (dx / (width * 0.5f)).coerceIn(0f, 1f),
                change.position.y,
            )
            change.consume()
            active = change.pressed
        }
        if (dx > width * 0.20f) onCommit() else onCancel()
        onEnd()
    }
}

/**
 * AOSP 17 BackPanel indicator: a 48dp rounded surface with the
 * secondaryFixedDim / secondaryContainer palette and a 4dp chevron.
 * The app draws it inside the accessibility-overlay panel because the
 * platform back arrow belongs to SystemUI's navigation bar window.
 */
@Composable
private fun BackGestureIndicator(progress: Float, isLeft: Boolean) {
    val cs = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    val background = if (dark) cs.secondaryContainer else cs.secondaryFixedDim
    val arrow = if (dark) cs.onSecondaryContainer else cs.onSecondaryFixed
    val layoutDirection = LocalLayoutDirection.current
    Canvas(Modifier.size(48.dp)) {
        val p = progress.coerceIn(0f, 1f)
        // A17 BackPanel entry -> active interpolation: the background grows
        // from a small pill and the chevron thickens while swiping.
        val bgWidth = size.width * (0.30f + 0.70f * p)
        val bgHeight = size.height
        val bgLeft = if (isLeft) 0f else size.width - bgWidth
        drawRoundRect(
            color = background,
            topLeft = Offset(bgLeft, 0f),
            size = Size(bgWidth, bgHeight),
            cornerRadius = CornerRadius(bgWidth / 2f, bgWidth / 2f),
        )
        val entryLength = 8.6.dp.toPx()
        val activeLength = 6.4.dp.toPx()
        val entryHeight = 5.dp.toPx()
        val activeHeight = 7.2.dp.toPx()
        val dx = entryLength + (activeLength - entryLength) * p
        val dy = entryHeight + (activeHeight - entryHeight) * p
        val cx = bgLeft + bgWidth / 2f
        val cy = bgHeight / 2f
        val rtl = layoutDirection == LayoutDirection.Rtl
        val tipX = if (rtl) cx + dx / 2f else cx - dx / 2f
        val endX = if (rtl) cx - dx / 2f else cx + dx / 2f
        val path = Path().apply {
            moveTo(endX, cy - dy)
            lineTo(tipX, cy)
            lineTo(endX, cy + dy)
        }
        drawPath(
            path = path,
            color = arrow,
            style = Stroke(
                width = 4.dp.toPx(),
                cap = StrokeCap.Square,
                join = StrokeJoin.Miter,
            ),
        )
    }
}

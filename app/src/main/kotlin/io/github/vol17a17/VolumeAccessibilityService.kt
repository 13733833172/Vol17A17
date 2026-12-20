package io.github.vol17a17

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.accessibilityservice.AccessibilityService.ScreenshotResult
import android.accessibilityservice.AccessibilityService.TakeScreenshotCallback
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibratorManager
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.util.Log
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.Display
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import io.github.vol17a17.ui.AppTheme
import io.github.vol17a17.ui.CapsuleOverlay
import io.github.vol17a17.ui.CapsuleState
import io.github.vol17a17.ui.FullPanelState
import io.github.vol17a17.ui.VolumeCapsule
import io.github.vol17a17.ui.FullPanelBridge
import io.github.vol17a17.ui.VolumePanelDialog
import io.github.vol17a17.ui.blurPanelBitmap
import io.github.vol17a17.ui.averageLuminance
import io.github.vol17a17.ui.panelBlurRadiusDp
import io.github.vol17a17.ui.visualRingerModes
import kotlin.math.max
import kotlin.math.round
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class VolumeAccessibilityService :
    AccessibilityService(),
    LifecycleOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry: LifecycleRegistry by lazy { LifecycleRegistry(this) }
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    private lateinit var am: AudioManager
    private lateinit var wm: WindowManager
    private lateinit var pm: PowerManager

    private val capsuleState = CapsuleState()
    private val fullState = FullPanelState()
    private var fullOverlayDialog: VolumePanelDialog? = null
    private var capsuleRestackedForFullPanel = false
    private var lastBackdropCapture = 0L
    private val handler = Handler(Looper.getMainLooper())
    private var serviceScope: CoroutineScope? = null
    private val mediaPollRunnable = object : Runnable {
        override fun run() {
            if (::am.isInitialized) {
                val service = this@VolumeAccessibilityService
                if (FullPanelBridge.visible) refreshFullStateIfNeeded()
                if (!Prefs.devConsumeVolumeKeys(service) && capsuleRoot != null) {
                    refreshCapsuleState()
                }
                if (capsuleRoot != null) {
                    // Direct active-session query keeps the compact waveform
                    // reliable even if the notification listener is unbound.
                    val playing = MediaPlaybackMonitor.isMediaPlaying(service, am)
                    if (capsuleState.mediaPlaying != playing) {
                        VolLog.i("Capsule", "mediaPlaying=$playing")
                    }
                    capsuleState.mediaPlaying = playing
                }
            }
            handler.postDelayed(this, 500L)
        }
    }
    private var capsuleRoot: FrameLayout? = null
    private var capsuleCompose: ComposeView? = null
    private val lastNonZero = mutableMapOf<Int, Int>()
    private var repeatHeld = false
    private var repeatKey = 0
    private var prefListener: SharedPreferences.OnSharedPreferenceChangeListener? = null
    private var foregroundPackage: String? = null
    private var foregroundClass: String? = null
    /** First volume key only previews the capsule; the next key press changes volume. */
    private var previewKeyOnly = false
    private var previewKeyCode = 0
    private var previewKeyHeld = false
    private val previewHoldRunnable = Runnable {
        if (!previewKeyOnly || !previewKeyHeld) return@Runnable
        val key = previewKeyCode
        if (key != 0) promotePreviewToAdjust(key)
    }
    private var ringerReceiver: BroadcastReceiver? = null
    private var debugReceiver: BroadcastReceiver? = null
    private val capsuleVisible = mutableStateOf(false)
    private val hideRunnable = Runnable { hideCapsule() }
    private val hideFallbackRunnable = Runnable {
        if (capsuleRoot != null && !capsuleVisible.value) hideCapsuleNow()
    }
    private val repeatRunnable = object : Runnable {
        override fun run() {
            if (!repeatHeld || !Prefs.panelEnabled(this@VolumeAccessibilityService)) return
            if (!::am.isInitialized) return
            if (FullPanelBridge.visible) {
                adjustForFullPanel(repeatKey)
            } else {
                adjustByKey(repeatKey)
                scheduleHide()
            }
            haptic()
            handler.postDelayed(this, REPEAT_INTERVAL_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        Prefs.syncRecents(this)
        if (Prefs.keepAliveEnabled(this)) {
            try {
                ContextCompat.startForegroundService(
                    this,
                    Intent(this, KeepAliveService::class.java),
                )
            } catch (t: Throwable) {
                Log.w("Vol17KeepAlive", "Unable to start foreground keep-alive", t)
            }
        } else {
            try {
                stopService(Intent(this, KeepAliveService::class.java))
            } catch (_: Throwable) {
            }
        }
        if (Prefs.shizukuKeepAlive(this) && ShizukuKeepAlive.isAuthorized()) {
            Thread {
                ShizukuKeepAlive.apply(applicationContext)
            }.start()
        }
        if (lifecycleRegistry.currentState == Lifecycle.State.CREATED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
        am = getSystemService(AudioManager::class.java)
        wm = getSystemService(WindowManager::class.java)
        pm = getSystemService(PowerManager::class.java)
        FullPanelBridge.onGlobalAction = { action ->
            try {
                performGlobalAction(action)
            } catch (t: Throwable) {
                Log.w(TAG, "performGlobalAction($action) failed", t)
            }
        }
        try {
            // The listener can remain enabled but be unbound after an app
            // update; ask NotificationManagerService to bind it again.
            NotificationListenerService.requestRebind(
                ComponentName(this, MediaNotificationListenerService::class.java)
            )
        } catch (_: Throwable) {
        }
        serviceInfo?.let {
            it.flags = it.flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
            serviceInfo = it
        }
        refreshCapsuleState()
        serviceScope?.cancel()
        serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).also { scope ->
            scope.launch {
                MediaPlaybackMonitor.playing.collect { playing ->
                    if (Prefs.devMediaListener(this@VolumeAccessibilityService) && hasNotificationAccess()) {
                        capsuleState.mediaPlaying = playing
                    }
                }
            }
        }
        handler.removeCallbacks(mediaPollRunnable)
        handler.post(mediaPollRunnable)

        prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == Prefs.KEY_HIDE_FROM_RECENTS) {
                Prefs.syncRecents(this)
            }
            if (key == Prefs.KEY_PANEL_ENABLED && !Prefs.panelEnabled(this)) {
                stopRepeat()
                hideCapsule()
                try {
                    FullPanelBridge.dismiss()
                } catch (_: Throwable) {
                }
            }
        }
        try {
            Prefs.prefs(this).registerOnSharedPreferenceChangeListener(prefListener)
        } catch (_: Throwable) {
        }

        ringerReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (!::am.isInitialized) return
                refreshCapsuleState()
                if (FullPanelBridge.visible) {
                    fullState.refresh(this@VolumeAccessibilityService, am)
                }
            }
        }
        try {
            ContextCompat.registerReceiver(
                this,
                ringerReceiver,
                IntentFilter(AudioManager.RINGER_MODE_CHANGED_ACTION),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        } catch (_: Throwable) {
        }

        // Temporary debug bridge for automated verification; only compiled in
        // debuggable builds and removed from the release deliverable.
        if ((applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    when (intent?.action) {
                        ACTION_DEBUG_COMPACT -> {
                            if (FullPanelBridge.visible) {
                                try {
                                    FullPanelBridge.dismiss()
                                } catch (_: Throwable) {
                                }
                            }
                            showCapsule()
                        }
                        ACTION_DEBUG_PANEL -> openFullPanel()
                        ACTION_DEBUG_HIDE -> {
                            hideCapsule()
                            try {
                                FullPanelBridge.dismiss()
                            } catch (_: Throwable) {
                            }
                        }
                    }
                }
            }
            debugReceiver = receiver
            val filter = IntentFilter().apply {
                addAction(ACTION_DEBUG_COMPACT)
                addAction(ACTION_DEBUG_PANEL)
                addAction(ACTION_DEBUG_HIDE)
            }
            try {
                ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
            } catch (_: Throwable) {
                debugReceiver = null
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        val cls = event.className?.toString() ?: return
        foregroundPackage = pkg
        foregroundClass = cls
        if (pkg == "com.lerist.andvm") {
            Log.d("Vol17VM", "window state pkg=$pkg cls=$cls handoff=${isVmDisplayActivity(pkg, cls)}")
        }
        if (Prefs.devVmHandoff(this) && isVmDisplayActivity(pkg, cls)) {
            handler.post {
                if (FullPanelBridge.visible) FullPanelBridge.dismiss()
                if (capsuleRoot != null) hideCapsule()
            }
        }
    }

    private fun isVmDisplayActivity(pkg: String?, cls: String?): Boolean {
        if (pkg.isNullOrBlank()) return false
        val entries = Prefs.vmHandoffWhitelist(this)
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        for (entry in entries) {
            if (entry == "*") return true
            val slash = entry.indexOf('/')
            if (slash < 0) {
                if (entry == pkg) return true
                continue
            }
            val entryPkg = entry.substring(0, slash).trim()
            val entryActivity = entry.substring(slash + 1).trim()
            if (entryPkg != pkg || entryActivity.isEmpty()) continue
            if (entryActivity == "*") return true
            val activity = cls ?: continue
            if (activity == entryActivity ||
                activity == "$entryPkg.$entryActivity" ||
                activity.endsWith(".$entryActivity")
            ) {
                return true
            }
        }
        return false
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        stopRepeat()
        handler.removeCallbacks(hideRunnable)
        handler.removeCallbacks(mediaPollRunnable)
        serviceScope?.cancel()
        serviceScope = null
        hideCapsuleNow()
        try {
            FullPanelBridge.dismiss()
        } catch (_: Throwable) {
        }
        fullOverlayDialog?.dismiss()
        fullOverlayDialog = null
        FullPanelBridge.onClosed = null
        FullPanelBridge.onGlobalAction = null
        prefListener?.let {
            try {
                Prefs.prefs(this).unregisterOnSharedPreferenceChangeListener(it)
            } catch (_: Throwable) {
            }
        }
        prefListener = null
        ringerReceiver?.let {
            try {
                unregisterReceiver(it)
            } catch (_: Throwable) {
            }
        }
        ringerReceiver = null
        debugReceiver?.let {
            try {
                unregisterReceiver(it)
            } catch (_: Throwable) {
            }
        }
        debugReceiver = null
        try {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        } catch (_: Throwable) {
        }
        super.onDestroy()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (::wm.isInitialized && capsuleRoot != null) {
            try {
                wm.updateViewLayout(capsuleRoot, buildCapsuleLayoutParams())
            } catch (_: Throwable) {
            }
        }
        // A Dialog created from a service context does not get recreated by the
        // framework when the display rotates. Close and reopen it so its window
        // is measured with the new landscape/portrait configuration.
        val reopenOverlay = fullOverlayDialog != null && FullPanelBridge.visible
        if (reopenOverlay) {
            fullOverlayDialog?.dismiss()
            handler.postDelayed(
                {
                    if (!FullPanelBridge.visible && FullPanelBridge.state != null) {
                        openFullPanel()
                    }
                },
                80L,
            )
        }
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (!Prefs.panelEnabled(this)) {
            stopRepeat()
            return false
        }
        if (!::am.isInitialized || !::pm.isInitialized) return false
        val key = event.keyCode
        val volumeKey = key == KeyEvent.KEYCODE_VOLUME_UP ||
            key == KeyEvent.KEYCODE_VOLUME_DOWN ||
            key == KeyEvent.KEYCODE_VOLUME_MUTE

        // AndVM guests receive volume keys through the host Activity a.l.a,
        // and show their own volume panel. Hand the keys over there; the AndVM
        // main UI (a.i.b) and every other app keep using our A17 panel.
        if (foregroundPackage == "com.lerist.andvm") {
            Log.d(
                "Vol17VM",
                "key=${event.keyCode} action=${event.action} cache=$foregroundPackage/$foregroundClass " +
                    "handoff=${isVmDisplayActivity(foregroundPackage, foregroundClass)} " +
                    "consume=${Prefs.devConsumeVolumeKeys(this)}",
            )
        }
        if (Prefs.devVmHandoff(this) && isVmDisplayActivity(foregroundPackage, foregroundClass)) {
            stopRepeat()
            if (FullPanelBridge.visible) FullPanelBridge.dismiss()
            if (capsuleRoot != null) hideCapsule()
            return false
        }

        if (!Prefs.devConsumeVolumeKeys(this)) {
            // System-consistent mode: never consume volume keys. The system still
            // adjusts volume and shows its panel; foreground apps/VMs still receive
            // the key. We merely present our A17 UI on top.
            if (volumeKey && event.action == KeyEvent.ACTION_DOWN) {
                if (!FullPanelBridge.visible) {
                    captureBackdropForPanel()
                    showCapsule()
                }
            }
            return false
        }

        if (FullPanelBridge.visible) {
            if (!volumeKey) return false
            if (event.action == KeyEvent.ACTION_DOWN) {
                if (event.repeatCount > 0) return true
                adjustForFullPanel(key)
                // The compact capsule is allowed to auto-hide while the large
                // panel stays open. A volume key must bring it back above the
                // panel instead of only adjusting the hidden capsule.
                if (capsuleRoot == null || !capsuleVisible.value) {
                    showCapsule(force = true)
                }
                haptic()
                if (key != KeyEvent.KEYCODE_VOLUME_MUTE) startRepeat(key) else stopRepeat()
                return true
            }
            if (event.action == KeyEvent.ACTION_UP) {
                stopRepeat()
                return true
            }
            return false
        }

        if (!volumeKey) return false
        if (!pm.isInteractive) return false

        if (event.action == KeyEvent.ACTION_DOWN) {
            if (event.repeatCount > 0) {
                if (previewKeyOnly && key == previewKeyCode) {
                    // Some accessibility dispatchers do not surface hardware
                    // repeat events. Keep this path but also rely on the hold
                    // timer below.
                    promotePreviewToAdjust(key)
                }
                return true
            }
            val capsuleShown = capsuleRoot != null && capsuleVisible.value
            if (!capsuleShown) {
                // Android 17 volume keys: the first press only summons/previews
                // the compact capsule. Do not change volume until the next
                // press or a long-press repeat while the capsule is visible.
                previewKeyOnly = true
                previewKeyCode = key
                previewKeyHeld = true
                handler.removeCallbacks(previewHoldRunnable)
                handler.postDelayed(
                    previewHoldRunnable,
                    ViewConfiguration.getLongPressTimeout().toLong(),
                )
                Log.d(
                    "Vol17Key",
                    "preview only key=$key volume=${am.getStreamVolume(currentMainStream())}",
                )
                captureBackdropForPanel()
                showCapsule()
                scheduleHide()
                stopRepeat()
                return true
            }
            previewKeyOnly = false
            previewKeyCode = 0
            previewKeyHeld = false
            handler.removeCallbacks(previewHoldRunnable)
            Log.d(
                "Vol17Key",
                "adjust key=$key before=${am.getStreamVolume(currentMainStream())}",
            )
            captureBackdropForPanel()
            showCapsule()
            adjustByKey(key)
            haptic()
            scheduleHide()
            if (key != KeyEvent.KEYCODE_VOLUME_MUTE) startRepeat(key) else stopRepeat()
            return true
        }
        if (event.action == KeyEvent.ACTION_UP) {
            previewKeyOnly = false
            previewKeyCode = 0
            previewKeyHeld = false
            handler.removeCallbacks(previewHoldRunnable)
            stopRepeat()
            return true
        }
        return false
    }

    private fun promotePreviewToAdjust(key: Int) {
        if (!previewKeyOnly || key != previewKeyCode) return
        previewKeyOnly = false
        previewKeyCode = 0
        previewKeyHeld = false
        handler.removeCallbacks(previewHoldRunnable)
        captureBackdropForPanel()
        showCapsule()
        adjustByKey(key)
        haptic()
        scheduleHide()
        if (key != KeyEvent.KEYCODE_VOLUME_MUTE) {
            startRepeat(key)
        } else {
            stopRepeat()
        }
    }

    private fun startRepeat(key: Int) {
        repeatHeld = true
        repeatKey = key
        handler.removeCallbacks(repeatRunnable)
        handler.postDelayed(repeatRunnable, REPEAT_DELAY_MS)
    }

    private fun stopRepeat() {
        repeatHeld = false
        handler.removeCallbacks(repeatRunnable)
    }

    private fun refreshFullStateIfNeeded() {
        if (!::am.isInitialized) return
        try {
            // Refresh metadata/volume unconditionally while the panel is open
            //; state properties only emit when their values actually change.
            fullState.refresh(this, am)
        } catch (_: Throwable) {
        }
    }

    private fun currentMainStream(): Int {
        return when (am.mode) {
            AudioManager.MODE_IN_CALL, AudioManager.MODE_IN_COMMUNICATION ->
                AudioManager.STREAM_VOICE_CALL
            else -> AudioManager.STREAM_MUSIC
        }
    }

    private fun refreshCapsuleState() {
        if (!::am.isInitialized) return
        val stream = currentMainStream()
        try {
            capsuleState.stream = stream
            capsuleState.min = am.getStreamMinVolume(stream)
            capsuleState.max = am.getStreamMaxVolume(stream)
            capsuleState.volume = am.getStreamVolume(stream)
            capsuleState.ringerMode = am.ringerMode
            capsuleState.mediaPlaying = if (Prefs.devMediaListener(this) && hasNotificationAccess()) {
                MediaPlaybackMonitor.playing.value
            } else {
                am.isMusicActive
            }
            capsuleState.ringerModes = visualRingerModes(hasVibrator())
        } catch (_: Throwable) {
        }
    }

    private fun hasVibrator(): Boolean {
        return try {
            getSystemService(VibratorManager::class.java)?.defaultVibrator?.hasVibrator() == true
        } catch (_: Throwable) {
            false
        }
    }

    private fun setMainVolume(volume: Int) {
        if (!::am.isInitialized) return
        val target = volume.coerceIn(capsuleState.min, capsuleState.max)
        try {
            am.setStreamVolume(capsuleState.stream, target, 0)
            capsuleState.volume = am.getStreamVolume(capsuleState.stream)
            capsuleState.ringerMode = am.ringerMode
        } catch (_: Throwable) {
        }
        scheduleHide()
    }

    private fun setRingerMode(mode: Int) {
        if (!::am.isInitialized) return
        if (mode == AudioManager.RINGER_MODE_SILENT && !isDndGranted()) {
            try {
                startActivity(
                    Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Throwable) {
            }
            return
        }
        try {
            am.ringerMode = mode
        } catch (_: Throwable) {
        }
        capsuleState.ringerMode = am.ringerMode
        capsuleState.ringerModes = visualRingerModes(hasVibrator())
        scheduleHide()
    }

    private fun hasNotificationAccess(): Boolean {
        return try {
            getSystemService(NotificationManager::class.java)
                ?.isNotificationListenerAccessGranted(
                    ComponentName(this, MediaNotificationListenerService::class.java)
                ) == true
        } catch (_: Throwable) {
            false
        }
    }

    private fun isDndGranted(): Boolean {
        return try {
            getSystemService(NotificationManager::class.java)
                ?.isNotificationPolicyAccessGranted() == true
        } catch (_: Throwable) {
            false
        }
    }

    private fun adjustByKey(key: Int) {
        if (!::am.isInitialized) return
        val stream = currentMainStream()
        val max = am.getStreamMaxVolume(stream)
        val min = am.getStreamMinVolume(stream)
        val cur = am.getStreamVolume(stream)
        val step = max(1, round((max - min) / 15f).toInt())
        val target = when (key) {
            KeyEvent.KEYCODE_VOLUME_UP -> (cur + step).coerceAtMost(max)
            KeyEvent.KEYCODE_VOLUME_DOWN -> (cur - step).coerceAtLeast(min)
            KeyEvent.KEYCODE_VOLUME_MUTE -> toggleMute(stream, min, max, cur, step)
            else -> cur
        }
        if (target != cur) {
            try {
                am.setStreamVolume(stream, target, 0)
            } catch (_: Throwable) {
            }
        }
        capsuleState.stream = stream
        capsuleState.min = min
        capsuleState.max = max
        capsuleState.volume = am.getStreamVolume(stream)
        capsuleState.ringerMode = am.ringerMode
    }

    private fun toggleMute(stream: Int, min: Int, max: Int, cur: Int, step: Int): Int {
        return if (cur > min) {
            lastNonZero[stream] = cur
            min
        } else {
            val restore = lastNonZero[stream]
            if (restore != null && restore > min) restore.coerceAtMost(max)
            else (min + maxOf(step, (max - min) / 3)).coerceAtMost(max)
        }
    }

    private fun adjustForFullPanel(key: Int) {
        if (!::am.isInitialized) return
        val stream = currentMainStream()
        val max = am.getStreamMaxVolume(stream)
        val min = am.getStreamMinVolume(stream)
        val cur = am.getStreamVolume(stream)
        val step = max(1, round((max - min) / 15f).toInt())
        val target = when (key) {
            KeyEvent.KEYCODE_VOLUME_UP -> (cur + step).coerceAtMost(max)
            KeyEvent.KEYCODE_VOLUME_DOWN -> (cur - step).coerceAtLeast(min)
            KeyEvent.KEYCODE_VOLUME_MUTE -> toggleMute(stream, min, max, cur, step)
            else -> cur
        }
        if (target != cur) {
            try {
                am.setStreamVolume(stream, target, 0)
            } catch (_: Throwable) {
            }
        }
        try {
            fullState.refresh(this, am)
            if (capsuleRoot != null) refreshCapsuleState()
            if (fullOverlayDialog != null && !capsuleRestackedForFullPanel && capsuleRoot != null) {
                capsuleRestackedForFullPanel = true
                restackCapsuleAboveFullPanel()
            }
        } catch (_: Throwable) {
        }
    }

    private fun buildCapsuleLayoutParams(): WindowManager.LayoutParams {
        val density = resources.displayMetrics.density
        val screenH = wm.currentWindowMetrics.bounds.height()
        val adaptive = Prefs.devAdaptiveLayout(this)
        // AOSP VolumeDialog: WRAP_CONTENT width (176dp minWidth), MATCH_PARENT
        // height, Gravity.END, and it does NOT set FLAG_LAYOUT_IN_SCREEN, so the
        // window is laid out inside the system-bar safe area. Reproduce that in
        // adaptive mode; the old fixed layout keeps the old flags for rollback.
        val width = (176f * density).toInt()
        val height = if (adaptive) {
            WindowManager.LayoutParams.MATCH_PARENT
        } else {
            (466f * density).toInt()
        }
        val baseFlags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
        // Always lay the capsule window out on the full display. Without
        // FLAG_LAYOUT_IN_SCREEN the window is inset by the portrait status bar
        // (but not in landscape), shifting the vertically-centred capsule
        // down by half the status-bar inset — the reported portrait-only offset.
        val flags = baseFlags or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        val lp = WindowManager.LayoutParams(
            width,
            height,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT,
        )
        lp.gravity = if (adaptive) Gravity.END else Gravity.TOP or Gravity.END
        // No system-bar fitting: measured against Android 17 on the same
        // 1440x3200 screen, the official capsule is vertically centred on the
        // display (center y=1600). Fitting system bars shifted our capsule down
        // by half the status-bar inset (~80px at 520dpi).
        lp.y = if (adaptive) 0 else screenH / 2 - (281f * density).toInt()
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            lp.fitInsetsSides = 0
            lp.fitInsetsTypes = 0
        }
        return lp
    }

    private fun showCapsule(force: Boolean = false) {
        if (FullPanelBridge.visible && !force) return
        if (capsuleRoot != null) {
            capsuleVisible.value = true
            handler.removeCallbacks(hideFallbackRunnable)
            scheduleHide()
            return
        }
        if (!::am.isInitialized || !::wm.isInitialized) return
        refreshCapsuleState()
        capsuleState.drawerOpen = false
        val frame = TouchOutsideFrame(this)
        frame.setViewTreeLifecycleOwner(this)
        frame.setViewTreeSavedStateRegistryOwner(this)
        val composeView = ComposeView(this)
        composeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
        composeView.setViewTreeLifecycleOwner(this)
        composeView.setViewTreeSavedStateRegistryOwner(this)
        composeView.setContent {
            AppTheme {
                CapsuleOverlay(
                    state = capsuleState,
                    visible = capsuleVisible.value,
                    onHidden = { if (!capsuleVisible.value) hideCapsuleNow() },
                    onVolumeChange = { setMainVolume(it) },
                    onRingerModeChange = { setRingerMode(it) },
                    onInteraction = { scheduleHide() },
                    onOpenFullPanel = {
                        if (Prefs.devCapsuleSystemPanel(this@VolumeAccessibilityService)) {
                            showSystemVolumePanel()
                        } else {
                            openFullPanel()
                        }
                    },
                    adaptive = Prefs.devAdaptiveLayout(this@VolumeAccessibilityService),
                )
            }
        }
        frame.addView(
            composeView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )
        frame.onTouchOutside = { hideCapsule() }
        capsuleVisible.value = true
        try {
            wm.addView(frame, buildCapsuleLayoutParams())
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to add volume capsule", t)
            capsuleVisible.value = false
            try {
                composeView.disposeComposition()
            } catch (_: Throwable) {
            }
            return
        }
        capsuleRoot = frame
        capsuleCompose = composeView
        frame.post { updateCapsuleBackdropOffset() }
        frame.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            updateCapsuleBackdropOffset()
        }
        if (Prefs.devAdaptiveLayout(this)) {
            CapsuleTouchRegion.install(frame)
        }
        scheduleHide()
    }

    /**
     * The capsule window is laid out inside the system-bar safe area, so its
     * top is not y=0 even though the backdrop snapshot is full-screen. Sample
     * the snapshot at the window's real on-screen origin; otherwise the blur
     * is shifted up/down and its colored bands do not line up with the
     * wallpaper behind the capsule.
     */
    private fun updateCapsuleBackdropOffset() {
        val root = capsuleRoot ?: return
        try {
            val location = IntArray(2)
            root.getLocationOnScreen(location)
            capsuleState.backdropOffsetX = location[0]
            capsuleState.backdropOffsetY = location[1]
            Log.d(
                "Vol17Blur",
                "capsule origin ${location[0]},${location[1]}",
            )
        } catch (_: Throwable) {
        }
    }

    private fun hideCapsule() {
        handler.removeCallbacks(hideRunnable)
        handler.removeCallbacks(previewHoldRunnable)
        previewKeyOnly = false
        previewKeyCode = 0
        previewKeyHeld = false
        capsuleState.drawerOpen = false
        if (capsuleRoot == null) return
        if (!capsuleVisible.value) return
        capsuleVisible.value = false
        handler.removeCallbacks(hideFallbackRunnable)
        handler.postDelayed(hideFallbackRunnable, 1500L)
    }

    private fun hideCapsuleNow() {
        handler.removeCallbacks(hideRunnable)
        handler.removeCallbacks(previewHoldRunnable)
        previewKeyOnly = false
        previewKeyCode = 0
        previewKeyHeld = false
        handler.removeCallbacks(hideFallbackRunnable)
        capsuleState.drawerOpen = false
        capsuleVisible.value = false
        val root = capsuleRoot ?: return
        capsuleRoot = null
        try {
            wm.removeView(root)
        } catch (_: Throwable) {
        }
        try {
            capsuleCompose?.disposeComposition()
        } catch (_: Throwable) {
        }
        capsuleCompose = null
    }

    private fun scheduleHide() {
        handler.removeCallbacks(hideRunnable)
        if (capsuleRoot != null) {
            handler.postDelayed(hideRunnable, Prefs.timeoutSec(this) * 1000L)
        }
    }

    /**
     * The full panel blurs only its own backing area. Grab the screen before
     * the panel (and preferably before the compact capsule) appears, then let
     * Compose blur that snapshot behind the translucent panel surface.
     * Android 12/12L intentionally use the opaque Material fallback.
     */
    private fun captureBackdropForPanel() {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) return
        if (!Prefs.devBlur(this)) return
        // Never include our own compact capsule in the panel backdrop. A clean
        // snapshot is captured before the capsule is first shown; subsequent
        // volume-key presses keep that snapshot.
        if (capsuleRoot != null) return
        val now = SystemClock.uptimeMillis()
        if (now - lastBackdropCapture < 350L) return
        lastBackdropCapture = now
        try {
            takeScreenshot(
                Display.DEFAULT_DISPLAY,
                mainExecutor,
                object : TakeScreenshotCallback {
                    override fun onSuccess(screenshot: ScreenshotResult) {
                        try {
                            val buffer = screenshot.hardwareBuffer
                            val bitmap = Bitmap.wrapHardwareBuffer(
                                buffer,
                                screenshot.colorSpace,
                            )?.copy(Bitmap.Config.ARGB_8888, false)
                            buffer.close()
                            if (bitmap != null) {
                                // A17 asks for a 34dp blur radius, but our
                                // downscaled two-pass box blur spreads visibly
                                // wider than Android's BackgroundBlurDrawable.
                                // Measured against the A17 full-panel reference,
                                // the normalized stripe-edge gradient was ~2x
                                // sharper in A17 (6 vs 9 per 20px at the same
                                // contrast normalization), so use 16dp internally
                                // to match the official blur range.
                                val radius = (
                                    panelBlurRadiusDp(this@VolumeAccessibilityService, 16f) *
                                        resources.displayMetrics.density
                                    ).toInt()
                                // A17's volume_dialog_background_surface_blur_radius
                                // is 23dp (R.dimen in VolumeDialogRingerViewBinder).
                                val capsuleRadius = (
                                    panelBlurRadiusDp(this@VolumeAccessibilityService, 23f) *
                                        resources.displayMetrics.density
                                    ).toInt()
                                Thread {
                                    val blurred = try {
                                        blurPanelBitmap(bitmap, radius)
                                    } catch (t: Throwable) {
                                        Log.w("Vol17Blur", "bitmap blur failed", t)
                                        null
                                    }
                                    val capsuleBlurred = try {
                                        blurPanelBitmap(bitmap, capsuleRadius)
                                    } catch (t: Throwable) {
                                        Log.w("Vol17Blur", "capsule bitmap blur failed", t)
                                        null
                                    }
                                    bitmap.recycle()
                                    if (blurred != null && capsuleBlurred != null) {
                                        handler.post {
                                            FullPanelBridge.backdrop = blurred
                                            FullPanelBridge.state?.backdrop = blurred
                                            capsuleState.backdrop = capsuleBlurred
                                            capsuleState.backdropLuminance =
                                                averageLuminance(capsuleBlurred)
                                            updateCapsuleBackdropOffset()
                                            Log.d(
                                                "Vol17Blur",
                                                "backdrop captured ${blurred.width}x${blurred.height}",
                                            )
                                        }
                                    }
                                }.start()
                            }
                        } catch (t: Throwable) {
                            Log.w("Vol17Blur", "backdrop conversion failed", t)
                        }
                    }

                    override fun onFailure(errorCode: Int) {
                        Log.w("Vol17Blur", "backdrop screenshot failed: $errorCode")
                    }
                },
            )
        } catch (t: Throwable) {
            Log.w("Vol17Blur", "unable to request backdrop screenshot", t)
        }
    }

    private fun openFullPanel() {
        if (FullPanelBridge.visible) return
        // A17 keeps the compact capsule and the full panel on screen together.
        // Keep the capsule alive; it still updates from volume-key changes below.
        if (!::am.isInitialized) return
        refreshCapsuleState()
        fullState.refresh(this, am)
        fullState.backdrop = FullPanelBridge.backdrop
        FullPanelBridge.state = fullState
        FullPanelBridge.visible = true
        if (FullPanelBridge.backdrop == null) captureBackdropForPanel()
        FullPanelBridge.finishHost = null
        FullPanelBridge.onClosed = {
            capsuleRestackedForFullPanel = false
            if (capsuleRoot != null) scheduleHide()
        }
        // The compact capsule keeps its own auto-hide timer even while the
        // expanded panel is on screen; it must not stay forever.
        scheduleHide()

        if (Prefs.devFullPanelOverlay(this)) {
            val dialog = VolumePanelDialog(this, fullState) {
                fullOverlayDialog = null
                if (FullPanelBridge.visible) {
                    FullPanelBridge.visible = false
                    FullPanelBridge.finishHost = null
                    FullPanelBridge.notifyClosed()
                }
            }
            fullOverlayDialog = dialog
            FullPanelBridge.finishHost = { fullOverlayDialog?.dismiss() }
            try {
                dialog.show()
            } catch (t: Throwable) {
                Log.w(TAG, "Unable to open overlay full panel", t)
                fullOverlayDialog = null
                FullPanelBridge.visible = false
                FullPanelBridge.state = null
                return
            }
            // The capsule is behind the overlay panel by default; a later volume
            // key press brings it above (handled in adjustForFullPanel).
            capsuleRestackedForFullPanel = false
            return
        }

        try {
            startActivity(
                Intent(this, FullPanelHostActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_NO_ANIMATION
                    )
                }
            )
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to open full volume panel host", t)
            FullPanelBridge.visible = false
            FullPanelBridge.state = null
        }
    }

    private fun showSystemVolumePanel() {
        if (!::am.isInitialized) return
        try {
            // ADJUST_SAME + FLAG_SHOW_UI asks the framework volume controller to show
            // its own panel without changing the current level.
            am.adjustStreamVolume(
                currentMainStream(),
                AudioManager.ADJUST_SAME,
                AudioManager.FLAG_SHOW_UI,
            )
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to show system volume panel", t)
        }
        hideCapsule()
    }

    private fun restackCapsuleAboveFullPanel() {
        val root = capsuleRoot ?: return
        if (!::wm.isInitialized) return
        try {
            wm.removeView(root)
            wm.addView(root, buildCapsuleLayoutParams())
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to restack capsule above full panel", t)
        }
    }

    private fun haptic() {
        if (!Prefs.haptics(this)) return
        try {
            val view = capsuleRoot
            view?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        } catch (_: Throwable) {
        }
    }

    private class TouchOutsideFrame(context: Context) : FrameLayout(context) {
        var onTouchOutside: (() -> Unit)? = null
        override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
            if (ev.action == MotionEvent.ACTION_OUTSIDE) {
                onTouchOutside?.invoke()
                return true
            }
            return super.dispatchTouchEvent(ev)
        }
    }

    private companion object {
        const val TAG = "Vol17Service"
        const val REPEAT_DELAY_MS = 350L
        const val REPEAT_INTERVAL_MS = 60L
        const val ACTION_DEBUG_COMPACT = "io.github.vol17a17.DEBUG_COMPACT"
        const val ACTION_DEBUG_PANEL = "io.github.vol17a17.DEBUG_PANEL"
        const val ACTION_DEBUG_HIDE = "io.github.vol17a17.DEBUG_HIDE"
    }
}

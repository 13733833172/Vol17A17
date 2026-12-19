package io.github.vol17a17.ui

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Process-local handoff between VolumeAccessibilityService (which owns volume
 * key handling and FullPanelState) and FullPanelHostActivity (which hosts the
 * ComponentDialog so the system can route predictive back gestures to it).
 *
 * The panel used to be a TYPE_ACCESSIBILITY_OVERLAY dialog created directly
 * from the service; such windows do not receive system edge back gestures.
 * Hosting the same dialog from an Activity window gives it the normal app
 * dialog window type, so PredictiveBackHandler receives gesture progress.
 */
object FullPanelBridge {
    var state: FullPanelState? = null
    /** Snapshot of the screen taken before the panel window appears. */
    var backdrop: Bitmap? = null
    var visible by mutableStateOf(false)
    /** Set by the host Activity so the service can dismiss it. */
    var finishHost: (() -> Unit)? = null
    /** Invoked once when the panel has been dismissed, including back/outside dismissal. */
    var onClosed: (() -> Unit)? = null
    /** Official AccessibilityService.performGlobalAction hook for overlay navigation. */
    var onGlobalAction: ((Int) -> Unit)? = null

    fun dismiss() {
        if (!visible) return
        visible = false
        val finish = finishHost
        finishHost = null
        finish?.invoke()
        onClosed?.invoke()
    }

    fun notifyClosed() {
        onClosed?.invoke()
    }
}

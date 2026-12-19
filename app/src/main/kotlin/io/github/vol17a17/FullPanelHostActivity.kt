package io.github.vol17a17

import android.content.Intent
import android.content.res.Configuration
import android.media.AudioManager
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.LocalIndication
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.view.WindowCompat
import io.github.vol17a17.ui.AppTheme
import io.github.vol17a17.ui.FullPanelBridge
import io.github.vol17a17.ui.FullPanelState
import io.github.vol17a17.ui.FullVolumePanelScreen
import io.github.vol17a17.ui.MediaOutputDialogContent
import io.github.vol17a17.ui.mediaoutput.Vol17MediaOutputDialog
import io.github.vol17a17.ui.NoIndication
import io.github.vol17a17.ui.openSystemOutputSwitcher

/**
 * Transparent Activity that renders the full volume panel in its own window.
 *
 * The panel used to be a ComponentDialog on top of this Activity, but a Dialog
 * window did not receive system predictive-back gestures on the test device.
 * An Activity window does, so the Compose panel (and its PredictiveBackHandler)
 * is hosted directly here. Volume keys are still owned by VolumeAccessibilityService
 * and update the shared FullPanelState through FullPanelBridge.
 */
class FullPanelHostActivity : ComponentActivity() {
    private var mediaDialog: Vol17MediaOutputDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        overridePendingTransition(0, 0)
        enableEdgeToEdge()
        Prefs.syncRecents(this)
        // Draw under the system bars with no system-bar inset fitting.
        // AOSP's volume dialog has no FLAG_DIM_BEHIND / window dim: dimming the
        // whole window also dims the content behind the translucent panel and
        // makes every blurred/tinted color compare wrong. The panel's own
        // backdrop blur is the only background treatment.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM
        )
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            window.attributes = window.attributes.apply {
                fitInsetsSides = 0
                fitInsetsTypes = 0
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
        }
        val night = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        WindowCompat.getInsetsController(window, window.decorView)
            .isAppearanceLightNavigationBars = !night

        if (!FullPanelBridge.visible) {
            finish()
            return
        }

        val am = getSystemService(AudioManager::class.java)
        if (am == null) {
            FullPanelBridge.visible = false
            finish()
            return
        }
        val state = FullPanelBridge.state ?: FullPanelState().also {
            it.refresh(this, am)
            FullPanelBridge.state = it
        }
        FullPanelBridge.finishHost = { finish() }

        setContent {
            CompositionLocalProvider(LocalIndication provides NoIndication) {
                AppTheme {
                    FullVolumePanelScreen(
                        state = state,
                        onValueChange = { row, value -> state.setVolume(am, row, value) },
                        onDismissRequest = { openSettings ->
                            if (openSettings) openSoundSettings()
                            FullPanelBridge.dismiss()
                        },
                        onHeaderClick = {
                            if (Prefs.devDeviceSwitcher(this@FullPanelHostActivity) &&
                                openSystemOutputSwitcher(this@FullPanelHostActivity)
                            ) {
                                // Accessibility-overlay/system dialog windows are
                                // above the panel on some ROMs; close our panel
                                // after launching so the system UI is visible.
                                FullPanelBridge.dismiss()
                            } else {
                                state.mediaOutputOpen = true
                            }
                        },
                        onConnectDevice = {
                            openBluetoothSettings()
                            FullPanelBridge.dismiss()
                        },
                    )
                }
            }
        }
    }

    private fun showMediaOutputDialog(state: FullPanelState, am: AudioManager) {
        if (mediaDialog?.isShowing == true) return
        val dialog = Vol17MediaOutputDialog(this) {
            AppTheme {
                MediaOutputDialogContent(
                    state = state,
                    onValueChange = { row, value -> state.setVolume(am, row, value) },
                    onConnectDevice = {
                        mediaDialog?.dismiss()
                        openBluetoothSettings()
                        finish()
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

    override fun onDestroy() {
        mediaDialog?.dismiss()
        mediaDialog = null
        val wasVisible = FullPanelBridge.visible
        FullPanelBridge.visible = false
        FullPanelBridge.finishHost = null
        if (wasVisible) FullPanelBridge.notifyClosed()
        super.onDestroy()
    }

    private fun openSoundSettings() {
        try {
            startActivity(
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
                startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (t: Throwable) {
                Log.w("VolPanel", "Unable to open Bluetooth settings ${intent.action}", t)
            }
        }
    }
}

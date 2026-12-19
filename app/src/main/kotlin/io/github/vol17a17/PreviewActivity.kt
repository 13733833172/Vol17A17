package io.github.vol17a17

import android.media.AudioManager
import android.os.Bundle
import android.os.VibratorManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.vol17a17.ui.AppTheme
import io.github.vol17a17.ui.CapsuleState
import io.github.vol17a17.ui.FullPanelState
import io.github.vol17a17.ui.VolumeCapsule
import io.github.vol17a17.ui.VolumePanelDialog
import io.github.vol17a17.ui.visualRingerModes

/**
 * Visual preview of the compact capsule over a wallpaper-like background.
 * The real accessibility overlay uses the same [VolumeCapsule] composable.
 */
class PreviewActivity : ComponentActivity() {
    private val fullState = FullPanelState()
    private var fullDialog: VolumePanelDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Prefs.syncRecents(this)
        val am = getSystemService(AudioManager::class.java)
        val initial = CapsuleState().apply {
            stream = AudioManager.STREAM_MUSIC
            max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            min = am.getStreamMinVolume(AudioManager.STREAM_MUSIC)
            volume = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            ringerMode = am.ringerMode
            mediaPlaying = am.isMusicActive
            val vibrator = getSystemService(VibratorManager::class.java)?.defaultVibrator
            ringerModes = visualRingerModes(vibrator?.hasVibrator() == true)
        }
        setContent {
            AppTheme {
                val state = remember { initial }
                var capsuleVisible by remember { mutableStateOf(true) }
                Box(Modifier.fillMaxSize()) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(0xFF173536),
                                        Color(0xFF1F5B5A),
                                        Color(0xFF83A9A6),
                                    )
                                )
                            )
                    )
                    val adaptive = Prefs.devAdaptiveLayout(this@PreviewActivity)
                    if (capsuleVisible) {
                        VolumeCapsule(
                            state = state,
                            adaptive = adaptive,
                            onVolumeChange = { state.volume = it },
                            onRingerModeChange = { state.ringerMode = it },
                            onOpenFullPanel = {
                                if (fullDialog?.isShowing != true) {
                                    fullState.refresh(this@PreviewActivity, am)
                                    capsuleVisible = false
                                    fullDialog = VolumePanelDialog(
                                        this@PreviewActivity,
                                        fullState,
                                        onDismissed = { capsuleVisible = true },
                                    ).also { it.show() }
                                }
                            },
                            modifier = if (adaptive) {
                                Modifier
                                    .align(Alignment.CenterEnd)
                                    .fillMaxHeight()
                                    .width(176.dp)
                            } else {
                                Modifier
                                    .align(Alignment.CenterEnd)
                                    .offset(y = (-48).dp)
                                    .width(176.dp)
                                    .height(466.dp)
                            },
                        )
                    }
                }
            }
        }
    }
}

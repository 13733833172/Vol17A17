package io.github.vol17a17.ui

import android.graphics.Bitmap
import android.media.AudioManager
import androidx.annotation.DrawableRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.vol17a17.R

/**
 * Observable state for the compact volume capsule. The service (or the preview
 * screen) owns one instance and updates it on the main thread.
 */
class CapsuleState {
    var volume by mutableIntStateOf(0)
    var min by mutableIntStateOf(0)
    var max by mutableIntStateOf(150)
    var stream by mutableIntStateOf(AudioManager.STREAM_MUSIC)
    var ringerMode by mutableIntStateOf(AudioManager.RINGER_MODE_NORMAL)
    var drawerOpen by mutableStateOf(false)
    var mediaPlaying by mutableStateOf(false)
    /** Blurred full-screen snapshot used behind the compact capsule. */
    var backdrop by mutableStateOf<Bitmap?>(null)
    /** Average luminance (0..1) of the blurred snapshot, for the A17 mask. */
    var backdropLuminance by mutableFloatStateOf(0f)
    var backdropOffsetX by mutableIntStateOf(0)
    var backdropOffsetY by mutableIntStateOf(0)

    /** Visual order in the ringer drawer, top to bottom, matching Android 17. */
    var ringerModes: List<Int> by mutableStateOf(visualRingerModes(true))
}

/**
 * AOSP lists the ringer modes as normal, silent, then vibrate, but binds the
 * children in reverse (childCount - index), so the drawer shows vibrate at the
 * top, then silent, then normal at the bottom.
 */
fun visualRingerModes(hasVibrator: Boolean): List<Int> {
    val modes = mutableListOf(AudioManager.RINGER_MODE_NORMAL, AudioManager.RINGER_MODE_SILENT)
    if (hasVibrator) modes.add(AudioManager.RINGER_MODE_VIBRATE)
    return modes.reversed()
}

@DrawableRes
fun streamIconRes(
    stream: Int,
    level: Int,
    min: Int,
    max: Int,
    ringerMode: Int,
): Int {
    val offline = level <= min
    if (offline) {
        val ringerOffline = when (ringerMode) {
            AudioManager.RINGER_MODE_VIBRATE -> R.drawable.ic_volume_ringer_vibrate
            AudioManager.RINGER_MODE_SILENT -> R.drawable.ic_ring_volume_off
            else -> 0
        }
        if (ringerOffline != 0 && (stream == AudioManager.STREAM_RING || stream == AudioManager.STREAM_NOTIFICATION)) {
            return ringerOffline
        }
        return when (stream) {
            AudioManager.STREAM_MUSIC -> R.drawable.ic_volume_media_mute
            AudioManager.STREAM_NOTIFICATION -> R.drawable.ic_volume_ringer_mute
            AudioManager.STREAM_RING -> R.drawable.ic_volume_ringer_vibrate
            AudioManager.STREAM_ALARM -> R.drawable.ic_volume_alarm_mute
            AudioManager.STREAM_SYSTEM -> R.drawable.ic_volume_system_mute
            AudioManager.STREAM_ASSISTANT -> R.drawable.ic_volume_voice_chat_mute
            else -> R.drawable.ic_volume_media_mute
        }
    }
    return when (stream) {
        AudioManager.STREAM_MUSIC -> R.drawable.ic_volume_media
        AudioManager.STREAM_RING -> R.drawable.ic_ring_volume
        AudioManager.STREAM_NOTIFICATION -> R.drawable.ic_volume_ringer
        AudioManager.STREAM_ALARM -> R.drawable.ic_alarm
        AudioManager.STREAM_VOICE_CALL -> R.drawable.ic_phone_expressive
        AudioManager.STREAM_SYSTEM -> R.drawable.ic_volume_system
        AudioManager.STREAM_ASSISTANT -> R.drawable.ic_volume_voice_chat
        else -> R.drawable.ic_volume_media
    }
}

fun streamLabelRes(stream: Int): Int = when (stream) {
    AudioManager.STREAM_VOICE_CALL -> R.string.volume_call
    AudioManager.STREAM_RING -> R.string.volume_ring
    AudioManager.STREAM_NOTIFICATION -> R.string.volume_notification
    AudioManager.STREAM_ALARM -> R.string.volume_alarm
    AudioManager.STREAM_SYSTEM -> R.string.volume_system
    AudioManager.STREAM_ASSISTANT -> R.string.volume_assistant
    else -> R.string.volume_media
}

@DrawableRes
fun ringerIconRes(mode: Int): Int = when (mode) {
    AudioManager.RINGER_MODE_SILENT -> R.drawable.ic_notifications_off
    AudioManager.RINGER_MODE_VIBRATE -> R.drawable.ic_mobile_vibrate
    else -> R.drawable.ic_notifications_active
}

fun ringerLabelRes(mode: Int): Int = when (mode) {
    AudioManager.RINGER_MODE_SILENT -> R.string.ringer_silent
    AudioManager.RINGER_MODE_VIBRATE -> R.string.ringer_vibrate
    else -> R.string.ringer_normal
}

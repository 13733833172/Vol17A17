package io.github.vol17a17

import android.content.ComponentName
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.util.Log

/**
 * The official media-playback signal available to a normal app: with the user's
 * notification access, MediaSessionManager can expose active sessions and their
 * PlaybackState. AOSP's volume dialog uses the same active-session playback state
 * to decide whether to show the audio-bars animation.
 */
class MediaNotificationListenerService : NotificationListenerService() {

    private var sessions: MediaSessionManager? = null
    private val controllers = mutableMapOf<MediaSession.Token, MediaController>()
    private val handler = Handler(Looper.getMainLooper())
    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            refresh()
        }
    }
    private val activeSessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { list ->
            updateControllers(list)
        }
    private val component: ComponentName
        get() = ComponentName(this, MediaNotificationListenerService::class.java)

    override fun onListenerConnected() {
        super.onListenerConnected()
        try {
            val manager = getSystemService(MediaSessionManager::class.java)
            sessions = manager
            manager?.addOnActiveSessionsChangedListener(activeSessionsListener, component)
            updateControllers(manager?.getActiveSessions(component))
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to read active media sessions", t)
            MediaPlaybackMonitor.setPlaying(false)
        }
    }

    override fun onListenerDisconnected() {
        teardown()
        MediaPlaybackMonitor.setPlaying(false)
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        teardown()
        MediaPlaybackMonitor.setPlaying(false)
        super.onDestroy()
    }

    private fun teardown() {
        try {
            sessions?.removeOnActiveSessionsChangedListener(activeSessionsListener)
        } catch (_: Throwable) {
        }
        sessions = null
        clearControllers()
    }

    private fun updateControllers(list: List<MediaController>?) {
        clearControllers()
        list?.forEach { controller ->
            controllers[controller.sessionToken] = controller
            try {
                controller.registerCallback(controllerCallback, handler)
            } catch (_: Throwable) {
            }
        }
        refresh()
    }

    private fun clearControllers() {
        controllers.values.forEach {
            try {
                it.unregisterCallback(controllerCallback)
            } catch (_: Throwable) {
            }
        }
        controllers.clear()
    }

    private fun refresh() {
        val active = controllers.values.any { controller ->
            val state = controller.playbackState?.state ?: PlaybackState.STATE_NONE
            state == PlaybackState.STATE_PLAYING ||
                state == PlaybackState.STATE_BUFFERING ||
                state == PlaybackState.STATE_CONNECTING ||
                state == PlaybackState.STATE_FAST_FORWARDING ||
                state == PlaybackState.STATE_REWINDING
        }
        MediaPlaybackMonitor.setPlaying(active)
    }

    private companion object {
        const val TAG = "Vol17Media"
    }
}

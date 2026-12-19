package io.github.vol17a17

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MediaPlaybackInfo(
    val playing: Boolean = false,
    val appPackage: String? = null,
    val appLabel: String? = null,
    val appIcon: Bitmap? = null,
    val title: String? = null,
    val artist: String? = null,
    val albumArt: Bitmap? = null,
)

/**
 * Process-wide media playback state and the metadata of the active session.
 * The Volume UI needs app name / title / artist / album art for the A17 media
 * output design and the cover-derived color scheme.
 */
object MediaPlaybackMonitor {
    private val _playing = MutableStateFlow(false)
    val playing: StateFlow<Boolean> = _playing.asStateFlow()

    private val _info = MutableStateFlow(MediaPlaybackInfo())
    val info: StateFlow<MediaPlaybackInfo> = _info.asStateFlow()

    private var artworkKey: String? = null
    private var artworkCache: Bitmap? = null
    private var appIconPackage: String? = null
    private var appIconCache: Bitmap? = null

    fun setPlaying(value: Boolean) {
        _playing.value = value
    }

    private fun isActiveState(state: Int): Boolean = when (state) {
        PlaybackState.STATE_PLAYING,
        PlaybackState.STATE_BUFFERING,
        PlaybackState.STATE_CONNECTING,
        PlaybackState.STATE_FAST_FORWARDING,
        PlaybackState.STATE_REWINDING,
        -> true
        else -> false
    }

    private fun activeController(context: Context): MediaController? {
        return try {
            val manager = context.getSystemService(MediaSessionManager::class.java)
                ?: return null
            val component = ComponentName(context, MediaNotificationListenerService::class.java)
            manager.getActiveSessions(component).firstOrNull { controller ->
                isActiveState(controller.playbackState?.state ?: PlaybackState.STATE_NONE)
            }
        } catch (_: Throwable) {
            null
        }
    }

    /** Robust playback detection used by the full panel and the capsule. */
    fun isMediaPlaying(context: Context, am: AudioManager): Boolean {
        if (activeController(context) != null) return true
        return try {
            _playing.value || am.isMusicActive
        } catch (_: Throwable) {
            _playing.value
        }
    }

    private fun appLabel(context: Context, packageName: String?): String? {
        if (packageName.isNullOrBlank()) return null
        return try {
            val pm = context.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
        } catch (_: Throwable) {
            null
        }
    }

    private fun appIcon(context: Context, packageName: String?): Bitmap? {
        if (packageName.isNullOrBlank()) return null
        if (packageName == appIconPackage) return appIconCache
        val bitmap = try {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            val width = drawable.intrinsicWidth.coerceAtLeast(1)
            val height = drawable.intrinsicHeight.coerceAtLeast(1)
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { target ->
                val canvas = Canvas(target)
                drawable.setBounds(0, 0, canvas.width, canvas.height)
                drawable.draw(canvas)
            }
        } catch (_: Throwable) {
            null
        }
        appIconPackage = packageName
        appIconCache = bitmap
        return bitmap
    }

    private fun decodeArtwork(context: Context, uriString: String?): Bitmap? {
        if (uriString.isNullOrBlank()) return null
        return try {
            val resolver = context.contentResolver
            val uri = Uri.parse(uriString)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (bounds.outWidth / sample > 512 || bounds.outHeight / sample > 512) {
                sample *= 2
            }
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun metadata(context: Context, controller: MediaController): Triple<String?, String?, Bitmap?> {
        val md = controller.metadata
        val title = md?.getString(MediaMetadata.METADATA_KEY_TITLE)
        val artist = md?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: md?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
        val albumArtUri = md?.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
            ?: md?.getString(MediaMetadata.METADATA_KEY_ART_URI)
        val metadataBitmap = md?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: md?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        val key = "${controller.packageName}|$title|$artist|$albumArtUri|${metadataBitmap != null}"
        val art = if (key == artworkKey) {
            artworkCache
        } else {
            metadataBitmap ?: decodeArtwork(context, albumArtUri)
        }
        if (key != artworkKey) {
            artworkKey = key
            artworkCache = art
        }
        return Triple(title, artist, art)
    }

    /**
     * Queries the active media session and updates the shared state. Called
     * while the full panel is open so app name/cover follow track changes.
     */
    fun refreshActiveInfo(context: Context, am: AudioManager): MediaPlaybackInfo {
        val controller = activeController(context)
        val playing = controller != null ||
            try { am.isMusicActive } catch (_: Throwable) { false }
        if (controller == null) {
            val info = MediaPlaybackInfo(playing = playing)
            _playing.value = playing
            _info.value = info
            return info
        }
        val (title, artist, art) = metadata(context, controller)
        val info = MediaPlaybackInfo(
            playing = playing,
            appPackage = controller.packageName,
            appLabel = appLabel(context, controller.packageName),
            appIcon = appIcon(context, controller.packageName),
            title = title,
            artist = artist,
            albumArt = art,
        )
        _playing.value = playing
        _info.value = info
        return info
    }
}

package io.github.vol17a17

import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.content.ContextCompat

/**
 * Control-center quick tile for the foreground keep-alive service, following
 * GKD's tile registration model (exported TileService with QS_TILE filter).
 * Tapping toggles keep-alive; the tile active state mirrors the preference /
 * running service.
 */
class VolumeTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        maybeAutoEnableAccessibility()
        updateTile()
    }

    private fun maybeAutoEnableAccessibility() {
        if (ShizukuKeepAlive.isAccessibilityEnabled(this)) return
        if (!ShizukuKeepAlive.isAuthorized()) return
        Thread {
            ShizukuKeepAlive.ensureAccessibility(applicationContext)
        }.start()
    }

    override fun onTileAdded() {
        super.onTileAdded()
        updateTile()
    }

    override fun onClick() {
        super.onClick()
        val enable = !Prefs.keepAliveEnabled(this)
        Prefs.setKeepAliveEnabled(this, enable)
        if (enable) {
            try {
                ContextCompat.startForegroundService(
                    this,
                    Intent(this, KeepAliveService::class.java),
                )
            } catch (_: Throwable) {
            }
        } else {
            try {
                stopService(Intent(this, KeepAliveService::class.java))
            } catch (_: Throwable) {
            }
        }
        updateTile()
    }

    private fun updateTile() {
        val tile: Tile = qsTile ?: return
        val enabled = Prefs.keepAliveEnabled(this)
        val active = enabled
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.icon = Icon.createWithResource(this, R.drawable.ic_volume_media)
        tile.label = getString(R.string.tile_keep_alive_label)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = getString(
                if (enabled) R.string.tile_keep_alive_on else R.string.tile_keep_alive_off
            )
        }
        tile.updateTile()
    }
}

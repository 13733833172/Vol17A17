package io.github.vol17a17

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    private const val FILE = "a17"

    const val KEY_PANEL_ENABLED = "panelEnabled"
    const val KEY_DEV_MEDIA_LISTENER = "devMediaListener"
    const val KEY_DEV_ADAPTIVE_LAYOUT = "devAdaptiveLayout"
    const val KEY_DEV_CONSUME_VOLUME_KEYS = "devConsumeVolumeKeys"
    const val KEY_DEV_OVERSCROLL = "devOverscroll"
    const val KEY_DEV_BLUR = "devBlur"
    const val KEY_USE_SYSTEM_BLUR = "useSystemBlur"
    const val KEY_DEV_VM_HANDOFF = "devVmHandoff"
    const val KEY_DEV_VM_HANDOFF_WHITELIST = "devVmHandoffWhitelist"
    const val KEY_DEV_FULL_PANEL_OVERLAY = "devFullPanelOverlay"
    const val KEY_DEV_CAPSULE_SYSTEM_PANEL = "devCapsuleSystemPanel"
    const val KEY_DEV_DEVICE_SWITCHER = "devDeviceSwitcher"
    const val KEY_HIDE_FROM_RECENTS = "hideFromRecents"
    const val KEY_SHIZUKU_KEEP_ALIVE = "shizukuKeepAlive"
    const val KEY_KEEP_ALIVE_ENABLED = "keepAliveEnabled"
    const val KEY_SETTINGS_UI_STYLE = "settingsUiStyle"
    const val KEY_THEME_MODE = "themeMode"
    const val KEY_PALETTE_STYLE = "paletteStyle"
    const val KEY_COLOR_SPEC = "colorSpec"
    const val KEY_USE_AMOLED = "useAmoled"
    const val KEY_SEED_COLOR = "seedColor"
    const val KEY_USE_FLOATING_BAR = "useFloatingBottomBar"
    const val KEY_PREDICTIVE_BACK = "predictiveBackAnimation"
    const val KEY_PREDICTIVE_BACK_EXIT = "predictiveBackExitDirection"
    const val KEY_MAIN_PAGE = "mainPageIndex"
    const val KEY_MIUIX_MONET = "miuixMonet"

    fun prefs(c: Context): SharedPreferences =
        c.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun panelEnabled(c: Context): Boolean = prefs(c).getBoolean(KEY_PANEL_ENABLED, true)
    fun setPanelEnabled(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean(KEY_PANEL_ENABLED, v).apply()
    }

    fun hideFromRecents(c: Context): Boolean =
        prefs(c).getBoolean(KEY_HIDE_FROM_RECENTS, true)
    fun setHideFromRecents(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean(KEY_HIDE_FROM_RECENTS, v).apply()
    }

    fun shizukuKeepAlive(c: Context): Boolean =
        prefs(c).getBoolean(KEY_SHIZUKU_KEEP_ALIVE, false)
    fun setShizukuKeepAlive(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean(KEY_SHIZUKU_KEEP_ALIVE, v).apply()
    }

    fun keepAliveEnabled(c: Context): Boolean =
        prefs(c).getBoolean(KEY_KEEP_ALIVE_ENABLED, true)
    fun setKeepAliveEnabled(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean(KEY_KEEP_ALIVE_ENABLED, v).apply()
    }

    /** Settings UI family inherited from InstallerX Revived: material3 or miuix. */
    fun settingsUiStyle(c: Context): String =
        prefs(c).getString(KEY_SETTINGS_UI_STYLE, "material3") ?: "material3"
    fun setSettingsUiStyle(c: Context, v: String) {
        prefs(c).edit().putString(KEY_SETTINGS_UI_STYLE, v).apply()
    }

    fun themeMode(c: Context): String = prefs(c).getString(KEY_THEME_MODE, "SYSTEM") ?: "SYSTEM"
    fun setThemeMode(c: Context, v: String) {
        prefs(c).edit().putString(KEY_THEME_MODE, v).apply()
    }

    fun paletteStyle(c: Context): String =
        prefs(c).getString(KEY_PALETTE_STYLE, "TonalSpot") ?: "TonalSpot"
    fun setPaletteStyle(c: Context, v: String) {
        prefs(c).edit().putString(KEY_PALETTE_STYLE, v).apply()
    }

    fun colorSpec(c: Context): String = prefs(c).getString(KEY_COLOR_SPEC, "SPEC_2026") ?: "SPEC_2026"
    fun setColorSpec(c: Context, v: String) {
        prefs(c).edit().putString(KEY_COLOR_SPEC, v).apply()
    }

    fun useAmoled(c: Context): Boolean = prefs(c).getBoolean(KEY_USE_AMOLED, false)
    fun setUseAmoled(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean(KEY_USE_AMOLED, v).apply()
    }

    fun seedColor(c: Context): Int = prefs(c).getInt(KEY_SEED_COLOR, 0xFF6750A4.toInt())
    fun setSeedColor(c: Context, v: Int) {
        prefs(c).edit().putInt(KEY_SEED_COLOR, v).apply()
    }

    fun useFloatingBottomBar(c: Context): Boolean =
        prefs(c).getBoolean(KEY_USE_FLOATING_BAR, true)
    fun setUseFloatingBottomBar(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean(KEY_USE_FLOATING_BAR, v).apply()
    }

    fun predictiveBackAnimation(c: Context): String =
        prefs(c).getString(KEY_PREDICTIVE_BACK, "miuix") ?: "miuix"
    fun setPredictiveBackAnimation(c: Context, v: String) {
        prefs(c).edit().putString(KEY_PREDICTIVE_BACK, v).apply()
    }

    fun predictiveBackExitDirection(c: Context): String =
        prefs(c).getString(KEY_PREDICTIVE_BACK_EXIT, "always_right") ?: "always_right"
    fun setPredictiveBackExitDirection(c: Context, v: String) {
        prefs(c).edit().putString(KEY_PREDICTIVE_BACK_EXIT, v).apply()
    }

    fun mainPageIndex(c: Context): Int = prefs(c).getInt(KEY_MAIN_PAGE, 0)
    fun setMainPageIndex(c: Context, v: Int) {
        prefs(c).edit().putInt(KEY_MAIN_PAGE, v).apply()
    }

    fun miuixMonet(c: Context): Boolean = prefs(c).getBoolean(KEY_MIUIX_MONET, false)
    fun setMiuixMonet(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean(KEY_MIUIX_MONET, v).apply()
    }

    /** Apply the current hide-from-recents choice to all of this app's tasks. */
    fun syncRecents(c: Context) {
        try {
            val hide = hideFromRecents(c)
            c.getSystemService(android.app.ActivityManager::class.java)
                ?.appTasks
                ?.forEach { it.setExcludeFromRecents(hide) }
        } catch (_: Throwable) {
        }
    }

    fun dynamicColor(c: Context): Boolean = prefs(c).getBoolean("dynamic", true)
    fun setDynamicColor(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean("dynamic", v).apply()
    }

    fun haptics(c: Context): Boolean = prefs(c).getBoolean("haptics", true)
    fun setHaptics(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean("haptics", v).apply()
    }

    fun timeoutSec(c: Context): Int = prefs(c).getInt("timeout", 3)
    fun setTimeoutSec(c: Context, v: Int) {
        prefs(c).edit().putInt("timeout", v).apply()
    }

    fun devMediaListener(c: Context): Boolean = prefs(c).getBoolean(KEY_DEV_MEDIA_LISTENER, true)
    fun setDevMediaListener(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean(KEY_DEV_MEDIA_LISTENER, v).apply()
    }

    fun devAdaptiveLayout(c: Context): Boolean = prefs(c).getBoolean(KEY_DEV_ADAPTIVE_LAYOUT, true)
    fun setDevAdaptiveLayout(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean(KEY_DEV_ADAPTIVE_LAYOUT, v).apply()
    }

    fun devConsumeVolumeKeys(c: Context): Boolean =
        prefs(c).getBoolean(KEY_DEV_CONSUME_VOLUME_KEYS, true)
    fun setDevConsumeVolumeKeys(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean(KEY_DEV_CONSUME_VOLUME_KEYS, v).apply()
    }


    fun devOverscroll(c: Context): Boolean = prefs(c).getBoolean(KEY_DEV_OVERSCROLL, true)
    fun setDevOverscroll(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean(KEY_DEV_OVERSCROLL, v).apply()
    }

    fun devBlur(c: Context): Boolean = prefs(c).getBoolean(KEY_DEV_BLUR, true)
    fun useSystemBlur(c: Context): Boolean = prefs(c).getBoolean(KEY_USE_SYSTEM_BLUR, true)
    fun setUseSystemBlur(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean(KEY_USE_SYSTEM_BLUR, v).apply()
    }
    fun setDevBlur(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean(KEY_DEV_BLUR, v).apply()
    }

    fun devVmHandoff(c: Context): Boolean = prefs(c).getBoolean(KEY_DEV_VM_HANDOFF, true)
    fun setDevVmHandoff(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean(KEY_DEV_VM_HANDOFF, v).apply()
    }

    /**
     * Activity whitelist for handing volume keys to a guest/VM. One entry per
     * line, in package/activity form; a trailing / * matches any activity in
     * that package. Class names may be short (matched by suffix) or full.
     */
    fun vmHandoffWhitelist(c: Context): String =
        prefs(c).getString(
            KEY_DEV_VM_HANDOFF_WHITELIST,
            "com.lerist.andvm/a.l.a\ncom.lerist.andvm/com.lerist.andvm.a.l.a",
        ) ?: ""

    fun setVmHandoffWhitelist(c: Context, v: String) {
        prefs(c).edit().putString(KEY_DEV_VM_HANDOFF_WHITELIST, v).apply()
    }

    /**
     * Host the full panel in an accessibility-overlay window instead of the
     * Activity. This can cover a PiP window without pausing its video, but the
     * window cannot receive system predictive-back gestures, so the panel draws
     * and handles the edge gesture itself.
     */
    fun devFullPanelOverlay(c: Context): Boolean =
        prefs(c).getBoolean(KEY_DEV_FULL_PANEL_OVERLAY, false)
    fun setDevFullPanelOverlay(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean(KEY_DEV_FULL_PANEL_OVERLAY, v).apply()
    }

    /** The capsule tune button opens the framework's own volume panel instead. */
    fun devCapsuleSystemPanel(c: Context): Boolean =
        prefs(c).getBoolean(KEY_DEV_CAPSULE_SYSTEM_PANEL, false)
    fun setDevCapsuleSystemPanel(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean(KEY_DEV_CAPSULE_SYSTEM_PANEL, v).apply()
    }

    /**
     * Prefer the system/Xiaomi output-switcher component for device choices.
     * Off keeps the in-app multi-device sheet and transfers via MediaRouter2.
     */
    fun devDeviceSwitcher(c: Context): Boolean =
        prefs(c).getBoolean(KEY_DEV_DEVICE_SWITCHER, true)
    fun setDevDeviceSwitcher(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean(KEY_DEV_DEVICE_SWITCHER, v).apply()
    }
}

// SPDX-License-Identifier: GPL-3.0-only
// Vol17A17 settings shell entry point.

package io.github.vol17a17

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import io.github.vol17a17.ui.ix.theme.MiuixOptions
import io.github.vol17a17.ui.ix.theme.PaletteStyle
import io.github.vol17a17.ui.ix.theme.PredictiveBackAnimation
import io.github.vol17a17.ui.ix.theme.PredictiveBackExitDirection
import io.github.vol17a17.ui.ix.theme.ThemeColorSpec
import io.github.vol17a17.ui.ix.theme.ThemeMode
import io.github.vol17a17.ui.ix.theme.ThemeState
import io.github.vol17a17.ui.ix.theme.UiFamily
import io.github.vol17a17.ui.shell.SettingsApp
import rikka.shizuku.Shizuku

/**
 * Settings entry point. Hosts the InstallerX-style settings shell (HOME / CREATIVE
 * WORKSHOP / SETTINGS, Material 3 Expressive + Miuix, predictive back) and owns all
 * preference persistence and permission/Shizuku state.
 */
class SettingsActivity : ComponentActivity() {
    private var uiState by mutableStateOf(SettingsUiState())
    private var pendingShizukuRequest = false
    private var keepTaskOnNextStop = false
    private var autoAccessibilityInFlight = false

    private val shizukuPermissionListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode != ShizukuKeepAlive.REQUEST_CODE) return@OnRequestPermissionResultListener
            val grant = grantResult == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (grant && pendingShizukuRequest) {
                Prefs.setShizukuKeepAlive(this, true)
                Thread {
                    ShizukuKeepAlive.apply(applicationContext)
                    runOnUiThread { refreshStatus() }
                }.start()
            } else {
                Prefs.setShizukuKeepAlive(this, false)
            }
            pendingShizukuRequest = false
            refreshStatus()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            Shizuku.addRequestPermissionResultListener(shizukuPermissionListener)
        } catch (_: Throwable) {
        }
        enableEdgeToEdge()
        Prefs.syncRecents(this)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1701)
        }
        refreshStatus()

        setContent {
            val state = uiState
            val actions = remember { createActions() }
            SettingsApp(state = state, actions = actions)
        }
    }

    private fun createActions(): SettingsActions = SettingsActions(
        onPanelEnabledChange = { enabled ->
            Prefs.setPanelEnabled(this, enabled)
            uiState = uiState.copy(panelEnabled = enabled)
        },
        onHideFromRecentsChange = { hide ->
            Prefs.setHideFromRecents(this, hide)
            Prefs.syncRecents(this)
            uiState = uiState.copy(hideFromRecents = hide)
        },
        onKeepAliveEnabledChange = { enabled -> setKeepAliveEnabled(enabled) },
        onHapticsChange = { enabled ->
            Prefs.setHaptics(this, enabled)
            uiState = uiState.copy(haptics = enabled)
        },
        onTimeoutChange = { seconds ->
            Prefs.setTimeoutSec(this, seconds)
            uiState = uiState.copy(timeoutSec = seconds)
        },
        onPreview = {
            startActivitySafely(Intent(this, PreviewActivity::class.java))
        },
        onShizukuKeepAliveChange = { want -> setShizukuKeepAlive(want) },
        onOpenAccessibility = {
            startActivitySafely(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        },
        onOpenDnd = {
            startActivitySafely(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        },
        onOpenNotificationAccess = {
            startActivitySafely(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        },
        onThemeChange = { theme -> applyTheme(theme) },
        onWorkshopImport = { uris -> importWorkshopConfigs(uris) },
        onWorkshopActivate = { id ->
            WorkshopStore.setActive(this, id)
            refreshStatus()
        },
        onWorkshopDelete = { id ->
            WorkshopStore.delete(this, id)
            refreshStatus()
        },
        onWorkshopCreateDefault = {
            val config = WorkshopStore.createDefault(this)
            WorkshopStore.setActive(this, config.id)
            refreshStatus()
        },
        onWorkshopUpdate = { id, name, description, jsonText ->
            val ok = WorkshopStore.update(this, id, name, description, jsonText)
            if (ok) refreshStatus()
            ok
        },
        onMainPageChange = { index ->
            Prefs.setMainPageIndex(this, index)
            uiState = uiState.copy(lastMainPageIndex = index)
        },
        onDevMediaListenerChange = { enabled ->
            Prefs.setDevMediaListener(this, enabled)
            uiState = uiState.copy(devMediaListener = enabled)
        },
        onDevAdaptiveLayoutChange = { enabled ->
            Prefs.setDevAdaptiveLayout(this, enabled)
            uiState = uiState.copy(devAdaptiveLayout = enabled)
        },
        onDevConsumeVolumeKeysChange = { enabled ->
            Prefs.setDevConsumeVolumeKeys(this, enabled)
            uiState = uiState.copy(devConsumeVolumeKeys = enabled)
        },
        onDevOverscrollChange = { enabled ->
            Prefs.setDevOverscroll(this, enabled)
            uiState = uiState.copy(devOverscroll = enabled)
        },
        onDevVmHandoffChange = { enabled ->
            Prefs.setDevVmHandoff(this, enabled)
            uiState = uiState.copy(devVmHandoff = enabled)
        },
        onDevVmHandoffWhitelistChange = { text ->
            Prefs.setVmHandoffWhitelist(this, text)
            uiState = uiState.copy(devVmHandoffWhitelist = text)
        },
        onDevFullPanelOverlayChange = { enabled ->
            Prefs.setDevFullPanelOverlay(this, enabled)
            uiState = uiState.copy(devFullPanelOverlay = enabled)
        },
        onDevCapsuleSystemPanelChange = { enabled ->
            Prefs.setDevCapsuleSystemPanel(this, enabled)
            uiState = uiState.copy(devCapsuleSystemPanel = enabled)
        },
        onDevDeviceSwitcherChange = { enabled ->
            Prefs.setDevDeviceSwitcher(this, enabled)
            uiState = uiState.copy(devDeviceSwitcher = enabled)
        },
        onUseSystemBlurChange = { enabled ->
            Prefs.setUseSystemBlur(this, enabled)
            uiState = uiState.copy(useSystemBlur = enabled)
        },
    )

    override fun onDestroy() {
        try {
            Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener)
        } catch (_: Throwable) {
        }
        super.onDestroy()
    }

    override fun onStop() {
        super.onStop()
        val keepTask = keepTaskOnNextStop
        keepTaskOnNextStop = false
        if (!isChangingConfigurations && Prefs.hideFromRecents(this) && !keepTask) {
            // The foreground keep-alive service owns the process; when hiding
            // from Recents is enabled the settings task itself is removed.
            // Do not remove the task when we just launched Preview or a system
            // settings page from this activity: it would take the child with it.
            finishAndRemoveTask()
        }
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
        maybeAutoEnableAccessibility()
    }

    /**
     * If our accessibility service is missing while Shizuku is authorized,
     * enable it automatically without waiting for the user to toggle the
     * Shizuku keep-alive switch. ShizukuKeepAlive retries up to 5 times, 200 ms apart.
     */
    private fun maybeAutoEnableAccessibility() {
        if (isServiceEnabled() || autoAccessibilityInFlight) return
        if (!ShizukuKeepAlive.isAuthorized()) return
        autoAccessibilityInFlight = true
        Thread {
            val ok = ShizukuKeepAlive.ensureAccessibility(applicationContext)
            runOnUiThread {
                autoAccessibilityInFlight = false
                if (ok) refreshStatus()
            }
        }.start()
    }

    private fun setKeepAliveEnabled(enabled: Boolean) {
        Prefs.setKeepAliveEnabled(this, enabled)
        uiState = uiState.copy(keepAliveEnabled = enabled)
        try {
            if (enabled) {
                ContextCompat.startForegroundService(
                    this,
                    Intent(this, KeepAliveService::class.java),
                )
            } else {
                stopService(Intent(this, KeepAliveService::class.java))
            }
        } catch (_: Throwable) {
        }
    }

    private fun setShizukuKeepAlive(want: Boolean) {
        if (!want) {
            Prefs.setShizukuKeepAlive(this, false)
            Thread { ShizukuKeepAlive.revert(applicationContext) }.start()
            refreshStatus()
        } else if (!ShizukuKeepAlive.isInstalled(this)) {
            refreshStatus()
        } else if (!ShizukuKeepAlive.isRunning()) {
            refreshStatus()
        } else if (ShizukuKeepAlive.isAuthorized()) {
            Prefs.setShizukuKeepAlive(this, true)
            Thread {
                ShizukuKeepAlive.apply(applicationContext)
                runOnUiThread { refreshStatus() }
            }.start()
            refreshStatus()
        } else {
            pendingShizukuRequest = true
            ShizukuKeepAlive.requestPermission()
            refreshStatus()
        }
    }

    private fun applyTheme(theme: ThemeState) {
        Prefs.setSettingsUiStyle(this, if (theme.uiFamily == UiFamily.MIUIX) "miuix" else "material3")
        Prefs.setThemeMode(this, theme.themeMode.name)
        Prefs.setPaletteStyle(this, theme.paletteStyle.name)
        Prefs.setColorSpec(this, theme.colorSpec.name)
        Prefs.setUseAmoled(this, theme.useAmoled)
        Prefs.setSeedColor(this, theme.seedColor)
        Prefs.setUseFloatingBottomBar(this, theme.useFloatingBottomBar)
        Prefs.setMiuixMonet(this, theme.miuixOptions.useMonet)
        Prefs.setDevBlur(this, theme.useBlur)
        Prefs.setPredictiveBackAnimation(this, theme.predictiveBackAnimation.value)
        Prefs.setPredictiveBackExitDirection(this, theme.predictiveBackExitDirection.value)
        Prefs.setDynamicColor(this, theme.useDynamicColor)
        uiState = uiState.copy(theme = theme)
    }

    private fun readThemeState(): ThemeState {
        val family = if (Prefs.settingsUiStyle(this) == "miuix") {
            UiFamily.MIUIX
        } else {
            UiFamily.MATERIAL3
        }
        val themeMode = ThemeMode.entries.find { it.name == Prefs.themeMode(this) } ?: ThemeMode.SYSTEM
        val colorSpec = ThemeColorSpec.entries.find { it.name == Prefs.colorSpec(this) }
            ?: ThemeColorSpec.SPEC_2026
        return ThemeState(
            uiFamily = family,
            themeMode = themeMode,
            useAmoled = Prefs.useAmoled(this),
            paletteStyle = PaletteStyle.fromValueOrDefault(Prefs.paletteStyle(this)),
            colorSpec = colorSpec,
            useDynamicColor = Prefs.dynamicColor(this),
            useFloatingBottomBar = Prefs.useFloatingBottomBar(this),
            miuixOptions = MiuixOptions(useMonet = Prefs.miuixMonet(this)),
            seedColor = Prefs.seedColor(this),
            useBlur = Prefs.devBlur(this),
            predictiveBackAnimation =
                PredictiveBackAnimation.fromValueOrDefault(Prefs.predictiveBackAnimation(this)),
            predictiveBackExitDirection =
                PredictiveBackExitDirection.fromValueOrDefault(Prefs.predictiveBackExitDirection(this)),
        )
    }

    private fun importWorkshopConfigs(uris: List<Uri>) {
        if (uris.isEmpty()) {
            Toast.makeText(this, R.string.workshop_import_none, Toast.LENGTH_SHORT).show()
            return
        }
        val appContext = applicationContext
        Thread {
            val result = WorkshopStore.importUris(appContext, uris)
            runOnUiThread {
                refreshStatus()
                val message = when {
                    result.imported.isEmpty() && result.failedFileNames.isEmpty() ->
                        getString(R.string.workshop_import_none)

                    result.failedFileNames.isEmpty() ->
                        getString(R.string.workshop_import_success, result.imported.size)

                    result.imported.isEmpty() ->
                        getString(
                            R.string.workshop_import_failed,
                            result.failedFileNames.joinToString(", "),
                        )

                    else -> getString(
                        R.string.workshop_import_partial,
                        result.imported.size,
                        result.failedFileNames.size,
                    )
                }
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
            }
        }.start()
    }

    private fun refreshStatus() {
        val versionName = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: ""
        } catch (_: Throwable) {
            ""
        }
        val shizukuStatus = when {
            !ShizukuKeepAlive.isInstalled(this) -> ShizukuStatus.NOT_INSTALLED
            !ShizukuKeepAlive.isRunning() -> ShizukuStatus.NOT_RUNNING
            !ShizukuKeepAlive.isAuthorized() ->
                if (pendingShizukuRequest) ShizukuStatus.WAITING_PERMISSION else ShizukuStatus.NEED_AUTH
            Prefs.shizukuKeepAlive(this) -> ShizukuStatus.APPLIED
            else -> ShizukuStatus.AUTHORIZED
        }
        val isDebugBuild = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        uiState = SettingsUiState(
            panelEnabled = Prefs.panelEnabled(this),
            hideFromRecents = Prefs.hideFromRecents(this),
            keepAliveEnabled = Prefs.keepAliveEnabled(this),
            haptics = Prefs.haptics(this),
            timeoutSec = Prefs.timeoutSec(this),
            serviceEnabled = isServiceEnabled(),
            dndGranted = isDndGranted(),
            notificationAccess = isNotificationAccessGranted(),
            shizukuStatus = shizukuStatus,
            shizukuKeepAlive = Prefs.shizukuKeepAlive(this),
            versionName = versionName,
            androidVersion = getString(
                R.string.android_version_format,
                Build.VERSION.RELEASE ?: "",
                Build.VERSION.SDK_INT,
            ),
            showDevOptions = isDebugBuild,
            devMediaListener = Prefs.devMediaListener(this),
            devAdaptiveLayout = Prefs.devAdaptiveLayout(this),
            devConsumeVolumeKeys = Prefs.devConsumeVolumeKeys(this),
            devOverscroll = Prefs.devOverscroll(this),
            devVmHandoff = Prefs.devVmHandoff(this),
            devVmHandoffWhitelist = Prefs.vmHandoffWhitelist(this),
            devFullPanelOverlay = Prefs.devFullPanelOverlay(this),
            devCapsuleSystemPanel = Prefs.devCapsuleSystemPanel(this),
            devDeviceSwitcher = Prefs.devDeviceSwitcher(this),
            theme = readThemeState(),
            workshopConfigs = WorkshopStore.load(this),
            activeWorkshopId = WorkshopStore.activeId(this),
            lastMainPageIndex = Prefs.mainPageIndex(this),
            useSystemBlur = Prefs.useSystemBlur(this),
        )
    }

    private fun isNotificationAccessGranted(): Boolean {
        return try {
            getSystemService(NotificationManager::class.java)
                ?.isNotificationListenerAccessGranted(
                    ComponentName(this, MediaNotificationListenerService::class.java)
                ) == true
        } catch (_: Throwable) {
            false
        }
    }

    private fun isServiceEnabled(): Boolean {
        return try {
            val enabled = Settings.Secure.getString(
                contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ) ?: return false
            val full = "$packageName/${VolumeAccessibilityService::class.java.name}"
            val short = "$packageName/.${VolumeAccessibilityService::class.java.simpleName}"
            val splitter = TextUtils.SimpleStringSplitter(':')
            splitter.setString(enabled)
            while (splitter.hasNext()) {
                val item = splitter.next()
                if (item.equals(full, ignoreCase = true) ||
                    item.equals(short, ignoreCase = true)
                ) {
                    return true
                }
            }
            false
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

    private fun startActivitySafely(intent: Intent) {
        keepTaskOnNextStop = true
        try {
            startActivity(intent)
        } catch (_: Throwable) {
            keepTaskOnNextStop = false
        }
    }
}

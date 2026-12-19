// SPDX-License-Identifier: GPL-3.0-only
// Vol17A17 settings shell.

package io.github.vol17a17

import android.net.Uri
import io.github.vol17a17.ui.ix.theme.ThemeState

/** Result of checking the optional Shizuku keep-alive integration. */
enum class ShizukuStatus {
    NOT_INSTALLED,
    NOT_RUNNING,
    WAITING_PERMISSION,
    NEED_AUTH,
    APPLIED,
    AUTHORIZED,
}

/**
 * All state rendered by the settings shell. Built from [Prefs] in SettingsActivity and refreshed
 * on resume, so screens never own persistent state themselves.
 */
data class SettingsUiState(
    val panelEnabled: Boolean = true,
    val hideFromRecents: Boolean = true,
    val keepAliveEnabled: Boolean = true,
    val haptics: Boolean = true,
    val timeoutSec: Int = 3,
    val serviceEnabled: Boolean = false,
    val dndGranted: Boolean = false,
    val notificationAccess: Boolean = false,
    val shizukuStatus: ShizukuStatus = ShizukuStatus.NOT_INSTALLED,
    val shizukuKeepAlive: Boolean = false,
    val versionName: String = "",
    val androidVersion: String = "",
    val showDevOptions: Boolean = false,
    val devMediaListener: Boolean = true,
    val devAdaptiveLayout: Boolean = true,
    val devConsumeVolumeKeys: Boolean = true,
    val devOverscroll: Boolean = true,
    val devVmHandoff: Boolean = true,
    val devVmHandoffWhitelist: String = "",
    val devFullPanelOverlay: Boolean = false,
    val devCapsuleSystemPanel: Boolean = false,
    val devDeviceSwitcher: Boolean = true,
    val theme: ThemeState = ThemeState(),
    val workshopConfigs: List<WorkshopConfig> = emptyList(),
    val activeWorkshopId: String = "",
    val lastMainPageIndex: Int = 0,
    val useSystemBlur: Boolean = true,
)

/** User actions exposed by the settings shell. All persistence lives in SettingsActivity. */
class SettingsActions(
    val onPanelEnabledChange: (Boolean) -> Unit,
    val onHideFromRecentsChange: (Boolean) -> Unit,
    val onKeepAliveEnabledChange: (Boolean) -> Unit,
    val onHapticsChange: (Boolean) -> Unit,
    val onTimeoutChange: (Int) -> Unit,
    val onPreview: () -> Unit,
    val onShizukuKeepAliveChange: (Boolean) -> Unit,
    val onOpenAccessibility: () -> Unit,
    val onOpenDnd: () -> Unit,
    val onOpenNotificationAccess: () -> Unit,
    val onThemeChange: (ThemeState) -> Unit,
    val onWorkshopImport: (List<Uri>) -> Unit,
    val onWorkshopActivate: (String?) -> Unit,
    val onWorkshopDelete: (String) -> Unit,
    val onWorkshopCreateDefault: () -> Unit,
    val onWorkshopUpdate: (String, String, String, String) -> Boolean,
    val onMainPageChange: (Int) -> Unit,
    val onDevMediaListenerChange: (Boolean) -> Unit,
    val onDevAdaptiveLayoutChange: (Boolean) -> Unit,
    val onDevConsumeVolumeKeysChange: (Boolean) -> Unit,
    val onDevOverscrollChange: (Boolean) -> Unit,
    val onDevVmHandoffChange: (Boolean) -> Unit,
    val onDevVmHandoffWhitelistChange: (String) -> Unit,
    val onDevFullPanelOverlayChange: (Boolean) -> Unit,
    val onDevCapsuleSystemPanelChange: (Boolean) -> Unit,
    val onDevDeviceSwitcherChange: (Boolean) -> Unit,
    val onUseSystemBlurChange: (Boolean) -> Unit,
)

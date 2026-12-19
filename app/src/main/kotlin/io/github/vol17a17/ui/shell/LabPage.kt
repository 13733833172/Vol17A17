// SPDX-License-Identifier: GPL-3.0-only
// Vol17A17 settings shell.

package io.github.vol17a17.ui.shell

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.vol17a17.R
import io.github.vol17a17.SettingsActions
import io.github.vol17a17.SettingsUiState
import io.github.vol17a17.ui.ix.nav.LocalNavigator

@Composable
fun LabPage(
    state: SettingsUiState,
    actions: SettingsActions,
    outerPadding: PaddingValues,
) {
    val navigator = LocalNavigator.current
    var showWhitelistDialog by remember { mutableStateOf(false) }
    val whitelistCount = state.devVmHandoffWhitelist
        .lineSequence()
        .count { it.isNotBlank() }

    FamilyPage(
        title = stringResource(R.string.dev_options_title),
        onBack = { navigator.pop() },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = padding + outerPadding + PaddingValues(vertical = 8.dp),
        ) {
            item {
                FamilyTipCard(
                    text = stringResource(R.string.lab_warning),
                    icon = Icons.Rounded.Lightbulb,
                )
            }
            item {
                FamilySection(title = stringResource(R.string.section_panel)) {
                    row {
                        FamilySwitchRow(
                            title = stringResource(R.string.dev_media_listener_title),
                            summary = stringResource(R.string.dev_media_listener_support),
                            checked = state.devMediaListener,
                            onCheckedChange = actions.onDevMediaListenerChange,
                            icon = Icons.Rounded.NotificationsActive,
                        )
                    }
                    row {
                        FamilySwitchRow(
                            title = stringResource(R.string.dev_adaptive_title),
                            summary = stringResource(R.string.dev_adaptive_support),
                            checked = state.devAdaptiveLayout,
                            onCheckedChange = actions.onDevAdaptiveLayoutChange,
                            icon = Icons.Rounded.AspectRatio,
                        )
                    }
                    row {
                        FamilySwitchRow(
                            title = stringResource(R.string.dev_consume_keys_title),
                            summary = stringResource(
                                if (state.devConsumeVolumeKeys) R.string.dev_consume_keys_support_on
                                else R.string.dev_consume_keys_support_off,
                            ),
                            checked = state.devConsumeVolumeKeys,
                            onCheckedChange = actions.onDevConsumeVolumeKeysChange,
                            icon = Icons.Rounded.VolumeUp,
                        )
                    }
                }
            }
            item {
                FamilySection(title = stringResource(R.string.section_behavior)) {
                    row {
                        FamilySwitchRow(
                            title = stringResource(R.string.dev_overscroll_title),
                            summary = stringResource(R.string.dev_overscroll_support),
                            checked = state.devOverscroll,
                            onCheckedChange = actions.onDevOverscrollChange,
                            icon = Icons.Rounded.SwapVert,
                        )
                    }
                    row {
                        FamilySwitchRow(
                            title = stringResource(R.string.dev_device_switcher_title),
                            summary = stringResource(R.string.dev_device_switcher_support),
                            checked = state.devDeviceSwitcher,
                            onCheckedChange = actions.onDevDeviceSwitcherChange,
                            icon = Icons.Rounded.Speaker,
                        )
                    }
                    row {
                        FamilySwitchRow(
                            title = stringResource(R.string.dev_vm_handoff_title),
                            summary = stringResource(
                                if (state.devVmHandoff) R.string.dev_vm_handoff_support_on
                                else R.string.dev_vm_handoff_support_off,
                            ),
                            checked = state.devVmHandoff,
                            onCheckedChange = actions.onDevVmHandoffChange,
                            icon = Icons.Rounded.PhoneAndroid,
                        )
                    }
                    row {
                        FamilyNavRow(
                            title = stringResource(R.string.dev_vm_handoff_whitelist_title),
                            summary = stringResource(
                                R.string.dev_vm_handoff_whitelist_count,
                                whitelistCount,
                            ),
                            onClick = { showWhitelistDialog = true },
                            icon = Icons.Rounded.Tune,
                        )
                    }
                    row {
                        FamilySwitchRow(
                            title = stringResource(R.string.dev_full_panel_overlay_title),
                            summary = stringResource(R.string.dev_full_panel_overlay_support),
                            checked = state.devFullPanelOverlay,
                            onCheckedChange = actions.onDevFullPanelOverlayChange,
                            icon = Icons.Rounded.PictureInPictureAlt,
                        )
                    }
                    row {
                        FamilySwitchRow(
                            title = stringResource(R.string.dev_capsule_system_panel_title),
                            summary = stringResource(R.string.dev_capsule_system_panel_support),
                            checked = state.devCapsuleSystemPanel,
                            onCheckedChange = actions.onDevCapsuleSystemPanelChange,
                            icon = Icons.Rounded.OpenInNew,
                        )
                    }
                }
            }
            item {
                FamilyFooterText(stringResource(R.string.dev_options_note))
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (showWhitelistDialog) {
        FamilyTextDialog(
            title = stringResource(R.string.dev_vm_handoff_whitelist_title),
            hint = stringResource(R.string.dev_vm_handoff_whitelist_support),
            initialValue = state.devVmHandoffWhitelist,
            confirmText = stringResource(R.string.action_save),
            onConfirm = actions.onDevVmHandoffWhitelistChange,
            onDismiss = { showWhitelistDialog = false },
        )
    }
}

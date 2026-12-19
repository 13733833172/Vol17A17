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
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.vol17a17.R
import io.github.vol17a17.SettingsActions
import io.github.vol17a17.SettingsUiState
import io.github.vol17a17.ui.ix.nav.LocalNavigator
import io.github.vol17a17.ui.ix.nav.Route

@Composable
fun SettingsPage(
    state: SettingsUiState,
    actions: SettingsActions,
    outerPadding: PaddingValues,
) {
    val navigator = LocalNavigator.current
    val missingPermissions = listOf(state.serviceEnabled, state.dndGranted, state.notificationAccess)
        .count { !it }

    FamilyPage(title = stringResource(R.string.settings_page_title)) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = padding + outerPadding + PaddingValues(vertical = 8.dp),
        ) {
            item {
                FamilySection(title = stringResource(R.string.settings_section_interface)) {
                    row {
                        FamilyNavRow(
                            title = stringResource(R.string.settings_interface_title),
                            summary = stringResource(
                                R.string.settings_interface_current,
                                uiFamilyName(state.theme.uiFamily),
                                themeModeText(state.theme.themeMode),
                            ),
                            onClick = { navigator.push(Route.Theme) },
                            icon = Icons.Rounded.Palette,
                        )
                    }
                }
            }
            item {
                FamilySection(title = stringResource(R.string.settings_panel_behavior)) {
                    row {
                        FamilySwitchRow(
                            title = stringResource(R.string.panel_switch),
                            summary = stringResource(R.string.panel_switch_support),
                            checked = state.panelEnabled,
                            onCheckedChange = actions.onPanelEnabledChange,
                            icon = Icons.Rounded.Tune,
                        )
                    }
                    row {
                        FamilySwitchRow(
                            title = stringResource(R.string.hide_from_recents_title),
                            summary = stringResource(R.string.hide_from_recents_support),
                            checked = state.hideFromRecents,
                            onCheckedChange = actions.onHideFromRecentsChange,
                            icon = Icons.Rounded.VisibilityOff,
                        )
                    }
                    row {
                        FamilyNavRow(
                            title = stringResource(R.string.preview_title),
                            summary = stringResource(R.string.preview_support),
                            onClick = actions.onPreview,
                            icon = Icons.Rounded.Preview,
                        )
                    }
                }
            }
            item {
                val times = listOf(2, 3, 4, 6)
                FamilySection(title = stringResource(R.string.panel_timeout_title)) {
                    times.forEach { seconds ->
                        row {
                            FamilyRadioRow(
                                title = stringResource(
                                    when (seconds) {
                                        2 -> R.string.timeout_2
                                        3 -> R.string.timeout_3
                                        6 -> R.string.timeout_6
                                        else -> R.string.timeout_4
                                    },
                                ),
                                summary = null,
                                selected = state.timeoutSec == seconds,
                                onClick = { actions.onTimeoutChange(seconds) },
                            )
                        }
                    }
                }
            }
            item {
                FamilySection(title = stringResource(R.string.settings_panel_appearance)) {
                    row {
                        FamilySwitchRow(
                            title = stringResource(R.string.dynamic_color_title),
                            summary = stringResource(R.string.dynamic_color_support),
                            checked = state.theme.useDynamicColor,
                            onCheckedChange = { checked ->
                                actions.onThemeChange(state.theme.copy(useDynamicColor = checked))
                            },
                            icon = Icons.Rounded.Palette,
                        )
                    }
                    row {
                        FamilySwitchRow(
                            title = stringResource(R.string.blur_title),
                            summary = stringResource(R.string.blur_support),
                            checked = state.theme.useBlur,
                            onCheckedChange = { checked ->
                                actions.onThemeChange(state.theme.copy(useBlur = checked))
                            },
                            icon = Icons.Rounded.BlurOn,
                        )
                    }
                    row {
                        FamilySwitchRow(
                            title = stringResource(R.string.blur_mode_title),
                            summary = stringResource(
                                if (state.useSystemBlur) R.string.blur_mode_on_support
                                else R.string.blur_mode_off_support,
                            ),
                            checked = state.useSystemBlur,
                            onCheckedChange = actions.onUseSystemBlurChange,
                            icon = Icons.Rounded.BlurOn,
                        )
                    }
                    row {
                        FamilySwitchRow(
                            title = stringResource(R.string.haptics_title),
                            summary = stringResource(R.string.haptics_support),
                            checked = state.haptics,
                            onCheckedChange = actions.onHapticsChange,
                            icon = Icons.Rounded.Vibration,
                        )
                    }
                }
            }
            item {
                FamilySection(title = stringResource(R.string.settings_section_app_settings)) {
                    row {
                        FamilyNavRow(
                            title = stringResource(R.string.settings_permissions_title),
                            summary = if (missingPermissions == 0) {
                                stringResource(R.string.permissions_all_granted)
                            } else {
                                stringResource(R.string.permissions_missing_count, missingPermissions)
                            },
                            onClick = { navigator.push(Route.Permissions) },
                        )
                    }
                    row {
                        FamilySwitchRow(
                            title = stringResource(R.string.shizuku_keepalive_title),
                            summary = shizukuStatusText(state.shizukuStatus),
                            checked = state.shizukuKeepAlive,
                            onCheckedChange = actions.onShizukuKeepAliveChange,
                        )
                    }
                }
            }
            item {
                FamilySection(title = stringResource(R.string.settings_section_advanced)) {
                    if (state.showDevOptions) {
                        row {
                            FamilyNavRow(
                                title = stringResource(R.string.dev_options_title),
                                summary = stringResource(R.string.dev_options_support),
                                onClick = { navigator.push(Route.Lab) },
                                icon = Icons.Rounded.Science,
                            )
                        }
                    }
                    row {
                        FamilyNavRow(
                            title = stringResource(R.string.settings_about_row_title),
                            summary = stringResource(R.string.settings_about_row_summary, state.versionName),
                            onClick = { navigator.push(Route.About) },
                            icon = Icons.Rounded.Info,
                        )
                    }
                }
            }
            item {
                FamilyFooterText(stringResource(R.string.settings_footer))
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

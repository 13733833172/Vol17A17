// SPDX-License-Identifier: GPL-3.0-only
// Vol17A17 settings shell.

package io.github.vol17a17.ui.shell

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.Security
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

@Composable
fun PermissionsPage(
    state: SettingsUiState,
    actions: SettingsActions,
    outerPadding: PaddingValues,
) {
    val navigator = LocalNavigator.current
    val missing = listOf(state.serviceEnabled, state.dndGranted, state.notificationAccess)
        .count { !it }

    FamilyPage(
        title = stringResource(R.string.permissions_title),
        onBack = { navigator.pop() },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = padding + outerPadding + PaddingValues(vertical = 8.dp),
        ) {
            item {
                FamilyTipCard(
                    text = if (missing == 0) {
                        stringResource(R.string.permissions_all_granted)
                    } else {
                        stringResource(R.string.permissions_missing_count, missing)
                    },
                    icon = Icons.TwoTone.Security,
                )
            }
            item {
                FamilySection(title = stringResource(R.string.permissions_section_required)) {
                    row {
                        FamilyNavRow(
                            title = stringResource(R.string.service_title),
                            summary = when {
                                !state.serviceEnabled -> stringResource(R.string.service_disabled_support)
                                !state.panelEnabled -> stringResource(R.string.service_enabled_panel_off_support)
                                else -> stringResource(R.string.service_enabled_support)
                            },
                            onClick = actions.onOpenAccessibility,
                        )
                    }
                    row {
                        FamilyNavRow(
                            title = stringResource(R.string.notification_access_title),
                            summary = stringResource(
                                if (state.notificationAccess) R.string.notification_access_support_on
                                else R.string.notification_access_support_off,
                            ),
                            onClick = actions.onOpenNotificationAccess,
                        )
                    }
                    row {
                        FamilyNavRow(
                            title = stringResource(R.string.dnd_title),
                            summary = stringResource(
                                if (state.dndGranted) R.string.dnd_support_on
                                else R.string.dnd_support_off,
                            ),
                            onClick = actions.onOpenDnd,
                        )
                    }
                }
            }
            item {
                FamilySection(title = stringResource(R.string.permissions_section_optional)) {
                    row {
                        FamilySwitchRow(
                            title = stringResource(R.string.home_keep_alive_title),
                            summary = stringResource(R.string.home_keep_alive_desc),
                            checked = state.keepAliveEnabled,
                            onCheckedChange = actions.onKeepAliveEnabledChange,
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
                FamilyTipCard(
                    text = stringResource(R.string.shizuku_keepalive_support),
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

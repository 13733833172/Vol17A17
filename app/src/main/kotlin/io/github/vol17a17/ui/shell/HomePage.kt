// SPDX-License-Identifier: GPL-3.0-only
//
// HOME page of the settings shell. The status card / stat card layout follows
// InstallerX Revived's HomePage (GPL-3.0) but displays Vol17A17's working state,
// permission status and quick controls.

package io.github.vol17a17.ui.shell

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.twotone.Add
import androidx.compose.material.icons.twotone.CheckCircle
import androidx.compose.material.icons.twotone.Palette
import androidx.compose.material.icons.twotone.TaskAlt
import androidx.compose.material.icons.twotone.Warning
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.vol17a17.R
import io.github.vol17a17.SettingsActions
import io.github.vol17a17.SettingsUiState
import io.github.vol17a17.ShizukuStatus
import io.github.vol17a17.ui.ix.theme.InstallerTheme
import io.github.vol17a17.ui.ix.theme.UiFamily
import io.github.vol17a17.ui.ix.nav.LocalNavigator
import io.github.vol17a17.ui.ix.nav.Route
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
fun HomePage(
    state: SettingsUiState,
    actions: SettingsActions,
    outerPadding: PaddingValues,
    onNavigateToWorkshop: () -> Unit,
) {
    val navigator = LocalNavigator.current
    val isMiuix = InstallerTheme.uiFamily == UiFamily.MIUIX
    val horizontal = if (isMiuix) 12.dp else 16.dp

    FamilyPage(title = stringResource(R.string.tab_home)) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = padding + outerPadding + PaddingValues(vertical = 8.dp),
        ) {
            item {
                HomeStatusCard(
                    state = state,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontal, vertical = 8.dp),
                    onClick = {
                        when {
                            !state.serviceEnabled -> actions.onOpenAccessibility()
                            !state.panelEnabled -> actions.onPanelEnabledChange(true)
                            else -> navigator.push(Route.Permissions)
                        }
                    },
                )
            }
            item {
                val granted = listOf(state.serviceEnabled, state.dndGranted, state.notificationAccess)
                    .count { it }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .padding(horizontal = horizontal, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HomeStatCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        title = stringResource(R.string.home_stat_permissions),
                        value = "$granted/3",
                        onClick = { navigator.push(Route.Permissions) },
                    )
                    HomeStatCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        title = stringResource(R.string.home_stat_workshop),
                        value = state.workshopConfigs.size.toString(),
                        onClick = onNavigateToWorkshop,
                    )
                }
            }
            item {
                FamilySection(title = stringResource(R.string.home_section_quick)) {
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
                    row {
                        FamilySwitchRow(
                            title = stringResource(R.string.blur_title),
                            summary = stringResource(R.string.blur_support),
                            checked = state.theme.useBlur,
                            onCheckedChange = { checked ->
                                actions.onThemeChange(state.theme.copy(useBlur = checked))
                            },
                        )
                    }
                    row {
                        FamilySwitchRow(
                            title = stringResource(R.string.hide_from_recents_title),
                            summary = stringResource(R.string.hide_from_recents_support),
                            checked = state.hideFromRecents,
                            onCheckedChange = actions.onHideFromRecentsChange,
                        )
                    }
                }
            }
            item {
                FamilySection(title = stringResource(R.string.home_section_permissions)) {
                    row {
                        FamilyNavRow(
                            title = stringResource(R.string.service_title),
                            summary = stringResource(
                                if (state.serviceEnabled) R.string.service_enabled_support
                                else R.string.service_disabled_support,
                            ),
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
                    row {
                        FamilyNavRow(
                            title = stringResource(R.string.section_shizuku),
                            summary = shizukuStatusText(state.shizukuStatus),
                            onClick = { navigator.push(Route.Permissions) },
                        )
                    }
                }
            }
            item {
                val activeConfig = state.workshopConfigs.firstOrNull { it.id == state.activeWorkshopId }
                val styleSummary = if (activeConfig != null) {
                    stringResource(R.string.home_style_imported, activeConfig.name)
                } else {
                    stringResource(R.string.home_style_default)
                }
                FamilySection(title = stringResource(R.string.home_section_info)) {
                    row {
                        FamilyInfoRow(
                            title = stringResource(R.string.home_info_version),
                            summary = state.versionName,
                        )
                    }
                    row {
                        FamilyInfoRow(
                            title = stringResource(R.string.home_info_android),
                            summary = state.androidVersion,
                        )
                    }
                    row {
                        FamilyNavRow(
                            title = stringResource(R.string.home_info_style),
                            summary = styleSummary,
                            onClick = onNavigateToWorkshop,
                            icon = Icons.Rounded.Palette,
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun HomeStatusCard(
    state: SettingsUiState,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val working = state.serviceEnabled && state.panelEnabled
    val titleRes = when {
        !state.serviceEnabled -> R.string.home_status_service_off_title
        !state.panelEnabled -> R.string.home_status_panel_off_title
        else -> R.string.home_status_working_title
    }
    val descRes = when {
        !state.serviceEnabled -> R.string.home_status_service_off_desc
        !state.panelEnabled -> R.string.home_status_panel_off_desc
        else -> R.string.home_status_working_desc
    }
    val icon = if (working) Icons.TwoTone.TaskAlt else Icons.TwoTone.Warning
    val title = stringResource(titleRes)
    val desc = stringResource(descRes)

    if (InstallerTheme.uiFamily == UiFamily.MIUIX) {
        val container = if (working) {
            MiuixTheme.colorScheme.primaryContainer
        } else {
            MiuixTheme.colorScheme.errorContainer
        }
        val content = if (working) {
            MiuixTheme.colorScheme.onPrimaryContainer
        } else {
            MiuixTheme.colorScheme.onErrorContainer
        }
        Card(
            modifier = modifier,
            colors = MiuixCardDefaults.defaultColors(color = container),
            onClick = onClick,
            showIndication = true,
            pressFeedbackType = PressFeedbackType.Tilt,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(28.dp),
                )
                Column(Modifier.padding(start = 16.dp)) {
                    MiuixText(
                        text = title,
                        style = MiuixTheme.textStyles.title2,
                        color = content,
                    )
                    MiuixText(
                        text = desc,
                        style = MiuixTheme.textStyles.body2,
                        color = content.copy(alpha = 0.8f),
                    )
                }
            }
        }
    } else {
        val container = if (working) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.errorContainer
        }
        val content = if (working) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onErrorContainer
        }
        ElevatedCard(
            onClick = onClick,
            modifier = modifier,
            colors = CardDefaults.elevatedCardColors(containerColor = container),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(28.dp),
                )
                Column(Modifier.padding(start = 20.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = content,
                    )
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = content,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeStatCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    onClick: () -> Unit,
) {
    if (InstallerTheme.uiFamily == UiFamily.MIUIX) {
        Card(
            modifier = modifier,
            insideMargin = PaddingValues(16.dp),
            onClick = onClick,
            showIndication = true,
            pressFeedbackType = PressFeedbackType.Tilt,
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                MiuixText(
                    modifier = Modifier.fillMaxWidth(),
                    text = title,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                MiuixText(
                    modifier = Modifier.fillMaxWidth(),
                    text = value,
                    style = MiuixTheme.textStyles.title1,
                    color = MiuixTheme.colorScheme.onSurface,
                )
            }
        }
    } else {
        ElevatedCard(
            onClick = onClick,
            modifier = modifier,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceBright),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

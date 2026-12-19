// SPDX-License-Identifier: GPL-3.0-only
//
// CREATIVE WORKSHOP page: imports local JSON style configs (global style Mods),
// lists each config with a dedicated name line and description line, and lets the
// user pick which imported config is active. Missing fields fall back to the
// built-in Android 17 defaults (see WorkshopStore / WorkshopStyleResolver).

package io.github.vol17a17.ui.shell

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.twotone.Info
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.vol17a17.R
import io.github.vol17a17.SettingsActions
import io.github.vol17a17.SettingsUiState
import io.github.vol17a17.WorkshopConfig
import io.github.vol17a17.ui.ix.theme.InstallerTheme
import io.github.vol17a17.ui.ix.theme.UiFamily
import io.github.vol17a17.ui.md3.BaseWidget
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun WorkshopPage(
    state: SettingsUiState,
    actions: SettingsActions,
    outerPadding: PaddingValues,
) {
    val isMiuix = InstallerTheme.uiFamily == UiFamily.MIUIX
    val horizontal = if (isMiuix) 12.dp else 16.dp
    var pendingDelete by remember { mutableStateOf<WorkshopConfig?>(null) }
    var editingConfig by remember { mutableStateOf<WorkshopConfig?>(null) }
    val context = LocalContext.current

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) actions.onWorkshopImport(uris)
    }

    val activeConfig = state.workshopConfigs.firstOrNull { it.id == state.activeWorkshopId }

    FamilyPage(title = stringResource(R.string.workshop_title)) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = padding + outerPadding + PaddingValues(vertical = 8.dp),
        ) {
            if (activeConfig != null) {
                item {
                    WorkshopActiveCard(
                        activeConfig = activeConfig,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontal, vertical = 8.dp),
                    )
                }
            }
            item {
                FamilySection(title = stringResource(R.string.workshop_section_list)) {
                    if (state.workshopConfigs.isEmpty()) {
                        row {
                            FamilyInfoRow(
                                title = stringResource(R.string.workshop_empty_title),
                                summary = stringResource(R.string.workshop_empty_desc),
                            )
                        }
                    } else {
                        state.workshopConfigs.forEach { config ->
                            row {
                                WorkshopConfigRow(
                                    config = config,
                                    active = config.id == state.activeWorkshopId,
                                    onActivate = { actions.onWorkshopActivate(config.id) },
                                    onEdit = { editingConfig = config },
                                    onDelete = { pendingDelete = config },
                                )
                            }
                        }
                    }
                }
            }
            item {
                FamilySection(title = stringResource(R.string.workshop_section_import)) {
                    row {
                        FamilyNavRow(
                            title = stringResource(R.string.workshop_import_title),
                            summary = stringResource(R.string.workshop_import_summary),
                            onClick = {
                                importLauncher.launch(
                                    arrayOf(
                                        "application/json",
                                        "application/octet-stream",
                                        "text/plain",
                                        "*/*",
                                    ),
                                )
                            },
                            icon = Icons.Rounded.Add,
                        )
                    }
                }
            }
            item {
                FamilySection(title = stringResource(R.string.workshop_section_default)) {
                    row {
                        FamilyNavRow(
                            title = stringResource(R.string.workshop_create_default_title),
                            summary = stringResource(R.string.workshop_create_default_summary),
                            onClick = actions.onWorkshopCreateDefault,
                            icon = Icons.Rounded.Restore,
                        )
                    }
                    if (activeConfig != null) {
                        row {
                            FamilyNavRow(
                                title = stringResource(R.string.workshop_restore_default_title),
                                summary = stringResource(R.string.workshop_restore_default_desc),
                                onClick = { actions.onWorkshopActivate(null) },
                                icon = Icons.Rounded.Restore,
                            )
                        }
                    }
                }
            }
            item {
                FamilyTipCard(
                    text = stringResource(R.string.workshop_format_hint),
                    icon = Icons.TwoTone.Info,
                )
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }

    editingConfig?.let { config ->
        val json = remember(config.id, config.importedAt) {
            io.github.vol17a17.WorkshopStore.readConfigText(context, config.id) ?: ""
        }
        FamilyWorkshopEditDialog(
            title = stringResource(R.string.workshop_edit_title),
            initialName = config.name,
            initialDescription = config.description,
            initialJson = json,
            confirmText = stringResource(R.string.action_save),
            onSave = { name, description, text ->
                actions.onWorkshopUpdate(config.id, name, description, text)
            },
            onDismiss = { editingConfig = null },
        )
    }

    pendingDelete?.let { config ->
        FamilyConfirmDialog(
            title = stringResource(R.string.workshop_delete_title),
            text = stringResource(R.string.workshop_delete_message, config.name),
            confirmText = stringResource(R.string.action_delete),
            onConfirm = { actions.onWorkshopDelete(config.id) },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun WorkshopActiveCard(
    activeConfig: WorkshopConfig?,
    modifier: Modifier = Modifier,
) {
    val title = activeConfig?.name ?: stringResource(R.string.workshop_active_default)
    val desc = activeConfig?.let {
        it.description.ifBlank { stringResource(R.string.workshop_config_no_description) }
    } ?: stringResource(R.string.workshop_active_default_desc)
    val semantic = stringResource(R.string.workshop_active_desc)
    val meta = activeConfig?.let { config ->
        if (config.rejectedFields > 0) {
            stringResource(
                R.string.workshop_active_fields,
                config.acceptedFields,
                config.rejectedFields,
            )
        } else {
            stringResource(R.string.workshop_active_fields_clean, config.acceptedFields)
        }
    }

    if (InstallerTheme.uiFamily == UiFamily.MIUIX) {
        top.yukonga.miuix.kmp.basic.Card(modifier = modifier) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                MiuixText(
                    text = stringResource(R.string.workshop_active_title),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.primary,
                )
                MiuixText(
                    text = title,
                    style = MiuixTheme.textStyles.title2,
                    color = MiuixTheme.colorScheme.onSurface,
                )
                MiuixText(
                    text = desc,
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(4.dp))
                MiuixText(
                    text = semantic,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                if (meta != null) {
                    MiuixText(
                        text = meta,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        }
    } else {
        ElevatedCard(
            modifier = modifier,
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceBright,
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.workshop_active_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = semantic,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (meta != null) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/**
 * One imported config entry. The name and description are rendered as two dedicated
 * text lines (title + supporting text) in both UI families.
 */
@Composable
private fun WorkshopConfigRow(
    config: WorkshopConfig,
    active: Boolean,
    onActivate: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val description = config.description.ifBlank {
        stringResource(R.string.workshop_config_no_description)
    }
    val activeLabel = stringResource(R.string.workshop_config_active)
    val deleteLabel = stringResource(R.string.workshop_delete_title)
    val editLabel = stringResource(R.string.workshop_edit_label)
    val deleteIcon = Icons.Rounded.Delete
    val checkIcon = Icons.Rounded.CheckCircle

    if (InstallerTheme.uiFamily == UiFamily.MIUIX) {
        BasicComponent(
            title = config.name,
            summary = description,
            onClick = { if (!active) onActivate() },
            endActions = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (active) {
                        Icon(
                            imageVector = checkIcon,
                            contentDescription = activeLabel,
                            tint = MiuixTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    MiuixIconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = editLabel,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    MiuixIconButton(onClick = onDelete) {
                        Icon(
                            imageVector = deleteIcon,
                            contentDescription = deleteLabel,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            },
        )
    } else {
        BaseWidget(
            title = config.name,
            description = description,
            selected = active,
            icon = null,
            iconPlaceholder = false,
            onClick = { if (!active) onActivate() },
            onTrailingClick = null,
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (active) {
                        Icon(
                            imageVector = checkIcon,
                            contentDescription = activeLabel,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = editLabel,
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = deleteIcon,
                            contentDescription = deleteLabel,
                        )
                    }
                }
            },
        )
    }
}

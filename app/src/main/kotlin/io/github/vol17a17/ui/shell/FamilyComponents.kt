// SPDX-License-Identifier: GPL-3.0-only
//
// Vol17A17 settings shell glue. The page chrome and widgets are adapted from
// InstallerX Revived (GPL-3.0, Copyright (C) 2023-2026 iamr0s, InstallerX Revived
// contributors): Material 3 Expressive uses SegmentedColumn/BaseWidget/SwitchWidget/
// NavigationItemWidget/RadioButtonWidget, Miuix uses SmallTitle/Card/BasicComponent.

package io.github.vol17a17.ui.shell

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import io.github.vol17a17.R
import io.github.vol17a17.ui.ix.theme.InstallerTheme
import io.github.vol17a17.ui.ix.theme.ThemeState
import io.github.vol17a17.ui.ix.theme.UiFamily
import io.github.vol17a17.ui.ix.theme.getMaterial3AppBarColor
import io.github.vol17a17.ui.ix.theme.getMiuixAppBarColor
import io.github.vol17a17.ui.ix.theme.installerMaterial3BlurEffect
import io.github.vol17a17.ui.ix.theme.installerMiuixBlurEffect
import io.github.vol17a17.ui.ix.theme.rememberMaterial3BlurBackdrop
import io.github.vol17a17.ui.ix.theme.rememberMiuixBlurBackdrop
import io.github.vol17a17.ui.md3.BaseWidget
import io.github.vol17a17.ui.md3.ExpressiveBackButton
import io.github.vol17a17.ui.md3.NavigationItemWidget
import io.github.vol17a17.ui.md3.RadioButtonWidget
import io.github.vol17a17.ui.md3.SegmentedColumn
import io.github.vol17a17.ui.md3.SwitchWidget
import io.github.vol17a17.ui.miuix.MiuixNavigationItemWidget
import io.github.vol17a17.ui.miuix.MiuixSwitchWidget
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.RadioButton as MiuixRadioButton
import top.yukonga.miuix.kmp.basic.Scaffold as MiuixScaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.basic.TextButton as MiuixTextButton
import top.yukonga.miuix.kmp.basic.TopAppBar as MiuixTopAppBar
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

/** Theme state of the settings shell, provided above the navigation host. */
val LocalThemeState = compositionLocalOf { ThemeState() }

private val isMiuix: Boolean
    @Composable get() = InstallerTheme.uiFamily == UiFamily.MIUIX

/**
 * Shared page chrome: M3 Expressive uses LargeFlexibleTopAppBar + backdrop blur while
 * Miuix uses its TopAppBar + backdrop blur, matching InstallerX's two families.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FamilyPage(
    title: String,
    onBack: (() -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    val useBlur = LocalThemeState.current.useBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    if (isMiuix) {
        val backdrop = rememberMiuixBlurBackdrop(useBlur)
        val backLabel = stringResource(R.string.action_back)
        MiuixScaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MiuixTheme.colorScheme.surface,
            topBar = {
                MiuixTopAppBar(
                    title = title,
                    modifier = Modifier.installerMiuixBlurEffect(backdrop),
                    color = backdrop.getMiuixAppBarColor(),
                    navigationIcon = {
                        if (onBack != null) {
                            MiuixIconButton(onClick = onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = backLabel,
                                    tint = MiuixTheme.colorScheme.onBackground,
                                )
                            }
                        }
                    },
                )
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(backdrop?.let { Modifier.layerBackdrop(it) } ?: Modifier),
            ) {
                content(padding)
            }
        }
    } else {
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
        val backdrop = rememberMaterial3BlurBackdrop(useBlur)
        val backLabel = stringResource(R.string.action_back)
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                LargeFlexibleTopAppBar(
                    modifier = Modifier.installerMaterial3BlurEffect(backdrop),
                    title = { Text(title) },
                    navigationIcon = {
                        if (onBack != null) {
                            Row {
                                ExpressiveBackButton(
                                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = backLabel,
                                    onClick = onBack,
                                )
                                Spacer(Modifier.size(16.dp))
                            }
                        }
                    },
                    scrollBehavior = scrollBehavior,
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = backdrop.getMaterial3AppBarColor(),
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                        scrolledContainerColor = backdrop.getMaterial3AppBarColor(),
                    ),
                )
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(backdrop?.let { Modifier.layerBackdrop(it) } ?: Modifier),
            ) {
                content(padding)
            }
        }
    }
}

/** Collects rows so the M3 branch can splice them through SegmentedColumn. */
class FamilySectionScope {
    internal val rows = mutableListOf<@Composable () -> Unit>()

    fun row(content: @Composable () -> Unit) {
        rows += content
    }
}

@Composable
fun FamilySection(
    title: String? = null,
    content: FamilySectionScope.() -> Unit,
) {
    val scope = FamilySectionScope().apply(content)
    if (scope.rows.isEmpty()) return
    if (isMiuix) {
        if (!title.isNullOrBlank()) SmallTitle(title)
        Card(
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .padding(bottom = 12.dp),
        ) {
            Column { scope.rows.forEach { it() } }
        }
    } else {
        SegmentedColumn(title = title.orEmpty()) {
            scope.rows.forEachIndexed { index, row ->
                item(key = index) { row() }
            }
        }
    }
}

@Composable
fun FamilySwitchRow(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector? = null,
) {
    if (isMiuix) {
        MiuixSwitchWidget(
            title = title,
            description = summary,
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    } else {
        SwitchWidget(
            icon = icon,
            iconPlaceholder = false,
            title = title,
            description = summary,
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
fun FamilyNavRow(
    title: String,
    summary: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
) {
    if (isMiuix) {
        MiuixNavigationItemWidget(title = title, description = summary, onClick = onClick)
    } else {
        NavigationItemWidget(
            icon = icon,
            iconPlaceholder = false,
            title = title,
            description = summary,
            onClick = onClick,
        )
    }
}

@Composable
fun FamilyRadioRow(
    title: String,
    summary: String?,
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector? = null,
) {
    if (isMiuix) {
        BasicComponent(
            title = title,
            summary = summary,
            onClick = onClick,
            endActions = {
                MiuixRadioButton(selected = selected, onClick = onClick)
            },
        )
    } else {
        RadioButtonWidget(
            title = title,
            description = summary,
            icon = icon,
            iconPlaceholder = false,
            selected = selected,
            onClick = onClick,
        )
    }
}

@Composable
fun FamilyInfoRow(
    title: String,
    summary: String,
    icon: ImageVector? = null,
) {
    if (isMiuix) {
        BasicComponent(title = title, summary = summary)
    } else {
        BaseWidget(
            title = title,
            description = summary,
            icon = icon,
            iconPlaceholder = false,
        )
    }
}

/** Primary text action (used for "import config" and "restore default"). */
@Composable
fun FamilyTextAction(
    title: String,
    summary: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    if (isMiuix) {
        BasicComponent(
            modifier = modifier,
            title = title,
            summary = summary,
            onClick = onClick,
            endActions = {
                Icon(
                    imageVector = icon ?: Icons.Filled.Check,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.primary,
                )
            },
        )
    } else {
        FilledTonalButton(
            onClick = onClick,
            modifier = modifier,
        ) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(title)
        }
    }
}

/** Family-adaptive tip/warning card. */
@Composable
fun FamilyTipCard(
    text: String,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    if (isMiuix) {
        Card(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                }
                MiuixText(
                    text = text,
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    } else {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Text(text = text, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Simple confirmation dialog in both UI families. */
@Composable
fun FamilyConfirmDialog(
    title: String,
    text: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val closeLabel = stringResource(R.string.action_close)
    if (isMiuix) {
        WindowDialog(
            show = true,
            onDismissRequest = onDismiss,
            title = title,
            content = {
                MiuixText(
                    text = text,
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MiuixTextButton(
                        modifier = Modifier.weight(1f),
                        onClick = onDismiss,
                        text = closeLabel,
                    )
                    MiuixTextButton(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onConfirm()
                            onDismiss()
                        },
                        text = confirmText,
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            },
        )
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(title) },
            text = { Text(text) },
            confirmButton = {
                TextButton(onClick = {
                    onConfirm()
                    onDismiss()
                }) { Text(confirmText) }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text(closeLabel) }
            },
        )
    }
}

/** Single-choice dialog shared by the theme settings page. */
@Composable
fun <T> FamilyChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    val closeLabel = stringResource(R.string.action_close)
    if (isMiuix) {
        WindowDialog(
            show = true,
            onDismissRequest = onDismiss,
            title = title,
            content = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    options.forEach { (value, label) ->
                        val choose = {
                            onSelect(value)
                            onDismiss()
                        }
                        BasicComponent(
                            title = label,
                            onClick = choose,
                            endActions = {
                                MiuixRadioButton(
                                    selected = value == selected,
                                    onClick = choose,
                                )
                            },
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    MiuixTextButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onDismiss,
                        text = closeLabel,
                    )
                }
            },
        )
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(title) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    options.forEach { (value, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelect(value)
                                    onDismiss()
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = value == selected,
                                onClick = null,
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = label,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 12.dp),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismiss) { Text(closeLabel) }
            },
        )
    }
}

/** Section heading used above custom content that isn't a FamilySection. */
@Composable
fun FamilySectionTitle(text: String) {
    if (isMiuix) {
        SmallTitle(text)
    } else {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 22.dp, top = 12.dp, bottom = 4.dp),
        )
    }
}

/** Horizontal page padding matching each family's list rhythm. */
@Composable
fun familyHorizontalPadding(): androidx.compose.ui.unit.Dp = if (isMiuix) 12.dp else 16.dp

/** Small muted footer text shared by both families. */
@Composable
fun FamilyFooterText(text: String) {
    if (isMiuix) {
        MiuixText(
            text = text,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
    } else {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}


/** Multiline text input dialog used for the VM handoff whitelist editor. */
@Composable
fun FamilyTextDialog(
    title: String,
    hint: String,
    initialValue: String,
    confirmText: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var value by rememberSaveable(initialValue) { mutableStateOf(initialValue) }
    val closeLabel = stringResource(R.string.action_close)
    if (isMiuix) {
        WindowDialog(
            show = true,
            onDismissRequest = onDismiss,
            title = title,
            content = {
                MiuixText(
                    text = hint,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                        .padding(12.dp),
                ) {
                    BasicTextField(
                        value = value,
                        onValueChange = { value = it },
                        textStyle = TextStyle(
                            color = MiuixTheme.colorScheme.onSurface,
                            fontSize = 16.sp,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 100.dp),
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MiuixTextButton(
                        modifier = Modifier.weight(1f),
                        onClick = onDismiss,
                        text = closeLabel,
                    )
                    MiuixTextButton(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onConfirm(value)
                            onDismiss()
                        },
                        text = confirmText,
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            },
        )
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(title) },
            text = {
                Column {
                    Text(text = hint, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = value,
                        onValueChange = { value = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 4,
                        maxLines = 8,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onConfirm(value)
                    onDismiss()
                }) { Text(confirmText) }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text(closeLabel) }
            },
        )
    }
}

/** View/edit dialog for an imported workshop config: name, description and raw JSON tokens. */
@Composable
fun FamilyWorkshopEditDialog(
    title: String,
    initialName: String,
    initialDescription: String,
    initialJson: String,
    confirmText: String,
    onSave: (String, String, String) -> Boolean,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable(initialName) { mutableStateOf(initialName) }
    var description by rememberSaveable(initialDescription) { mutableStateOf(initialDescription) }
    var json by rememberSaveable(initialJson) { mutableStateOf(initialJson) }
    var error by rememberSaveable { mutableStateOf("") }
    val closeLabel = stringResource(R.string.action_close)
    val nameLabel = stringResource(R.string.workshop_edit_name)
    val descriptionLabel = stringResource(R.string.workshop_edit_description)
    val jsonLabel = stringResource(R.string.workshop_edit_json)
    val invalidLabel = stringResource(R.string.workshop_edit_invalid)

    fun save() {
        if (onSave(name, description, json)) {
            onDismiss()
        } else {
            error = invalidLabel
        }
    }

    if (isMiuix) {
        WindowDialog(
            show = true,
            onDismissRequest = onDismiss,
            title = title,
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MiuixText(text = nameLabel, style = MiuixTheme.textStyles.footnote1)
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                            .padding(10.dp),
                    ) {
                        BasicTextField(
                            value = name,
                            onValueChange = { name = it },
                            textStyle = TextStyle(color = MiuixTheme.colorScheme.onSurface, fontSize = 16.sp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    MiuixText(text = descriptionLabel, style = MiuixTheme.textStyles.footnote1)
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                            .padding(10.dp),
                    ) {
                        BasicTextField(
                            value = description,
                            onValueChange = { description = it },
                            textStyle = TextStyle(color = MiuixTheme.colorScheme.onSurface, fontSize = 16.sp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    MiuixText(text = jsonLabel, style = MiuixTheme.textStyles.footnote1)
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 150.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                            .padding(10.dp),
                    ) {
                        BasicTextField(
                            value = json,
                            onValueChange = { json = it; error = "" },
                            textStyle = TextStyle(color = MiuixTheme.colorScheme.onSurface, fontSize = 13.sp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 130.dp),
                        )
                    }
                    if (error.isNotEmpty()) {
                        MiuixText(
                            text = error,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.error,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MiuixTextButton(
                        modifier = Modifier.weight(1f),
                        onClick = onDismiss,
                        text = closeLabel,
                    )
                    MiuixTextButton(
                        modifier = Modifier.weight(1f),
                        onClick = { save() },
                        text = confirmText,
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            },
        )
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(nameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(descriptionLabel) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = json,
                        onValueChange = { json = it; error = "" },
                        label = { Text(jsonLabel) },
                        minLines = 6,
                        maxLines = 12,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (error.isNotEmpty()) {
                        Text(text = error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { save() }) { Text(confirmText) }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text(closeLabel) }
            },
        )
    }
}

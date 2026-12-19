// SPDX-License-Identifier: GPL-3.0-only
//
// Theme settings page adapted from InstallerX Revived's ThemeSettingsPage
// (GPL-3.0, Copyright (C) 2025-2026 InstallerX Revived contributors):
// UI family switching (Material 3 Expressive / Miuix), theme mode, dynamic color,
// palette style, color spec, seed color, AMOLED, blur, floating bottom bar and
// predictive back animation, all backed by the ported InstallerX theme engine.

package io.github.vol17a17.ui.shell

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.vol17a17.R
import io.github.vol17a17.SettingsActions
import io.github.vol17a17.SettingsUiState
import io.github.vol17a17.ui.ix.color.RawColor
import io.github.vol17a17.ui.ix.nav.LocalNavigator
import io.github.vol17a17.ui.ix.theme.InstallerTheme
import io.github.vol17a17.ui.ix.theme.PaletteStyle
import io.github.vol17a17.ui.ix.theme.PredictiveBackAnimation
import io.github.vol17a17.ui.ix.theme.PredictiveBackExitDirection
import io.github.vol17a17.ui.ix.theme.ThemeColorSpec
import io.github.vol17a17.ui.ix.theme.ThemeMode
import io.github.vol17a17.ui.ix.theme.ThemeSeedColors
import io.github.vol17a17.ui.ix.theme.UiFamily
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ThemePage(
    state: SettingsUiState,
    actions: SettingsActions,
    outerPadding: PaddingValues,
) {
    val navigator = LocalNavigator.current
    val theme = state.theme
    val isMiuix = theme.uiFamily == UiFamily.MIUIX
    val horizontal = if (isMiuix) 12.dp else 16.dp

    var showPaletteDialog by remember { mutableStateOf(false) }
    var showColorSpecDialog by remember { mutableStateOf(false) }
    var showBackAnimationDialog by remember { mutableStateOf(false) }
    var showExitDirectionDialog by remember { mutableStateOf(false) }

    FamilyPage(
        title = stringResource(R.string.theme_title),
        onBack = { navigator.pop() },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = padding + outerPadding + PaddingValues(vertical = 8.dp),
        ) {
            item {
                FamilySection(title = stringResource(R.string.theme_section_ui)) {
                    row {
                        FamilyRadioRow(
                            title = stringResource(R.string.theme_family_material3),
                            summary = stringResource(R.string.theme_family_material3_desc),
                            selected = theme.uiFamily == UiFamily.MATERIAL3,
                            onClick = { actions.onThemeChange(theme.copy(uiFamily = UiFamily.MATERIAL3)) },
                        )
                    }
                    row {
                        FamilyRadioRow(
                            title = stringResource(R.string.theme_family_miuix),
                            summary = stringResource(R.string.theme_family_miuix_desc),
                            selected = theme.uiFamily == UiFamily.MIUIX,
                            onClick = { actions.onThemeChange(theme.copy(uiFamily = UiFamily.MIUIX)) },
                        )
                    }
                    row {
                        FamilySwitchRow(
                            title = stringResource(R.string.theme_floating_bar_title),
                            summary = stringResource(R.string.theme_floating_bar_desc),
                            checked = theme.useFloatingBottomBar,
                            onCheckedChange = { checked ->
                                actions.onThemeChange(theme.copy(useFloatingBottomBar = checked))
                            },
                            icon = Icons.Rounded.Navigation,
                        )
                    }
                    if (theme.uiFamily == UiFamily.MIUIX) {
                        row {
                            FamilySwitchRow(
                                title = stringResource(R.string.theme_miuix_monet_title),
                                summary = stringResource(R.string.theme_miuix_monet_desc),
                                checked = theme.miuixOptions.useMonet,
                                onCheckedChange = { checked ->
                                    actions.onThemeChange(
                                        theme.copy(
                                            miuixOptions = theme.miuixOptions.copy(useMonet = checked),
                                        ),
                                    )
                                },
                                icon = Icons.Rounded.Palette,
                            )
                        }
                    }
                }
            }
            item {
                FamilySection(title = stringResource(R.string.theme_mode_title)) {
                    ThemeMode.entries.forEach { mode ->
                        row {
                            FamilyRadioRow(
                                title = themeModeText(mode),
                                summary = null,
                                selected = theme.themeMode == mode,
                                onClick = { actions.onThemeChange(theme.copy(themeMode = mode)) },
                                icon = Icons.Rounded.DarkMode,
                            )
                        }
                    }
                }
            }
            item {
                FamilySection(title = stringResource(R.string.theme_section_general)) {
                    row {
                        FamilySwitchRow(
                            title = stringResource(R.string.theme_amoled_title),
                            summary = stringResource(R.string.theme_amoled_desc),
                            checked = theme.useAmoled,
                            onCheckedChange = { checked ->
                                actions.onThemeChange(theme.copy(useAmoled = checked))
                            },
                            icon = Icons.Rounded.Contrast,
                        )
                    }
                    row {
                        FamilySwitchRow(
                            title = stringResource(R.string.dynamic_color_title),
                            summary = stringResource(R.string.dynamic_color_support),
                            checked = theme.useDynamicColor,
                            onCheckedChange = { checked ->
                                actions.onThemeChange(theme.copy(useDynamicColor = checked))
                            },
                            icon = Icons.Rounded.InvertColors,
                        )
                    }
                    row {
                        FamilySwitchRow(
                            title = stringResource(R.string.blur_title),
                            summary = stringResource(R.string.theme_blur_desc),
                            checked = theme.useBlur,
                            onCheckedChange = { checked ->
                                actions.onThemeChange(theme.copy(useBlur = checked))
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
                        FamilyNavRow(
                            title = stringResource(R.string.theme_palette_title),
                            summary = stringResource(
                                R.string.theme_palette_summary,
                                theme.paletteStyle.displayName,
                            ),
                            onClick = { showPaletteDialog = true },
                            icon = Icons.Rounded.Palette,
                        )
                    }
                    row {
                        FamilyNavRow(
                            title = stringResource(R.string.theme_color_spec_title),
                            summary = stringResource(
                                R.string.theme_color_spec_summary,
                                theme.colorSpec.displayName,
                            ),
                            onClick = { showColorSpecDialog = true },
                            icon = Icons.Rounded.Style,
                        )
                    }
                }
            }
            if (!theme.useDynamicColor) {
                item {
                    FamilySectionTitle(stringResource(R.string.theme_seed_color_title))
                    SeedColorGrid(
                        selectedColor = theme.seedColor,
                        onSelect = { color ->
                            actions.onThemeChange(theme.copy(seedColor = color))
                        },
                        modifier = Modifier.padding(horizontal = horizontal),
                    )
                    FamilyFooterText(stringResource(R.string.theme_seed_color_desc))
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                item {
                    FamilySection(title = stringResource(R.string.theme_section_predictive_back)) {
                        row {
                            FamilyNavRow(
                                title = stringResource(R.string.theme_predictive_back_title),
                                summary = predictiveBackText(theme.predictiveBackAnimation),
                                onClick = { showBackAnimationDialog = true },
                                icon = Icons.Rounded.Animation,
                            )
                        }
                        if (theme.predictiveBackAnimation == PredictiveBackAnimation.Scale) {
                            row {
                                FamilyNavRow(
                                    title = stringResource(R.string.theme_exit_direction_title),
                                    summary = exitDirectionText(theme.predictiveBackExitDirection),
                                    onClick = { showExitDirectionDialog = true },
                                )
                            }
                        }
                    }
                }
            }
            item {
                FamilyTipCard(
                    text = stringResource(R.string.theme_panel_note),
                    icon = Icons.Rounded.ColorLens,
                )
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }

    if (showPaletteDialog) {
        FamilyChoiceDialog(
            title = stringResource(R.string.theme_palette_title),
            options = PaletteStyle.entries.map { style -> style to style.displayName },
            selected = theme.paletteStyle,
            onSelect = { style -> actions.onThemeChange(theme.copy(paletteStyle = style)) },
            onDismiss = { showPaletteDialog = false },
        )
    }
    if (showColorSpecDialog) {
        FamilyChoiceDialog(
            title = stringResource(R.string.theme_color_spec_title),
            options = ThemeColorSpec.entries.map { spec -> spec to spec.displayName },
            selected = theme.colorSpec,
            onSelect = { spec -> actions.onThemeChange(theme.copy(colorSpec = spec)) },
            onDismiss = { showColorSpecDialog = false },
        )
    }
    if (showBackAnimationDialog) {
        val options = PredictiveBackAnimation.entries.map { animation ->
            animation to predictiveBackText(animation)
        }
        FamilyChoiceDialog(
            title = stringResource(R.string.theme_predictive_back_title),
            options = options,
            selected = theme.predictiveBackAnimation,
            onSelect = { animation ->
                actions.onThemeChange(theme.copy(predictiveBackAnimation = animation))
            },
            onDismiss = { showBackAnimationDialog = false },
        )
    }
    if (showExitDirectionDialog) {
        val options = PredictiveBackExitDirection.entries.map { direction ->
            direction to exitDirectionText(direction)
        }
        FamilyChoiceDialog(
            title = stringResource(R.string.theme_exit_direction_title),
            options = options,
            selected = theme.predictiveBackExitDirection,
            onSelect = { direction ->
                actions.onThemeChange(theme.copy(predictiveBackExitDirection = direction))
            },
            onDismiss = { showExitDirectionDialog = false },
        )
    }
}

@Composable
private fun SeedColorGrid(
    selectedColor: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isMiuix = InstallerTheme.uiFamily == UiFamily.MIUIX
    val content: @Composable () -> Unit = {
        val columns = 6
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ThemeSeedColors.chunked(columns).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    rowItems.forEach { raw ->
                        SeedSwatch(
                            raw = raw,
                            selected = raw.color == Color(selectedColor),
                            onSelect = { onSelect(raw.color.toArgb()) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(columns - rowItems.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
    if (isMiuix) {
        MiuixCard(
            modifier = modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
        ) {
            content()
        }
    } else {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceBright,
            modifier = modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun SeedSwatch(
    raw: RawColor,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isMiuix = InstallerTheme.uiFamily == UiFamily.MIUIX
    val ringColor = if (isMiuix) MiuixTheme.colorScheme.primary else MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier.padding(2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onSelect),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(raw.color),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = if (raw.color.luminance() > 0.5f) Color.Black else Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .border(2.dp, ringColor, CircleShape),
                )
            }
        }
    }
}

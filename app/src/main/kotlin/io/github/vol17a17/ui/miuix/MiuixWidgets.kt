// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 InstallerX Revived contributors
//
// Adapted for Vol17A17 from InstallerX Revived's MiuixBaseWidget.kt and
// MiuixNavigationItemWidget.kt. Only the widgets used by the settings shell are kept.

package io.github.vol17a17.ui.miuix

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.vol17a17.ui.ix.effects.FloatingBottomBarColors
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * A Miuix setting row with a trailing switch. Tapping the row or the switch toggles it.
 */
@Composable
fun MiuixSwitchWidget(
    title: String,
    description: String? = null,
    enabled: Boolean = true,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val toggleAction = {
        if (enabled) {
            onCheckedChange(!checked)
        }
    }

    BasicComponent(
        title = title,
        summary = description,
        enabled = enabled,
        onClick = toggleAction,
        endActions = {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
            )
        },
    )
}

/**
 * A Miuix setting row that navigates to a secondary page, built on ArrowPreference.
 */
@Composable
fun MiuixNavigationItemWidget(
    title: String,
    description: String,
    insideMargin: PaddingValues = BasicComponentDefaults.InsideMargin,
    onClick: () -> Unit,
) {
    ArrowPreference(
        title = title,
        summary = description,
        insideMargin = insideMargin,
        onClick = onClick,
    )
}

@Composable
fun miuixFloatingBottomBarColors(
    containerColor: androidx.compose.ui.graphics.Color = MiuixTheme.colorScheme.surfaceContainer,
    indicatorColor: androidx.compose.ui.graphics.Color = MiuixTheme.colorScheme.primary,
    contentColor: androidx.compose.ui.graphics.Color = MiuixTheme.colorScheme.onSurface,
    activeContentColor: androidx.compose.ui.graphics.Color = indicatorColor,
): FloatingBottomBarColors =
    FloatingBottomBarColors(containerColor, indicatorColor, contentColor, activeContentColor)

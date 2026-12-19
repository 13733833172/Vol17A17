// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 InstallerX Revived contributors
//
// Adapted for Vol17A17 from InstallerX Revived's Material3FloatingBottomBarColors.kt.

package io.github.vol17a17.ui.ix.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import io.github.vol17a17.ui.ix.effects.FloatingBottomBarColors

@Composable
fun material3FloatingBottomBarColors(
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    indicatorColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    activeContentColor: Color = indicatorColor,
): FloatingBottomBarColors =
    FloatingBottomBarColors(containerColor, indicatorColor, contentColor, activeContentColor)

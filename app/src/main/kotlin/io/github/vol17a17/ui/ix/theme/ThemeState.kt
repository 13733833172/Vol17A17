// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2025-2026 InstallerX Revived contributors
//
// Adapted for Vol17A17: reduced to the state shared by the settings shell
// (InstallerX's installer/session fields are not part of this app).

package io.github.vol17a17.ui.ix.theme

/**
 * Shared theme state for the settings shell.
 *
 * Defaults keep the previous Vol17A17 look: Material 3 Expressive, dark mode follows
 * the system, Material Color Utilities Spec 2026 TonalSpot palette generated from the
 * system accent when dynamic color is enabled, blur on.
 */
data class ThemeState(
    val uiFamily: UiFamily = UiFamily.MATERIAL3,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useAmoled: Boolean = false,
    val paletteStyle: PaletteStyle = PaletteStyle.TonalSpot,
    val colorSpec: ThemeColorSpec = ThemeColorSpec.SPEC_2026,
    val useDynamicColor: Boolean = true,
    val miuixOptions: MiuixOptions = MiuixOptions(),
    val useFloatingBottomBar: Boolean = true,
    val seedColor: Int = 0xFF6750A4.toInt(),
    val useBlur: Boolean = true,
    val predictiveBackAnimation: PredictiveBackAnimation = PredictiveBackAnimation.MIUIX,
    val predictiveBackExitDirection: PredictiveBackExitDirection = PredictiveBackExitDirection.ALWAYS_RIGHT,
)

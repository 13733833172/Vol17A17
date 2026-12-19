// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 InstallerX Revived contributors
//
// Adapted for Vol17A17: same NavKey/NavDisplay route model as InstallerX Revived,
// with the installer-specific destinations removed.

package io.github.vol17a17.ui.ix.nav

import kotlinx.serialization.Serializable
import top.yukonga.miuix.kmp.nav.core.NavKey

/** Type-safe navigation keys for the settings shell. */
@Serializable
sealed interface Route : NavKey {
    @Serializable
    data object Main : Route

    @Serializable
    data object Theme : Route

    @Serializable
    data object Lab : Route

    @Serializable
    data object About : Route

    @Serializable
    data object Permissions : Route

    @Serializable
    data object License : Route
}

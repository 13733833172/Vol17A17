// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 InstallerX Revived contributors
//
// Portions of this file are derived from weishu/KernelSU
// (https://github.com/tiann/KernelSU)
// Copyright (C) KernelSU contributors
// Licensed under GPL-3.0
//
// Adapted for Vol17A17.

package io.github.vol17a17.ui.ix.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState

@Composable
fun MainScreenBackHandler(mainPagerState: MainPagerState, navigator: Navigator) {
    val isPagerBackHandlerEnabled by remember {
        computedStateOf {
            navigator.current() is Route.Main &&
                navigator.backStackSize() == 1 &&
                mainPagerState.selectedPage != 0
        }
    }

    val navEventState = rememberNavigationEventState(NavigationEventInfo.None)
    val onBackCompleted: () -> Unit = { mainPagerState.animateToPage(0) }

    NavigationBackHandler(
        state = navEventState,
        isBackEnabled = isPagerBackHandlerEnabled,
        onBackCompleted = onBackCompleted,
    )
}

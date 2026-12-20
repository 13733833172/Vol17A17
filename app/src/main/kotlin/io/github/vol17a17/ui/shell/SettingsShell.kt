// SPDX-License-Identifier: GPL-3.0-only
//
// Settings shell navigation adapted from InstallerX Revived's
// InstallerNavContainer / Material3SettingsCompactLayout / MiuixSettingsCompactLayout
// (GPL-3.0, Copyright (C) 2023-2026 iamr0s, InstallerX Revived contributors).
// Installer destinations were replaced with HOME / CREATIVE WORKSHOP / SETTINGS.

package io.github.vol17a17.ui.shell

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarArrangement
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import io.github.vol17a17.R
import io.github.vol17a17.SettingsActions
import io.github.vol17a17.SettingsUiState
import io.github.vol17a17.ui.ix.effects.FloatingBottomBar
import io.github.vol17a17.ui.ix.effects.FloatingBottomBarMode
import io.github.vol17a17.ui.ix.nav.LocalNavigator
import io.github.vol17a17.ui.ix.nav.MainScreenBackHandler
import io.github.vol17a17.ui.ix.nav.Navigator
import io.github.vol17a17.ui.ix.nav.Route
import io.github.vol17a17.ui.ix.nav.rememberMainPagerState
import io.github.vol17a17.ui.ix.predictiveback.installerNavTransition
import io.github.vol17a17.ui.ix.theme.InstallerSettingsTheme
import io.github.vol17a17.ui.ix.theme.InstallerTheme
import io.github.vol17a17.ui.ix.theme.PredictiveBackAnimation
import io.github.vol17a17.ui.ix.theme.UiFamily
import io.github.vol17a17.ui.ix.theme.UiFamilyPageTheme
import io.github.vol17a17.ui.ix.theme.material3FloatingBottomBarColors
import io.github.vol17a17.ui.miuix.miuixFloatingBottomBarColors
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.material.isRenderEffectSupported
import top.yukonga.miuix.kmp.nav.core.NavCornerClipMode
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.rememberNavBackStack
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.theme.MiuixTheme

private data class MainTab(val labelRes: Int, val icon: ImageVector)

private val mainTabs = listOf(
    MainTab(R.string.tab_home, Icons.Rounded.Home),
    MainTab(R.string.tab_workshop, Icons.Rounded.Palette),
    MainTab(R.string.tab_settings, Icons.Rounded.Settings),
)

/**
 * Root of the refactored settings UI. Installs the shared theme (Material 3 Expressive /
 * Miuix), provides the theme state to pages and runs the NavDisplay navigation host.
 */
@Composable
fun SettingsApp(
    state: SettingsUiState,
    actions: SettingsActions,
) {
    InstallerSettingsTheme(state.theme) { backdropColor, pageTheme ->
        CompositionLocalProvider(LocalThemeState provides state.theme) {
            SettingsNavHost(state, actions, backdropColor, pageTheme)
        }
    }
}

@Composable
private fun SettingsNavHost(
    state: SettingsUiState,
    actions: SettingsActions,
    backdropColor: androidx.compose.ui.graphics.Color,
    pageTheme: UiFamilyPageTheme,
) {
    val backStack = rememberNavBackStack(Route.Main)
    val navigator = remember(backStack) { Navigator(backStack) }
    val onBack = remember(navigator) { { navigator.pop() } }

    CompositionLocalProvider(LocalNavigator provides navigator) {
        val effects = remember(backdropColor) {
            NavDisplayEffects(
                enableCornerClip = true,
                cornerClipRadius = 32.dp,
                cornerClipMode = NavCornerClipMode.All,
                dimAmount = 0.5f,
                backdropColor = backdropColor,
                blockInputDuringTransition = false,
            )
        }
        val transition = remember(
            state.theme.predictiveBackAnimation,
            state.theme.predictiveBackExitDirection,
        ) {
            installerNavTransition(
                animation = state.theme.predictiveBackAnimation,
                exitDirection = state.theme.predictiveBackExitDirection,
            )
        }
        val swipeBackDirection = when (LocalLayoutDirection.current) {
            LayoutDirection.Rtl -> NavSwipeDirection.RightToLeft
            LayoutDirection.Ltr -> NavSwipeDirection.LeftToRight
        }
        val interceptPredictiveBack =
            state.theme.predictiveBackAnimation == PredictiveBackAnimation.None && backStack.size > 1

        NavDisplay(
            backStack = backStack,
            modifier = Modifier
                .fillMaxSize()
                .background(backdropColor),
            onBack = onBack,
            transition = transition,
            effects = effects,
        ) {
            entry<Route.Main> { _ ->
                SettingsNavEntry(pageTheme, interceptPredictiveBack, onBack) {
                    SettingsMainShell(state, actions)
                }
            }
            entry<Route.Theme>(swipeDismiss = swipeBackDirection) { _ ->
                SettingsNavEntry(pageTheme, interceptPredictiveBack, onBack) {
                    ThemePage(state, actions, PaddingValues(0.dp))
                }
            }
            entry<Route.Permissions>(swipeDismiss = swipeBackDirection) { _ ->
                SettingsNavEntry(pageTheme, interceptPredictiveBack, onBack) {
                    PermissionsPage(state, actions, PaddingValues(0.dp))
                }
            }
            entry<Route.Lab>(swipeDismiss = swipeBackDirection) { _ ->
                SettingsNavEntry(pageTheme, interceptPredictiveBack, onBack) {
                    LabPage(state, actions, PaddingValues(0.dp))
                }
            }
            entry<Route.About>(swipeDismiss = swipeBackDirection) { _ ->
                SettingsNavEntry(pageTheme, interceptPredictiveBack, onBack) {
                    AboutPage(state, PaddingValues(0.dp))
                }
            }
            entry<Route.License>(swipeDismiss = swipeBackDirection) { _ ->
                SettingsNavEntry(pageTheme, interceptPredictiveBack, onBack) {
                    LicensePage(PaddingValues(0.dp))
                }
            }
        }
    }
}

@Composable
private fun SettingsNavEntry(
    pageTheme: UiFamilyPageTheme,
    interceptPredictiveBack: Boolean,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    val navigationEventState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = navigationEventState,
        isBackEnabled = interceptPredictiveBack,
        onBackCompleted = onBack,
    )
    // Keep page state when the active UI family is switched.
    val currentContent by rememberUpdatedState(content)
    val movableContent = remember { movableContentOf { currentContent() } }
    pageTheme.apply { movableContent() }
}

@Composable
private fun SettingsMainShell(
    state: SettingsUiState,
    actions: SettingsActions,
) {
    val navigator = LocalNavigator.current
    // Always open the app on Home; remembering the last tab made a fresh
    // launch land on Settings and looked like a broken first screen.
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { mainTabs.size },
    )
    val mainPagerState = rememberMainPagerState(pagerState)
    LaunchedEffect(pagerState.currentPage) {
        mainPagerState.syncPage()
    }
    LaunchedEffect(pagerState.settledPage) {
        if (state.lastMainPageIndex != pagerState.settledPage) {
            actions.onMainPageChange(pagerState.settledPage)
        }
    }
    MainScreenBackHandler(mainPagerState, navigator)

    val blurActive = state.theme.useBlur &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        isRenderEffectSupported()
    val floatingBackdrop = rememberLayerBackdrop()
    val pagerModifier = Modifier
        .fillMaxSize()
        .then(if (blurActive) Modifier.layerBackdrop(floatingBackdrop) else Modifier)

    if (state.theme.useFloatingBottomBar) {
        val navigationBarBottom = WindowInsets.navigationBars
            .asPaddingValues()
            .calculateBottomPadding()
        val outerPadding = PaddingValues(bottom = 64.dp + 12.dp + navigationBarBottom + 12.dp)
        Box(modifier = Modifier.fillMaxSize()) {
            SettingsPager(
                mainPagerState = mainPagerState,
                state = state,
                actions = actions,
                outerPadding = outerPadding,
                modifier = pagerModifier,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)),
            ) {
                FloatingBottomBar(
                    items = mainTabs,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    selectedIndex = { mainPagerState.selectedPage },
                    onSelected = { index -> mainPagerState.animateToPage(index) },
                    backdrop = floatingBackdrop,
                    isInDark = InstallerTheme.isDark,
                    mode = if (blurActive) FloatingBottomBarMode.Blur else FloatingBottomBarMode.None,
                    colors = if (InstallerTheme.uiFamily == UiFamily.MIUIX) {
                        miuixFloatingBottomBarColors()
                    } else {
                        material3FloatingBottomBarColors()
                    },
                    iconContent = { tab, _, contentColor ->
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            tint = contentColor,
                        )
                    },
                    labelContent = { tab, _, contentColor ->
                        Text(
                            text = stringResource(tab.labelRes),
                            color = contentColor,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            maxLines = 1,
                            softWrap = false,
                        )
                    },
                )
            }
        }
    } else {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                FamilyBottomBar(
                    selectedPage = mainPagerState.selectedPage,
                    onSelect = { index -> mainPagerState.animateToPage(index) },
                )
            },
        ) { padding ->
            SettingsPager(
                mainPagerState = mainPagerState,
                state = state,
                actions = actions,
                outerPadding = padding,
                modifier = pagerModifier,
            )
        }
    }
}

@Composable
private fun SettingsPager(
    mainPagerState: io.github.vol17a17.ui.ix.nav.MainPagerState,
    state: SettingsUiState,
    actions: SettingsActions,
    outerPadding: PaddingValues,
    modifier: Modifier,
) {
    HorizontalPager(
        state = mainPagerState.pagerState,
        modifier = modifier,
        beyondViewportPageCount = 1,
    ) { page ->
        when (page) {
            0 -> HomePage(
                state = state,
                actions = actions,
                outerPadding = outerPadding,
                onNavigateToWorkshop = { mainPagerState.animateToPage(1) },
            )

            1 -> WorkshopPage(
                state = state,
                actions = actions,
                outerPadding = outerPadding,
            )

            else -> SettingsPage(
                state = state,
                actions = actions,
                outerPadding = outerPadding,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FamilyBottomBar(
    selectedPage: Int,
    onSelect: (Int) -> Unit,
) {
    if (InstallerTheme.uiFamily == UiFamily.MIUIX) {
        NavigationBar(color = MiuixTheme.colorScheme.surfaceContainer) {
            mainTabs.forEachIndexed { index, tab ->
                val label = stringResource(tab.labelRes)
                NavigationBarItem(
                    selected = selectedPage == index,
                    onClick = { onSelect(index) },
                    icon = tab.icon,
                    label = label,
                )
            }
        }
    } else {
        val navigationWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
        )
        ShortNavigationBar(
            modifier = Modifier.fillMaxWidth(),
            windowInsets = navigationWindowInsets,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            arrangement = ShortNavigationBarArrangement.EqualWeight,
        ) {
            mainTabs.forEachIndexed { index, tab ->
                val label = stringResource(tab.labelRes)
                ShortNavigationBarItem(
                    selected = selectedPage == index,
                    onClick = { onSelect(index) },
                    icon = {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = label,
                        )
                    },
                    label = {
                        Text(text = label)
                    },
                )
            }
        }
    }
}

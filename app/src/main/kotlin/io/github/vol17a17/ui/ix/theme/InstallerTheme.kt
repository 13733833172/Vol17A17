// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2025-2026 InstallerX Revived contributors
//
// Adapted for Vol17A17 from InstallerX Revived's InstallerTheme.kt:
// only the settings theme is provided here; the volume panel keeps using
// Vol17A17's own A17AppTheme and A17 Spec 2026 colors.

package io.github.vol17a17.ui.ix.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import io.github.vol17a17.ui.ix.color.ColorThemeConfig
import io.github.vol17a17.ui.ix.color.ColorPaletteStyle
import io.github.vol17a17.ui.ix.color.PresetColors
import io.github.vol17a17.ui.ix.color.rememberColorScheme
import io.github.vol17a17.ui.ix.color.ColorSpecVersion
import io.github.vol17a17.ui.ix.color.ColorThemeMode

private val LocalUiFamily = staticCompositionLocalOf { UiFamily.MATERIAL3 }
private val LocalIsDark = staticCompositionLocalOf { false }
private val LocalPaletteStyle = staticCompositionLocalOf { PaletteStyle.TonalSpot }
private val LocalThemeColorSpec = staticCompositionLocalOf { ThemeColorSpec.SPEC_2026 }
private val LocalSeedColor = staticCompositionLocalOf { Color.Unspecified }
private val LocalThemeMode = staticCompositionLocalOf { ThemeMode.SYSTEM }
private val LocalUseMiuixMonet = staticCompositionLocalOf { false }
private val LocalUseDynamicColor = staticCompositionLocalOf { true }

val LocalInstallerColorScheme = staticCompositionLocalOf<ColorScheme> { error("No ColorScheme provided") }
private val LocalColorThemeConfig = staticCompositionLocalOf<ColorThemeConfig> { error("No ColorThemeConfig provided") }

object InstallerTheme {
    val uiFamily: UiFamily
        @Composable @ReadOnlyComposable
        get() = LocalUiFamily.current

    val colorScheme: ColorScheme
        @Composable @ReadOnlyComposable
        get() = LocalInstallerColorScheme.current

    /** Color input shared by every UI family. */
    val colorConfig: ColorThemeConfig
        @Composable @ReadOnlyComposable
        get() = LocalColorThemeConfig.current

    val isDark: Boolean
        @Composable @ReadOnlyComposable
        get() = LocalIsDark.current

    val seedColor: Color
        @Composable @ReadOnlyComposable
        get() = LocalSeedColor.current

    val paletteStyle: PaletteStyle
        @Composable @ReadOnlyComposable
        get() = LocalPaletteStyle.current

    val colorSpec: ThemeColorSpec
        @Composable @ReadOnlyComposable
        get() = LocalThemeColorSpec.current

    val themeMode: ThemeMode
        @Composable @ReadOnlyComposable
        get() = LocalThemeMode.current

    val useMiuixMonet: Boolean
        @Composable @ReadOnlyComposable
        get() = LocalUseMiuixMonet.current

    val useDynamicColor: Boolean
        @Composable @ReadOnlyComposable
        get() = LocalUseDynamicColor.current
}

internal typealias SettingsPageTheme = @Composable (content: @Composable () -> Unit) -> Unit

/**
 * Family theme created once above navigation and applied inside each navigation entry.
 * Ported from InstallerX's UiFamilyPageTheme.
 */
@Stable
class UiFamilyPageTheme(
    val backdropColor: Color,
    val apply: SettingsPageTheme,
)

/** Create the active UI family's page theme from the shared color config. */
@Composable
fun rememberUiFamilyPageTheme(uiFamily: UiFamily, useAmoled: Boolean): UiFamilyPageTheme =
    when (uiFamily) {
        UiFamily.MATERIAL3 -> {
            val colorScheme = InstallerTheme.colorScheme
            val backdropColor = colorScheme.surfaceContainer
            remember(colorScheme, backdropColor) {
                UiFamilyPageTheme(backdropColor) { content ->
                    Material3InstallerTheme(colorScheme = colorScheme, content = content)
                }
            }
        }

        UiFamily.MIUIX -> {
            val controller = rememberMiuixThemeController(
                config = InstallerTheme.colorConfig,
                useMonet = InstallerTheme.useMiuixMonet,
            )
            val useAmoledSurface = useAmoled && InstallerTheme.isDark
            val backdropColor = if (useAmoledSurface) Color.Black else controller.currentColors().surface
            remember(controller, useAmoledSurface, backdropColor) {
                UiFamilyPageTheme(backdropColor) { content ->
                    MiuixInstallerTheme(
                        controller = controller,
                        useAmoledSurface = useAmoledSurface,
                        content = content,
                    )
                }
            }
        }
    }

/**
 * Keep theme preferences and the palette above navigation, and apply the UI family inside each
 * entry. Ported from InstallerX's InstallerSettingsTheme.
 */
@Composable
fun InstallerSettingsTheme(
    settings: ThemeState,
    content: @Composable (backdropColor: Color, pageTheme: UiFamilyPageTheme) -> Unit,
) {
    ProvideInstallerTheme(
        uiFamily = settings.uiFamily,
        miuixOptions = settings.miuixOptions,
        themeMode = settings.themeMode,
        paletteStyle = settings.paletteStyle,
        colorSpec = settings.colorSpec,
        useDynamicColor = settings.useDynamicColor,
        seedColor = Color(settings.seedColor),
        useAmoled = settings.useAmoled,
    ) {
        UpdateStatusBarAppearance(InstallerTheme.isDark)
        val pageTheme = rememberUiFamilyPageTheme(settings.uiFamily, settings.useAmoled)
        content(pageTheme.backdropColor, pageTheme)
    }
}

@Composable
private fun ProvideInstallerTheme(
    uiFamily: UiFamily,
    miuixOptions: MiuixOptions,
    themeMode: ThemeMode,
    paletteStyle: PaletteStyle,
    colorSpec: ThemeColorSpec,
    useDynamicColor: Boolean,
    seedColor: Color,
    useAmoled: Boolean = false,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorConfig = colorThemeConfig(
        themeMode = themeMode,
        isDark = isDark,
        seedColor = seedColor,
        useDynamicColor = useDynamicColor,
        paletteStyle = paletteStyle,
        colorSpec = colorSpec,
        useAmoled = useAmoled,
    )
    val colorScheme = rememberColorScheme(colorConfig)

    CompositionLocalProvider(
        LocalIsDark provides isDark,
        LocalPaletteStyle provides paletteStyle,
        LocalSeedColor provides seedColor,
        LocalInstallerColorScheme provides colorScheme,
        LocalColorThemeConfig provides colorConfig,
        LocalThemeMode provides themeMode,
        LocalUiFamily provides uiFamily,
        LocalUseMiuixMonet provides miuixOptions.useMonet,
        LocalUseDynamicColor provides useDynamicColor,
        LocalThemeColorSpec provides colorSpec,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            NavigationBarContrastHandler()
        }
        content()
    }
}

@Composable
private fun UpdateStatusBarAppearance(darkTheme: Boolean) {
    val view = LocalView.current
    val activity = LocalContext.current as? Activity
    if (!view.isInEditMode) {
        SideEffect {
            val window = activity?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }
}

@Composable
private fun NavigationBarContrastHandler() {
    val activity = LocalContext.current as? Activity
    SideEffect {
        activity?.window?.isNavigationBarContrastEnforced = false
    }
}

/** Map our saved theme enums onto the shared color engine config. */
fun colorThemeConfig(
    themeMode: ThemeMode,
    isDark: Boolean,
    seedColor: Color,
    useDynamicColor: Boolean,
    paletteStyle: PaletteStyle,
    colorSpec: ThemeColorSpec,
    useAmoled: Boolean,
): ColorThemeConfig = ColorThemeConfig(
    mode = themeMode.toColorThemeMode(),
    isDark = isDark,
    seedColor = seedColor,
    useDynamicColor = useDynamicColor,
    paletteStyle = paletteStyle.toColorPaletteStyle(),
    preferredSpec = colorSpec.toColorSpecVersion(),
    effectiveSpec = paletteStyle.effectiveSpec(colorSpec).toColorSpecVersion(),
    useAmoled = useAmoled,
)

fun ThemeMode.toColorThemeMode(): ColorThemeMode = when (this) {
    ThemeMode.SYSTEM -> ColorThemeMode.System
    ThemeMode.LIGHT -> ColorThemeMode.Light
    ThemeMode.DARK -> ColorThemeMode.Dark
}

fun PaletteStyle.toColorPaletteStyle(): ColorPaletteStyle = when (this) {
    PaletteStyle.TonalSpot -> ColorPaletteStyle.TonalSpot
    PaletteStyle.Neutral -> ColorPaletteStyle.Neutral
    PaletteStyle.Vibrant -> ColorPaletteStyle.Vibrant
    PaletteStyle.Expressive -> ColorPaletteStyle.Expressive
    PaletteStyle.Rainbow -> ColorPaletteStyle.Rainbow
    PaletteStyle.FruitSalad -> ColorPaletteStyle.FruitSalad
    PaletteStyle.Monochrome -> ColorPaletteStyle.Monochrome
    PaletteStyle.Fidelity -> ColorPaletteStyle.Fidelity
    PaletteStyle.Content -> ColorPaletteStyle.Content
    PaletteStyle.Cmf -> ColorPaletteStyle.Cmf
}

fun ThemeColorSpec.toColorSpecVersion(): ColorSpecVersion = when (this) {
    ThemeColorSpec.SPEC_2021 -> ColorSpecVersion.Spec2021
    ThemeColorSpec.SPEC_2025 -> ColorSpecVersion.Spec2025
    ThemeColorSpec.SPEC_2026 -> ColorSpecVersion.Spec2026
}

/** Expose the seed palette to the theme page. */
val ThemeSeedColors = PresetColors

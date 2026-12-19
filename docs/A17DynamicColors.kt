/*
 * Android 17 dynamic-color reference implementation for the volume panel.
 *
 * Source basis:
 *  - frameworks/base/packages/SystemUI/compose/core/src/com/android/compose/theme/PlatformTheme.kt
 *    and AndroidColorScheme.kt @ android-17.0.0_r1
 *  - frameworks/libs/systemui/monet/src/com/android/systemui/monet/CustomDynamicColors.java
 *    @ android-17.0.0_r1 (surfaceEffect0 / surfaceEffect0Fallback formulas)
 *  - frameworks/base/packages/SystemUI/src/com/android/systemui/theme/ThemeOverlayController.java
 *    @ android-17.0.0_r1 (system_* resources are FabricatedOverlay RROs)
 *  - frameworks/base/core/res/res/values/colors_dynamic.xml @ android-17.0.0_r1
 *
 * License: Apache License 2.0 (same as AOSP).
 *
 * This file is a reference/drop-in module, not a change to the app. It uses only public
 * Android 17 resources plus the existing Compose Material3 1.5.0 API from Compose BOM
 * 2026.12.00. No new dependency is required.
 */

package io.github.vol17a17.ui

import android.content.Context
import android.os.Build
import androidx.annotation.ColorRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import io.github.vol17a17.Prefs

/**
 * Extended A17 roles that AndroidX [ColorScheme] does not contain.
 *
 * Only the roles used by SystemUI's compact volume dialog are provided here. For the complete
 * A17 CustomDynamicColors role list (surfaceEffect1/2/3, brandA-D, shadeActive/Inactive,
 * themeApp, clock colors, ...), see docs/A17MaterialKolorReference.kt.
 */
@Immutable
data class A17VolumeColors(
    /** customColorSurfaceEffect0: primary palette tone 90 (light) / 20 (dark), alpha 0.5. */
    val surfaceEffect0: Color,
    /**
     * customColorSurfaceEffect0Fallback: secondary palette tone 80 (light) / 20 (dark), opaque.
     * Same value as SystemUI's shade_panel_fallback.
     */
    val surfaceEffect0Fallback: Color,
    /** @color/shade_panel_fallback, used by volume_dialog_background_horizontal.xml. */
    val shadePanelFallback: Color,
)

val LocalA17VolumeColors =
    staticCompositionLocalOf<A17VolumeColors> {
        error(
            "No A17VolumeColors configured. Wrap content in AppTheme { } " +
                "(or provide LocalA17VolumeColors)."
        )
    }

/**
 * Reads A17's already-resolved platform colors. This is exact for the wallpaper, theme style,
 * user contrast setting and color preset currently applied on the device, because
 * ThemeOverlayController writes these resource values through a FabricatedOverlay RRO.
 *
 * Prefer this over recomputing Material Color Utilities on Android 17. The values below are
 * public android.R.color resources available since API 31; the mode-specific choice is explicit
 * so that light mode never picks a dark-mode tone (and vice versa).
 */
object A17VolumeColorsFactory {
    fun create(context: Context, dark: Boolean): A17VolumeColors {
        // Primary palette: system_accent1_100 is tone 90 (light); system_accent1_800 is tone 20 (dark).
        // Secondary palette: system_accent2_200 is tone 80 (light); system_accent2_800 is tone 20 (dark).
        // These non-suffixed resources follow the current night configuration; the branch below
        // selects the light- or dark-mode role that CustomDynamicColors asks for.
        val primaryTone90 = platformColor(context, android.R.color.system_accent1_100)
        val primaryTone20 = platformColor(context, android.R.color.system_accent1_800)
        val secondaryTone80 = platformColor(context, android.R.color.system_accent2_200)
        val secondaryTone20 = platformColor(context, android.R.color.system_accent2_800)

        val surfaceEffect0Base = if (dark) primaryTone20 else primaryTone90
        val fallback = if (dark) secondaryTone20 else secondaryTone80

        return A17VolumeColors(
            // CustomDynamicColors.surfaceEffect0(): .setOpacity(s -> .5)
            surfaceEffect0 = surfaceEffect0Base.copy(alpha = 0.50f),
            surfaceEffect0Fallback = fallback,
            shadePanelFallback = fallback,
        )
    }
}

@Composable
fun rememberA17VolumeColors(dark: Boolean = isSystemInDarkTheme()): A17VolumeColors {
    val context = LocalContext.current
    val assetsSeq = LocalConfiguration.current.assetsSeq
    // assetsSeq changes when an RRO/theme overlay is applied; recompute then.
    return remember(context, dark, assetsSeq) {
        A17VolumeColorsFactory.create(context, dark)
    }
}

/**
 * Drop-in replacement for AppTheme.kt.
 *
 * On API 34+ it starts from AndroidX's dynamic scheme (which reads the platform's live
 * system_* color resources) and applies the same role overrides as A17's PlatformTheme.
 * API 31-33 keeps the old AndroidX palette mapping.
 */
@Composable
fun A17AppTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val assetsSeq = LocalConfiguration.current.assetsSeq
    val dynamic = Prefs.dynamicColor(context)

    val scheme = remember(context, dark, assetsSeq, dynamic) {
        when {
            dynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                a17PlatformColorScheme(context, dark)
            dark -> darkColorScheme()
            else -> lightColorScheme()
        }
    }
    val volumeColors = rememberA17VolumeColors(dark)

    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(
            LocalA17VolumeColors provides volumeColors,
            content = content,
        )
    }
}

/**
 * Mirrors PlatformTheme.kt's platformColorScheme() on android-17.0.0_r1:
 * dynamicDark/LightColorScheme(context).copy(inverseSurface, inverseOnSurface, inversePrimary,
 * error, onError, errorContainer, onErrorContainer) from the platform system_* resources.
 *
 * dynamicLightColorScheme34() in AndroidX Material3 1.5.0 reads primary/secondary/tertiary/
 * surface/outline/fixed roles from android.R.color.system_*, but:
 *  - maps inverseSurface/inverseOnSurface to system_surface_dark/system_on_surface_dark, and
 *  - leaves error roles at the baseline Material lightColorScheme defaults.
 * PlatformTheme corrects both, hence the copy below.
 */
private fun a17PlatformColorScheme(context: Context, dark: Boolean): ColorScheme {
    val base = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return base

    return if (dark) {
        base.copy(
            inverseSurface = platformColor(context, android.R.color.system_inverse_surface_dark),
            inverseOnSurface =
                platformColor(context, android.R.color.system_inverse_on_surface_dark),
            inversePrimary = platformColor(context, android.R.color.system_inverse_primary_dark),
            error = platformColor(context, android.R.color.system_error_dark),
            onError = platformColor(context, android.R.color.system_on_error_dark),
            errorContainer = platformColor(context, android.R.color.system_error_container_dark),
            onErrorContainer =
                platformColor(context, android.R.color.system_on_error_container_dark),
        )
    } else {
        base.copy(
            inverseSurface = platformColor(context, android.R.color.system_inverse_surface_light),
            inverseOnSurface =
                platformColor(context, android.R.color.system_inverse_on_surface_light),
            inversePrimary = platformColor(context, android.R.color.system_inverse_primary_light),
            error = platformColor(context, android.R.color.system_error_light),
            onError = platformColor(context, android.R.color.system_on_error_light),
            errorContainer = platformColor(context, android.R.color.system_error_container_light),
            onErrorContainer =
                platformColor(context, android.R.color.system_on_error_container_light),
        )
    }
}

/**
 * Selects the background color of the A17 compact vertical volume panel, matching
 * VolumeDialogSlidersViewModel.showBlur / VolumeDialogRingerViewBinder.updateBackground() /
 * BlurPanelColors.panelWithSE0:
 *
 *  showBlur = isVolumeAndPowerBlurEnabled() && isVolumeDialogVertical
 *  - showBlur == false                 -> @color/materialColorSurface (opaque surface)
 *  - showBlur && blur is rendered      -> customColorSurfaceEffect0 over BackgroundBlurDrawable
 *  - showBlur && blur is not supported -> customColorSurfaceEffect0Fallback
 *
 * The A17 "volume and power blur" feature flag is SystemUI-internal and is not queryable by a
 * third-party app. For a public approximation use WindowManager.isCrossWindowBlurEnabled and
 * whether your overlay window actually renders blur. If your app does not render a backdrop
 * blur at all, pass blurRendered = false with blurFeatureEnabled = true to get A17's solid
 * fallback color.
 */
fun a17CompactVolumeBackground(
    colors: A17VolumeColors,
    surface: Color,
    blurFeatureEnabled: Boolean,
    blurRendered: Boolean,
): Color =
    when {
        !blurFeatureEnabled -> surface
        blurRendered -> colors.surfaceEffect0
        else -> colors.surfaceEffect0Fallback
    }

@ColorRes
private fun platformColor(context: Context, @ColorRes id: Int): Color = Color(context.getColor(id))

/*
 * ---------------------------------------------------------------------------------------------
 * Call-site changes in the existing app (examples; see the report for exact line references)
 * ---------------------------------------------------------------------------------------------
 *
 * VolumeCapsule.kt:
 *   val a17 = LocalA17VolumeColors.current
 *   val cs = MaterialTheme.colorScheme
 *   val compactBg = a17CompactVolumeBackground(
 *       colors = a17,
 *       surface = cs.surface,
 *       blurFeatureEnabled = Prefs.devBlur(context),      // public stand-in for A17 blur switch
 *       blurRendered = false,                              // true only if you actually blur the backdrop
 *   )
 *   // Use compactBg instead of cs.surface for the capsule body, ringer head and drawer body
 *   // (lines around .background(cs.surface) in VolumeCapsule.kt). For the exact A17 blur look
 *   // the window needs a real backdrop blur (FLAG_BLUR_BEHIND + setBackgroundBlurRadius on the
 *   // capsule overlay window, or BackgroundBlurDrawable if you are allowed to use it); otherwise
 *   // the fallback color is the closest A17 result.
 *   //
 *   // RingerButton selected/unselected colors already match RingerButtonUiModel:
 *   //   selected   = primary / onPrimary
 *   //   unselected = surfaceContainerHighest / onSurface
 *
 * Slider colors (already correct for the A17 compact vertical dialog):
 *   activeTickColor = surfaceContainerHighest
 *   inactiveTrackColor = surfaceContainerHighest
 *   disabledActiveTickColor / disabledInactiveTrackColor = surfaceContainerHighest
 *   (horizontal variant additionally: activeTickColor = onPrimary, inactiveTickColor = onSurface)
 *
 * FullPanel.kt:
 *   Surface(color = MaterialTheme.colorScheme.surface, ...) matches A17 VolumeNavigator's
 *   createBottomSheet(containerColorProvider = { MaterialTheme.colorScheme.surface }).
 *   Keep it; the full panel in android-17.0.0_r1 does not use surfaceEffect0.
 *   A17 expanded-audio-tile-details media rows use LocalAndroidColorScheme.surfaceEffect1
 *   (neutral tone 98 light / 6 dark, alpha .54), not surfaceEffect0.
 *
 * Tune icon: A17 vertical dialog tints volume_dialog_settings with materialColorPrimary
 * (already cs.primary); the horizontal layout uses materialColorOnSurface.
 */

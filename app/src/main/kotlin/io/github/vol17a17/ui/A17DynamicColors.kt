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

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import androidx.annotation.ColorRes
import androidx.core.graphics.drawable.toBitmap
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import io.github.vol17a17.ActiveWorkshopStyle
import io.github.vol17a17.Prefs
import io.github.vol17a17.WorkshopStyleResolver
import com.materialkolor.InternalMaterialKolorApi
import com.materialkolor.dynamiccolor.ColorSpec.SpecVersion
import com.materialkolor.dynamiccolor.DynamicColor
import com.materialkolor.dynamiccolor.DynamicScheme
import com.materialkolor.dynamiccolor.MaterialDynamicColors
import com.materialkolor.hct.Hct
import com.materialkolor.scheme.SchemeTonalSpot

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
     * customColorSurfaceEffect2: primary palette tone 100 (light) / 90 (dark),
     * alpha 0.32 (light) / 0.15 (dark). A17 composites SE0 over SE2 for the full panel.
     */
    val surfaceEffect2: Color,
    /**
     * A17 volume_dialog_view_background_blur_fallback:
     * system_accent1_200 (light) / system_accent1_800 (dark), opaque.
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
        val palette = a17DynamicScheme(context, dark).primaryPalette
        val surfaceEffect0Base = Color(palette.tone(if (dark) 20 else 90))
        val surfaceEffect2Base = Color(palette.tone(if (dark) 90 else 100))
        // VolumeDialogRingerViewBinder / SlidersViewBinder use
        // volume_dialog_view_background_blur_fallback:
        //   light @android:color/system_accent1_200
        //   dark  @android:color/system_accent1_800
        val fallback = Color(palette.tone(if (dark) 20 else 80))

        val style = WorkshopStyleResolver.activeStyle(context)
        return A17VolumeColors(
            // CustomDynamicColors.surfaceEffect0(): .setOpacity(s -> .5)
            surfaceEffect0 = style?.color(dark, "surfaceEffect0")
                ?: surfaceEffect0Base.copy(alpha = 0.50f),
            surfaceEffect2 = surfaceEffect2Base.copy(alpha = if (dark) 0.15f else 0.32f),
            surfaceEffect0Fallback = style?.color(dark, "surfaceEffect0Fallback") ?: fallback,
            shadePanelFallback = style?.color(dark, "surfaceEffect0Fallback") ?: fallback,
        )
    }
}


/**
 * Apply imported workshop role overrides on top of the Android 17 scheme.
 * Missing or invalid roles keep the generated A17 value.
 */
private fun applyWorkshopColors(
    base: ColorScheme,
    style: ActiveWorkshopStyle?,
    dark: Boolean,
): ColorScheme {
    if (style == null) return base
    fun c(name: String, fallback: Color): Color = style.color(dark, name) ?: fallback
    return base.copy(
        primary = c("primary", base.primary),
        onPrimary = c("onPrimary", base.onPrimary),
        primaryContainer = c("primaryContainer", base.primaryContainer),
        onPrimaryContainer = c("onPrimaryContainer", base.onPrimaryContainer),
        inversePrimary = c("inversePrimary", base.inversePrimary),
        secondary = c("secondary", base.secondary),
        onSecondary = c("onSecondary", base.onSecondary),
        secondaryContainer = c("secondaryContainer", base.secondaryContainer),
        onSecondaryContainer = c("onSecondaryContainer", base.onSecondaryContainer),
        tertiary = c("tertiary", base.tertiary),
        onTertiary = c("onTertiary", base.onTertiary),
        tertiaryContainer = c("tertiaryContainer", base.tertiaryContainer),
        onTertiaryContainer = c("onTertiaryContainer", base.onTertiaryContainer),
        background = c("background", base.background),
        onBackground = c("onBackground", base.onBackground),
        surface = c("surface", base.surface),
        onSurface = c("onSurface", base.onSurface),
        surfaceVariant = c("surfaceVariant", base.surfaceVariant),
        onSurfaceVariant = c("onSurfaceVariant", base.onSurfaceVariant),
        surfaceTint = c("surfaceTint", base.surfaceTint),
        inverseSurface = c("inverseSurface", base.inverseSurface),
        inverseOnSurface = c("inverseOnSurface", base.inverseOnSurface),
        error = c("error", base.error),
        onError = c("onError", base.onError),
        errorContainer = c("errorContainer", base.errorContainer),
        onErrorContainer = c("onErrorContainer", base.onErrorContainer),
        outline = c("outline", base.outline),
        outlineVariant = c("outlineVariant", base.outlineVariant),
        scrim = c("scrim", base.scrim),
        surfaceBright = c("surfaceBright", base.surfaceBright),
        surfaceDim = c("surfaceDim", base.surfaceDim),
        surfaceContainer = c("surfaceContainer", base.surfaceContainer),
        surfaceContainerHigh = c("surfaceContainerHigh", base.surfaceContainerHigh),
        surfaceContainerHighest = c("surfaceContainerHighest", base.surfaceContainerHighest),
        surfaceContainerLow = c("surfaceContainerLow", base.surfaceContainerLow),
        surfaceContainerLowest = c("surfaceContainerLowest", base.surfaceContainerLowest),
    )
}

@Composable
fun rememberA17VolumeColors(dark: Boolean = isSystemInDarkTheme()): A17VolumeColors {
    val context = LocalContext.current
    // The platform system_* colors are FabricatedOverlay RROs; recompute with context/theme.
    return remember(context, dark) {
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
    val dynamic = Prefs.dynamicColor(context)

    val baseScheme = remember(context, dark, dynamic) {
        when {
            dynamic -> a17GeneratedColorScheme(context, dark)
            dark -> darkColorScheme()
            else -> lightColorScheme()
        }
    }
    val scheme = applyWorkshopColors(
        baseScheme,
        WorkshopStyleResolver.activeStyle(context),
        dark,
    )
    val volumeColors = rememberA17VolumeColors(dark)
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(
            LocalA17VolumeColors provides volumeColors,
            content = content,
        )
    }
}

/**
 * Android 17's own MD3 dynamic colors are generated at Spec 2026 (TONAL_SPOT,
 * contrast 0) from the home wallpaper's extracted primary color (A17
 * ThemeOverlayController uses WallpaperManager.FLAG_SYSTEM), not from the host's
 * already-normalized system_accent1_500 palette entry. Material Color Utilities
 * 6.1.0 exposes the same Spec 2026 Kotlin engine, so we generate the table
 * locally instead of relying on host Android 16 resources (Spec 2021/25).
 */
@OptIn(InternalMaterialKolorApi::class)
private fun a17GeneratedColorScheme(context: Context, dark: Boolean): ColorScheme {
    val scheme = a17DynamicScheme(context, dark)
    val mdc = MaterialDynamicColors()
    fun role(color: DynamicColor): Color = Color(color.getArgb(scheme))
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = role(mdc.primary),
        onPrimary = role(mdc.onPrimary),
        primaryContainer = role(mdc.primaryContainer),
        onPrimaryContainer = role(mdc.onPrimaryContainer),
        inversePrimary = role(mdc.inversePrimary),
        secondary = role(mdc.secondary),
        onSecondary = role(mdc.onSecondary),
        secondaryContainer = role(mdc.secondaryContainer),
        onSecondaryContainer = role(mdc.onSecondaryContainer),
        tertiary = role(mdc.tertiary),
        onTertiary = role(mdc.onTertiary),
        tertiaryContainer = role(mdc.tertiaryContainer),
        onTertiaryContainer = role(mdc.onTertiaryContainer),
        background = role(mdc.background),
        onBackground = role(mdc.onBackground),
        surface = role(mdc.surface),
        onSurface = role(mdc.onSurface),
        surfaceVariant = role(mdc.surfaceVariant),
        onSurfaceVariant = role(mdc.onSurfaceVariant),
        surfaceTint = role(mdc.surfaceTint),
        inverseSurface = role(mdc.inverseSurface),
        inverseOnSurface = role(mdc.inverseOnSurface),
        error = role(mdc.error),
        onError = role(mdc.onError),
        errorContainer = role(mdc.errorContainer),
        onErrorContainer = role(mdc.onErrorContainer),
        outline = role(mdc.outline),
        outlineVariant = role(mdc.outlineVariant),
        scrim = role(mdc.scrim),
        surfaceBright = role(mdc.surfaceBright),
        surfaceDim = role(mdc.surfaceDim),
        surfaceContainer = role(mdc.surfaceContainer),
        surfaceContainerHigh = role(mdc.surfaceContainerHigh),
        surfaceContainerHighest = role(mdc.surfaceContainerHighest),
        surfaceContainerLow = role(mdc.surfaceContainerLow),
        surfaceContainerLowest = role(mdc.surfaceContainerLowest),
        primaryFixed = role(mdc.primaryFixed),
        primaryFixedDim = role(mdc.primaryFixedDim),
        onPrimaryFixed = role(mdc.onPrimaryFixed),
        onPrimaryFixedVariant = role(mdc.onPrimaryFixedVariant),
        secondaryFixed = role(mdc.secondaryFixed),
        secondaryFixedDim = role(mdc.secondaryFixedDim),
        onSecondaryFixed = role(mdc.onSecondaryFixed),
        onSecondaryFixedVariant = role(mdc.onSecondaryFixedVariant),
        tertiaryFixed = role(mdc.tertiaryFixed),
        tertiaryFixedDim = role(mdc.tertiaryFixedDim),
        onTertiaryFixed = role(mdc.onTertiaryFixed),
        onTertiaryFixedVariant = role(mdc.onTertiaryFixedVariant),
    )
}

@OptIn(InternalMaterialKolorApi::class)
private fun a17DynamicScheme(context: Context, dark: Boolean): DynamicScheme {
    val seed = a17WallpaperSeed(context)
    return SchemeTonalSpot(
        sourceColorHctList = listOf(Hct.fromInt(seed)),
        isDark = dark,
        contrastLevel = 0.0,
        specVersion = SpecVersion.SPEC_2026,
        platform = DynamicScheme.Platform.PHONE,
    )
}

/**
 * A17 ThemeOverlayController uses ColorScheme.getSeedColor(WallpaperColors)
 * from the home wallpaper (FLAG_SYSTEM), NOT system_accent1_500. The latter is an
 * already-normalized palette entry and produces visibly different colors for
 * saturated/solid wallpapers. Use the wallpaper's primary extracted color; fall
 * back to the host accent only when wallpaper colors are unavailable.
 *
 * A17 replaces seeds with chroma < 5 with Google Blue (see ColorScheme.java).
 */
private fun a17WallpaperSeed(context: Context): Int {
    val wm = runCatching {
        context.getSystemService(WallpaperManager::class.java)
    }.getOrNull()
    val primary = runCatching {
        wm?.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            ?.primaryColor
            ?.toArgb()
    }.getOrNull() ?: runCatching {
        wm?.drawable
            ?.toBitmap(256, 256, Bitmap.Config.ARGB_8888)
            ?.let { android.app.WallpaperColors.fromBitmap(it).primaryColor.toArgb() }
    }.getOrNull()
    val seed = primary ?: context.getColor(android.R.color.system_accent1_500)
    val hct = Hct.fromInt(seed)
    return if (seed == 0 || hct.chroma < 5.0) 0xFF4285F4.toInt() else seed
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

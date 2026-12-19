/*
 * Optional A17-equivalent color generation using public Material Color Utilities
 * (MaterialKolor 6.1.0). Use this only when you need A17 colors from a seed on a device whose
 * platform resources do not already contain A17's palette (for example Android 16 or a preview),
 * or when you want a deterministic color pipeline independent of the device theme.
 *
 * Add to app/build.gradle.kts:
 *   implementation("com.materialkolor:material-kolor-material3:6.1.0")
 *   implementation("com.materialkolor:material-color-utilities:6.1.0") // optional explicit engine
 *
 * MaterialKolor 6.1.0:
 *  - MIT licensed; generated material-color-utilities engine is Apache-2.0.
 *  - Default spec is SPEC_2025, default style is TonalSpot, default platform is Phone.
 *  - Supports SPEC_2021 / SPEC_2025 / SPEC_2026 and PaletteStyle.Cmf.
 *
 * Android 17 reference (frameworks/libs/systemui/monet + external/libmonet @ android-17.0.0_r1):
 *   - SystemUI requests SpecVersion.SPEC_2026, but DynamicScheme.maybeFallbackSpecVersion() maps
 *     TONAL_SPOT / VIBRANT / EXPRESSIVE / NEUTRAL to SPEC_2025 and other non-CMF variants to
 *     SPEC_2021. CMF keeps SPEC_2026. System-wide theme styles accepted by
 *     ThemeOverlayController.fetchThemeStyleFromSetting() are EXPRESSIVE, SPRITZ, TONAL_SPOT,
 *     FRUIT_SALAD, RAINBOW, VIBRANT, MONOCHROMATIC; default is TONAL_SPOT. Therefore the normal
 *     A17 SystemUI palette is TonalSpot + SPEC_2025.
 *   - ThemeOverlayController also passes UiModeManager.getContrast() as contrastLevel.
 *   - A17 CustomDynamicColors defines extra roles that Material3/Compose MaterialKolor do not
 *     expose; this file rebuilds the volume-panel ones from the generated tonal palettes.
 *
 * Caveat: SystemUI's seed selection uses WallpaperColors.getAllColors()/getMainColors(), which
 * are @hide. A third-party app can read only primary/secondary/tertiary via the public
 * WallpaperManager.getWallpaperColors(FLAG_SYSTEM) API. Passing primaryColor is therefore an
 * approximation of SystemUI's ColorScheme.getSeedColors() result, and a user-selected preset
 * (android.theme.customization.system_palette) or theme style is not exposed through public API.
 * When exactness on Android 17 matters, read the platform resources as in A17DynamicColors.kt.
 */

package io.github.vol17a17.ui

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.dynamiccolor.DynamicScheme
import com.materialkolor.ktx.rememberDynamicScheme
import com.materialkolor.ktx.toneColor
import com.materialkolor.material3.rememberDynamicColorScheme

/**
 * Complete A17 CustomDynamicColors surface-effect role set, reconstructed from the same
 * palettes and formulas as frameworks/libs/systemui/monet/.../CustomDynamicColors.java.
 *
 * Tones (light / dark) and alpha:
 *  surface_effect_0          primary   90 / 20   alpha .50
 *  surface_effect_0_fallback secondary 80 / 20   opaque
 *  surface_effect_1          neutral   98 / 6    alpha .54
 *  surface_effect_2          primary  100 / 90   alpha .32 / .15
 *  surface_effect_3          primary   40 / 90   alpha .15 / .10
 *  shade_panel_fallback      secondary 80 / 20   opaque (SystemUI color resource)
 */
@Immutable
data class A17SurfaceEffectColors(
    val surfaceEffect0: Color,
    val surfaceEffect0Fallback: Color,
    val surfaceEffect1: Color,
    val surfaceEffect2: Color,
    val surfaceEffect3: Color,
    val shadePanelFallback: Color,
)

@Immutable
data class GeneratedA17Colors(
    /** Standard Material3 roles (primary/surface/surfaceContainer...), from TonalSpot + SPEC_2025. */
    val colorScheme: ColorScheme,
    /** A17-only extended roles not present in Material3 ColorScheme. */
    val extras: A17SurfaceEffectColors,
)

@Composable
fun rememberGeneratedA17Colors(
    seedColor: Color,
    isDark: Boolean,
    style: PaletteStyle = PaletteStyle.TonalSpot,
    contrastLevel: Double = 0.0,
    // TonalSpot / Expressive / Vibrant / Neutral are 2025 spec in A17.
    // Use SPEC_2021 for Spritz(Neutral)/Rainbow/FruitSalad/Monochrome in A17.
    // CMF requires SPEC_2026 (MaterialKolor pins it automatically for PaletteStyle.Cmf).
    specVersion: ColorSpec.SpecVersion = ColorSpec.SpecVersion.SPEC_2025,
): GeneratedA17Colors {
    val scheme = rememberDynamicScheme(
        seedColor = seedColor,
        isDark = isDark,
        style = style,
        contrastLevel = contrastLevel,
        specVersion = specVersion,
    )
    val colorScheme = rememberDynamicColorScheme(
        seedColor = seedColor,
        isDark = isDark,
        style = style,
        contrastLevel = contrastLevel,
        specVersion = specVersion,
    )

    val extras = remember(scheme, isDark) {
        val primary = scheme.primaryPalette
        val secondary = scheme.secondaryPalette
        val neutral = scheme.neutralPalette

        A17SurfaceEffectColors(
            surfaceEffect0 =
                primary.toneColor(if (isDark) 20 else 90).copy(alpha = 0.50f),
            surfaceEffect0Fallback = secondary.toneColor(if (isDark) 20 else 80),
            surfaceEffect1 =
                neutral.toneColor(if (isDark) 6 else 98).copy(alpha = 0.54f),
            surfaceEffect2 =
                primary.toneColor(if (isDark) 90 else 100)
                    .copy(alpha = if (isDark) 0.15f else 0.32f),
            surfaceEffect3 =
                primary.toneColor(if (isDark) 90 else 40)
                    .copy(alpha = if (isDark) 0.10f else 0.15f),
            shadePanelFallback = secondary.toneColor(if (isDark) 20 else 80),
        )
    }

    return GeneratedA17Colors(colorScheme = colorScheme, extras = extras)
}

/**
 * Standalone A17-style theme from a known seed. For exact A17 rendering on an actual Android 17
 * device, prefer A17AppTheme in A17DynamicColors.kt: it reads the device's preset/style/contrast
 * that a third-party app cannot read through public API.
 */
@Composable
fun A17LibraryTheme(
    seedColor: Color,
    isDark: Boolean = isSystemInDarkTheme(),
    style: PaletteStyle = PaletteStyle.TonalSpot,
    content: @Composable () -> Unit,
) {
    val generated = rememberGeneratedA17Colors(seedColor = seedColor, isDark = isDark, style = style)
    MaterialTheme(colorScheme = generated.colorScheme, content = content)
}

/*
 * Example seed source (public API, approximate):
 *
 * suspend fun readWallpaperPrimarySeed(context: Context): Color = withContext(Dispatchers.IO) {
 *     val colors = WallpaperManager.getInstance(context)
 *         .getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
 *     colors?.primaryColor?.let { Color(it.toArgb()) } ?: Color(0xFF1B6EF3)
 * }
 *
 * SystemUI's real seed selection is:
 *   ColorScheme.getSeedColors(wallpaperColors, filter = true)
 *   - hue-population weighting, chroma score, JSON/preset override, and minimum chroma 5;
 *   - fallback Google Blue 0xFF1B6EF3 if no candidate is valid.
 * Its getAllColors()/getMainColors() inputs are @hide, so that exact scoring cannot be reproduced
 * with public APIs. On A17 just read the resolved platform colors instead.
 *
 * Mapping to the app:
 *   val generated = rememberGeneratedA17Colors(seed, isDark)
 *   // Use generated.colorScheme with MaterialTheme.
 *   // Use generated.extras.surfaceEffect0 / surfaceEffect0Fallback for the compact volume panel
 *   // (surfaceEffect1 for expanded audio tile details, surfaceEffect2/3 elsewhere in SystemUI).
 *   // shadePanelFallback == surfaceEffect0Fallback == system_accent2_200 (light) / _800 (dark).
 */

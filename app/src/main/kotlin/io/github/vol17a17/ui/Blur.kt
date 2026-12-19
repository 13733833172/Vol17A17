package io.github.vol17a17.ui

import android.content.Context
import android.os.Build
import io.github.vol17a17.Prefs
import io.github.vol17a17.WorkshopStyleResolver

/**
 * Panel-local backdrop blur uses an accessibility screen snapshot plus Compose
 * RenderEffect. Android 12 (API 31) and 12L (API 32) intentionally fall back to
 * pure opaque Material surfaces; the user requested disabling blur there.
 */
internal fun panelBlurEnabled(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        Prefs.devBlur(context) &&
        WorkshopStyleResolver.activeStyle(context)?.blurEnabled != false

/** Active workshop blur radius override, or the given Android 17 default. */
internal fun panelBlurRadiusDp(context: Context, defaultDp: Float): Float =
    WorkshopStyleResolver.activeStyle(context)?.blurRadiusDp ?: defaultDp

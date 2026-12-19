package io.github.vol17a17.ui

import android.graphics.drawable.Drawable
import android.util.Log
import android.view.View
import org.lsposed.hiddenapibypass.HiddenApiBypass

/**
 * A17's compact capsule uses ViewRootImpl.createBackgroundBlurDrawable()
 * (BackgroundBlurDrawable) with a 23dp blur radius and rounded corners. It is
 * a hidden platform API, but it gives the same live SurfaceFlinger blur and
 * shape masking as SystemUI without screenshot capture or MediaProjection.
 */
internal object SystemBackdropBlur {
    private const val TAG = "Vol17Blur"

    fun attach(
        view: View,
        blurRadiusPx: Int,
        topRadiusPx: Float,
        bottomRadiusPx: Float,
        onResult: (Boolean) -> Unit = {},
    ): Boolean {
        return try {
            HiddenApiBypass.addHiddenApiExemptions("L")
            // AndroidView may call update before it is attached to a window.
            if (view.windowToken == null) {
                view.post {
                    attach(view, blurRadiusPx, topRadiusPx, bottomRadiusPx, onResult)
                }
                return false
            }
            val existing = view.background
            val blur: Drawable? = if (
                existing != null &&
                existing.javaClass.name ==
                "com.android.internal.graphics.drawable.BackgroundBlurDrawable"
            ) {
                existing
            } else {
                val getViewRootImpl = View::class.java.getDeclaredMethod("getViewRootImpl")
                getViewRootImpl.isAccessible = true
                val viewRootImpl = getViewRootImpl.invoke(view)
                if (viewRootImpl == null) {
                    view.post {
                        attach(view, blurRadiusPx, topRadiusPx, bottomRadiusPx, onResult)
                    }
                    return false
                }
                val create = viewRootImpl.javaClass.getMethod("createBackgroundBlurDrawable")
                (create.invoke(viewRootImpl) as? Drawable)?.also {
                    view.background = it
                }
            }
            if (blur == null) {
                Log.w(TAG, "system blur: createBackgroundBlurDrawable returned null")
                onResult(false)
                return false
            }
            val blurClass = blur.javaClass
            blurClass
                .getMethod("setBlurRadius", Int::class.javaPrimitiveType)
                .invoke(blur, blurRadiusPx)
            blurClass
                .getMethod(
                    "setCornerRadius",
                    Float::class.javaPrimitiveType,
                    Float::class.javaPrimitiveType,
                    Float::class.javaPrimitiveType,
                    Float::class.javaPrimitiveType,
                )
                .invoke(blur, topRadiusPx, topRadiusPx, bottomRadiusPx, bottomRadiusPx)
            blur.setVisible(true, false)
            Log.d(
                TAG,
                "system blur attached radius=$blurRadiusPx top=$topRadiusPx bottom=$bottomRadiusPx",
            )
            onResult(true)
            true
        } catch (t: Throwable) {
            Log.w(TAG, "system blur unavailable", t)
            onResult(false)
            false
        }
    }
}

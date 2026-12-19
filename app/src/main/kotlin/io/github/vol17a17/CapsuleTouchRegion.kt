package io.github.vol17a17

import android.graphics.Region
import android.util.Log
import android.view.View
import android.view.ViewTreeObserver
import org.lsposed.hiddenapibypass.HiddenApiBypass
import java.lang.reflect.Proxy

/**
 * Mirrors AOSP VolumeDialogImpl.onComputeInternalInsets(): the compact window
 * is full-height, but only the capsule's visible area (plus its ringer drawer)
 * is touchable. Touches in the rest of the window fall through to the app and
 * to SystemUI's gesture navigation.
 */
internal object CapsuleTouchRegion {
    private const val TAG = "Vol17Touch"
    private const val TOUCHABLE_INSETS_REGION = 3

    fun install(root: View) {
        try {
            HiddenApiBypass.addHiddenApiExemptions("L")
            val listenerClass = Class.forName(
                "android.view.ViewTreeObserver\$OnComputeInternalInsetsListener"
            )
            val infoClass = Class.forName(
                "android.view.ViewTreeObserver\$InternalInsetsInfo"
            )
            val setTouchableInsets = infoClass.getMethod(
                "setTouchableInsets",
                Int::class.javaPrimitiveType,
            )
            val regionField = infoClass.getField("touchableRegion")
            val listener = Proxy.newProxyInstance(
                listenerClass.classLoader,
                arrayOf(listenerClass),
            ) { _, method, args ->
                if (method.name == "onComputeInternalInsets" && !args.isNullOrEmpty()) {
                    val info = args[0]
                    try {
                        val region = regionFor(root)
                        if (region != null) {
                            setTouchableInsets.invoke(info, TOUCHABLE_INSETS_REGION)
                            (regionField.get(info) as Region).set(region)
                        }
                    } catch (_: Throwable) {
                    }
                }
                null
            }
            val add = ViewTreeObserver::class.java.getMethod(
                "addOnComputeInternalInsetsListener",
                listenerClass,
            )
            add.invoke(root.viewTreeObserver, listener)
            Log.d(TAG, "touchable region listener installed")
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to install touchable region listener", t)
        }
    }

    private fun regionFor(root: View): Region? {
        val height = root.height
        val width = root.width
        if (height <= 0 || width <= 0) return null
        val density = root.resources.displayMetrics.density
        if (density <= 0f) return null
        val heightDp = height / density
        val widthDp = width / density
        if (heightDp <= 0f) return null

        // Must match VolumeCapsule's adaptive geometry.
        val minSlider = 72f
        val margin = ((heightDp - minSlider) / 2f).coerceIn(0f, 124f)
        val sliderHeight = (heightDp - margin * 2f).coerceIn(minSlider, 254f)
        val sliderTop = (heightDp - sliderHeight) / 2f
        val horizontalDrawer = sliderTop < 154f
        val panelWidthDp = if (horizontalDrawer) 156f else 60f
        val topDp = if (horizontalDrawer) sliderTop - 58f else sliderTop - 154f
        val rightDp = widthDp - 8f
        val leftDp = rightDp - panelWidthDp
        val bottomDp = sliderTop + sliderHeight + 58f

        // Overscroll can move the capsule by up to 56dp; pad the touchable band.
        val marginDp = 56f
        val l = (leftDp * density).toInt().coerceAtLeast(0)
        val t = ((topDp - marginDp) * density).toInt().coerceAtLeast(0)
        val r = (rightDp * density).toInt().coerceAtMost(width)
        val b = ((bottomDp + marginDp) * density).toInt().coerceAtMost(height)
        return Region(l, t, r, b)
    }
}

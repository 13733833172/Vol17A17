package io.github.vol17a17.ui

import android.graphics.Bitmap
import kotlin.math.max

/**
 * Fast panel backdrop blur:
 *  1. downscale the screen snapshot,
 *  2. run a separable box blur twice (cheap Gaussian approximation),
 *  3. scale the blurred image back to full screen size.
 *
 * This avoids relying on a cross-window blur API and works with the same
 * 34dp AOSP radius on Android 13+. Android 12/12L disable blur entirely per
 * the user's Material-only preference.
 */
internal fun blurPanelBitmap(source: Bitmap, radiusPx: Int): Bitmap {
    val scale = 6
    val smallWidth = max(1, source.width / scale)
    val smallHeight = max(1, source.height / scale)
    val small = Bitmap.createScaledBitmap(source, smallWidth, smallHeight, true)

    val pixels = IntArray(smallWidth * smallHeight)
    small.getPixels(pixels, 0, smallWidth, 0, 0, smallWidth, smallHeight)
    val radius = max(1, radiusPx / scale)
    repeat(2) { boxBlur(pixels, smallWidth, smallHeight, radius) }

    val blurredSmall = Bitmap.createBitmap(
        smallWidth,
        smallHeight,
        Bitmap.Config.ARGB_8888,
    )
    blurredSmall.setPixels(pixels, 0, smallWidth, 0, 0, smallWidth, smallHeight)
    val result = Bitmap.createScaledBitmap(blurredSmall, source.width, source.height, true)

    small.recycle()
    blurredSmall.recycle()
    return result
}

/** Coarse average luminance (0..1) used to tune the compact capsule's mask. */
internal fun averageLuminance(bitmap: Bitmap): Float {
    val stepX = max(1, bitmap.width / 64)
    val stepY = max(1, bitmap.height / 64)
    var sum = 0.0
    var count = 0
    var y = stepY / 2
    while (y < bitmap.height) {
        var x = stepX / 2
        while (x < bitmap.width) {
            val color = bitmap.getPixel(x, y)
            val r = (color ushr 16) and 0xff
            val g = (color ushr 8) and 0xff
            val b = color and 0xff
            sum += 0.2126 * r + 0.7152 * g + 0.0722 * b
            count++
            x += stepX
        }
        y += stepY
    }
    return if (count == 0) 0f else (sum / count / 255.0).toFloat()
}

private fun boxBlur(pixels: IntArray, width: Int, height: Int, radius: Int) {
    if (radius <= 0) return
    val temp = IntArray(pixels.size)
    val diameter = radius * 2 + 1

    // Horizontal pass.
    for (y in 0 until height) {
        var a = 0
        var r = 0
        var g = 0
        var b = 0
        for (i in -radius..radius) {
            val x = i.coerceIn(0, width - 1)
            val color = pixels[y * width + x]
            a += color ushr 24 and 0xff
            r += color ushr 16 and 0xff
            g += color ushr 8 and 0xff
            b += color and 0xff
        }
        for (x in 0 until width) {
            temp[y * width + x] =
                ((a / diameter) shl 24) or
                    ((r / diameter) shl 16) or
                    ((g / diameter) shl 8) or
                    (b / diameter)
            val add = pixels[y * width + (x + radius + 1).coerceAtMost(width - 1)]
            val remove = pixels[y * width + (x - radius).coerceAtLeast(0)]
            a += (add ushr 24 and 0xff) - (remove ushr 24 and 0xff)
            r += (add ushr 16 and 0xff) - (remove ushr 16 and 0xff)
            g += (add ushr 8 and 0xff) - (remove ushr 8 and 0xff)
            b += (add and 0xff) - (remove and 0xff)
        }
    }

    // Vertical pass.
    for (x in 0 until width) {
        var a = 0
        var r = 0
        var g = 0
        var b = 0
        for (i in -radius..radius) {
            val y = i.coerceIn(0, height - 1)
            val color = temp[y * width + x]
            a += color ushr 24 and 0xff
            r += color ushr 16 and 0xff
            g += color ushr 8 and 0xff
            b += color and 0xff
        }
        for (y in 0 until height) {
            pixels[y * width + x] =
                ((a / diameter) shl 24) or
                    ((r / diameter) shl 16) or
                    ((g / diameter) shl 8) or
                    (b / diameter)
            val add = temp[(y + radius + 1).coerceAtMost(height - 1) * width + x]
            val remove = temp[(y - radius).coerceAtLeast(0) * width + x]
            a += (add ushr 24 and 0xff) - (remove ushr 24 and 0xff)
            r += (add ushr 16 and 0xff) - (remove ushr 16 and 0xff)
            g += (add ushr 8 and 0xff) - (remove ushr 8 and 0xff)
            b += (add and 0xff) - (remove and 0xff)
        }
    }
}

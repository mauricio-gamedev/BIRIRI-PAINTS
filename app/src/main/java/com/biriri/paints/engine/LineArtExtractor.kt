package com.biriri.paints.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.RectF
import kotlin.math.min

/**
 * Converts a photographed sketch into a transparent ink layer.
 * The implementation uses original BIRIRI-generated pixels and no external brush assets.
 */
object LineArtExtractor {
    fun create(
        source: Bitmap,
        targetWidth: Int,
        targetHeight: Int,
        levels: LineArtLevels
    ): Bitmap {
        require(targetWidth > 0 && targetHeight > 0)
        val output = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(android.graphics.Color.TRANSPARENT, PorterDuff.Mode.CLEAR)

        val scale = min(
            targetWidth.toFloat() / source.width,
            targetHeight.toFloat() / source.height
        )
        val fittedWidth = source.width * scale
        val fittedHeight = source.height * scale
        val left = (targetWidth - fittedWidth) / 2f
        val top = (targetHeight - fittedHeight) / 2f
        canvas.drawBitmap(
            source,
            null,
            RectF(left, top, left + fittedWidth, top + fittedHeight),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        )

        val pixels = IntArray(targetWidth * targetHeight)
        output.getPixels(pixels, 0, targetWidth, 0, 0, targetWidth, targetHeight)
        for (index in pixels.indices) {
            val color = pixels[index]
            val alpha = if (android.graphics.Color.alpha(color) == 0) {
                0
            } else {
                val luminance = (
                    android.graphics.Color.red(color) * 299 +
                        android.graphics.Color.green(color) * 587 +
                        android.graphics.Color.blue(color) * 114
                    ) / 1000
                levels.alphaForLuminance(luminance)
            }
            pixels[index] = if (alpha <= 1) {
                android.graphics.Color.TRANSPARENT
            } else {
                android.graphics.Color.argb(alpha, 22, 17, 31)
            }
        }
        output.setPixels(pixels, 0, targetWidth, 0, 0, targetWidth, targetHeight)
        return output
    }
}

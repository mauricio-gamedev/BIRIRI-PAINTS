package com.biriri.paints

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.View
import kotlin.math.max

/**
 * Displays the supplied sakura wallpaper as a subtle full-screen, looping
 * backdrop. Animated WebP keeps the original 10 fps motion at a fraction of
 * the source GIF's size. Older Android versions gracefully show frame one.
 */
class AnimatedWallpaperView(
    context: Context,
    resourceId: Int
) : View(context) {
    private val wallpaper: Drawable

    init {
        val bytes = resources.openRawResource(resourceId).use { it.readBytes() }
        wallpaper = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ImageDecoder.decodeDrawable(ImageDecoder.createSource(java.nio.ByteBuffer.wrap(bytes)))
        } else {
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: throw IllegalStateException("Não foi possível carregar o papel de parede.")
            BitmapDrawable(resources, bitmap)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            (wallpaper as? AnimatedImageDrawable)?.let {
                it.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
            }
        }
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        isClickable = false
        isFocusable = false
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            (wallpaper as? AnimatedImageDrawable)?.start()
        }
    }

    override fun onDetachedFromWindow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            (wallpaper as? AnimatedImageDrawable)?.stop()
        }
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val imageWidth = wallpaper.intrinsicWidth.coerceAtLeast(1)
        val imageHeight = wallpaper.intrinsicHeight.coerceAtLeast(1)
        val scale = max(width.toFloat() / imageWidth, height.toFloat() / imageHeight)
        val drawnWidth = imageWidth * scale
        val drawnHeight = imageHeight * scale
        val left = (width - drawnWidth) / 2f
        val top = (height - drawnHeight) / 2f
        wallpaper.setBounds(
            left.toInt(),
            top.toInt(),
            (left + drawnWidth).toInt(),
            (top + drawnHeight).toInt()
        )
        wallpaper.draw(canvas)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            (wallpaper as? AnimatedImageDrawable)?.isRunning == true
        ) {
            postInvalidateDelayed(80L)
        }
    }
}

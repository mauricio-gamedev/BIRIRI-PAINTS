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
 * backdrop. The original GIF is stored as small text parts to keep the
 * repository's file API UTF-8-only; the parts are joined and decoded at runtime.
 * Android 9+ animates the WebP; older versions show the first decoded frame.
 */
class AnimatedWallpaperView(
    context: Context
) : View(context) {
    private val wallpaper: Drawable

    init {
        val encoded = assets.list("wallpaper_parts")
            ?.filter { it.endsWith(".b64", ignoreCase = true) }
            ?.sorted()
            ?.joinToString(separator = "") { name ->
                assets.open("wallpaper_parts/$name").bufferedReader(Charsets.US_ASCII).use { it.readText().trim() }
            }
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("O papel de parede animado não foi encontrado.")
        val bytes = try {
            android.util.Base64.decode(encoded, android.util.Base64.NO_WRAP)
        } catch (error: IllegalArgumentException) {
            throw IllegalStateException("O arquivo do papel de parede está inválido.", error)
        }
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

package com.biriri.paints

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.SystemClock
import android.view.View
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Full-bleed sakura backdrop for the project gallery.
 *
 * Loads the supplied optimized animated WebP when the complete resource is
 * present. The hand-drawn fallback keeps the gallery safe if an asset is
 * missing or a decoder rejects it; the screen must never crash because of
 * optional decorative media.
 */
class AnimatedWallpaperView(context: Context) : View(context) {
    private val wallpaper: Drawable? = loadWallpaper(context)
    private val density = resources.displayMetrics.density
    private val petalPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val branchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF70546F.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 2.2f * density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val branchPath = Path()

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        isClickable = false
        isFocusable = false
    }

    private fun loadWallpaper(context: Context): Drawable? {
        return try {
            val encoded = context.assets.list("wallpaper_parts")
                ?.filter { it.endsWith(".b64", ignoreCase = true) }
                ?.sorted()
                ?.joinToString(separator = "") { name ->
                    context.assets.open("wallpaper_parts/$name")
                        .bufferedReader(Charsets.US_ASCII)
                        .use { it.readText().trim() }
                }
                ?.takeIf { it.isNotBlank() }
                ?: return null
            val bytes = android.util.Base64.decode(encoded, android.util.Base64.NO_WRAP)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ImageDecoder.decodeDrawable(ImageDecoder.createSource(java.nio.ByteBuffer.wrap(bytes))).also {
                    (it as? AnimatedImageDrawable)?.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                }
            } else {
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let {
                    BitmapDrawable(resources, it)
                }
            }
        } catch (_: Exception) {
            null
        } catch (_: OutOfMemoryError) {
            null
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        (wallpaper as? AnimatedImageDrawable)?.start()
        postInvalidateOnAnimation()
    }

    override fun onDetachedFromWindow() {
        (wallpaper as? AnimatedImageDrawable)?.stop()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val image = wallpaper
        if (image != null) {
            val imageWidth = image.intrinsicWidth.coerceAtLeast(1)
            val imageHeight = image.intrinsicHeight.coerceAtLeast(1)
            val scale = max(width.toFloat() / imageWidth, height.toFloat() / imageHeight)
            val drawnWidth = imageWidth * scale
            val drawnHeight = imageHeight * scale
            val left = (width - drawnWidth) / 2f
            val top = (height - drawnHeight) / 2f
            image.setBounds(
                left.toInt(),
                top.toInt(),
                (left + drawnWidth).toInt(),
                (top + drawnHeight).toInt()
            )
            image.draw(canvas)
            if (image is AnimatedImageDrawable && image.isRunning) postInvalidateDelayed(80L)
            return
        }
        drawSakuraFallback(canvas)
        postInvalidateDelayed(90L)
    }

    private fun drawSakuraFallback(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val now = SystemClock.uptimeMillis() / 1000f
        canvas.drawColor(0xFF130D1A.toInt())

        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.72f, h * 0.20f, max(w, h) * 0.72f,
                intArrayOf(0x66583B71, 0x332B173A, 0x00130D1A),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, glow)
        glow.shader = null

        branchPath.reset()
        branchPath.moveTo(w * 1.08f, h * 0.08f)
        branchPath.cubicTo(w * 0.83f, h * 0.22f, w * 0.77f, h * 0.37f, w * 0.55f, h * 0.48f)
        branchPath.cubicTo(w * 0.36f, h * 0.57f, w * 0.19f, h * 0.66f, -w * 0.08f, h * 0.76f)
        canvas.drawPath(branchPath, branchPaint)
        branchPath.reset()
        branchPath.moveTo(w * 0.79f, h * 0.31f)
        branchPath.cubicTo(w * 0.59f, h * 0.26f, w * 0.47f, h * 0.19f, w * 0.34f, h * 0.08f)
        canvas.drawPath(branchPath, branchPaint)
        branchPath.reset()
        branchPath.moveTo(w * 0.57f, h * 0.47f)
        branchPath.cubicTo(w * 0.59f, h * 0.60f, w * 0.73f, h * 0.69f, w * 0.91f, h * 0.79f)
        canvas.drawPath(branchPath, branchPaint)

        val clusters = arrayOf(
            0.30f to 0.10f, 0.42f to 0.18f, 0.68f to 0.22f, 0.79f to 0.31f,
            0.56f to 0.46f, 0.39f to 0.59f, 0.20f to 0.68f, 0.88f to 0.76f,
            0.62f to 0.63f, 0.94f to 0.16f, 0.13f to 0.37f, 0.75f to 0.88f
        )
        clusters.forEachIndexed { index, point ->
            val cx = w * point.first + sin(now * 0.26f + index) * w * 0.012f
            val cy = h * point.second + cos(now * 0.23f + index * 0.7f) * h * 0.012f
            drawFlower(canvas, cx, cy, max(7f, w * (0.018f + (index % 3) * 0.004f)), now + index)
        }

        for (index in 0 until 18) {
            val speed = 0.018f + (index % 4) * 0.006f
            val x = ((index * 0.173f + now * speed) % 1.18f) * w - w * 0.08f
            val y = ((index * 0.271f + now * (speed * 0.7f)) % 1.12f) * h - h * 0.06f
            val radius = (2.2f + (index % 3)) * density
            petalPaint.color = if (index % 2 == 0) 0x88F0BCD7.toInt() else 0x77DDAED5
            canvas.save()
            canvas.rotate((now * 22f + index * 37f) % 360f, x, y)
            canvas.drawOval(x - radius * 0.55f, y - radius, x + radius * 0.55f, y + radius, petalPaint)
            canvas.restore()
        }
    }

    private fun drawFlower(canvas: Canvas, cx: Float, cy: Float, radius: Float, phase: Float) {
        val petal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xBCECC6DC.toInt()
            style = Paint.Style.FILL
        }
        val center = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xDDD4A9CA.toInt()
            style = Paint.Style.FILL
        }
        for (index in 0 until 5) {
            val angle = (Math.PI * 2.0 * index / 5.0 + phase * 0.04f).toFloat()
            val x = cx + cos(angle) * radius * 0.63f
            val y = cy + sin(angle) * radius * 0.63f
            canvas.drawOval(
                x - radius * 0.36f, y - radius * 0.52f,
                x + radius * 0.36f, y + radius * 0.52f,
                petal
            )
        }
        canvas.drawCircle(cx, cy, radius * 0.20f, center)
    }
}

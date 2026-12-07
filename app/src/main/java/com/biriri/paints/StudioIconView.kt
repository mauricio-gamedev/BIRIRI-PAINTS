package com.biriri.paints

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import kotlin.math.min

enum class StudioIcon {
    BACK, UNDO, REDO, MORE, TOOLS, CLOSE, ADD,
    BRUSH, ERASER, LINE, RECTANGLE, ELLIPSE, EYEDROPPER, BUCKET,
    PALETTE, LAYERS, IMPORT, SAVE, REFERENCE, EXPORT
}

/** Purpose-drawn, scalable line icons for the BIRIRI PAINTS studio. */
class StudioIconView(
    context: Context,
    var icon: StudioIcon,
    tint: Int
) : View(context) {
    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.0f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = tint
    }
    private val path = Path()

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun setTintColor(color: Int) {
        if (paint.color != color) {
            paint.color = color
            invalidate()
        }
    }

    fun setIcon(value: StudioIcon) {
        if (icon != value) {
            icon = value
            invalidate()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val side = min(width, height).toFloat().coerceAtLeast(1f)
        val scale = side / 24f
        canvas.save()
        canvas.translate((width - side) / 2f, (height - side) / 2f)
        canvas.scale(scale, scale)
        paint.strokeWidth = 2.0f
        paint.style = Paint.Style.STROKE
        path.reset()

        when (icon) {
            StudioIcon.BRUSH -> {
                path.moveTo(4f, 20f)
                path.cubicTo(7.2f, 19.7f, 9.6f, 17.7f, 12.2f, 14.2f)
                path.lineTo(17.5f, 6.2f)
                path.quadTo(18.8f, 4.4f, 20f, 5.7f)
                path.quadTo(21.1f, 6.7f, 19.7f, 8.3f)
                path.lineTo(12.5f, 15.8f)
                canvas.drawPath(path, paint)
                path.reset()
                path.moveTo(4f, 20f)
                path.quadTo(4.2f, 16.9f, 7.4f, 16.4f)
                canvas.drawPath(path, paint)
                canvas.drawCircle(18.7f, 5.3f, 1.1f, paint)
            }
            StudioIcon.ERASER -> {
                path.moveTo(8f, 4.5f)
                path.lineTo(20f, 12.2f)
                path.lineTo(13.4f, 20f)
                path.lineTo(3.8f, 13.8f)
                path.close()
                canvas.drawPath(path, paint)
                canvas.drawLine(9.4f, 8.4f, 16.8f, 16.1f, paint)
            }
            StudioIcon.LINE -> {
                canvas.drawLine(5f, 19f, 19f, 5f, paint)
                canvas.drawCircle(5f, 19f, 1.6f, paint)
                canvas.drawCircle(19f, 5f, 1.6f, paint)
            }
            StudioIcon.RECTANGLE -> canvas.drawRoundRect(RectF(4f, 5f, 20f, 19f), 1.6f, 1.6f, paint)
            StudioIcon.ELLIPSE -> canvas.drawOval(RectF(4f, 5f, 20f, 19f), paint)
            StudioIcon.EYEDROPPER -> {
                path.moveTo(6f, 18f)
                path.lineTo(16.5f, 7.5f)
                path.cubicTo(18.1f, 5.9f, 19.6f, 5.9f, 20.5f, 7f)
                path.lineTo(17.5f, 10f)
                path.lineTo(7f, 20f)
                canvas.drawPath(path, paint)
                canvas.drawLine(5f, 18.5f, 3.5f, 20f, paint)
                canvas.drawLine(11f, 13f, 15f, 17f, paint)
            }
            StudioIcon.BUCKET -> {
                path.moveTo(4f, 10f)
                path.lineTo(17.7f, 10f)
                path.lineTo(16f, 19f)
                path.lineTo(6f, 19f)
                path.close()
                canvas.drawPath(path, paint)
                path.reset()
                path.moveTo(6f, 8f)
                path.lineTo(12f, 3.5f)
                path.lineTo(20f, 11f)
                canvas.drawPath(path, paint)
                canvas.drawCircle(18.5f, 17f, 1.2f, paint)
            }
            StudioIcon.PALETTE -> {
                path.moveTo(12f, 3.5f)
                path.cubicTo(6f, 3.5f, 3.5f, 7.7f, 3.5f, 12f)
                path.cubicTo(3.5f, 17.2f, 7.2f, 20.5f, 12f, 20.5f)
                path.cubicTo(14.2f, 20.5f, 15f, 19.2f, 14f, 17.8f)
                path.cubicTo(13.2f, 16.6f, 14.2f, 15.2f, 15.8f, 15.2f)
                path.lineTo(18f, 15.2f)
                path.cubicTo(20f, 15.2f, 20.5f, 13.5f, 20.5f, 12f)
                path.cubicTo(20.5f, 7.1f, 16.7f, 3.5f, 12f, 3.5f)
                canvas.drawPath(path, paint)
                canvas.drawCircle(8f, 9f, 1f, paint)
                canvas.drawCircle(12f, 7.3f, 1f, paint)
                canvas.drawCircle(16f, 9f, 1f, paint)
            }
            StudioIcon.LAYERS -> {
                path.moveTo(12f, 3.5f)
                path.lineTo(21f, 8.2f)
                path.lineTo(12f, 13f)
                path.lineTo(3f, 8.2f)
                path.close()
                canvas.drawPath(path, paint)
                path.reset()
                path.moveTo(3f, 12f)
                path.lineTo(12f, 16.7f)
                path.lineTo(21f, 12f)
                canvas.drawPath(path, paint)
                path.reset()
                path.moveTo(3f, 15.8f)
                path.lineTo(12f, 20.5f)
                path.lineTo(21f, 15.8f)
                canvas.drawPath(path, paint)
            }
            StudioIcon.IMPORT -> {
                canvas.drawRect(RectF(4f, 14f, 20f, 20f), paint)
                canvas.drawLine(12f, 3f, 12f, 14f, paint)
                path.moveTo(8.5f, 10.5f)
                path.lineTo(12f, 14f)
                path.lineTo(15.5f, 10.5f)
                canvas.drawPath(path, paint)
            }
            StudioIcon.SAVE -> {
                canvas.drawRect(RectF(4f, 16f, 20f, 20f), paint)
                canvas.drawLine(12f, 3f, 12f, 16f, paint)
                path.moveTo(8f, 12f)
                path.lineTo(12f, 16f)
                path.lineTo(16f, 12f)
                canvas.drawPath(path, paint)
            }
            StudioIcon.REFERENCE -> {
                canvas.drawOval(RectF(2.8f, 5.5f, 21.2f, 18.5f), paint)
                canvas.drawCircle(12f, 12f, 3.3f, paint)
                canvas.drawCircle(12f, 12f, 1f, paint)
            }
            StudioIcon.EXPORT -> {
                canvas.drawRect(RectF(4f, 16f, 20f, 20f), paint)
                canvas.drawLine(12f, 17f, 12f, 4f, paint)
                path.moveTo(8f, 8f)
                path.lineTo(12f, 4f)
                path.lineTo(16f, 8f)
                canvas.drawPath(path, paint)
            }
            StudioIcon.BACK -> {
                canvas.drawLine(19f, 12f, 5f, 12f, paint)
                path.moveTo(11f, 5f)
                path.lineTo(4f, 12f)
                path.lineTo(11f, 19f)
                canvas.drawPath(path, paint)
            }
            StudioIcon.UNDO, StudioIcon.REDO -> {
                val reverse = icon == StudioIcon.REDO
                val left = if (reverse) 19f else 5f
                val right = if (reverse) 5f else 19f
                path.moveTo(left, 8f)
                path.cubicTo(16f, 3.5f, 7f, 5f, 7f, 12f)
                path.cubicTo(7f, 17f, 11f, 19f, 16f, 18f)
                canvas.drawPath(path, paint)
                path.reset()
                path.moveTo(right - (if (reverse) 1f else -1f), 4.5f)
                path.lineTo(right, 8f)
                path.lineTo(right - if (reverse) 1f else -1f, 11.5f)
                canvas.drawPath(path, paint)
            }
            StudioIcon.MORE -> {
                canvas.drawCircle(5f, 12f, 1.1f, paint)
                canvas.drawCircle(12f, 12f, 1.1f, paint)
                canvas.drawCircle(19f, 12f, 1.1f, paint)
            }
            StudioIcon.TOOLS -> {
                listOf(5f to 5f, 14f to 5f, 5f to 14f, 14f to 14f).forEach { (x, y) ->
                    canvas.drawRoundRect(RectF(x, y, x + 5f, y + 5f), 1f, 1f, paint)
                }
            }
            StudioIcon.CLOSE -> {
                canvas.drawLine(6f, 6f, 18f, 18f, paint)
                canvas.drawLine(18f, 6f, 6f, 18f, paint)
            }
            StudioIcon.ADD -> {
                canvas.drawLine(12f, 4f, 12f, 20f, paint)
                canvas.drawLine(4f, 12f, 20f, 12f, paint)
            }
        }
        canvas.restore()
    }

    private fun dp(value: Float): Float = value * density
}

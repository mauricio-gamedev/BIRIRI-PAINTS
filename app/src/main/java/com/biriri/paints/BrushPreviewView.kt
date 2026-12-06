package com.biriri.paints

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.View
import com.biriri.paints.engine.BrushKind
import kotlin.math.hypot

/** A live visual sample of the exact brush family selected in the engine. */
class BrushPreviewView(context: Context) : View(context) {
    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    var brushKind: BrushKind = BrushKind.PEN
        private set
    var previewColor: Int = android.graphics.Color.BLACK
        private set
    var previewSize: Float = 6f
        private set
    var previewOpacity: Float = 1f
        private set

    fun configure(kind: BrushKind, color: Int, size: Float, opacity: Float) {
        brushKind = kind
        previewColor = color
        previewSize = size
        previewOpacity = opacity
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val left = dp(8f)
        val right = width - dp(8f)
        val centerY = height / 2f
        val span = (right - left).coerceAtLeast(dp(24f))
        val sample = Path().apply {
            moveTo(left, centerY + dp(5f))
            cubicTo(
                left + span * 0.18f, centerY - dp(13f),
                left + span * 0.29f, centerY - dp(12f),
                left + span * 0.45f, centerY - dp(2f)
            )
            cubicTo(
                left + span * 0.61f, centerY + dp(8f),
                left + span * 0.79f, centerY + dp(10f),
                right, centerY - dp(3f)
            )
        }

        val baseWidth = (previewSize.coerceIn(1f, 120f) * 0.5f).coerceIn(dp(1.8f), dp(9f))
        val colorAlpha = android.graphics.Color.alpha(previewColor)
        val opaqueColor = android.graphics.Color.argb(
            (colorAlpha * previewOpacity).toInt().coerceIn(0, 255),
            android.graphics.Color.red(previewColor),
            android.graphics.Color.green(previewColor),
            android.graphics.Color.blue(previewColor)
        )

        when (brushKind) {
            BrushKind.PEN -> {
                paint.shader = null
                paint.color = opaqueColor
                paint.alpha = (255 * previewOpacity).toInt().coerceIn(0, 255)
                paint.strokeWidth = baseWidth
                paint.strokeCap = Paint.Cap.ROUND
                canvas.drawPath(sample, paint)
            }
            BrushKind.PENCIL -> {
                paint.shader = null
                paint.color = opaqueColor
                paint.alpha = (180 * previewOpacity).toInt().coerceIn(0, 255)
                paint.strokeWidth = baseWidth * 0.78f
                paint.strokeCap = Paint.Cap.ROUND
                canvas.drawPath(sample, paint)
                paint.alpha = (64 * previewOpacity).toInt().coerceIn(0, 255)
                paint.strokeWidth = baseWidth * 1.7f
                canvas.drawPath(sample, paint)
            }
            BrushKind.MARKER -> {
                paint.shader = null
                paint.color = opaqueColor
                paint.alpha = (130 * previewOpacity).toInt().coerceIn(0, 255)
                paint.strokeWidth = baseWidth * 1.65f
                paint.strokeCap = Paint.Cap.ROUND
                canvas.drawPath(sample, paint)
            }
            BrushKind.FELT_TIP -> {
                paint.shader = null
                paint.color = opaqueColor
                paint.alpha = (255 * previewOpacity).toInt().coerceIn(0, 255)
                paint.strokeWidth = baseWidth * 1.2f
                paint.strokeCap = Paint.Cap.SQUARE
                canvas.drawPath(sample, paint)
            }
            BrushKind.DIP_PEN_SOFT -> {
                paint.shader = null
                paint.color = opaqueColor
                paint.strokeCap = Paint.Cap.ROUND
                val points = ArrayList<Pair<Float, Float>>(24)
                for (index in 0..24) {
                    val fraction = index / 24f
                    val x = left + span * fraction
                    val y = centerY + dp(5f) * kotlin.math.sin(fraction * Math.PI * 2.0).toFloat()
                    points.add(x to y)
                }
                for (index in 1 until points.size) {
                    val taper = minOf(1f, index / 5f, (points.lastIndex - index + 1) / 5f)
                    paint.alpha = (255 * previewOpacity).toInt().coerceIn(0, 255)
                    paint.strokeWidth = baseWidth * (0.28f + taper * 1.35f)
                    canvas.drawLine(
                        points[index - 1].first, points[index - 1].second,
                        points[index].first, points[index].second,
                        paint
                    )
                }
            }
            BrushKind.AIRBRUSH -> {
                paint.style = Paint.Style.FILL
                val count = 24
                for (index in 0..count) {
                    val fraction = index / count.toFloat()
                    val x = left + span * fraction
                    val y = centerY + dp(5f) * kotlin.math.sin(fraction * Math.PI * 2.0).toFloat()
                    val radius = (baseWidth * 1.65f).coerceAtLeast(dp(2f))
                    val core = android.graphics.Color.argb(
                        (150 * previewOpacity).toInt().coerceIn(0, 255),
                        android.graphics.Color.red(previewColor),
                        android.graphics.Color.green(previewColor),
                        android.graphics.Color.blue(previewColor)
                    )
                    val edge = android.graphics.Color.argb(
                        0,
                        android.graphics.Color.red(previewColor),
                        android.graphics.Color.green(previewColor),
                        android.graphics.Color.blue(previewColor)
                    )
                    paint.shader = RadialGradient(x, y, radius, core, edge, Shader.TileMode.CLAMP)
                    canvas.drawCircle(x, y, radius, paint)
                }
                paint.shader = null
                paint.style = Paint.Style.STROKE
            }
        }
        paint.shader = null
        paint.style = Paint.Style.STROKE
    }

    private fun dp(value: Float): Float = value * density
}

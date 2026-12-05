package com.biriri.paints.engine

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View

class DrawingSurfaceView(
    context: Context,
    private val paperColorArgb: Int
) : View(context) {
    enum class Tool {
        BRUSH,
        ERASER
    }

    private data class InkStroke(
        val points: List<StrokePoint>,
        val settings: BrushSettings
    )

    var brushSettings: BrushSettings = BrushSettings()
        set(value) {
            field = value
            invalidate()
        }

    var selectedTool: Tool = Tool.BRUSH

    private val committedStrokes = mutableListOf<InkStroke>()
    private val undoneStrokes = mutableListOf<InkStroke>()
    private var activePoints: MutableList<StrokePoint>? = null
    private var activeSettings: BrushSettings? = null
    private var activePointerId: Int = MotionEvent.INVALID_POINTER_ID
    private val density = resources.displayMetrics.density

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    init {
        setBackgroundColor(paperColorArgb)
        isFocusable = true
        isFocusableInTouchMode = true
        setLayerType(LAYER_TYPE_HARDWARE, null)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        committedStrokes.forEach { drawStroke(canvas, it) }

        val points = activePoints
        val settings = activeSettings
        if (points != null && settings != null) {
            drawStroke(canvas, InkStroke(points, settings))
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                activePointerId = event.getPointerId(0)
                parent?.requestDisallowInterceptTouchEvent(true)
                activePoints = mutableListOf()
                activeSettings = settingsForSelectedTool()
                appendPoint(event.x, event.y, event.pressure, event.eventTime)
                postInvalidateOnAnimation()
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val pointerIndex = event.findPointerIndex(activePointerId)
                if (pointerIndex < 0) return true

                for (historyIndex in 0 until event.historySize) {
                    appendPoint(
                        event.getHistoricalX(pointerIndex, historyIndex),
                        event.getHistoricalY(pointerIndex, historyIndex),
                        event.getHistoricalPressure(pointerIndex, historyIndex),
                        event.getHistoricalEventTime(historyIndex)
                    )
                }

                appendPoint(
                    event.getX(pointerIndex),
                    event.getY(pointerIndex),
                    event.getPressure(pointerIndex),
                    event.eventTime
                )
                postInvalidateOnAnimation()
                return true
            }

            MotionEvent.ACTION_UP -> {
                val pointerIndex = event.findPointerIndex(activePointerId)
                if (pointerIndex >= 0) {
                    appendPoint(
                        event.getX(pointerIndex),
                        event.getY(pointerIndex),
                        event.getPressure(pointerIndex),
                        event.eventTime
                    )
                }
                finishStroke()
                performClick()
                parent?.requestDisallowInterceptTouchEvent(false)
                postInvalidateOnAnimation()
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                activePoints = null
                activeSettings = null
                activePointerId = MotionEvent.INVALID_POINTER_ID
                parent?.requestDisallowInterceptTouchEvent(false)
                postInvalidateOnAnimation()
                return true
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                // Multi-touch navigation will be added separately. Do not turn a
                // second finger into an accidental drawing stroke.
                activePoints = null
                activeSettings = null
                activePointerId = MotionEvent.INVALID_POINTER_ID
                parent?.requestDisallowInterceptTouchEvent(false)
                postInvalidateOnAnimation()
                return true
            }
        }

        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    fun undo() {
        if (committedStrokes.isEmpty()) return
        undoneStrokes.add(committedStrokes.removeAt(committedStrokes.lastIndex))
        invalidate()
    }

    fun redo() {
        if (undoneStrokes.isEmpty()) return
        committedStrokes.add(undoneStrokes.removeAt(undoneStrokes.lastIndex))
        invalidate()
    }

    private fun settingsForSelectedTool(): BrushSettings {
        return when (selectedTool) {
            Tool.BRUSH -> brushSettings
            Tool.ERASER -> brushSettings.copy(colorArgb = paperColorArgb)
        }
    }

    private fun appendPoint(x: Float, y: Float, pressure: Float, timeMillis: Long) {
        val points = activePoints ?: return
        val previous = points.lastOrNull()

        // Ignore only effectively identical samples; do not simplify fast curves.
        if (previous != null) {
            val dx = x - previous.x
            val dy = y - previous.y
            if ((dx * dx) + (dy * dy) < 0.01f) return
        }

        points.add(
            StrokePoint(
                x = x,
                y = y,
                pressure = pressure,
                eventTimeMillis = timeMillis
            )
        )
    }

    private fun finishStroke() {
        val points = activePoints
        val settings = activeSettings
        if (!points.isNullOrEmpty() && settings != null) {
            committedStrokes.add(InkStroke(points.toList(), settings))
            undoneStrokes.clear()
        }
        activePoints = null
        activeSettings = null
        activePointerId = MotionEvent.INVALID_POINTER_ID
    }

    private fun drawStroke(canvas: Canvas, stroke: InkStroke) {
        val points = stroke.points
        if (points.isEmpty()) return

        val baseWidth = stroke.settings.sizeDp * density
        strokePaint.color = stroke.settings.colorArgb
        strokePaint.alpha = (stroke.settings.opacity * 255f).toInt().coerceIn(0, 255)

        if (points.size == 1) {
            val scale = points[0].widthScale(stroke.settings.pressureEnabled)
            strokePaint.style = Paint.Style.FILL
            canvas.drawCircle(
                points[0].x,
                points[0].y,
                (baseWidth * scale) / 2f,
                strokePaint
            )
            strokePaint.style = Paint.Style.STROKE
            return
        }

        for (index in 1 until points.size) {
            val start = points[index - 1]
            val end = points[index]
            val pressureScale = (
                start.widthScale(stroke.settings.pressureEnabled) +
                    end.widthScale(stroke.settings.pressureEnabled)
                ) / 2f

            strokePaint.strokeWidth = baseWidth * pressureScale
            canvas.drawLine(start.x, start.y, end.x, end.y, strokePaint)
        }
    }
}

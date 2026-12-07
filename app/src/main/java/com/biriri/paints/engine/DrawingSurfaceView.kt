package com.biriri.paints.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuffColorFilter
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.max
import kotlin.math.min

class DrawingSurfaceView(
    context: Context,
    private val paperColorArgb: Int,
    documentWidth: Int = 1800,
    documentHeight: Int = 2400
) : View(context) {
    enum class LayerBlendMode {
        NORMAL,
        MULTIPLY,
        SCREEN,
        ADD
    }

    enum class Tool {
        BRUSH,
        ERASER,
        LINE,
        RECTANGLE,
        ELLIPSE,
        EYEDROPPER,
        FILL
    }

    data class LayerInfo(
        val id: Int,
        val name: String,
        val visible: Boolean,
        val opacity: Float,
        val locked: Boolean,
        val isCurrent: Boolean,
        val blendMode: LayerBlendMode,
        val isImageLayer: Boolean,
        val isSelectionLayer: Boolean
    )

    private data class InkStroke(
        val points: List<StrokePoint>,
        val settings: BrushSettings,
        val tool: Tool,
        val selectionSnapshotId: Int = 0
    )

    private class DrawingLayer(
        val id: Int,
        var name: String,
        var visible: Boolean = true,
        var opacity: Float = 1f,
        var locked: Boolean = false,
        var blendMode: LayerBlendMode = LayerBlendMode.NORMAL,
        val strokes: MutableList<InkStroke> = mutableListOf(),
        var imageBytes: ByteArray? = null,
        var cachedBitmap: Bitmap? = null,
        var cacheDirty: Boolean = true,
        var isSelectionLayer: Boolean = false
    )

    private sealed class HistoryEntry {
        data class StrokeAdded(val layerId: Int, val stroke: InkStroke) : HistoryEntry()
        data class LayerAdded(val layer: DrawingLayer, val index: Int) : HistoryEntry()
    }

    val canvasWidth: Int = documentWidth.coerceIn(256, 4096)
    val canvasHeight: Int = documentHeight.coerceIn(256, 4096)

    var brushSettings: BrushSettings = BrushSettings()
        set(value) {
            field = value
            invalidate()
        }

    var selectedTool: Tool = Tool.BRUSH
        set(value) {
            field = value
            invalidate()
        }

    var onDocumentChanged: (() -> Unit)? = null
    var onViewportChanged: ((Int, Float) -> Unit)? = null
    var onColorPicked: ((Int) -> Unit)? = null

    private val layers = mutableListOf(
        DrawingLayer(1, "Camada 1"),
        DrawingLayer(2, "Seleção de Camada", isSelectionLayer = true)
    )
    private var currentLayerId = 1
    private var nextLayerId = 3
    private var selectionOutlineCache: Path? = null
    private var selectionOutlineDirty = true
    private val selectionSnapshots = mutableMapOf<Int, ByteArray>()
    private var nextSelectionSnapshotId = 1
    private var selectionMaskRevision = 0
    private var lastSelectionSnapshotRevision = -1
    private var currentSelectionSnapshotId = 0
    private val undoHistory = mutableListOf<HistoryEntry>()
    private val redoHistory = mutableListOf<HistoryEntry>()

    private var activePoints: MutableList<StrokePoint>? = null
    private var activeSettings: BrushSettings? = null
    private var activeTool: Tool? = null
    private var activeSelectionSnapshotId: Int = 0
    private var activeSelectionPreviewMask: Bitmap? = null
    private var activePointerId: Int = MotionEvent.INVALID_POINTER_ID
    private var inViewportGesture = false

    private var zoom = 1f
    private var rotationDegrees = 0f
    private var panX = 0f
    private var panY = 0f
    private var previousGestureDistance = 0f
    private var previousGestureAngle = 0f
    private var previousFocusX = 0f
    private var previousFocusY = 0f

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val paperPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = paperColorArgb
        style = Paint.Style.FILL
    }
    private val layerPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val density = resources.displayMetrics.density
    private val workspaceColor = 0xFF15111C.toInt()

    init {
        isFocusable = true
        isFocusableInTouchMode = true
        setLayerType(LAYER_TYPE_HARDWARE, null)
        contentDescription = "Área de desenho"
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(workspaceColor)

        val scale = documentScale()
        val originX = documentOriginX(scale)
        val originY = documentOriginY(scale)
        val centerX = originX + canvasWidth * scale / 2f
        val centerY = originY + canvasHeight * scale / 2f
        val paperBounds = RectF(
            originX,
            originY,
            originX + canvasWidth * scale,
            originY + canvasHeight * scale
        )

        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x66000000
            style = Paint.Style.FILL
        }
        canvas.save()
        canvas.rotate(rotationDegrees, centerX, centerY)
        canvas.drawRect(
            paperBounds.left + dp(2f),
            paperBounds.top + dp(4f),
            paperBounds.right + dp(2f),
            paperBounds.bottom + dp(4f),
            shadowPaint
        )
        canvas.drawRect(paperBounds, paperPaint)

        val documentSave = canvas.save()
        canvas.translate(originX, originY)
        canvas.scale(scale, scale)

        val targetBounds = RectF(0f, 0f, canvasWidth.toFloat(), canvasHeight.toFloat())
        layers.forEach { layer ->
            if (!layer.visible || layer.opacity <= 0f) return@forEach
            val bitmap = layerBitmap(layer)
            if (layer.isSelectionLayer) {
                if (layer.id == currentLayerId) {
                    val selectionPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                        alpha = (layer.opacity * 150f).toInt().coerceIn(0, 255)
                        colorFilter = PorterDuffColorFilter(
                            LayerColorPolicy.SELECTION_OVERLAY_BLUE,
                            PorterDuff.Mode.SRC_IN
                        )
                    }
                    canvas.drawBitmap(bitmap, null, targetBounds, selectionPaint)
                    val points = activePoints
                    val settings = activeSettings
                    val tool = activeTool
                    if (!points.isNullOrEmpty() && settings != null && tool != null && tool != Tool.ERASER) {
                        val preview = settings.copy(
                            colorArgb = LayerColorPolicy.SELECTION_OVERLAY_BLUE,
                            opacity = settings.opacity * 0.58f
                        )
                        drawStroke(canvas, InkStroke(points, preview, tool))
                    }
                } else {
                    drawSelectionMarchingAnts(canvas, layer)
                }
                return@forEach
            }
            configureLayerPaint(layer)
            val points = if (layer.id == currentLayerId) activePoints else null
            val settings = if (layer.id == currentLayerId) activeSettings else null
            val tool = if (layer.id == currentLayerId) activeTool else null
            if (points != null && settings != null && tool != null) {
                val saveLayer = canvas.saveLayer(
                    targetBounds.left, targetBounds.top,
                    targetBounds.right, targetBounds.bottom, layerPaint
                )
                canvas.drawBitmap(bitmap, null, targetBounds, null)
                val activeStroke = InkStroke(points, settings, tool, activeSelectionSnapshotId)
                val previewMask = activeSelectionPreviewMask
                if (activeSelectionSnapshotId > 0 && previewMask != null) {
                    drawStrokeWithSelection(canvas, activeStroke, previewMask)
                } else {
                    drawStroke(canvas, activeStroke)
                }
                canvas.restoreToCount(saveLayer)
            } else {
                canvas.drawBitmap(bitmap, null, targetBounds, layerPaint)
            }
            layerPaint.xfermode = null
        }
        canvas.restoreToCount(documentSave)
        canvas.restore()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (selectedTool == Tool.EYEDROPPER) {
                    if (!currentLayer().isSelectionLayer) {
                        toDocumentPoint(event.x, event.y)?.let { point ->
                            onColorPicked?.invoke(sampleColorAt(point.first, point.second))
                        }
                    }
                    performClick()
                    return true
                }
                if (selectedTool == Tool.FILL) {
                    if (currentLayer().isSelectionLayer) {
                        performClick()
                        return true
                    }
                    toDocumentPoint(event.x, event.y)?.let { point ->
                        floodFillAt(point.first.toInt(), point.second.toInt())
                    }
                    performClick()
                    return true
                }
                activePointerId = event.getPointerId(0)
                inViewportGesture = false
                parent?.requestDisallowInterceptTouchEvent(true)
                val point = toDocumentPoint(event.x, event.y)
                if (point != null) {
                    val layer = currentLayer()
                    val supportedSelectionTool = selectedTool == Tool.BRUSH || selectedTool == Tool.ERASER
                    if (!layer.isSelectionLayer || supportedSelectionTool) {
                        if (!layer.locked) {
                            val snapshotId = if (layer.isSelectionLayer) {
                                0
                            } else {
                                createSelectionSnapshotForNextStroke()
                            }
                            if (snapshotId >= 0) {
                                activeSelectionSnapshotId = snapshotId
                                activeSelectionPreviewMask = if (snapshotId > 0) {
                                    layers.firstOrNull { it.isSelectionLayer }?.let { layerBitmap(it) }
                                } else {
                                    null
                                }
                                activePoints = mutableListOf()
                                activeSettings = brushSettingsFor(layer)
                                activeTool = selectedTool
                                appendPoint(point.first, point.second, event.pressure, event.eventTime)
                            }
                        }
                    }
                }
                postInvalidateOnAnimation()
                return true
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                activePoints = null
                activeSettings = null
                activeTool = null
                activeSelectionSnapshotId = 0
                activeSelectionPreviewMask = null
                activePointerId = MotionEvent.INVALID_POINTER_ID
                inViewportGesture = true
                previousGestureDistance = pointerDistance(event)
                previousGestureAngle = pointerAngle(event)
                val focus = pointerFocus(event)
                previousFocusX = focus.first
                previousFocusY = focus.second
                parent?.requestDisallowInterceptTouchEvent(true)
                postInvalidateOnAnimation()
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (event.pointerCount >= 2 || inViewportGesture) {
                    updateViewportGesture(event)
                    return true
                }

                val pointerIndex = event.findPointerIndex(activePointerId)
                if (pointerIndex < 0) return true
                for (historyIndex in 0 until event.historySize) {
                    val point = toDocumentPoint(
                        event.getHistoricalX(pointerIndex, historyIndex),
                        event.getHistoricalY(pointerIndex, historyIndex)
                    ) ?: continue
                    appendPoint(
                        point.first,
                        point.second,
                        event.getHistoricalPressure(pointerIndex, historyIndex),
                        event.getHistoricalEventTime(historyIndex)
                    )
                }
                val point = toDocumentPoint(event.getX(pointerIndex), event.getY(pointerIndex))
                if (point != null) {
                    appendPoint(point.first, point.second, event.getPressure(pointerIndex), event.eventTime)
                }
                postInvalidateOnAnimation()
                return true
            }

            MotionEvent.ACTION_POINTER_UP -> {
                inViewportGesture = event.pointerCount > 2
                if (inViewportGesture && event.pointerCount - 1 >= 2) {
                    val remaining = pointerFocusExcluding(event, event.actionIndex)
                    previousFocusX = remaining.first
                    previousFocusY = remaining.second
                    previousGestureDistance = pointerDistanceExcluding(event, event.actionIndex)
                    previousGestureAngle = pointerAngleExcluding(event, event.actionIndex)
                }
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }

            MotionEvent.ACTION_UP -> {
                if (!inViewportGesture) {
                    val pointerIndex = event.findPointerIndex(activePointerId)
                    if (pointerIndex >= 0) {
                        val point = toDocumentPoint(event.getX(pointerIndex), event.getY(pointerIndex))
                        if (point != null) {
                            appendPoint(point.first, point.second, event.getPressure(pointerIndex), event.eventTime)
                        }
                    }
                    finishStroke()
                    performClick()
                }
                inViewportGesture = false
                activePointerId = MotionEvent.INVALID_POINTER_ID
                parent?.requestDisallowInterceptTouchEvent(false)
                postInvalidateOnAnimation()
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                activePoints = null
                activeSettings = null
                activeTool = null
                activeSelectionSnapshotId = 0
                activeSelectionPreviewMask = null
                activePointerId = MotionEvent.INVALID_POINTER_ID
                inViewportGesture = false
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
        if (undoHistory.isEmpty()) return
        val action = undoHistory.removeAt(undoHistory.lastIndex)
        when (action) {
            is HistoryEntry.StrokeAdded -> {
                val layer = layers.firstOrNull { it.id == action.layerId } ?: return
                val index = layer.strokes.lastIndexOf(action.stroke)
                if (index < 0) return
                layer.strokes.removeAt(index)
                layer.cacheDirty = true
                if (layer.isSelectionLayer) {
                    selectionMaskRevision++
                    selectionOutlineDirty = true
                    lastSelectionSnapshotRevision = -1
                }
                redoHistory.add(action)
            }
            is HistoryEntry.LayerAdded -> {
                val index = layers.indexOfFirst { it.id == action.layer.id }
                if (index < 0) return
                val removed = layers.removeAt(index)
                removed.cachedBitmap?.recycle()
                removed.cachedBitmap = null
                removed.cacheDirty = true
                if (currentLayerId == removed.id) {
                    currentLayerId = layers[max(0, index - 1)].id
                }
                redoHistory.add(action.copy(index = index))
            }
        }
        invalidate()
        notifyDocumentChanged()
    }

    fun redo() {
        if (redoHistory.isEmpty()) return
        val action = redoHistory.removeAt(redoHistory.lastIndex)
        when (action) {
            is HistoryEntry.StrokeAdded -> {
                val layer = layers.firstOrNull { it.id == action.layerId } ?: return
                layer.strokes.add(action.stroke)
                layer.cacheDirty = true
                if (layer.isSelectionLayer) {
                    selectionMaskRevision++
                    selectionOutlineDirty = true
                    lastSelectionSnapshotRevision = -1
                }
            }
            is HistoryEntry.LayerAdded -> {
                val layer = action.layer
                layer.cachedBitmap?.recycle()
                layer.cachedBitmap = null
                layer.cacheDirty = true
                layers.add(action.index.coerceIn(0, layers.size), layer)
                currentLayerId = layer.id
            }
        }
        undoHistory.add(action)
        invalidate()
        notifyDocumentChanged()
    }

    fun addLayer() {
        if (layers.size >= MAX_LAYERS) return
        val layer = DrawingLayer(nextLayerId++, "Camada ${layers.count { !it.isSelectionLayer } + 1}")
        val selectionIndex = layers.indexOfFirst { it.isSelectionLayer }.takeIf { it >= 0 } ?: layers.size
        val currentIndex = layers.indexOfFirst { it.id == currentLayerId }.coerceAtLeast(0)
        val insertAt = if (currentLayer().isSelectionLayer) selectionIndex else (currentIndex + 1).coerceAtMost(selectionIndex)
        layers.add(insertAt, layer)
        currentLayerId = layer.id
        undoHistory.add(HistoryEntry.LayerAdded(layer, insertAt))
        redoHistory.clear()
        invalidate()
        notifyDocumentChanged()
    }

    fun clearSelectionLayer(): Boolean {
        val selectionLayer = layers.firstOrNull { it.isSelectionLayer } ?: return false
        if (selectionLayer.strokes.isEmpty()) return false
        selectionLayer.strokes.clear()
        selectionMaskRevision++
        lastSelectionSnapshotRevision = -1
        undoHistory.removeAll { action ->
            when (action) {
                is HistoryEntry.StrokeAdded -> action.layerId == selectionLayer.id
                is HistoryEntry.LayerAdded -> action.layer.id == selectionLayer.id
            }
        }
        redoHistory.removeAll { action ->
            when (action) {
                is HistoryEntry.StrokeAdded -> action.layerId == selectionLayer.id
                is HistoryEntry.LayerAdded -> action.layer.id == selectionLayer.id
            }
        }
        selectionLayer.cachedBitmap?.eraseColor(android.graphics.Color.TRANSPARENT)
        selectionLayer.cacheDirty = true
        selectionOutlineDirty = true
        invalidate()
        notifyDocumentChanged()
        return true
    }

    fun duplicateCurrentLayer() {
        if (layers.size >= MAX_LAYERS || currentLayer().isSelectionLayer) return
        val source = currentLayer()
        val copy = DrawingLayer(
            id = nextLayerId++,
            name = "${source.name} cópia",
            visible = source.visible,
            opacity = source.opacity,
            locked = false,
            blendMode = source.blendMode,
            strokes = source.strokes.toMutableList(),
            imageBytes = source.imageBytes?.copyOf(),
            isSelectionLayer = source.isSelectionLayer
        )
        val index = layers.indexOf(source)
        val insertAt = index + 1
        layers.add(insertAt, copy)
        currentLayerId = copy.id
        undoHistory.add(HistoryEntry.LayerAdded(copy, insertAt))
        redoHistory.clear()
        invalidate()
        notifyDocumentChanged()
    }

    private fun floodFillAt(seedX: Int, seedY: Int, tolerance: Int = 22): Boolean {
        if (canvasWidth * canvasHeight > MAX_FLOOD_FILL_PIXELS) return false
        if (layers.size >= MAX_LAYERS) return false
        val activeLayer = currentLayer()
        if (activeLayer.locked) return false

        val x = seedX.coerceIn(0, canvasWidth - 1)
        val y = seedY.coerceIn(0, canvasHeight - 1)
        val pixelCount = canvasWidth * canvasHeight
        var composite: Bitmap? = null
        var fillBitmap: Bitmap? = null

        return try {
            val mergedBitmap = Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
            composite = mergedBitmap
            val compositeCanvas = Canvas(mergedBitmap)
            compositeCanvas.drawColor(paperColorArgb)
            layers.forEach { layer ->
                if (layer.isSelectionLayer || !layer.visible || layer.opacity <= 0f) return@forEach
                configureLayerPaint(layer)
                compositeCanvas.drawBitmap(
                    layerBitmap(layer),
                    0f,
                    0f,
                    layerPaint
                )
                layerPaint.xfermode = null
            }

            val pixels = IntArray(pixelCount)
            mergedBitmap.getPixels(pixels, 0, canvasWidth, 0, 0, canvasWidth, canvasHeight)
            mergedBitmap.recycle()
            composite = null

            val seedIndex = y * canvasWidth + x
            val target = pixels[seedIndex]
            val brushColor = LayerColorPolicy.resolveColor(
                brushSettings.colorArgb,
                activeLayer.isSelectionLayer
            )
            val fillAlpha = (
                android.graphics.Color.alpha(brushColor) * brushSettings.opacity
                ).toInt().coerceIn(0, 255)
            val fillColor = android.graphics.Color.argb(
                fillAlpha,
                android.graphics.Color.red(brushColor),
                android.graphics.Color.green(brushColor),
                android.graphics.Color.blue(brushColor)
            )
            if (fillAlpha == 0 || isColorSimilar(target, fillColor, 5)) return false

            // 0 = unseen, 1 = inside region, 2 = tested and outside.
            val visited = ByteArray(pixelCount)
            val queue = IntArray(pixelCount)
            var readIndex = 0
            var writeIndex = 0
            visited[seedIndex] = 1
            queue[writeIndex++] = seedIndex

            while (readIndex < writeIndex) {
                val index = queue[readIndex++]
                val pixelX = index % canvasWidth
                val pixelY = index / canvasWidth
                pixels[index] = fillColor

                fun consider(nextIndex: Int) {
                    if (visited[nextIndex].toInt() != 0) return
                    visited[nextIndex] = 2
                    if (isColorSimilar(pixels[nextIndex], target, tolerance)) {
                        visited[nextIndex] = 1
                        queue[writeIndex++] = nextIndex
                    }
                }

                if (pixelX > 0) consider(index - 1)
                if (pixelX < canvasWidth - 1) consider(index + 1)
                if (pixelY > 0) consider(index - canvasWidth)
                if (pixelY < canvasHeight - 1) consider(index + canvasWidth)
            }

            for (index in pixels.indices) {
                if (visited[index].toInt() != 1) {
                    pixels[index] = android.graphics.Color.TRANSPARENT
                }
            }

            val resultBitmap = Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
            fillBitmap = resultBitmap
            resultBitmap.setPixels(pixels, 0, canvasWidth, 0, 0, canvasWidth, canvasHeight)
            val encoded = ByteArrayOutputStream()
            val compressed = resultBitmap.compress(Bitmap.CompressFormat.PNG, 100, encoded)
            resultBitmap.recycle()
            fillBitmap = null
            if (!compressed) return false

            val imageData = encoded.toByteArray()
            if (imageData.isEmpty() || imageData.size > MAX_IMAGE_BYTES) return false

            val fillLayer = DrawingLayer(
                id = nextLayerId++,
                name = "Preenchimento ${layers.count { it.name.startsWith("Preenchimento") } + 1}",
                imageBytes = imageData
            )
            // Insert below the active line/art layer so its contours remain visible.
            val insertAt = layers.indexOf(activeLayer).coerceAtLeast(0)
            layers.add(insertAt, fillLayer)
            undoHistory.add(HistoryEntry.LayerAdded(fillLayer, insertAt))
            redoHistory.clear()
            invalidate()
            notifyDocumentChanged()
            true
        } catch (_: Exception) {
            false
        } finally {
            composite?.recycle()
            fillBitmap?.recycle()
        }
    }

    private fun isColorSimilar(first: Int, second: Int, tolerance: Int): Boolean {
        val redDifference = kotlin.math.abs(android.graphics.Color.red(first) - android.graphics.Color.red(second))
        val greenDifference = kotlin.math.abs(android.graphics.Color.green(first) - android.graphics.Color.green(second))
        val blueDifference = kotlin.math.abs(android.graphics.Color.blue(first) - android.graphics.Color.blue(second))
        return redDifference <= tolerance &&
            greenDifference <= tolerance &&
            blueDifference <= tolerance
    }

    fun importBitmapAsLayer(
        source: Bitmap,
        name: String = "Imagem",
        opacity: Float = 1f,
        locked: Boolean = false,
        selectAfterImport: Boolean = true,
        insertBelowCurrent: Boolean = false
    ): Boolean {
        if (layers.size >= MAX_LAYERS || source.width <= 0 || source.height <= 0) return false
        return try {
            val fitted = Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
            val target = Canvas(fitted)
            target.drawColor(android.graphics.Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
            val scale = min(
                canvasWidth.toFloat() / source.width,
                canvasHeight.toFloat() / source.height
            )
            val width = source.width * scale
            val height = source.height * scale
            val left = (canvasWidth - width) / 2f
            val top = (canvasHeight - height) / 2f
            val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            target.drawBitmap(source, null, RectF(left, top, left + width, top + height), imagePaint)

            val encoded = ByteArrayOutputStream()
            val compressed = fitted.compress(Bitmap.CompressFormat.PNG, 100, encoded)
            fitted.recycle()
            if (!compressed) return false
            val bytes = encoded.toByteArray()
            if (bytes.isEmpty() || bytes.size > MAX_IMAGE_BYTES) return false

            val layer = DrawingLayer(
                id = nextLayerId++,
                name = name.take(40).ifBlank { "Imagem" },
                opacity = opacity.coerceIn(0f, 1f),
                locked = locked,
                imageBytes = bytes
            )
            val index = layers.indexOfFirst { it.id == currentLayerId }.coerceAtLeast(0)
            val selectionIndex = layers.indexOfFirst { it.isSelectionLayer }.takeIf { it >= 0 } ?: layers.size
            val insertAt = when {
                currentLayer().isSelectionLayer -> selectionIndex
                insertBelowCurrent -> index
                else -> (index + 1).coerceAtMost(selectionIndex)
            }
            layers.add(insertAt, layer)
            if (selectAfterImport) currentLayerId = layer.id
            undoHistory.add(HistoryEntry.LayerAdded(layer, insertAt))
            redoHistory.clear()
            invalidate()
            notifyDocumentChanged()
            true
        } catch (_: Exception) {
            false
        }
    }


    /**
     * Adds a transparent extracted-ink layer and a blank color layer beneath it.
     * The color layer is selected so coloring can start immediately.
     */
    fun importLineArtAsLayers(source: Bitmap, levels: LineArtLevels): Boolean {
        if (layers.size > MAX_LAYERS - 2 || source.width <= 0 || source.height <= 0) return false
        var extracted: Bitmap? = null
        return try {
            extracted = LineArtExtractor.create(source, canvasWidth, canvasHeight, levels)
            val encoded = ByteArrayOutputStream()
            if (!extracted.compress(Bitmap.CompressFormat.PNG, 100, encoded)) return false
            val imageData = encoded.toByteArray()
            if (imageData.isEmpty() || imageData.size > MAX_IMAGE_BYTES) return false

            val selectionIndex = layers.indexOfFirst { it.isSelectionLayer }.takeIf { it >= 0 } ?: layers.size
            val currentIndex = layers.indexOfFirst { it.id == currentLayerId }.coerceAtLeast(0)
            val baseIndex = if (currentLayer().isSelectionLayer) selectionIndex - 1 else currentIndex
            val colorLayer = DrawingLayer(id = nextLayerId++, name = "Cores")
            val lineLayer = DrawingLayer(
                id = nextLayerId++,
                name = "Traço extraído",
                imageBytes = imageData
            )
            val colorIndex = (baseIndex + 1).coerceAtMost(selectionIndex)
            val lineIndex = colorIndex + 1
            layers.add(colorIndex, colorLayer)
            layers.add(lineIndex, lineLayer)
            undoHistory.add(HistoryEntry.LayerAdded(colorLayer, colorIndex))
            undoHistory.add(HistoryEntry.LayerAdded(lineLayer, lineIndex))
            currentLayerId = colorLayer.id
            redoHistory.clear()
            invalidate()
            notifyDocumentChanged()
            true
        } catch (_: Exception) {
            false
        } finally {
            extracted?.recycle()
        }
    }

    /**
     * Creates the manual tracing workflow used by illustration apps:
     * a locked source image at the bottom, a dedicated color layer above it,
     * and a transparent contour layer on top ready for drawing.
     *
     * The pre-existing active layer becomes the color layer, so a new document
     * needs only two additional layer slots.
     */
    fun importTraceWorkspace(source: Bitmap, referenceOpacity: Float = 0.42f): Boolean {
        if (layers.size > MAX_LAYERS - 2 || source.width <= 0 || source.height <= 0) return false
        val colorLayerId = currentLayerId
        val referenceLayerId = nextLayerId
        val imported = importBitmapAsLayer(
            source = source,
            name = "Imagem-base",
            opacity = referenceOpacity,
            locked = true,
            selectAfterImport = false,
            insertBelowCurrent = true
        )
        if (!imported) return false

        // Keep the source at the bottom of the stack, regardless of the layer
        // that happened to be selected when the user started this workflow.
        val referenceLayer = layers.firstOrNull { it.id == referenceLayerId } ?: return false
        val referenceIndex = layers.indexOf(referenceLayer)
        if (referenceIndex > 0) {
            layers.removeAt(referenceIndex)
            layers.add(0, referenceLayer)
        }

        // The previously active layer becomes the color layer. A fresh transparent
        // contour layer is then kept above every existing layer for manual tracing.
        val colorLayer = layers.firstOrNull { it.id == colorLayerId } ?: return false
        colorLayer.name = "Cores"
        colorLayer.locked = false
        colorLayer.visible = true
        colorLayer.opacity = 1f
        colorLayer.blendMode = LayerBlendMode.NORMAL

        addLayer()
        renameLayer(currentLayerId, "Contorno")
        val contourLayer = layers.firstOrNull { it.id == currentLayerId } ?: return false
        val contourIndex = layers.indexOf(contourLayer)
        if (contourIndex != layers.lastIndex) {
            layers.removeAt(contourIndex)
            layers.add(contourLayer)
        }
        selectLayer(currentLayerId)
        notifyDocumentChanged()
        return true
    }

    fun deleteCurrentLayer() {
        if (currentLayer().isSelectionLayer || layers.count { !it.isSelectionLayer } <= 1) return
        val index = layers.indexOfFirst { it.id == currentLayerId }
        if (index < 0) return
        val removed = layers.removeAt(index)
        removed.cachedBitmap?.recycle()
        undoHistory.removeAll { action ->
            when (action) {
                is HistoryEntry.StrokeAdded -> action.layerId == removed.id
                is HistoryEntry.LayerAdded -> action.layer.id == removed.id
            }
        }
        redoHistory.removeAll { action ->
            when (action) {
                is HistoryEntry.StrokeAdded -> action.layerId == removed.id
                is HistoryEntry.LayerAdded -> action.layer.id == removed.id
            }
        }
        currentLayerId = layers[max(0, index - 1)].id
        invalidate()
        notifyDocumentChanged()
    }

    fun selectLayer(id: Int) {
        if (layers.any { it.id == id }) {
            currentLayerId = id
            invalidate()
            onDocumentChanged?.invoke()
        }
    }

    fun toggleLayerVisibility(id: Int) {
        layers.firstOrNull { it.id == id }?.let { it.visible = !it.visible }
        invalidate()
        notifyDocumentChanged()
    }

    fun toggleLayerLock(id: Int) {
        val layer = layers.firstOrNull { it.id == id } ?: return
        if (layer.isSelectionLayer) return
        layer.locked = !layer.locked
        invalidate()
        notifyDocumentChanged()
    }

    fun setLayerOpacity(id: Int, opacity: Float) {
        layers.firstOrNull { it.id == id }?.opacity = opacity.coerceIn(0f, 1f)
        invalidate()
        notifyDocumentChanged()
    }

    fun setLayerBlendMode(id: Int, mode: LayerBlendMode) {
        val layer = layers.firstOrNull { it.id == id } ?: return
        if (layer.isSelectionLayer) return
        layer.blendMode = mode
        invalidate()
        notifyDocumentChanged()
    }

    fun renameLayer(id: Int, name: String) {
        val layer = layers.firstOrNull { it.id == id } ?: return
        if (layer.isSelectionLayer) return
        layer.name = name.take(40).ifBlank { "Camada" }
        invalidate()
        notifyDocumentChanged()
    }

    fun moveLayer(id: Int, direction: Int) {
        val index = layers.indexOfFirst { it.id == id }
        if (index < 0 || layers[index].isSelectionLayer) return
        val selectionIndex = layers.indexOfFirst { it.isSelectionLayer }.takeIf { it >= 0 } ?: layers.lastIndex
        val target = (index + direction).coerceIn(0, (selectionIndex - 1).coerceAtLeast(0))
        if (target == index) return
        val layer = layers.removeAt(index)
        layers.add(target, layer)
        invalidate()
        notifyDocumentChanged()
    }

    fun layerInfo(): List<LayerInfo> = layers.asReversed().map {
        LayerInfo(
            it.id, it.name, it.visible, it.opacity, it.locked,
            it.id == currentLayerId, it.blendMode, it.imageBytes != null,
            it.isSelectionLayer
        )
    }

    fun layerThumbnail(id: Int, sizePx: Int): Bitmap? {
        val layer = layers.firstOrNull { it.id == id } ?: return null
        if (sizePx <= 0) return null
        return try {
            val thumbnail = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val output = Canvas(thumbnail)
            output.drawColor(0xFF292332.toInt())
            val scale = min(sizePx.toFloat() / canvasWidth, sizePx.toFloat() / canvasHeight)
            val width = canvasWidth * scale
            val height = canvasHeight * scale
            val left = (sizePx - width) / 2f
            val top = (sizePx - height) / 2f
            if (layer.isSelectionLayer) {
                val cell = (sizePx / 6f).coerceAtLeast(2f)
                var row = 0
                var y = 0f
                while (y < sizePx) {
                    var x = 0f
                    var column = 0
                    while (x < sizePx) {
                        if ((row + column) % 2 == 0) {
                            val checker = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = 0xFFFFF5F8.toInt()
                            }
                            output.drawRect(x, y, min(sizePx.toFloat(), x + cell), min(sizePx.toFloat(), y + cell), checker)
                        }
                        x += cell
                        column++
                    }
                    y += cell
                    row++
                }
                val maskPreviewPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    alpha = (layer.opacity * 255f).toInt().coerceIn(0, 255)
                    colorFilter = PorterDuffColorFilter(
                        LayerColorPolicy.SELECTION_OVERLAY_BLUE,
                        PorterDuff.Mode.SRC_IN
                    )
                }
                output.drawBitmap(
                    layerBitmap(layer), null,
                    RectF(left, top, left + width, top + height), maskPreviewPaint
                )
            } else {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    alpha = (layer.opacity * 255f).toInt().coerceIn(0, 255)
                }
                output.drawBitmap(
                    layerBitmap(layer), null,
                    RectF(left, top, left + width, top + height), paint
                )
            }
            thumbnail
        } catch (_: Exception) {
            null
        }
    }

    fun exportLayerBitmap(id: Int): Bitmap? {
        val layer = layers.firstOrNull { it.id == id } ?: return null
        if (layer.isSelectionLayer) return null
        return try {
            Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888).also { output ->
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    alpha = (layer.opacity * 255f).toInt().coerceIn(0, 255)
                }
                Canvas(output).drawBitmap(layerBitmap(layer), 0f, 0f, paint)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun currentLayerName(): String = currentLayer().name

    fun zoomPercent(): Int = (zoom * 100f).toInt()

    fun rotationAngle(): Int = rotationDegrees.toInt()

    fun resetViewport() {
        zoom = 1f
        rotationDegrees = 0f
        panX = 0f
        panY = 0f
        invalidate()
        onViewportChanged?.invoke(zoomPercent(), rotationDegrees)
    }

    fun saveDocument(file: File) {
        file.parentFile?.mkdirs()
        DataOutputStream(BufferedOutputStream(FileOutputStream(file))).use { out ->
            out.writeInt(FILE_MAGIC)
            out.writeInt(FILE_VERSION)
            out.writeInt(canvasWidth)
            out.writeInt(canvasHeight)
            out.writeInt(layers.size)
            layers.forEach { layer ->
                out.writeInt(layer.id)
                out.writeUTF(layer.name)
                out.writeBoolean(layer.visible)
                out.writeFloat(layer.opacity)
                out.writeBoolean(layer.locked)
                val imageData = layer.imageBytes
                out.writeBoolean(imageData != null)
                if (imageData != null) {
                    out.writeInt(imageData.size)
                    out.write(imageData)
                }
                out.writeInt(layer.blendMode.ordinal)
                out.writeBoolean(layer.isSelectionLayer)
                out.writeInt(layer.strokes.size)
                layer.strokes.forEach { stroke ->
                    out.writeInt(stroke.tool.ordinal)
                    out.writeFloat(stroke.settings.sizeDp)
                    out.writeInt(stroke.settings.colorArgb)
                    out.writeFloat(stroke.settings.opacity)
                    out.writeBoolean(stroke.settings.pressureEnabled)
                    out.writeFloat(stroke.settings.stabilizer)
                    out.writeInt(stroke.settings.kind.ordinal)
                    out.writeFloat(stroke.settings.fastStrokeCorrection)
                    out.writeInt(stroke.selectionSnapshotId)
                    out.writeInt(stroke.points.size)
                    stroke.points.forEach { point ->
                        out.writeFloat(point.x)
                        out.writeFloat(point.y)
                        out.writeFloat(point.pressure)
                        out.writeLong(point.eventTimeMillis)
                    }
                }
            }
            out.writeInt(selectionSnapshots.size)
            selectionSnapshots.toSortedMap().forEach { (snapshotId, snapshotBytes) ->
                out.writeInt(snapshotId)
                out.writeInt(snapshotBytes.size)
                out.write(snapshotBytes)
            }
            out.writeInt(nextSelectionSnapshotId)
            out.writeInt(currentLayerId)
            out.writeInt(nextLayerId)
        }
    }

    fun loadDocument(file: File): Boolean {
        if (!file.exists() || file.length() <= 0L) return false
        return try {
            DataInputStream(BufferedInputStream(FileInputStream(file))).use { input ->
                require(input.readInt() == FILE_MAGIC) { "Arquivo BIRIRI inválido." }
                val fileVersion = input.readInt()
                require(fileVersion in 1..FILE_VERSION) { "Versão de projeto incompatível." }
                require(input.readInt() == canvasWidth && input.readInt() == canvasHeight) {
                    "Dimensões do projeto incompatíveis com este canvas."
                }
                val count = input.readInt().coerceIn(1, MAX_LAYERS)
                val loadedLayers = mutableListOf<DrawingLayer>()
                repeat(count) {
                    val id = input.readInt()
                    val name = input.readUTF().take(40)
                    val visible = input.readBoolean()
                    val opacity = input.readFloat().coerceIn(0f, 1f)
                    val locked = input.readBoolean()
                    val imageBytes = if (fileVersion >= 2 && input.readBoolean()) {
                        val size = input.readInt()
                        require(size in 1..MAX_IMAGE_BYTES) { "Imagem incorporada inválida." }
                        ByteArray(size).also { input.readFully(it) }
                    } else {
                        null
                    }
                    val blendMode = if (fileVersion >= 3) {
                        LayerBlendMode.entries.getOrElse(input.readInt()) { LayerBlendMode.NORMAL }
                    } else {
                        LayerBlendMode.NORMAL
                    }
                    val hasSpecialLayerFlag = if (fileVersion >= 5) input.readBoolean() else false
                    // v5 stored a blue-ink artwork flag; keep that layer as art.
                    // v6+ uses the flag for the dedicated selection mask.
                    val isSelectionLayer = fileVersion >= 6 && hasSpecialLayerFlag
                    val strokeCount = input.readInt().coerceIn(0, MAX_STROKES_PER_LAYER)
                    val layer = DrawingLayer(
                        id, name, visible, opacity, locked,
                        blendMode = blendMode,
                        imageBytes = imageBytes,
                        isSelectionLayer = isSelectionLayer
                    )
                    repeat(strokeCount) {
                        val tool = Tool.entries.getOrElse(input.readInt()) { Tool.BRUSH }
                        val size = input.readFloat().coerceIn(1f, 120f)
                        val color = input.readInt()
                        val strokeOpacity = input.readFloat().coerceIn(0f, 1f)
                        val pressure = input.readBoolean()
                        val stabilizer = input.readFloat().coerceIn(0f, 100f)
                        val kind = BrushKind.entries.getOrElse(input.readInt()) { BrushKind.PEN }
                        val fastCorrection = if (fileVersion >= 4) input.readFloat().coerceIn(0f, 100f) else 18f
                        val selectionSnapshotId = if (fileVersion >= 7) input.readInt().coerceAtLeast(0) else 0
                        val pointCount = input.readInt().coerceIn(0, MAX_POINTS_PER_STROKE)
                        val points = ArrayList<StrokePoint>(pointCount)
                        repeat(pointCount) {
                            points.add(
                                StrokePoint(
                                    input.readFloat(),
                                    input.readFloat(),
                                    input.readFloat().coerceIn(0f, 1f),
                                    input.readLong()
                                )
                            )
                        }
                        if (points.isNotEmpty()) {
                            layer.strokes.add(
                                InkStroke(
                                    points,
                                    BrushSettings(size, color, strokeOpacity, pressure, stabilizer, kind, fastStrokeCorrection = fastCorrection),
                                    tool,
                                    selectionSnapshotId
                                )
                            )
                        }
                    }
                    loadedLayers.add(layer)
                }
                val loadedSnapshots = mutableMapOf<Int, ByteArray>()
                val loadedNextSnapshotId = if (fileVersion >= 7) {
                    val snapshotCount = input.readInt().coerceIn(0, MAX_SELECTION_SNAPSHOTS)
                    repeat(snapshotCount) {
                        val snapshotId = input.readInt()
                        val byteCount = input.readInt()
                        require(byteCount in 1..MAX_SELECTION_SNAPSHOT_BYTES) { "Máscara de seleção inválida." }
                        loadedSnapshots[snapshotId] = ByteArray(byteCount).also { input.readFully(it) }
                    }
                    input.readInt().coerceAtLeast(1)
                } else {
                    1
                }
                val loadedCurrent = input.readInt()
                val loadedNext = input.readInt()
                layers.forEach { it.cachedBitmap?.recycle() }
                layers.clear()

                // Every document has exactly one dedicated selection-mask row.
                // Older .bpaint files receive the selection row automatically. The v5
                // blue-ink layer is preserved as artwork instead of being reinterpreted.
                var generatedId = max(loadedNext, (loadedLayers.maxOfOrNull { it.id } ?: 0) + 1)
                val normalLayers = loadedLayers.filterNot { it.isSelectionLayer }.toMutableList()
                val selectionLayer = loadedLayers.firstOrNull { it.isSelectionLayer }
                    ?: DrawingLayer(
                        id = generatedId++,
                        name = "Seleção de Camada",
                        isSelectionLayer = true
                    )
                if (normalLayers.isEmpty()) {
                    normalLayers.add(DrawingLayer(generatedId++, "Camada 1"))
                }
                layers.addAll(normalLayers)
                selectionLayer.name = "Seleção de Camada"
                selectionLayer.locked = false
                selectionLayer.blendMode = LayerBlendMode.NORMAL
                layers.add(selectionLayer)

                currentLayerId = loadedCurrent.takeIf { id -> layers.any { it.id == id } }
                    ?: layers.first { !it.isSelectionLayer }.id
                nextLayerId = max(generatedId, (layers.maxOfOrNull { it.id } ?: 0) + 1)
                selectionSnapshots.clear()
                selectionSnapshots.putAll(loadedSnapshots)
                nextSelectionSnapshotId = max(loadedNextSnapshotId, (selectionSnapshots.keys.maxOrNull() ?: 0) + 1)
                selectionMaskRevision = 0
                lastSelectionSnapshotRevision = -1
                currentSelectionSnapshotId = 0
                selectionOutlineCache = null
                selectionOutlineDirty = true
                undoHistory.clear()
                layers.forEach { layer ->
                    layer.strokes.forEach { stroke ->
                        undoHistory.add(HistoryEntry.StrokeAdded(layer.id, stroke))
                    }
                }
                redoHistory.clear()
            }
            invalidate()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun exportBitmap(): Bitmap {
        val bitmap = Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
        val output = Canvas(bitmap)
        output.drawColor(paperColorArgb)
        layers.filter { it.visible && it.opacity > 0f && !it.isSelectionLayer }.forEach { layer ->
            configureLayerPaint(layer)
            output.drawBitmap(
                layerBitmap(layer),
                null,
                RectF(0f, 0f, canvasWidth.toFloat(), canvasHeight.toFloat()),
                layerPaint
            )
            layerPaint.xfermode = null
        }
        return bitmap
    }

    private fun currentLayer(): DrawingLayer =
        layers.firstOrNull { it.id == currentLayerId } ?: layers.last()

    private fun brushSettingsFor(layer: DrawingLayer): BrushSettings {
        val color = LayerColorPolicy.resolveColor(
            selectedColor = brushSettings.colorArgb,
            isSelectionLayer = layer.isSelectionLayer
        )
        return if (color == brushSettings.colorArgb) {
            brushSettings
        } else {
            brushSettings.copy(colorArgb = color)
        }
    }

    private fun configureLayerPaint(layer: DrawingLayer) {
        layerPaint.reset()
        layerPaint.isAntiAlias = true
        layerPaint.alpha = (layer.opacity * 255f).toInt().coerceIn(0, 255)
        layerPaint.xfermode = when (layer.blendMode) {
            LayerBlendMode.NORMAL -> null
            LayerBlendMode.MULTIPLY -> PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
            LayerBlendMode.SCREEN -> PorterDuffXfermode(PorterDuff.Mode.SCREEN)
            LayerBlendMode.ADD -> PorterDuffXfermode(PorterDuff.Mode.ADD)
        }
    }

    private fun layerBitmap(layer: DrawingLayer): Bitmap {
        val existing = layer.cachedBitmap
        if (existing != null && !existing.isRecycled && !layer.cacheDirty) return existing

        if (existing != null && !existing.isRecycled) existing.eraseColor(android.graphics.Color.TRANSPARENT)
        val bitmap = existing ?: Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
        val layerCanvas = Canvas(bitmap)
        layerCanvas.drawColor(android.graphics.Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        layer.imageBytes?.let { bytes ->
            val image = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            if (image != null) {
                layerCanvas.drawBitmap(image, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                image.recycle()
            }
        }
        if (layer.isSelectionLayer) {
            layer.strokes.forEach { stroke ->
                val maskStroke = stroke.copy(
                    settings = stroke.settings.copy(colorArgb = LayerColorPolicy.SELECTION_MASK_WHITE)
                )
                drawStroke(layerCanvas, maskStroke)
            }
        } else {
            // Strokes are stored chronologically. Reuse the current mask revision
            // and release it as soon as the next revision is reached, avoiding
            // multiple full-canvas mask bitmaps in memory at the same time.
            var decodedMaskId = 0
            var decodedMask: Bitmap? = null
            try {
                layer.strokes.forEach { stroke ->
                    if (stroke.selectionSnapshotId <= 0) {
                        drawStroke(layerCanvas, stroke)
                    } else {
                        if (decodedMaskId != stroke.selectionSnapshotId) {
                            decodedMask?.takeIf { !it.isRecycled }?.recycle()
                            decodedMask = null
                            val bytes = selectionSnapshots[stroke.selectionSnapshotId]
                                ?: throw IllegalStateException("A máscara de seleção salva não foi encontrada.")
                            decodedMask = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                ?: throw IllegalStateException("A máscara de seleção salva está inválida.")
                            decodedMaskId = stroke.selectionSnapshotId
                        }
                        drawStrokeWithSelection(
                            layerCanvas,
                            stroke,
                            decodedMask ?: throw IllegalStateException("Não foi possível carregar a máscara.")
                        )
                    }
                }
            } finally {
                decodedMask?.takeIf { !it.isRecycled }?.recycle()
            }
        }
        layer.cachedBitmap = bitmap
        layer.cacheDirty = false
        return bitmap
    }

    /**
     * Stores one transparent selection bitmap per mask revision, not per stroke.
     * Every art stroke references the snapshot that was active when it was drawn.
     * This prevents later selection edits from changing previous artwork.
     */
    private fun createSelectionSnapshotForNextStroke(): Int {
        val selectionLayer = layers.firstOrNull { it.isSelectionLayer } ?: return 0
        if (!selectionLayer.visible || selectionLayer.opacity <= 0f || selectionLayer.strokes.isEmpty()) return 0
        if (selectionMaskRevision == lastSelectionSnapshotRevision &&
            currentSelectionSnapshotId != 0 &&
            selectionSnapshots.containsKey(currentSelectionSnapshotId)
        ) {
            return currentSelectionSnapshotId
        }
        if (selectionSnapshots.size >= MAX_SELECTION_SNAPSHOTS) return -1

        return try {
            val mask = layerBitmap(selectionLayer)
            val output = ByteArrayOutputStream()
            if (!mask.compress(Bitmap.CompressFormat.PNG, 100, output)) return -1
            val bytes = output.toByteArray()
            if (bytes.isEmpty() || bytes.size > MAX_SELECTION_SNAPSHOT_BYTES) return -1
            val storedBytes = selectionSnapshots.values.sumOf { it.size.toLong() }
            if (storedBytes + bytes.size > MAX_SELECTION_SNAPSHOT_TOTAL_BYTES) return -1

            val snapshotId = nextSelectionSnapshotId++
            selectionSnapshots[snapshotId] = bytes
            currentSelectionSnapshotId = snapshotId
            lastSelectionSnapshotRevision = selectionMaskRevision
            snapshotId
        } catch (_: OutOfMemoryError) {
            -1
        } catch (_: Exception) {
            -1
        }
    }

    /**
     * Render a stroke inside the alpha mask captured when the stroke began.
     * Eraser operations use the same clipped mask but remove pixels from the
     * current layer instead of painting transparent/blue content.
     */
    private fun drawStrokeWithSelection(target: Canvas, stroke: InkStroke, selectionMask: Bitmap) {
        if (stroke.points.isEmpty()) return
        val padding = max(stroke.settings.sizeDp * 2.2f, 4f)
        val left = floor((stroke.points.minOf { it.x } - padding).coerceAtLeast(0f)).toInt()
        val top = floor((stroke.points.minOf { it.y } - padding).coerceAtLeast(0f)).toInt()
        val right = ceil((stroke.points.maxOf { it.x } + padding).coerceAtMost(canvasWidth.toFloat())).toInt()
        val bottom = ceil((stroke.points.maxOf { it.y } + padding).coerceAtMost(canvasHeight.toFloat())).toInt()
        val safeRight = right.coerceIn(left + 1, canvasWidth)
        val safeBottom = bottom.coerceIn(top + 1, canvasHeight)
        val patchWidth = safeRight - left
        val patchHeight = safeBottom - top

        val patch = Bitmap.createBitmap(patchWidth, patchHeight, Bitmap.Config.ARGB_8888)
        try {
            val patchCanvas = Canvas(patch)
            patchCanvas.translate(-left.toFloat(), -top.toFloat())

            val isEraser = stroke.tool == Tool.ERASER
            val paintStroke = if (isEraser) {
                stroke.copy(
                    settings = stroke.settings.copy(
                        colorArgb = android.graphics.Color.WHITE,
                        opacity = 1f,
                        kind = BrushKind.PEN
                    ),
                    tool = Tool.BRUSH
                )
            } else {
                stroke
            }
            drawStroke(patchCanvas, paintStroke)

            val sourceBounds = android.graphics.Rect(left, top, safeRight, safeBottom)
            val patchBounds = RectF(0f, 0f, patchWidth.toFloat(), patchHeight.toFloat())
            val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            }
            patchCanvas.save()
            // The stroke patch canvas is translated into document coordinates.
            // Cancel that translation while mapping the matching mask crop.
            patchCanvas.translate(left.toFloat(), top.toFloat())
            patchCanvas.drawBitmap(selectionMask, sourceBounds, patchBounds, maskPaint)
            patchCanvas.restore()
            maskPaint.xfermode = null

            val compositePaint = if (isEraser) {
                Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT) }
            } else {
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            }
            target.drawBitmap(patch, left.toFloat(), top.toFloat(), compositePaint)
            compositePaint.xfermode = null
        } finally {
            patch.recycle()
        }
    }

    private fun drawSelectionMarchingAnts(canvas: Canvas, layer: DrawingLayer) {
        val path = selectionOutlinePath(layer)
        if (path.isEmpty()) return

        val scale = documentScale().coerceAtLeast(0.0001f)
        val dashPx = dp(6.5f)
        val gapPx = dp(5.5f)
        val dash = dashPx / scale
        val gap = gapPx / scale
        // Slower phase movement keeps the selection readable without a strobing effect.
        val travel = ((SystemClock.uptimeMillis() / 220f) % (dashPx + gapPx)) / scale
        val strokeWidth = dp(1.35f) / scale

        // A continuous contour keeps DashPathEffect phase stable around corners.
        // White is drawn first so the black segment remains legible on light/dark art.
        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth + dp(0.55f) / scale
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            pathEffect = DashPathEffect(floatArrayOf(dash, gap), travel + dash)
        }
        val blackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            pathEffect = DashPathEffect(floatArrayOf(dash, gap), travel)
        }
        canvas.drawPath(path, whitePaint)
        canvas.drawPath(path, blackPaint)

        // About 4.5 updates per second gives a calmer marching-ants movement.
        postInvalidateDelayed(220L)
    }

    /**
     * Converts the alpha mask into connected contour loops. The previous
     * implementation emitted independent horizontal/vertical fragments; every
     * fragment restarted its dash phase, creating speckled, broken outlines.
     */
    private fun selectionOutlinePath(layer: DrawingLayer): Path {
        val cached = selectionOutlineCache
        if (!selectionOutlineDirty && cached != null) return cached

        val source = layerBitmap(layer)
        // Keep contour geometry pixel-accurate on regular phone-sized documents.
        // Fall back to half resolution only for exceptionally large canvases.
        val documentPixels = canvasWidth.toLong() * canvasHeight.toLong()
        val sampleStep = if (documentPixels <= 4_500_000L) 1 else 2
        val sampleWidth = max(1, (canvasWidth + sampleStep - 1) / sampleStep)
        val sampleHeight = max(1, (canvasHeight + sampleStep - 1) / sampleStep)
        val preview = if (source.width == sampleWidth && source.height == sampleHeight) {
            source
        } else {
            Bitmap.createScaledBitmap(source, sampleWidth, sampleHeight, false)
        }
        val pixels = IntArray(sampleWidth * sampleHeight)
        preview.getPixels(pixels, 0, sampleWidth, 0, 0, sampleWidth, sampleHeight)

        fun selected(x: Int, y: Int): Boolean {
            if (x !in 0 until sampleWidth || y !in 0 until sampleHeight) return false
            return android.graphics.Color.alpha(pixels[y * sampleWidth + x]) >= 112
        }

        data class BoundaryEdge(
            val start: Int,
            val end: Int,
            val startX: Int,
            val startY: Int,
            val endX: Int,
            val endY: Int,
            val direction: Int
        )

        val vertexWidth = sampleWidth + 1
        fun vertex(x: Int, y: Int): Int = y * vertexWidth + x
        val edges = ArrayList<BoundaryEdge>()
        val outgoing = HashMap<Int, MutableList<Int>>()

        fun addEdge(x1: Int, y1: Int, x2: Int, y2: Int, direction: Int) {
            val startVertex = vertex(x1, y1)
            val endVertex = vertex(x2, y2)
            val index = edges.size
            edges.add(
                BoundaryEdge(
                    startVertex, endVertex,
                    x1, y1, x2, y2,
                    direction
                )
            )
            outgoing.getOrPut(startVertex) { ArrayList(1) }.add(index)
        }

        // Every edge is oriented clockwise around selected pixels. Shared edges
        // between adjacent selected pixels are omitted, so the result is a true
        // outside/inside contour rather than a collection of brush centerlines.
        for (y in 0 until sampleHeight) {
            for (x in 0 until sampleWidth) {
                if (!selected(x, y)) continue
                if (!selected(x, y - 1)) addEdge(x, y, x + 1, y, 0) // east
                if (!selected(x + 1, y)) addEdge(x + 1, y, x + 1, y + 1, 1) // south
                if (!selected(x, y + 1)) addEdge(x + 1, y + 1, x, y + 1, 2) // west
                if (!selected(x - 1, y)) addEdge(x, y + 1, x, y, 3) // north
            }
        }

        val path = Path()
        if (edges.isNotEmpty()) {
            val used = BooleanArray(edges.size)

            fun nextEdge(endVertex: Int, incomingDirection: Int): Int {
                val candidates = outgoing[endVertex] ?: return -1
                var bestIndex = -1
                var bestScore = Int.MAX_VALUE
                for (candidateIndex in candidates) {
                    if (used[candidateIndex]) continue
                    val turn = (edges[candidateIndex].direction - incomingDirection + 4) % 4
                    // At a diagonal touch, keep the two outlines separate by
                    // following the tightest clockwise continuation first.
                    val score = when (turn) {
                        1 -> 0 // right
                        0 -> 1 // straight
                        3 -> 2 // left
                        else -> 3
                    }
                    if (score < bestScore) {
                        bestScore = score
                        bestIndex = candidateIndex
                    }
                }
                return bestIndex
            }

            for (firstIndex in edges.indices) {
                if (used[firstIndex]) continue
                val first = edges[firstIndex]
                path.moveTo(first.startX.toFloat(), first.startY.toFloat())
                var currentIndex = firstIndex
                var guard = 0
                while (guard++ <= edges.size) {
                    if (used[currentIndex]) break
                    val edge = edges[currentIndex]
                    used[currentIndex] = true
                    path.lineTo(edge.endX.toFloat(), edge.endY.toFloat())
                    if (edge.end == first.start) {
                        path.close()
                        break
                    }
                    val next = nextEdge(edge.end, edge.direction)
                    if (next < 0) break
                    currentIndex = next
                }
            }
        }

        val scaleMatrix = Matrix().apply {
            setScale(canvasWidth.toFloat() / sampleWidth, canvasHeight.toFloat() / sampleHeight)
        }
        path.transform(scaleMatrix)
        if (preview !== source && !preview.isRecycled) preview.recycle()
        selectionOutlineCache = path
        selectionOutlineDirty = false
        return path
    }

    private fun notifyDocumentChanged() {
        onDocumentChanged?.invoke()
        postInvalidateOnAnimation()
    }

    private fun sampleColorAt(x: Float, y: Float): Int {
        val pixel = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        val sampleCanvas = Canvas(pixel)
        sampleCanvas.drawColor(paperColorArgb)
        sampleCanvas.translate(-x, -y)
        layers.forEach { layer ->
            if (layer.isSelectionLayer || !layer.visible || layer.opacity <= 0f) return@forEach
            configureLayerPaint(layer)
            sampleCanvas.drawBitmap(
                layerBitmap(layer),
                null,
                RectF(0f, 0f, canvasWidth.toFloat(), canvasHeight.toFloat()),
                layerPaint
            )
            layerPaint.xfermode = null
        }
        val color = pixel.getPixel(0, 0)
        pixel.recycle()
        return color
    }

    private fun documentScale(): Float {
        if (width <= 0 || height <= 0) return 1f
        val fit = min(width.toFloat() / canvasWidth, height.toFloat() / canvasHeight)
        return (fit * zoom).coerceAtLeast(0.0001f)
    }

    private fun documentOriginX(scale: Float): Float =
        (width - canvasWidth * scale) / 2f + panX

    private fun documentOriginY(scale: Float): Float =
        (height - canvasHeight * scale) / 2f + panY

    private fun viewToDocument(x: Float, y: Float): Pair<Float, Float> {
        val scale = documentScale()
        val centerX = width / 2f + panX
        val centerY = height / 2f + panY
        val radians = Math.toRadians(-rotationDegrees.toDouble())
        val dx = x - centerX
        val dy = y - centerY
        val unrotatedX = dx * cos(radians).toFloat() - dy * sin(radians).toFloat()
        val unrotatedY = dx * sin(radians).toFloat() + dy * cos(radians).toFloat()
        return (canvasWidth / 2f + unrotatedX / scale) to
            (canvasHeight / 2f + unrotatedY / scale)
    }

    private fun toDocumentPoint(x: Float, y: Float): Pair<Float, Float>? {
        val point = viewToDocument(x, y)
        if (point.first !in 0f..canvasWidth.toFloat() ||
            point.second !in 0f..canvasHeight.toFloat()
        ) return null
        return point
    }

    private fun appendPoint(x: Float, y: Float, pressure: Float, timeMillis: Long) {
        val points = activePoints ?: return
        val previous = points.lastOrNull()
        var nextX = x
        var nextY = y
        if (previous != null) {
            val settings = activeSettings ?: brushSettings
            val deltaX = x - previous.x
            val deltaY = y - previous.y
            val elapsed = (timeMillis - previous.eventTimeMillis).coerceAtLeast(1L).toFloat()
            val speed = hypot(deltaX, deltaY) * documentScale() / elapsed
            val fastAmount = (speed / 2.5f).coerceIn(0f, 1f)
            val constantCorrection = (settings.stabilizer / 100f) * 0.52f
            val speedCorrection = (settings.fastStrokeCorrection / 100f) * 0.34f * fastAmount
            val smoothing = (constantCorrection + speedCorrection).coerceIn(0f, 0.76f)
            nextX = previous.x + deltaX * (1f - smoothing)
            nextY = previous.y + deltaY * (1f - smoothing)
            val dx = nextX - previous.x
            val dy = nextY - previous.y
            if ((dx * dx) + (dy * dy) < 0.0025f) return
        }
        points.add(
            StrokePoint(nextX, nextY, pressure.coerceIn(0f, 1f), timeMillis)
        )
    }

    private fun finishStroke() {
        val points = activePoints
        val settings = activeSettings
        val tool = activeTool
        val layer = currentLayer()
        if (!layer.locked && !points.isNullOrEmpty() && settings != null && tool != null) {
            val storedSettings = if (layer.isSelectionLayer) {
                settings.copy(colorArgb = LayerColorPolicy.SELECTION_MASK_WHITE)
            } else {
                settings
            }
            if (layer.isSelectionLayer) {
                selectionMaskRevision++
                selectionOutlineDirty = true
                lastSelectionSnapshotRevision = -1
            }
            val stroke = InkStroke(
                points.toList(),
                storedSettings,
                tool,
                if (layer.isSelectionLayer) 0 else activeSelectionSnapshotId
            )
            layer.strokes.add(stroke)
            layer.cacheDirty = true
            undoHistory.add(HistoryEntry.StrokeAdded(layer.id, stroke))
            redoHistory.clear()
            onDocumentChanged?.invoke()
        }
        activePoints = null
        activeSettings = null
        activeTool = null
        activeSelectionSnapshotId = 0
        activeSelectionPreviewMask = null
    }

    private fun drawStroke(canvas: Canvas, stroke: InkStroke) {
        val points = stroke.points
        if (points.isEmpty()) return

        strokePaint.reset()
        strokePaint.isAntiAlias = true
        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeCap = Paint.Cap.ROUND
        strokePaint.strokeJoin = Paint.Join.ROUND
        strokePaint.color = stroke.settings.colorArgb

        val presetOpacity = when (stroke.settings.kind) {
            BrushKind.PEN -> 1f
            BrushKind.PENCIL -> 0.72f
            BrushKind.MARKER -> 0.52f
            BrushKind.DIP_PEN_SOFT -> 0.84f
            BrushKind.FELT_TIP -> 0.76f
            BrushKind.AIRBRUSH -> 0.55f
        }
        strokePaint.alpha = (stroke.settings.opacity * presetOpacity * 255f).toInt().coerceIn(0, 255)

        if (stroke.settings.kind == BrushKind.AIRBRUSH && stroke.tool != Tool.ERASER) {
            drawAirbrush(canvas, points, stroke.settings)
            return
        }

        strokePaint.strokeCap = if (stroke.settings.kind == BrushKind.FELT_TIP) {
            Paint.Cap.SQUARE
        } else {
            Paint.Cap.ROUND
        }

        if (stroke.tool == Tool.ERASER) {
            strokePaint.color = android.graphics.Color.TRANSPARENT
            strokePaint.alpha = 255
            strokePaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        }

        val baseWidth = stroke.settings.sizeDp
        if (stroke.tool == Tool.LINE || stroke.tool == Tool.RECTANGLE || stroke.tool == Tool.ELLIPSE) {
            val first = points.first()
            val last = points.last()
            strokePaint.strokeWidth = baseWidth
            when (stroke.tool) {
                Tool.LINE -> canvas.drawLine(first.x, first.y, last.x, last.y, strokePaint)
                Tool.RECTANGLE -> canvas.drawRect(
                    min(first.x, last.x), min(first.y, last.y),
                    max(first.x, last.x), max(first.y, last.y), strokePaint
                )
                Tool.ELLIPSE -> canvas.drawOval(
                    min(first.x, last.x), min(first.y, last.y),
                    max(first.x, last.x), max(first.y, last.y), strokePaint
                )
                else -> Unit
            }
            strokePaint.xfermode = null
            return
        }

        if (points.size == 1) {
            strokePaint.style = Paint.Style.FILL
            val width = baseWidth * points[0].widthScale(stroke.settings.pressureEnabled)
            canvas.drawCircle(points[0].x, points[0].y, width / 2f, strokePaint)
            strokePaint.xfermode = null
            return
        }

        for (index in 1 until points.size) {
            val start = points[index - 1]
            val end = points[index]
            val pressureScale = (
                start.widthScale(stroke.settings.pressureEnabled) +
                    end.widthScale(stroke.settings.pressureEnabled)
                ) / 2f
            val taper = if (stroke.settings.kind == BrushKind.DIP_PEN_SOFT) {
                val fadeDistance = (points.size / 5f).coerceAtLeast(2f)
                val startFade = ((index - 1) / fadeDistance).coerceIn(0.18f, 1f)
                val endFade = ((points.lastIndex - index) / fadeDistance).coerceIn(0.18f, 1f)
                min(startFade, endFade)
            } else {
                1f
            }
            strokePaint.strokeWidth = baseWidth * pressureScale * taper
            canvas.drawLine(start.x, start.y, end.x, end.y, strokePaint)
        }
        strokePaint.xfermode = null
    }


    private fun drawAirbrush(
        canvas: Canvas,
        points: List<StrokePoint>,
        settings: BrushSettings
    ) {
        if (points.isEmpty()) return
        strokePaint.reset()
        strokePaint.isAntiAlias = true
        strokePaint.style = Paint.Style.FILL
        val color = settings.colorArgb
        val centerColor = android.graphics.Color.argb(
            (android.graphics.Color.alpha(color) * settings.opacity * 0.58f).toInt().coerceIn(0, 255),
            android.graphics.Color.red(color),
            android.graphics.Color.green(color),
            android.graphics.Color.blue(color)
        )
        val edgeColor = android.graphics.Color.argb(
            0,
            android.graphics.Color.red(color),
            android.graphics.Color.green(color),
            android.graphics.Color.blue(color)
        )

        fun stamp(x: Float, y: Float, radius: Float) {
            val safeRadius = radius.coerceAtLeast(1f)
            strokePaint.shader = RadialGradient(
                x, y, safeRadius, centerColor, edgeColor, Shader.TileMode.CLAMP
            )
            canvas.drawCircle(x, y, safeRadius, strokePaint)
        }

        if (points.size == 1) {
            stamp(
                points[0].x, points[0].y,
                settings.sizeDp * points[0].widthScale(settings.pressureEnabled) * 0.85f
            )
        } else {
            for (index in 1 until points.size) {
                val start = points[index - 1]
                val end = points[index]
                val distance = hypot(end.x - start.x, end.y - start.y)
                val pressure = (
                    start.widthScale(settings.pressureEnabled) +
                        end.widthScale(settings.pressureEnabled)
                    ) / 2f
                val radius = settings.sizeDp * pressure * 0.85f
                val steps = (distance / (radius * 0.22f).coerceAtLeast(1.5f))
                    .toInt().coerceIn(1, 24)
                for (step in 0..steps) {
                    val fraction = step.toFloat() / steps
                    stamp(
                        start.x + (end.x - start.x) * fraction,
                        start.y + (end.y - start.y) * fraction,
                        radius
                    )
                }
            }
        }
        strokePaint.shader = null
        strokePaint.xfermode = null
    }

    private fun updateViewportGesture(event: MotionEvent) {
        if (event.pointerCount < 2) return
        val newDistance = pointerDistance(event)
        val focus = pointerFocus(event)
        val anchor = viewToDocument(previousFocusX, previousFocusY)

        if (previousGestureDistance > 0f && newDistance > 0f) {
            val ratio = newDistance / previousGestureDistance
            zoom = (zoom * ratio).coerceIn(0.25f, 6f)
        }

        val angle = pointerAngle(event)
        val angleDelta = normalizeDegrees(angle - previousGestureAngle)
        rotationDegrees = normalizeDegrees(rotationDegrees + angleDelta)

        val newScale = documentScale()
        val radians = Math.toRadians(rotationDegrees.toDouble())
        val vectorX = (anchor.first - canvasWidth / 2f) * newScale
        val vectorY = (anchor.second - canvasHeight / 2f) * newScale
        val rotatedX = vectorX * cos(radians).toFloat() - vectorY * sin(radians).toFloat()
        val rotatedY = vectorX * sin(radians).toFloat() + vectorY * cos(radians).toFloat()
        val viewCenterX = focus.first - rotatedX
        val viewCenterY = focus.second - rotatedY
        panX = viewCenterX - width / 2f
        panY = viewCenterY - height / 2f

        previousGestureDistance = newDistance
        previousGestureAngle = angle
        previousFocusX = focus.first
        previousFocusY = focus.second
        postInvalidateOnAnimation()
        onViewportChanged?.invoke(zoomPercent(), rotationDegrees)
    }

    private fun pointerDistance(event: MotionEvent): Float {
        if (event.pointerCount < 2) return 0f
        val dx = event.getX(0) - event.getX(1)
        val dy = event.getY(0) - event.getY(1)
        return hypot(dx, dy)
    }

    private fun pointerFocus(event: MotionEvent): Pair<Float, Float> =
        ((event.getX(0) + event.getX(1)) / 2f) to
            ((event.getY(0) + event.getY(1)) / 2f)

    private fun pointerAngle(event: MotionEvent): Float {
        if (event.pointerCount < 2) return 0f
        return Math.toDegrees(
            atan2(
                (event.getY(1) - event.getY(0)).toDouble(),
                (event.getX(1) - event.getX(0)).toDouble()
            )
        ).toFloat()
    }

    private fun pointerAngleExcluding(event: MotionEvent, excluded: Int): Float {
        val indices = (0 until event.pointerCount).filter { it != excluded }
        if (indices.size < 2) return 0f
        return Math.toDegrees(
            atan2(
                (event.getY(indices[1]) - event.getY(indices[0])).toDouble(),
                (event.getX(indices[1]) - event.getX(indices[0])).toDouble()
            )
        ).toFloat()
    }

    private fun normalizeDegrees(value: Float): Float {
        var result = value % 360f
        if (result > 180f) result -= 360f
        if (result < -180f) result += 360f
        return result
    }

    private fun pointerDistanceExcluding(event: MotionEvent, excluded: Int): Float {
        val indices = (0 until event.pointerCount).filter { it != excluded }
        if (indices.size < 2) return 0f
        val dx = event.getX(indices[0]) - event.getX(indices[1])
        val dy = event.getY(indices[0]) - event.getY(indices[1])
        return hypot(dx, dy)
    }

    private fun pointerFocusExcluding(event: MotionEvent, excluded: Int): Pair<Float, Float> {
        val indices = (0 until event.pointerCount).filter { it != excluded }
        if (indices.isEmpty()) return 0f to 0f
        val x = indices.map { event.getX(it) }.average().toFloat()
        val y = indices.map { event.getY(it) }.average().toFloat()
        return x to y
    }

    private fun dp(value: Float): Float = value * density

    companion object {
        fun readDocumentDimensions(file: File): Pair<Int, Int>? {
            if (!file.exists() || file.length() < 16L) return null
            return try {
                DataInputStream(BufferedInputStream(FileInputStream(file))).use { input ->
                    require(input.readInt() == FILE_MAGIC)
                    val version = input.readInt()
                    require(version in 1..FILE_VERSION)
                    val width = input.readInt()
                    val height = input.readInt()
                    require(width in 256..4096 && height in 256..4096)
                    width to height
                }
            } catch (_: Exception) {
                null
            }
        }

        private const val FILE_MAGIC = 0x42505054
        private const val FILE_VERSION = 7
        private const val MAX_LAYERS = 9
        private const val MAX_SELECTION_SNAPSHOTS = 512
        private const val MAX_SELECTION_SNAPSHOT_BYTES = 25 * 1024 * 1024
        private const val MAX_SELECTION_SNAPSHOT_TOTAL_BYTES = 48 * 1024 * 1024
        private const val MAX_IMAGE_BYTES = 25 * 1024 * 1024
        private const val MAX_FLOOD_FILL_PIXELS = 6_000_000
        private const val MAX_STROKES_PER_LAYER = 50_000
        private const val MAX_POINTS_PER_STROKE = 250_000
    }
}

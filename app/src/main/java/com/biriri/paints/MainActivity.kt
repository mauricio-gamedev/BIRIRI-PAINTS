package com.biriri.paints

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.MenuItem
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.SeekBar
import android.widget.Space
import android.widget.TextView
import android.widget.Toast
import com.biriri.paints.engine.BrushKind
import com.biriri.paints.engine.BrushSettings
import com.biriri.paints.engine.DrawingSurfaceView
import java.io.File
import java.io.OutputStream

class MainActivity : Activity() {
    private val bg = Color.BLACK
    private val panel = Color.rgb(13, 9, 20)
    private val elevatedPanel = Color.rgb(22, 16, 32)
    private val selectedPanel = Color.rgb(42, 27, 62)
    private val divider = Color.rgb(54, 39, 72)
    private val accent = Color.rgb(149, 101, 234)
    private val accentBright = Color.rgb(204, 181, 255)
    private val primaryText = Color.rgb(244, 239, 250)
    private val muted = Color.rgb(155, 144, 168)
    private val paper = Color.rgb(255, 253, 255)

    private val palette = mutableListOf(
        Color.rgb(23, 18, 31),
        Color.rgb(124, 58, 237),
        Color.rgb(179, 107, 232),
        Color.rgb(228, 91, 147),
        Color.rgb(57, 120, 212),
        Color.rgb(32, 162, 124),
        Color.rgb(240, 169, 59),
        Color.WHITE
    )

    private var projectName = "Meu desenho"
    private var selectedColor = palette.first()
    private var brushSize = 8f
    private var brushOpacity = 1f
    private var pressureEnabled = false
    private var stabilizer = 18f
    private var brushKind = BrushKind.PEN
    private var selectedTool = DrawingSurfaceView.Tool.BRUSH

    private var drawingSurface: DrawingSurfaceView? = null
    private var zoomLabel: TextView? = null
    private var layerSummary: TextView? = null
    private var sizeValue: TextView? = null
    private var opacityValue: TextView? = null
    private var stabilizerValue: TextView? = null
    private var presetButtons = mutableMapOf<BrushKind, TextView>()
    private var toolButtons = mutableMapOf<DrawingSurfaceView.Tool, TextView>()
    private var colorSwatches = mutableListOf<Pair<View, Int>>()
    private var pendingExportBitmap: Bitmap? = null

    private val autoSaveFile: File
        get() = File(filesDir, "workspace/last-project.bpaint")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
        projectName = getSharedPreferences("biriri-settings", MODE_PRIVATE)
            .getString("project-name", "Meu desenho") ?: "Meu desenho"
        setContentView(buildStudio())
        hideSystemBars()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onPause() {
        saveProject(silent = true)
        super.onPause()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_EXPORT && resultCode == Activity.RESULT_OK) {
            val uri = data?.data ?: return
            val bitmap = pendingExportBitmap ?: return
            try {
                contentResolver.openOutputStream(uri)?.use { output ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
                }
                Toast.makeText(this, "PNG exportado.", Toast.LENGTH_SHORT).show()
            } catch (error: Exception) {
                Toast.makeText(this, "Falha ao exportar: ${error.localizedMessage}", Toast.LENGTH_LONG).show()
            } finally {
                bitmap.recycle()
                pendingExportBitmap = null
            }
        } else {
            pendingExportBitmap?.recycle()
            pendingExportBitmap = null
        }
    }

    private fun hideSystemBars() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.let { controller ->
                controller.hide(
                    WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars()
                )
                controller.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                )
        }
    }

    private fun buildStudio(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(9), dp(7), dp(9), dp(8))
        }

        root.addView(buildHeader(), LinearLayout.LayoutParams(-1, dp(47)))
        root.addView(buildToolSelector(), LinearLayout.LayoutParams(-1, dp(46)).apply {
            topMargin = dp(7)
        })

        val canvasFrame = FrameLayout(this).apply {
            background = rounded(elevatedPanel, dp(12), divider, dp(1))
            setPadding(dp(3), dp(3), dp(3), dp(3))
        }
        val surface = DrawingSurfaceView(this, paper).apply {
            brushSettings = currentBrushSettings()
            selectedTool = this@MainActivity.selectedTool
            onDocumentChanged = { refreshDocumentStatus() }
            onViewportChanged = { zoom -> zoomLabel?.text = "${zoom}%" }
            contentDescription = "Tela de desenho. Use um dedo para desenhar e dois dedos para mover e ampliar."
        }
        drawingSurface = surface
        canvasFrame.addView(surface, FrameLayout.LayoutParams(-1, -1))
        val autoSave = autoSaveFile
        if (autoSave.exists() && surface.loadDocument(autoSave)) {
            Toast.makeText(this, "Último projeto restaurado.", Toast.LENGTH_SHORT).show()
        }
        root.addView(canvasFrame, LinearLayout.LayoutParams(-1, 0, 1f).apply {
            topMargin = dp(7)
            bottomMargin = dp(7)
        })

        root.addView(buildBrushDock(), LinearLayout.LayoutParams(-1, -2))
        refreshToolButtons()
        refreshPresetButtons()
        refreshDocumentStatus()
        return root
    }

    private fun buildHeader(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        row.addView(iconButton("‹", "Voltar") {
            showEditorMenu(it)
        }, LinearLayout.LayoutParams(dp(38), dp(39)))

        val titleColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), 0, 0, 0)
            setOnClickListener { editProjectName() }
        }
        titleColumn.addView(text("BIRIRI PAINTS", 11f, primaryText, true, true))
        titleColumn.addView(text(projectName, 9f, muted, false, false).also {
            it.id = TITLE_VIEW_ID
            it.contentDescription = "Nome do projeto. Toque para editar."
        })
        row.addView(titleColumn, LinearLayout.LayoutParams(0, dp(42), 1f))

        row.addView(iconButton("↶", "Desfazer") { drawingSurface?.undo() })
        row.addView(iconButton("↷", "Refazer") { drawingSurface?.redo() })
        row.addView(iconButton("▤", "Camadas") { showLayersDialog() })
        row.addView(iconButton("⋯", "Mais opções") { showEditorMenu(it) })
        return row
    }

    private fun buildToolSelector(): View {
        val scroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            clipToPadding = false
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        addTool(row, DrawingSurfaceView.Tool.BRUSH, "✎", "Pincel")
        addTool(row, DrawingSurfaceView.Tool.ERASER, "⌫", "Borracha")
        addTool(row, DrawingSurfaceView.Tool.LINE, "／", "Linha")
        addTool(row, DrawingSurfaceView.Tool.RECTANGLE, "□", "Quadro")
        addTool(row, DrawingSurfaceView.Tool.ELLIPSE, "○", "Elipse")
        scroll.addView(row)
        return scroll
    }

    private fun addTool(
        row: LinearLayout,
        tool: DrawingSurfaceView.Tool,
        glyph: String,
        name: String
    ) {
        val chip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = rounded(
                if (selectedTool == tool) selectedPanel else panel,
                dp(10),
                if (selectedTool == tool) accent else divider,
                dp(1)
            )
            setPadding(dp(11), 0, dp(11), 0)
            contentDescription = name
            setOnClickListener {
                selectedTool = tool
                drawingSurface?.selectedTool = tool
                refreshToolButtons()
            }
        }
        val icon = text(glyph, 17f, if (selectedTool == tool) accentBright else primaryText, true, false)
        chip.addView(icon)
        chip.addView(text(name, 10f, if (selectedTool == tool) accentBright else primaryText, true, false).apply {
            setPadding(dp(6), 0, 0, 0)
        })
        row.addView(chip, LinearLayout.LayoutParams(-2, dp(37)).apply {
            rightMargin = dp(6)
        })
        toolButtons[tool] = chip.getChildAt(0) as TextView
    }

    private fun buildBrushDock(): View {
        val dock = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(panel, dp(14), divider, dp(1))
            setPadding(dp(11), dp(8), dp(11), dp(8))
        }

        val presets = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        presets.addView(text("PINCEL", 9f, muted, true, true))
        presets.addView(Space(this), LinearLayout.LayoutParams(0, 1, 1f))
        addPreset(presets, BrushKind.PEN, "Caneta")
        addPreset(presets, BrushKind.PENCIL, "Lápis")
        addPreset(presets, BrushKind.MARKER, "Marcador")
        dock.addView(presets, LinearLayout.LayoutParams(-1, dp(32)))

        val sizeRow = buildSliderRow("TAMANHO", brushSize.toInt().toString(), 1, 120, brushSize.toInt()) { value ->
            brushSize = value.toFloat()
            sizeValue?.text = brushSize.toInt().toString()
            applyBrushSettings()
        }
        sizeValue = sizeRow.second
        dock.addView(sizeRow.first, LinearLayout.LayoutParams(-1, dp(43)))

        val opacityRow = buildSliderRow("OPACIDADE", "100%", 5, 100, 100) { value ->
            brushOpacity = value / 100f
            opacityValue?.text = "${(brushOpacity * 100).toInt()}%"
            applyBrushSettings()
        }
        opacityValue = opacityRow.second
        dock.addView(opacityRow.first, LinearLayout.LayoutParams(-1, dp(43)))

        val stabilizerRow = buildSliderRow("ESTABILIZADOR", stabilizer.toInt().toString(), 0, 100, stabilizer.toInt()) { value ->
            stabilizer = value.toFloat()
            stabilizerValue?.text = value.toString()
            applyBrushSettings()
        }
        stabilizerValue = stabilizerRow.second
        dock.addView(stabilizerRow.first, LinearLayout.LayoutParams(-1, dp(43)))

        val colors = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        colors.addView(text("COR", 9f, muted, true, true))
        val colorScroller = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(buildColorSwatches())
        }
        colors.addView(colorScroller, LinearLayout.LayoutParams(0, dp(35), 1f).apply {
            leftMargin = dp(9)
        })
        colors.addView(iconButton("+", "Escolher outra cor") { showCustomColorDialog() },
            LinearLayout.LayoutParams(dp(34), dp(34)))
        dock.addView(colors, LinearLayout.LayoutParams(-1, dp(35)))

        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        footer.addView(text("ZOOM", 8f, muted, true, true))
        zoomLabel = text("100%", 9f, primaryText, true, false).also {
            it.setPadding(dp(5), 0, dp(8), 0)
        }
        footer.addView(zoomLabel)
        footer.addView(iconButton(if (pressureEnabled) "P ON" else "P OFF", "Alternar pressão da caneta") {
            pressureEnabled = !pressureEnabled
            (it as TextView).text = if (pressureEnabled) "P ON" else "P OFF"
            applyBrushSettings()
        }, LinearLayout.LayoutParams(dp(58), dp(30)))
        footer.addView(iconButton("1:1", "Centralizar tela") { drawingSurface?.resetViewport() },
            LinearLayout.LayoutParams(dp(43), dp(30)).apply { leftMargin = dp(4) })
        footer.addView(Space(this), LinearLayout.LayoutParams(0, 1, 1f))
        layerSummary = text("1 camada", 8f, muted, false, false)
        footer.addView(layerSummary)
        footer.addView(iconButton("Salvar", "Salvar projeto") { saveProject(silent = false) },
            LinearLayout.LayoutParams(dp(63), dp(31)).apply { leftMargin = dp(5) })
        footer.addView(iconButton("PNG", "Exportar PNG") { beginPngExport() },
            LinearLayout.LayoutParams(dp(51), dp(31)).apply { leftMargin = dp(5) })
        dock.addView(footer, LinearLayout.LayoutParams(-1, dp(34)).apply {
            topMargin = dp(4)
        })
        return dock
    }

    private fun addPreset(row: LinearLayout, kind: BrushKind, name: String) {
        val button = text(name, 9f, if (brushKind == kind) accentBright else primaryText, true, false).apply {
            gravity = Gravity.CENTER
            background = rounded(
                if (brushKind == kind) selectedPanel else elevatedPanel,
                dp(8),
                if (brushKind == kind) accent else divider,
                dp(1)
            )
            setPadding(dp(8), 0, dp(8), 0)
            setOnClickListener {
                brushKind = kind
                refreshPresetButtons()
                applyBrushSettings()
            }
        }
        row.addView(button, LinearLayout.LayoutParams(-2, dp(27)).apply {
            leftMargin = dp(4)
        })
        presetButtons[kind] = button
    }

    private fun buildSliderRow(
        title: String,
        initialValue: String,
        minValue: Int,
        maxValue: Int,
        initialProgress: Int,
        onChange: (Int) -> Unit
    ): Pair<View, TextView> {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        row.addView(text(title, 8f, muted, true, true), LinearLayout.LayoutParams(dp(83), -2))
        val seek = SeekBar(this).apply {
            max = maxValue - minValue
            progress = (initialProgress - minValue).coerceIn(0, max)
            progressTintList = ColorStateList.valueOf(accent)
            thumbTintList = ColorStateList.valueOf(accentBright)
            progressBackgroundTintList = ColorStateList.valueOf(divider)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    onChange(progress + minValue)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
        }
        row.addView(seek, LinearLayout.LayoutParams(0, dp(34), 1f))
        val value = text(initialValue, 9f, primaryText, true, false).apply {
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
        }
        row.addView(value, LinearLayout.LayoutParams(dp(38), -2))
        return row to value
    }

    private fun buildColorSwatches(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        colorSwatches.clear()
        palette.forEach { color ->
            val swatch = View(this).apply {
                background = swatchBackground(color, color == selectedColor)
                contentDescription = "Selecionar cor"
                setOnClickListener {
                    selectedColor = color
                    refreshColorSwatches()
                    applyBrushSettings()
                }
            }
            row.addView(swatch, LinearLayout.LayoutParams(dp(24), dp(24)).apply {
                rightMargin = dp(7)
            })
            colorSwatches.add(swatch to color)
        }
        return row
    }

    private fun iconButton(glyph: String, description: String, action: (View) -> Unit): TextView {
        return text(glyph, if (glyph.length > 2) 9f else 17f, primaryText, true, false).apply {
            gravity = Gravity.CENTER
            background = rounded(elevatedPanel, dp(9), divider, dp(1))
            contentDescription = description
            isClickable = true
            isFocusable = true
            setOnClickListener { action(it) }
            if (glyph.length <= 2) layoutParams = LinearLayout.LayoutParams(dp(37), dp(37)).apply {
                leftMargin = dp(4)
            }
        }
    }

    private fun text(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean,
        mono: Boolean
    ): TextView = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        typeface = if (mono) Typeface.MONOSPACE else Typeface.DEFAULT
        if (bold) setTypeface(typeface, Typeface.BOLD)
        gravity = Gravity.CENTER_VERTICAL
        maxLines = 1
    }

    private fun rounded(
        color: Int,
        radius: Int,
        strokeColor: Int? = null,
        strokeWidth: Int = 0
    ) = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        if (strokeColor != null && strokeWidth > 0) setStroke(dp(strokeWidth), strokeColor)
    }

    private fun swatchBackground(color: Int, selected: Boolean) = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(color)
        setStroke(dp(if (selected) 3 else 1), if (selected) accentBright else divider)
    }

    private fun refreshToolButtons() {
        toolButtons.forEach { (tool, view) ->
            val parent = view.parent as? LinearLayout ?: return@forEach
            val selected = selectedTool == tool
            parent.background = rounded(
                if (selected) selectedPanel else panel,
                dp(10),
                if (selected) accent else divider,
                dp(1)
            )
            view.setTextColor(if (selected) accentBright else primaryText)
            for (i in 1 until parent.childCount) {
                (parent.getChildAt(i) as? TextView)?.setTextColor(if (selected) accentBright else primaryText)
            }
        }
    }

    private fun refreshPresetButtons() {
        presetButtons.forEach { (kind, view) ->
            val selected = brushKind == kind
            view.setTextColor(if (selected) accentBright else primaryText)
            view.background = rounded(
                if (selected) selectedPanel else elevatedPanel,
                dp(8),
                if (selected) accent else divider,
                dp(1)
            )
        }
    }

    private fun refreshColorSwatches() {
        colorSwatches.forEach { (view, color) ->
            view.background = swatchBackground(color, color == selectedColor)
        }
    }

    private fun currentBrushSettings() = BrushSettings(
        sizeDp = brushSize,
        colorArgb = selectedColor,
        opacity = brushOpacity,
        pressureEnabled = pressureEnabled,
        stabilizer = stabilizer,
        kind = brushKind
    )

    private fun applyBrushSettings() {
        drawingSurface?.brushSettings = currentBrushSettings()
    }

    private fun refreshDocumentStatus() {
        val count = drawingSurface?.layerInfo()?.size ?: 1
        layerSummary?.text = "$count camadas"
    }

    private fun showLayersDialog() {
        val surface = drawingSurface ?: return
        lateinit var dialog: AlertDialog
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(10), dp(16), dp(6))
            background = GradientDrawable().apply {
                setColor(panel)
                cornerRadius = dp(16).toFloat()
            }
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(text("ORGANIZAÇÃO DO DESENHO", 9f, muted, true, true),
            LinearLayout.LayoutParams(0, dp(35), 1f))
        header.addView(iconButton("+", "Adicionar camada") {
            dialog.dismiss()
            if (surface.layerInfo().size >= 8) {
                Toast.makeText(this, "Limite de 8 camadas nesta versão.", Toast.LENGTH_SHORT).show()
            } else {
                surface.addLayer()
            }
            refreshDocumentStatus()
            showLayersDialog()
        }, LinearLayout.LayoutParams(dp(35), dp(35)))
        content.addView(header)

        surface.layerInfo().forEach { layer ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = rounded(
                    if (layer.isCurrent) selectedPanel else elevatedPanel,
                    dp(9),
                    if (layer.isCurrent) accent else divider,
                    dp(1)
                )
                setPadding(dp(6), dp(3), dp(4), dp(3))
                setOnClickListener {
                    dialog.dismiss()
                    surface.selectLayer(layer.id)
                    showLayersDialog()
                }
                setOnLongClickListener {
                    dialog.dismiss()
                    renameLayer(layer.id, layer.name)
                    true
                }
            }
            row.addView(text(if (layer.visible) "◉" else "○", 15f, accentBright, true, false).apply {
                gravity = Gravity.CENTER
                setOnClickListener {
                    dialog.dismiss()
                    surface.toggleLayerVisibility(layer.id)
                    showLayersDialog()
                }
            }, LinearLayout.LayoutParams(dp(30), dp(35)))
            row.addView(text(layer.name, 10f, primaryText, layer.isCurrent, false),
                LinearLayout.LayoutParams(0, dp(35), 1f))
            row.addView(dialogAction("↑") {
                dialog.dismiss()
                surface.moveLayer(layer.id, 1)
                showLayersDialog()
            })
            row.addView(dialogAction("↓") {
                dialog.dismiss()
                surface.moveLayer(layer.id, -1)
                showLayersDialog()
            })
            row.addView(dialogAction(if (layer.locked) "L" else "U") {
                dialog.dismiss()
                surface.toggleLayerLock(layer.id)
                showLayersDialog()
            })
            content.addView(row, LinearLayout.LayoutParams(-1, dp(43)).apply {
                topMargin = dp(5)
            })
        }

        content.addView(text("OPACIDADE DA CAMADA ATIVA", 8f, muted, true, true).apply {
            setPadding(0, dp(10), 0, 0)
        })
        val current = surface.layerInfo().firstOrNull { it.isCurrent }
        val opacity = SeekBar(this).apply {
            max = 100
            progress = ((current?.opacity ?: 1f) * 100).toInt()
            progressTintList = ColorStateList.valueOf(accent)
            thumbTintList = ColorStateList.valueOf(accentBright)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    current?.let { surface.setLayerOpacity(it.id, progress / 100f) }
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
        }
        content.addView(opacity)

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        actions.addView(dialogAction("Duplicar") {
            dialog.dismiss()
            if (surface.layerInfo().size >= 8) {
                Toast.makeText(this, "Limite de 8 camadas nesta versão.", Toast.LENGTH_SHORT).show()
            } else {
                surface.duplicateCurrentLayer()
            }
            refreshDocumentStatus()
            showLayersDialog()
        }, LinearLayout.LayoutParams(0, dp(37), 1f))
        actions.addView(dialogAction("Excluir") {
            dialog.dismiss()
            surface.deleteCurrentLayer()
            refreshDocumentStatus()
            showLayersDialog()
        }, LinearLayout.LayoutParams(0, dp(37), 1f).apply { leftMargin = dp(6) })
        content.addView(actions, LinearLayout.LayoutParams(-1, dp(43)).apply {
            topMargin = dp(8)
        })

        dialog = AlertDialog.Builder(this)
            .setTitle("Camadas")
            .setView(content)
            .setPositiveButton("Concluir", null)
            .create()
        dialog.show()
    }

    private fun dialogAction(value: String, action: () -> Unit): TextView {
        return text(value, 9f, primaryText, true, false).apply {
            gravity = Gravity.CENTER
            background = rounded(selectedPanel, dp(8), divider, dp(1))
            setOnClickListener { action() }
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(32)).apply {
                leftMargin = dp(3)
            }
        }
    }

    private fun renameLayer(id: Int, initialName: String) {
        val edit = EditText(this).apply {
            setText(initialName)
            setTextColor(primaryText)
            setPadding(dp(14), dp(9), dp(14), dp(9))
        }
        AlertDialog.Builder(this)
            .setTitle("Renomear camada")
            .setView(edit)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Salvar") { _, _ ->
                drawingSurface?.renameLayer(id, edit.text.toString())
                showLayersDialog()
            }
            .show()
    }

    private fun showCustomColorDialog() {
        val input = EditText(this).apply {
            setText(String.format("#%06X", 0xFFFFFF and selectedColor))
            setTextColor(primaryText)
            hint = "#RRGGBB"
        }
        AlertDialog.Builder(this)
            .setTitle("Cor personalizada")
            .setMessage("Digite uma cor hexadecimal.")
            .setView(input)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Aplicar") { _, _ ->
                try {
                    selectedColor = Color.parseColor(input.text.toString().trim())
                    if (!palette.contains(selectedColor)) palette.add(0, selectedColor)
                    refreshColorSwatches()
                    applyBrushSettings()
                } catch (_: IllegalArgumentException) {
                    Toast.makeText(this, "Código de cor inválido.", Toast.LENGTH_SHORT).show()
                }
            }
            .show()
    }

    private fun showEditorMenu(anchor: View) {
        val menu = PopupMenu(this, anchor)
        menu.menu.add("Salvar projeto")
        menu.menu.add("Exportar PNG")
        menu.menu.add("Nome do projeto")
        menu.menu.add("Centralizar canvas")
        menu.setOnMenuItemClickListener { item: MenuItem ->
            when (item.title.toString()) {
                "Salvar projeto" -> saveProject(silent = false)
                "Exportar PNG" -> beginPngExport()
                "Nome do projeto" -> editProjectName()
                "Centralizar canvas" -> drawingSurface?.resetViewport()
            }
            true
        }
        menu.show()
    }

    private fun editProjectName() {
        val edit = EditText(this).apply {
            setText(projectName)
            setTextColor(primaryText)
            hint = "Nome do projeto"
        }
        AlertDialog.Builder(this)
            .setTitle("Nome do projeto")
            .setView(edit)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Salvar") { _, _ ->
                projectName = edit.text.toString().trim().ifBlank { "Meu desenho" }
                getSharedPreferences("biriri-settings", MODE_PRIVATE).edit()
                    .putString("project-name", projectName).apply()
                saveProject(silent = true)
                recreate()
            }
            .show()
    }

    private fun saveProject(silent: Boolean) {
        try {
            drawingSurface?.saveDocument(autoSaveFile)
            if (!silent) Toast.makeText(this, "Projeto salvo neste aparelho.", Toast.LENGTH_SHORT).show()
        } catch (error: Exception) {
            Toast.makeText(this, "Não foi possível salvar: ${error.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    private fun beginPngExport() {
        val surface = drawingSurface ?: return
        saveProject(silent = true)
        pendingExportBitmap = surface.exportBitmap()
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/png"
            putExtra(Intent.EXTRA_TITLE, "${projectName.replace(' ', '_')}.png")
        }
        try {
            startActivityForResult(intent, REQUEST_EXPORT)
        } catch (_: Exception) {
            pendingExportBitmap?.recycle()
            pendingExportBitmap = null
            Toast.makeText(this, "Não foi possível abrir o seletor de arquivos.", Toast.LENGTH_LONG).show()
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt().coerceAtLeast(1)

    companion object {
        private const val REQUEST_EXPORT = 4102
        private const val TITLE_VIEW_ID = 0xB171
    }
}

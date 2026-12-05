package com.biriri.paints

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Space
import android.widget.Switch
import android.widget.TextView
import com.biriri.paints.engine.BrushSettings
import com.biriri.paints.engine.DrawingSurfaceView

class MainActivity : Activity() {
    private val bg = Color.BLACK
    private val panel = Color.rgb(13, 9, 20)
    private val selectedPanel = Color.rgb(33, 20, 50)
    private val divider = Color.rgb(48, 35, 63)
    private val accent = Color.rgb(149, 101, 234)
    private val accentBright = Color.rgb(197, 168, 255)
    private val primaryTextColor = Color.rgb(244, 239, 250)
    private val muted = Color.rgb(155, 144, 168)
    private val paper = Color.rgb(255, 253, 255)

    private val palette = listOf(
        Color.rgb(23, 18, 31),
        Color.rgb(124, 58, 237),
        Color.rgb(179, 107, 232),
        Color.rgb(228, 91, 147),
        Color.rgb(57, 120, 212),
        Color.rgb(32, 162, 124),
        Color.rgb(240, 169, 59),
        Color.WHITE
    )

    private var selectedColor = palette.first()
    private var brushSize = 8f
    private var brushOpacity = 1f
    private var pressureEnabled = false
    private var selectedTool = DrawingSurfaceView.Tool.BRUSH
    private var drawingSurface: DrawingSurfaceView? = null
    private var brushChip: TextView? = null
    private var eraserChip: TextView? = null
    private var sizeValue: TextView? = null
    private var opacityValue: TextView? = null
    private val colorSwatches = mutableListOf<Pair<View, Int>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
        setContentView(buildStudio())
        hideSystemBars()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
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
            gravity = Gravity.TOP
            setBackgroundColor(bg)
            setPadding(dp(12), dp(8), dp(12), dp(9))
        }
        root.addView(buildTopBar(), LinearLayout.LayoutParams(-1, dp(46)))

        val tools = buildToolStrip()
        root.addView(tools, LinearLayout.LayoutParams(-1, dp(39)).apply {
            topMargin = dp(8)
        })

        val canvasFrame = FrameLayout(this).apply {
            background = rounded(panel, dp(15), divider, dp(1))
            setPadding(dp(5), dp(5), dp(5), dp(5))
        }
        val surface = DrawingSurfaceView(this, paper).apply {
            brushSettings = currentBrushSettings()
            selectedTool = this@MainActivity.selectedTool
            contentDescription = "Tela de desenho"
        }
        drawingSurface = surface
        canvasFrame.addView(surface, FrameLayout.LayoutParams(-1, -1))
        root.addView(canvasFrame, LinearLayout.LayoutParams(-1, 0, 1f).apply {
            topMargin = dp(8)
            bottomMargin = dp(8)
        })
        root.addView(buildBrushPanel(), LinearLayout.LayoutParams(-1, -2))
        return root
    }

    private fun buildTopBar(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = TextView(this).apply {
            text = "BP"
            textSize = 13f
            typeface = Typeface.MONOSPACE
            setTextColor(bg)
            gravity = Gravity.CENTER
            background = rounded(accent, dp(10))
            layoutParams = LinearLayout.LayoutParams(dp(34), dp(34))
        }
        row.addView(brand)

        val titleColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(9), 0, 0, 0)
        }
        titleColumn.addView(label("BIRIRI PAINTS", 12f, primaryTextColor, true, true))
        titleColumn.addView(label("DRAW STUDIO", 8f, muted, false, false))
        row.addView(titleColumn, LinearLayout.LayoutParams(0, dp(40), 1f))
        row.addView(actionButton("DESFAZER") { drawingSurface?.undo() })
        row.addView(actionButton("REFAZER") { drawingSurface?.redo() },
            LinearLayout.LayoutParams(dp(60), dp(35)).apply { leftMargin = dp(6) })
        return row
    }

    private fun buildToolStrip(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        brushChip = toolChip("PINCEL", selectedTool == DrawingSurfaceView.Tool.BRUSH) {
            selectedTool = DrawingSurfaceView.Tool.BRUSH
            applySettings()
            refreshToolChips()
        }
        eraserChip = toolChip("BORRACHA", selectedTool == DrawingSurfaceView.Tool.ERASER) {
            selectedTool = DrawingSurfaceView.Tool.ERASER
            applySettings()
            refreshToolChips()
        }
        row.addView(brushChip, LinearLayout.LayoutParams(dp(105), dp(36)))
        row.addView(eraserChip, LinearLayout.LayoutParams(dp(112), dp(36)).apply {
            leftMargin = dp(7)
        })
        return row
    }

    private fun buildBrushPanel(): View {
        val panelView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(9), dp(12), dp(9))
            background = rounded(panel, dp(15), divider, dp(1))
        }

        val sizeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        sizeRow.addView(label("ESPESSURA", 9f, muted, true, true))
        sizeRow.addView(Space(this), LinearLayout.LayoutParams(0, 1, 1f))
        sizeValue = label("${brushSize.toInt()} dp", 11f, primaryTextColor, true, false)
        sizeRow.addView(sizeValue)
        panelView.addView(sizeRow)

        val sizeSeek = SeekBar(this).apply {
            max = 95
            progress = (brushSize.toInt() - 1).coerceIn(0, 95)
            tintSeekbar(this)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    brushSize = (progress + 1).toFloat()
                    sizeValue?.text = "${brushSize.toInt()} dp"
                    applySettings()
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
        }
        panelView.addView(sizeSeek, LinearLayout.LayoutParams(-1, dp(29)))

        val opacityRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        opacityRow.addView(label("OPACIDADE", 9f, muted, true, true))
        opacityRow.addView(Space(this), LinearLayout.LayoutParams(0, 1, 1f))
        opacityValue = label("100%", 11f, primaryTextColor, true, false)
        opacityRow.addView(opacityValue)
        panelView.addView(opacityRow, LinearLayout.LayoutParams(-1, dp(20)).apply {
            topMargin = dp(2)
        })

        val opacitySeek = SeekBar(this).apply {
            max = 100
            progress = 100
            tintSeekbar(this)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    brushOpacity = progress.coerceAtLeast(5) / 100f
                    opacityValue?.text = "${(brushOpacity * 100).toInt()}%"
                    applySettings()
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
        }
        panelView.addView(opacitySeek, LinearLayout.LayoutParams(-1, dp(29)))

        val colorRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        colorRow.addView(label("COR", 9f, muted, true, true))
        val scroller = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(buildColorSwatches())
        }
        colorRow.addView(scroller, LinearLayout.LayoutParams(0, dp(34), 1f).apply {
            leftMargin = dp(10)
        })
        panelView.addView(colorRow, LinearLayout.LayoutParams(-1, dp(34)).apply {
            topMargin = dp(3)
        })

        val pressureRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val pressureText = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(label("PRESSÃO", 10f, primaryTextColor, true, false))
            addView(label("Variação com caneta compatível", 8f, muted, false, false))
        }
        pressureRow.addView(pressureText, LinearLayout.LayoutParams(0, dp(34), 1f))
        val pressureSwitch = Switch(this).apply {
            isChecked = pressureEnabled
            thumbTintList = ColorStateList.valueOf(accentBright)
            trackTintList = ColorStateList.valueOf(accent)
            setOnCheckedChangeListener { _, checked ->
                pressureEnabled = checked
                applySettings()
            }
        }
        pressureRow.addView(pressureSwitch)
        panelView.addView(pressureRow, LinearLayout.LayoutParams(-1, dp(36)).apply {
            topMargin = dp(2)
        })

        return panelView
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
                    applySettings()
                }
            }
            row.addView(swatch, LinearLayout.LayoutParams(dp(25), dp(25)).apply {
                rightMargin = dp(8)
            })
            colorSwatches.add(swatch to color)
        }
        return row
    }

    private fun actionButton(value: String, action: () -> Unit) = TextView(this).apply {
        text = value
        textSize = 8f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(primaryTextColor)
        gravity = Gravity.CENTER
        background = rounded(selectedPanel, dp(9), divider, dp(1))
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(dp(60), dp(35))
    }

    private fun toolChip(value: String, isSelected: Boolean, action: () -> Unit) =
        TextView(this).apply {
            text = value
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(if (isSelected) accentBright else primaryTextColor)
            background = rounded(
                if (isSelected) selectedPanel else panel,
                dp(10),
                if (isSelected) accent else divider,
                dp(1)
            )
            setOnClickListener { action() }
        }

    private fun label(value: String, size: Float, color: Int, bold: Boolean, mono: Boolean) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            typeface = if (mono) Typeface.MONOSPACE else Typeface.DEFAULT
            if (bold) setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER_VERTICAL
        }

    private fun rounded(
        color: Int,
        radiusPx: Int,
        strokeColor: Int? = null,
        strokeWidthPx: Int = 0
    ) = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(color)
        cornerRadius = radiusPx.toFloat()
        if (strokeColor != null && strokeWidthPx > 0) {
            setStroke(strokeWidthPx, strokeColor)
        }
    }

    private fun swatchBackground(color: Int, selected: Boolean) = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(color)
        setStroke(dp(if (selected) 3 else 1), if (selected) accentBright else divider)
    }

    private fun tintSeekbar(seekBar: SeekBar) {
        seekBar.progressTintList = ColorStateList.valueOf(accent)
        seekBar.thumbTintList = ColorStateList.valueOf(accentBright)
        seekBar.progressBackgroundTintList = ColorStateList.valueOf(divider)
    }

    private fun refreshColorSwatches() {
        colorSwatches.forEach { (view, color) ->
            view.background = swatchBackground(color, color == selectedColor)
        }
    }

    private fun refreshToolChips() {
        val brushSelected = selectedTool == DrawingSurfaceView.Tool.BRUSH
        brushChip?.apply {
            setTextColor(if (brushSelected) accentBright else primaryTextColor)
            background = rounded(
                if (brushSelected) selectedPanel else panel,
                dp(10),
                if (brushSelected) accent else divider,
                dp(1)
            )
        }
        eraserChip?.apply {
            val selected = selectedTool == DrawingSurfaceView.Tool.ERASER
            setTextColor(if (selected) accentBright else primaryTextColor)
            background = rounded(
                if (selected) selectedPanel else panel,
                dp(10),
                if (selected) accent else divider,
                dp(1)
            )
        }
    }

    private fun currentBrushSettings() = BrushSettings(
        sizeDp = brushSize,
        colorArgb = selectedColor,
        opacity = brushOpacity,
        pressureEnabled = pressureEnabled
    )

    private fun applySettings() {
        drawingSurface?.let {
            it.brushSettings = currentBrushSettings()
            it.selectedTool = selectedTool
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt().coerceAtLeast(1)
}

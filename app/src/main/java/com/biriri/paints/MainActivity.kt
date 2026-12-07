package com.biriri.paints

import android.app.Activity
import android.app.AlertDialog
import android.content.ContentValues
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Bundle
import android.view.Gravity
import android.view.MenuItem
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.provider.MediaStore
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.Space
import android.widget.TextView
import android.widget.Toast
import com.biriri.paints.engine.BrushKind
import com.biriri.paints.engine.BrushSettings
import com.biriri.paints.engine.DrawingSurfaceView
import com.biriri.paints.engine.LineArtLevels
import com.biriri.paints.engine.LineArtExtractor
import java.io.File
import java.io.IOException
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
    private var canvasWidth = 1800
    private var canvasHeight = 2400
    private var projectTitleView: TextView? = null
    private var selectedColor = palette.first()
    private var brushSize = 8f
    private var brushOpacity = 1f
    private var pressureEnabled = false
    private var stabilizer = 18f
    private var fastStrokeCorrection = 18f
    private var brushKind = BrushKind.PEN
    private var selectedTool = DrawingSurfaceView.Tool.BRUSH

    private var drawingSurface: DrawingSurfaceView? = null
    private var zoomLabel: TextView? = null
    private var layerSummary: TextView? = null
    private var sizeValue: TextView? = null
    private var opacityValue: TextView? = null
    private var stabilizerValue: TextView? = null
    private var fastCorrectionValue: TextView? = null
    private var presetButtons = mutableMapOf<BrushKind, View>()
    private var toolButtons = mutableMapOf<DrawingSurfaceView.Tool, StudioIconView>()
    private val brushPreviewViews = mutableListOf<Pair<BrushKind, BrushPreviewView>>()
    private val brushActiveIndicators = mutableMapOf<BrushKind, TextView>()
    private var colorSwatches = mutableListOf<Pair<View, Int>>()
    private var colorSwatchScroller: HorizontalScrollView? = null
    private var pendingExportBitmap: Bitmap? = null
    private var editorDockContainer: LinearLayout? = null
    private var editorDockBody: LinearLayout? = null
    private var editorDockTitle: TextView? = null
    private var activeEditorDock: String? = null
    private var activeColorPreview: View? = null
    private var activeColorHex: TextView? = null
    private var studioRootFrame: FrameLayout? = null
    private var toolSelectorContainer: View? = null
    private var toolRailToggle: StudioIconView? = null
    private var toolRailExpanded = false
    private var referenceWindow: View? = null
    private var referenceBitmap: Bitmap? = null
    private val referenceImageFile: File
        get() = File(File(filesDir, "references"), "current-reference.webp")

    private val projectsDirectory: File
        get() = File(filesDir, "projects")

    private val autoSaveFile: File
        get() = File(projectsDirectory, safeProjectFileName(projectName) + ".bpaint")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
        projectName = getSharedPreferences("biriri-settings", MODE_PRIVATE)
            .getString("last-project", "Meu desenho") ?: "Meu desenho"
        migrateLegacyProject()
        setContentView(buildGallery())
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

    override fun onBackPressed() {
        if (drawingSurface != null && editorDockContainer?.visibility == View.VISIBLE) {
            hideEditorDock()
            return
        }
        if (drawingSurface != null && toolRailExpanded) {
            setToolRailExpanded(false)
            return
        }
        if (drawingSurface != null) {
            saveProject(silent = true)
            detachReferenceWindow()
            drawingSurface = null
            editorDockContainer = null
            editorDockBody = null
            editorDockTitle = null
            activeEditorDock = null
            setContentView(buildGallery())
            hideSystemBars()
        } else {
            super.onBackPressed()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_IMPORT) {
            if (resultCode == Activity.RESULT_OK) {
                val uri = data?.data
                if (uri == null) {
                    Toast.makeText(this, "O seletor não retornou uma imagem.", Toast.LENGTH_LONG).show()
                } else {
                    val permissionFlags = (data?.flags ?: 0) and Intent.FLAG_GRANT_READ_URI_PERMISSION
                    if (permissionFlags != 0) {
                        runCatching {
                            contentResolver.takePersistableUriPermission(uri, permissionFlags)
                        }
                    }
                    importImageAsLayer(uri)
                }
            }
            return
        }
        if ((requestCode == REQUEST_EXPORT || requestCode == REQUEST_LAYER_EXPORT) &&
            resultCode == Activity.RESULT_OK
        ) {
            val bitmap = pendingExportBitmap
            if (bitmap == null || bitmap.isRecycled) {
                pendingExportBitmap = null
                Toast.makeText(this, "A imagem de exportação não está mais disponível na memória. Gere o PNG novamente.", Toast.LENGTH_LONG).show()
                return
            }
            val uri = data?.data
            if (uri == null) {
                if (!bitmap.isRecycled) bitmap.recycle()
                pendingExportBitmap = null
                Toast.makeText(this, "O destino de exportação não retornou um arquivo.", Toast.LENGTH_LONG).show()
                return
            }
            try {
                val output = contentResolver.openOutputStream(uri, "w")
                    ?: throw IOException("O destino escolhido não permite gravação.")
                output.use { stream ->
                    val written = bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                    if (!written) throw IOException("O codificador PNG não conseguiu gravar a imagem.")
                    stream.flush()
                }
                Toast.makeText(this, "PNG exportado com sucesso.", Toast.LENGTH_SHORT).show()
            } catch (error: Exception) {
                Toast.makeText(
                    this,
                    "Falha ao exportar: ${error.localizedMessage ?: error.javaClass.simpleName}",
                    Toast.LENGTH_LONG
                ).show()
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

    private fun buildGallery(): View {
        val root = FrameLayout(this).apply {
            setBackgroundColor(bg)
            clipChildren = true
        }
        root.addView(
            AnimatedWallpaperView(this).apply { alpha = 0.44f },
            FrameLayout.LayoutParams(-1, -1)
        )
        root.addView(
            View(this).apply {
                background = GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    intArrayOf(
                        0xE9000000.toInt(),
                        0xA6000000.toInt(),
                        0x92090014.toInt(),
                        0xE8000000.toInt()
                    )
                )
            },
            FrameLayout.LayoutParams(-1, -1)
        )
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.TRANSPARENT)
            setPadding(dp(20), dp(22), dp(20), dp(16))
        }

        val brandRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = ImageView(this).apply {
            setImageResource(R.drawable.ic_launcher)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "BIRIRI PAINTS"
        }
        brandRow.addView(brand, LinearLayout.LayoutParams(dp(48), dp(48)))
        val brandTitle = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), 0, 0, 0)
            addView(text("BIRIRI PAINTS", 14f, primaryText, true, true))
            addView(text("ATELIÊ DIGITAL  /  ESTÚDIO DE ILUSTRAÇÃO", 7.5f, muted, false, true))
        }
        brandRow.addView(brandTitle, LinearLayout.LayoutParams(0, -2, 1f))
        brandRow.addView(studioIconButton(StudioIcon.MORE, "Preferências") {
            showPreferencesDialog()
        }, LinearLayout.LayoutParams(dp(44), dp(44)))
        content.addView(brandRow)

        content.addView(text("Seu ateliê digital.", 24f, primaryText, true, false).apply {
            setPadding(0, dp(32), 0, dp(5))
        })
        content.addView(text(
            "Desenhe, experimente e continue de onde parou.",
            12f, 0xFFD3CADF.toInt(), false, false
        ))

        val createCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF392252.toInt(), 0xFF21142F.toInt())
            ).apply {
                cornerRadius = dp(19).toFloat()
                setStroke(dp(1), accent)
            }
            setPadding(dp(18), dp(14), dp(18), dp(14))
            elevation = dp(4).toFloat()
            setOnClickListener { showNewProjectDialog() }
        }
        val createIcon = StudioIconView(this, StudioIcon.ADD, accentBright)
        createCard.addView(createIcon, LinearLayout.LayoutParams(dp(34), dp(34)).apply {
            gravity = Gravity.CENTER
        })
        createCard.addView(text("Novo desenho", 15f, primaryText, true, false).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(5), 0, 0)
        })
        createCard.addView(text("Comece uma nova ilustração  ·  1800 × 2400", 9.5f, 0xFFD2C3E4.toInt(), false, false).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(3), 0, 0)
        })
        content.addView(createCard, LinearLayout.LayoutParams(-1, dp(126)).apply {
            topMargin = dp(22)
        })

        val projectFiles = projectsDirectory.listFiles { file ->
            file.isFile && file.extension.equals("bpaint", ignoreCase = true)
        }?.sortedByDescending { it.lastModified() }.orEmpty()

        val projectsHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(text("SEUS PROJETOS", 9f, 0xFFE1D6F0.toInt(), true, true),
                LinearLayout.LayoutParams(0, dp(30), 1f))
            addView(text("${projectFiles.size} itens", 8f, muted, false, true))
        }
        content.addView(projectsHeader, LinearLayout.LayoutParams(-1, dp(36)).apply {
            topMargin = dp(17)
        })

        val scroll = android.widget.ScrollView(this).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
        }
        val projectList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        if (projectFiles.isEmpty()) {
            val empty = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = rounded(Color.argb(164, 12, 8, 19), dp(15), Color.argb(145, 149, 101, 234), dp(1))
                setPadding(dp(18), dp(22), dp(18), dp(22))
                addView(StudioIconView(this@MainActivity, StudioIcon.LAYERS, 0xFFB99AE8.toInt()),
                    LinearLayout.LayoutParams(dp(30), dp(30)).apply { gravity = Gravity.CENTER })
                addView(text("Seu primeiro projeto começa aqui.", 12f, primaryText, true, false).apply {
                    gravity = Gravity.CENTER
                    setPadding(0, dp(7), 0, 0)
                })
                addView(text("Os desenhos ficam salvos neste dispositivo.", 9.5f, muted, false, false).apply {
                    gravity = Gravity.CENTER
                    setPadding(0, dp(4), 0, 0)
                })
                addView(text("NOVO DESENHO", 8f, accentBright, true, true).apply {
                    gravity = Gravity.CENTER
                    setPadding(0, dp(10), 0, 0)
                })
                setOnClickListener { showNewProjectDialog() }
            }
            projectList.addView(empty, LinearLayout.LayoutParams(-1, dp(150)))
        } else {
            projectFiles.forEach { file ->
                val name = file.nameWithoutExtension.replace('_', ' ')
                val item = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = rounded(panel, dp(12), divider, dp(1))
                    setPadding(dp(12), dp(8), dp(8), dp(8))
                    setOnClickListener { openProject(file) }
                }
                val previewFile = projectThumbnailFile(file.nameWithoutExtension)
                val previewBitmap = if (previewFile.exists()) {
                    BitmapFactory.decodeFile(previewFile.absolutePath)
                } else {
                    null
                }
                val preview = ImageView(this).apply {
                    background = rounded(elevatedPanel, dp(8), divider, dp(1))
                    clipToOutline = true
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    contentDescription = "Prévia do projeto $name"
                    if (previewBitmap != null) {
                        setImageBitmap(previewBitmap)
                    } else {
                        setImageDrawable(null)
                    }
                }
                item.addView(FrameLayout(this).apply {
                    background = rounded(elevatedPanel, dp(8), divider, dp(1))
                    addView(preview, FrameLayout.LayoutParams(-1, -1))
                    if (previewBitmap == null) {
                        addView(text("BP", 13f, accentBright, true, true).apply {
                            gravity = Gravity.CENTER
                        }, FrameLayout.LayoutParams(-1, -1))
                    }
                }, LinearLayout.LayoutParams(dp(48), dp(58)))
                val details = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(11), 0, 0, 0)
                    addView(text(name, 11f, primaryText, true, false))
                    val date = java.text.SimpleDateFormat("dd/MM/yyyy • HH:mm", java.util.Locale("pt", "BR"))
                        .format(java.util.Date(file.lastModified()))
                    val dimensions = DrawingSurfaceView.readDocumentDimensions(file)
                    val sizeLabel = dimensions?.let { "${it.first} × ${it.second}" } ?: "Arquivo não reconhecido"
                    addView(text("$sizeLabel  •  $date", 8f, muted, false, false).apply {
                        setPadding(0, dp(4), 0, 0)
                    })
                }
                item.addView(details, LinearLayout.LayoutParams(0, -2, 1f))
                item.addView(iconButton("⋯", "Opções do projeto") { showProjectMenu(it, file) },
                    LinearLayout.LayoutParams(dp(38), dp(38)))
                projectList.addView(item, LinearLayout.LayoutParams(-1, dp(76)).apply {
                    bottomMargin = dp(7)
                })
            }
        }
        scroll.addView(projectList)
        content.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f).apply {
            topMargin = dp(4)
        })

        content.addView(text("BIRIRI PAINTS  •  PROJETOS LOCAIS", 8f, 0xFF9B8CAA.toInt(), false, true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, 0)
        })
        root.addView(content, FrameLayout.LayoutParams(-1, -1))
        return root
    }

    private fun buildStudio(loadExisting: Boolean = false): View {
        toolButtons.clear()
        presetButtons.clear()
        brushPreviewViews.clear()
        colorSwatches.clear()
        colorSwatchScroller = null
        activeEditorDock = null
        activeColorPreview = null
        activeColorHex = null
        toolRailExpanded = false

        val root = FrameLayout(this).apply {
            setBackgroundColor(bg)
            clipChildren = false
            clipToPadding = false
        }
        studioRootFrame = root

        // The drawing surface always fills the complete studio. All controls are overlays.
        val canvasFrame = FrameLayout(this).apply {
            background = ColorDrawable(Color.TRANSPARENT)
        }
        root.addView(canvasFrame, FrameLayout.LayoutParams(-1, -1))

        val surface = DrawingSurfaceView(this, paper, canvasWidth, canvasHeight).apply {
            brushSettings = currentBrushSettings()
            selectedTool = this@MainActivity.selectedTool
            onDocumentChanged = { refreshDocumentStatus() }
            onViewportChanged = { zoom, angle ->
                zoomLabel?.text = "${zoom}%  •  ${angle.toInt()}°"
            }
            onColorPicked = { color ->
                selectedColor = color
                selectedTool = DrawingSurfaceView.Tool.BRUSH
                refreshColorSwatches()
                refreshToolButtons()
                applyBrushSettings()
            }
            contentDescription = "Tela de desenho. Use dois dedos para mover, ampliar e girar livremente."
        }
        drawingSurface = surface
        canvasFrame.addView(surface, FrameLayout.LayoutParams(-1, -1))

        val autoSave = autoSaveFile
        if (loadExisting && autoSave.exists() && surface.loadDocument(autoSave)) {
            Toast.makeText(this, "Último projeto restaurado.", Toast.LENGTH_SHORT).show()
        }

        val header = buildHeader().apply {
            background = rounded(Color.argb(218, 13, 9, 20), dp(13), Color.argb(105, 149, 101, 234), dp(1))
            setPadding(dp(5), dp(2), dp(5), dp(2))
            elevation = dp(8).toFloat()
        }
        root.addView(header, FrameLayout.LayoutParams(-1, dp(47), Gravity.TOP).apply {
            leftMargin = dp(8)
            topMargin = dp(7)
            rightMargin = dp(60)
        })

        val rail = buildToolSelector().apply {
            visibility = View.GONE
            elevation = dp(12).toFloat()
        }
        toolSelectorContainer = rail
        root.addView(rail, FrameLayout.LayoutParams(dp(72), -1, Gravity.END or Gravity.CENTER_VERTICAL).apply {
            topMargin = dp(60)
            bottomMargin = dp(72)
            rightMargin = dp(8)
        })

        val railToggle = studioIconButton(StudioIcon.TOOLS, "Mostrar ferramentas") {
            setToolRailExpanded(!toolRailExpanded)
        }.apply {
            elevation = dp(14).toFloat()
            background = rounded(Color.argb(224, 13, 9, 20), dp(13), Color.argb(120, 149, 101, 234), dp(1))
        }
        toolRailToggle = railToggle
        root.addView(railToggle, FrameLayout.LayoutParams(dp(46), dp(46), Gravity.END or Gravity.TOP).apply {
            rightMargin = dp(8)
            topMargin = dp(7)
        })

        val dock = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(Color.argb(228, 13, 9, 20), dp(13), Color.argb(105, 149, 101, 234), dp(1))
            setPadding(dp(10), dp(5), dp(10), dp(7))
            visibility = View.GONE
            elevation = dp(12).toFloat()
        }
        val dockHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val dockTitle = text("PROPRIEDADES", 9f, muted, true, true)
        dockHeader.addView(dockTitle, LinearLayout.LayoutParams(0, dp(29), 1f))
        dockHeader.addView(iconButton("×", "Fechar painel") { hideEditorDock() },
            LinearLayout.LayoutParams(dp(31), dp(29)))
        dock.addView(dockHeader)
        val dockBody = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        dock.addView(dockBody, LinearLayout.LayoutParams(-1, -2))
        editorDockContainer = dock
        editorDockBody = dockBody
        editorDockTitle = dockTitle
        val dockWidth = minOf(dp(620), resources.displayMetrics.widthPixels - dp(28))
        root.addView(dock, FrameLayout.LayoutParams(dockWidth, -2, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply {
            leftMargin = dp(12)
            rightMargin = dp(12)
            bottomMargin = dp(70)
        })

        val bottomBar = buildBottomActionBar().apply {
            elevation = dp(9).toFloat()
        }
        val bottomWidth = minOf(dp(600), resources.displayMetrics.widthPixels - dp(24))
        root.addView(bottomBar, FrameLayout.LayoutParams(bottomWidth, dp(58), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply {
            bottomMargin = dp(8)
        })

        refreshToolButtons()
        refreshPresetButtons()
        refreshDocumentStatus()
        if (referenceImageFile.exists()) restoreReferenceWindow()
        return root
    }

    private fun setToolRailExpanded(expanded: Boolean) {
        toolRailExpanded = expanded
        toolSelectorContainer?.visibility = if (expanded) View.VISIBLE else View.GONE
        toolRailToggle?.setIcon(if (expanded) StudioIcon.CLOSE else StudioIcon.TOOLS)
        toolRailToggle?.contentDescription = if (expanded) "Ocultar ferramentas" else "Mostrar ferramentas"
    }

    private fun buildHeader(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        row.addView(studioIconButton(StudioIcon.BACK, "Voltar para projetos") {
            saveProject(silent = true)
            detachReferenceWindow()
            drawingSurface = null
            editorDockContainer = null
            editorDockBody = null
            editorDockTitle = null
            activeEditorDock = null
            setContentView(buildGallery())
            hideSystemBars()
        }, LinearLayout.LayoutParams(dp(34), dp(37)))

        val titleColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), 0, 0, 0)
            setOnClickListener { editProjectName() }
        }
        titleColumn.addView(text("BIRIRI PAINTS", 10f, primaryText, true, true))
        projectTitleView = text(projectName, 8f, muted, false, false).also {
            it.id = TITLE_VIEW_ID
            it.contentDescription = "Nome do projeto. Toque para editar."
        }
        titleColumn.addView(projectTitleView)
        row.addView(titleColumn, LinearLayout.LayoutParams(0, dp(40), 1f))

        zoomLabel = iconButton("100%  •  0°", "Redefinir zoom e rotação do canvas") {
            drawingSurface?.resetViewport()
        }
        row.addView(zoomLabel, LinearLayout.LayoutParams(dp(78), dp(35)))
        row.addView(studioIconButton(StudioIcon.UNDO, "Desfazer") { drawingSurface?.undo() },
            LinearLayout.LayoutParams(dp(34), dp(35)))
        row.addView(studioIconButton(StudioIcon.REDO, "Refazer") { drawingSurface?.redo() },
            LinearLayout.LayoutParams(dp(34), dp(35)))
        row.addView(studioIconButton(StudioIcon.MORE, "Mais opções") { showEditorMenu(it) },
            LinearLayout.LayoutParams(dp(34), dp(35)))
        return row
    }

    private fun buildToolSelector(): View {
        val scroll = android.widget.ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            clipToPadding = false
            isFillViewport = false
            background = rounded(Color.argb(218, 13, 9, 20), dp(14), Color.argb(120, 149, 101, 234), dp(1))
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            setPadding(dp(3), dp(5), dp(3), dp(5))
        }
        val rail = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        }
        addTool(rail, DrawingSurfaceView.Tool.BRUSH, StudioIcon.BRUSH, "Pincel")
        addTool(rail, DrawingSurfaceView.Tool.ERASER, StudioIcon.ERASER, "Borracha")
        addTool(rail, DrawingSurfaceView.Tool.LINE, StudioIcon.LINE, "Linha")
        addTool(rail, DrawingSurfaceView.Tool.RECTANGLE, StudioIcon.RECTANGLE, "Retângulo")
        addTool(rail, DrawingSurfaceView.Tool.ELLIPSE, StudioIcon.ELLIPSE, "Elipse")
        addTool(rail, DrawingSurfaceView.Tool.EYEDROPPER, StudioIcon.EYEDROPPER, "Conta-gotas")
        addTool(rail, DrawingSurfaceView.Tool.FILL, StudioIcon.BUCKET, "Preencher")
        scroll.addView(rail, ViewGroup.LayoutParams(-1, -2))
        return scroll
    }

    private fun addTool(
        rail: LinearLayout,
        tool: DrawingSurfaceView.Tool,
        icon: StudioIcon,
        name: String
    ) {
        val tile = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = rounded(
                if (selectedTool == tool) Color.argb(236, 51, 31, 78) else Color.argb(88, 22, 16, 32),
                dp(11),
                if (selectedTool == tool) accent else Color.TRANSPARENT,
                if (selectedTool == tool) dp(1) else 0
            )
            contentDescription = name
            isClickable = true
            isFocusable = true
            setOnClickListener {
                selectedTool = tool
                drawingSurface?.selectedTool = tool
                refreshToolButtons()
            }
        }
        val iconView = StudioIconView(
            this,
            icon,
            if (selectedTool == tool) accentBright else 0xFFE7DFF0.toInt()
        )
        tile.addView(iconView, LinearLayout.LayoutParams(dp(30), dp(30)))
        tile.addView(text(name, 8.8f, if (selectedTool == tool) accentBright else 0xFFB7A9C7.toInt(), true, false).apply {
            gravity = Gravity.CENTER
            maxLines = 1
        }, LinearLayout.LayoutParams(-1, dp(20)))
        rail.addView(tile, LinearLayout.LayoutParams(-1, dp(62)).apply {
            bottomMargin = dp(4)
        })
        toolButtons[tool] = iconView
    }

    private fun buildBrushDock(): View {
        presetButtons.clear()
        brushPreviewViews.clear()
        brushActiveIndicators.clear()

        val dock = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(1), dp(1), dp(1), dp(1))
        }
        val heading = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        heading.addView(text("BIBLIOTECA DE PINCÉIS", 9.5f, primaryText, true, true),
            LinearLayout.LayoutParams(0, dp(28), 1f))
        heading.addView(text("6 opções", 8f, muted, false, true))
        dock.addView(heading)

        val brushList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(2), 0, dp(2))
        }
        val brushScroll = android.widget.ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            clipToPadding = false
            addView(brushList)
        }
        val options = listOf(
            BrushKind.PEN to ("Caneta de tinta" to "Linha limpa e uniforme"),
            BrushKind.PENCIL to ("Lápis" to "Esboço leve e macio"),
            BrushKind.DIP_PEN_SOFT to ("Caneta macia" to "Traço com variação suave"),
            BrushKind.FELT_TIP to ("Caneta de feltro" to "Ponta firme e definida"),
            BrushKind.MARKER to ("Marcador" to "Cobertura translúcida"),
            BrushKind.AIRBRUSH to ("Aerógrafo" to "Borda difusa e suave")
        )
        options.forEach { (kind, description) ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(7), dp(5), dp(8), dp(5))
                background = rounded(
                    if (brushKind == kind) selectedPanel else Color.argb(88, 22, 16, 32),
                    dp(10),
                    if (brushKind == kind) accent else divider,
                    dp(1)
                )
                isClickable = true
                isFocusable = true
                contentDescription = "Selecionar ${description.first}"
                setOnClickListener {
                    brushKind = kind
                    refreshPresetButtons()
                    applyBrushSettings()
                }
            }
            val preview = BrushPreviewView(this).apply {
                configure(kind, selectedColor, brushSize, brushOpacity)
                contentDescription = "Prévia do pincel ${description.first}"
            }
            brushPreviewViews.add(kind to preview)
            row.addView(preview, LinearLayout.LayoutParams(dp(122), dp(43)))

            val detail = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(9), 0, dp(4), 0)
                addView(text(description.first, 10f, primaryText, true, false))
                addView(text(description.second, 8f, muted, false, false).apply {
                    setPadding(0, dp(3), 0, 0)
                })
            }
            row.addView(detail, LinearLayout.LayoutParams(0, -1, 1f))
            val activeIndicator = text("ATIVO", 7f, accentBright, true, true).apply {
                gravity = Gravity.CENTER
                visibility = if (brushKind == kind) View.VISIBLE else View.GONE
            }
            row.addView(activeIndicator, LinearLayout.LayoutParams(dp(34), -2))
            brushActiveIndicators[kind] = activeIndicator
            brushList.addView(row, LinearLayout.LayoutParams(-1, dp(55)).apply {
                bottomMargin = dp(4)
            })
            presetButtons[kind] = row
        }
        dock.addView(brushScroll, LinearLayout.LayoutParams(-1, dp(174)))

        val sizeRow = buildSliderRow(
            "ESPESSURA",
            "${brushSize.toInt()} px",
            1,
            120,
            brushSize.toInt()
        ) { value ->
            brushSize = value.toFloat()
            sizeValue?.text = "$value px"
            applyBrushSettings()
        }
        sizeValue = sizeRow.second
        dock.addView(sizeRow.first, LinearLayout.LayoutParams(-1, dp(39)))

        val opacityRow = buildSliderRow(
            "OPACIDADE",
            "${(brushOpacity * 100).toInt()}%",
            1,
            100,
            (brushOpacity * 100).toInt()
        ) { value ->
            brushOpacity = value / 100f
            opacityValue?.text = "$value%"
            applyBrushSettings()
        }
        opacityValue = opacityRow.second
        dock.addView(opacityRow.first, LinearLayout.LayoutParams(-1, dp(39)))

        val advancedContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        val stabilizerRow = buildSliderRow(
            "ESTABILIZADOR",
            stabilizer.toInt().toString(),
            0,
            100,
            stabilizer.toInt()
        ) { value ->
            stabilizer = value.toFloat()
            stabilizerValue?.text = value.toString()
            applyBrushSettings()
        }
        stabilizerValue = stabilizerRow.second
        advancedContent.addView(stabilizerRow.first, LinearLayout.LayoutParams(-1, dp(38)))

        val correctionRow = buildSliderRow(
            "CORREÇÃO RÁPIDA",
            fastStrokeCorrection.toInt().toString(),
            0,
            100,
            fastStrokeCorrection.toInt()
        ) { value ->
            fastStrokeCorrection = value.toFloat()
            fastCorrectionValue?.text = value.toString()
            applyBrushSettings()
        }
        fastCorrectionValue = correctionRow.second
        advancedContent.addView(correctionRow.first, LinearLayout.LayoutParams(-1, dp(38)))

        val pressureRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), dp(2), dp(2), 0)
        }
        pressureRow.addView(text("Pressão da caneta", 8.5f, muted, true, false),
            LinearLayout.LayoutParams(0, dp(30), 1f))
        val pressureButton = iconButton(if (pressureEnabled) "ATIVA" else "DESATIVADA", "Alternar pressão") {
            pressureEnabled = !pressureEnabled
            (it as TextView).text = if (pressureEnabled) "ATIVA" else "DESATIVADA"
            applyBrushSettings()
        }
        pressureRow.addView(pressureButton, LinearLayout.LayoutParams(dp(88), dp(29)))
        advancedContent.addView(pressureRow)

        val advancedToggle = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isClickable = true
            isFocusable = true
            contentDescription = "Mostrar ajustes avançados do pincel"
            addView(text("Ajustes avançados", 8.5f, accentBright, true, false),
                LinearLayout.LayoutParams(0, dp(30), 1f))
            addView(text("＋", 13f, accentBright, true, false))
            setOnClickListener {
                val expanded = advancedContent.visibility != View.VISIBLE
                advancedContent.visibility = if (expanded) View.VISIBLE else View.GONE
                (getChildAt(1) as? TextView)?.text = if (expanded) "−" else "＋"
                contentDescription = if (expanded) "Ocultar ajustes avançados do pincel" else "Mostrar ajustes avançados do pincel"
            }
        }
        dock.addView(advancedToggle)
        dock.addView(advancedContent)
        return dock
    }

    private fun buildColorDock(): View {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(1), dp(2), dp(1), dp(1))
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        row.addView(text("PALETA", 8f, muted, true, true))
        val scroller = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            clipToPadding = false
            colorSwatchScroller = this
            addView(buildColorSwatches())
        }
        row.addView(scroller, LinearLayout.LayoutParams(0, dp(34), 1f).apply {
            leftMargin = dp(8)
        })
        row.addView(iconButton("+", "Adicionar cor personalizada") { showCustomColorDialog() },
            LinearLayout.LayoutParams(dp(34), dp(34)))
        content.addView(row, LinearLayout.LayoutParams(-1, dp(37)))

        val current = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(5), 0, 0)
        }
        val swatch = View(this).apply {
            background = rounded(selectedColor, dp(7), divider, dp(1))
        }
        activeColorPreview = swatch
        current.addView(swatch, LinearLayout.LayoutParams(dp(28), dp(25)))
        current.addView(text("COR ATIVA", 7f, muted, true, true),
            LinearLayout.LayoutParams(dp(68), -2).apply { leftMargin = dp(8) })
        val hexValue = text(String.format("#%08X", selectedColor), 9f, primaryText, true, true)
        activeColorHex = hexValue
        current.addView(hexValue, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(5) })
        current.addView(iconButton("HSB", "Abrir seletor avançado de cor") {
            showCustomColorDialog()
        }, LinearLayout.LayoutParams(dp(48), dp(29)))
        content.addView(current, LinearLayout.LayoutParams(-1, dp(34)))
        return content
    }

    private fun toggleEditorDock(section: String) {
        val activeLayerIsSelection = drawingSurface?.layerInfo()
            ?.firstOrNull { it.isCurrent }?.isSelectionLayer == true
        if ((section == "COLOR" || section == "BRUSH") && activeLayerIsSelection) {
            Toast.makeText(
                this,
                "Selecione uma camada de arte para escolher pincéis, cores e pintar.",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        val container = editorDockContainer ?: return
        val body = editorDockBody ?: return
        if (activeEditorDock == section && container.visibility == View.VISIBLE) {
            hideEditorDock()
            return
        }
        body.removeAllViews()
        colorSwatchScroller = null
        activeColorPreview = null
        activeColorHex = null
        val content = when (section) {
            "COLOR" -> {
                editorDockTitle?.text = "CORES E PALETA"
                buildColorDock()
            }
            else -> {
                editorDockTitle?.text = "BIBLIOTECA DE PINCÉIS"
                buildBrushDock()
            }
        }
        body.addView(content, LinearLayout.LayoutParams(-1, -2))
        container.visibility = View.VISIBLE
        activeEditorDock = section
        refreshPresetButtons()
        refreshColorSwatches()
    }

    private fun hideEditorDock() {
        editorDockContainer?.visibility = View.GONE
        activeEditorDock = null
    }

    private fun buildBottomActionBar(): View {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = rounded(Color.argb(228, 13, 9, 20), dp(15), Color.argb(110, 149, 101, 234), dp(1))
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }
        bar.addView(bottomAction(StudioIcon.BRUSH, "Pincéis") { toggleEditorDock("BRUSH") },
            LinearLayout.LayoutParams(0, -1, 1f))
        bar.addView(bottomAction(StudioIcon.PALETTE, "Cores") { toggleEditorDock("COLOR") },
            LinearLayout.LayoutParams(0, -1, 1f))
        bar.addView(bottomAction(StudioIcon.LAYERS, "Camadas") { showLayersDialog() },
            LinearLayout.LayoutParams(0, -1, 1f))
        bar.addView(bottomAction(StudioIcon.IMPORT, "Importar") { startImageImport() },
            LinearLayout.LayoutParams(0, -1, 1f))
        bar.addView(bottomAction(StudioIcon.SAVE, "Salvar") { saveProject(silent = false) },
            LinearLayout.LayoutParams(0, -1, 1f))
        bar.addView(bottomAction(StudioIcon.EXPORT, "Exportar") { beginPngExport() },
            LinearLayout.LayoutParams(0, -1, 1f))
        bar.addView(bottomAction(StudioIcon.MORE, "Mais") { showQuickActionsMenu(it) },
            LinearLayout.LayoutParams(0, -1, 1f))
        return bar
    }

    private fun bottomAction(icon: StudioIcon, label: String, action: (View) -> Unit): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = rounded(Color.argb(92, 22, 16, 32), dp(10))
            isClickable = true
            isFocusable = true
            contentDescription = label
            setOnClickListener { action(it) }
            addView(StudioIconView(this@MainActivity, icon, accentBright),
                LinearLayout.LayoutParams(dp(27), dp(27)))
            addView(text(label, 9.2f, primaryText, true, false).apply {
                gravity = Gravity.CENTER
                maxLines = 1
            }, LinearLayout.LayoutParams(-1, dp(16)))
        }
    }

    private fun showQuickActionsMenu(anchor: View) {
        val menu = PopupMenu(this, anchor)
        menu.menu.add("Salvar projeto").setOnMenuItemClickListener {
            saveProject(silent = false)
            true
        }
        menu.menu.add("Imagem de referência").setOnMenuItemClickListener {
            toggleReferenceWindow()
            true
        }
        menu.menu.add("Exportar PNG").setOnMenuItemClickListener {
            beginPngExport()
            true
        }
        menu.show()
    }

    private fun studioIconButton(
        icon: StudioIcon,
        description: String,
        action: (View) -> Unit
    ): StudioIconView {
        return StudioIconView(this, icon, primaryText).apply {
            background = rounded(elevatedPanel, dp(11), divider, dp(1))
            contentDescription = description
            isClickable = true
            isFocusable = true
            setOnClickListener { action(it) }
        }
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
        toolButtons.forEach { (tool, iconView) ->
            val row = iconView.parent as? LinearLayout ?: return@forEach
            val selected = selectedTool == tool
            row.background = rounded(
                if (selected) Color.argb(236, 51, 31, 78) else Color.argb(88, 22, 16, 32),
                dp(11),
                if (selected) accent else divider,
                dp(1)
            )
            iconView.setTintColor(if (selected) accentBright else 0xFFE7DFF0.toInt())
            (row.getChildAt(1) as? TextView)?.setTextColor(
                if (selected) accentBright else 0xFFB7A9C7.toInt()
            )
        }
    }

    private fun refreshPresetButtons() {
        presetButtons.forEach { (kind, row) ->
            val selected = brushKind == kind
            row.background = rounded(
                if (selected) selectedPanel else Color.argb(88, 22, 16, 32),
                dp(10),
                if (selected) accent else divider,
                dp(1)
            )
            brushActiveIndicators[kind]?.visibility = if (selected) View.VISIBLE else View.GONE
        }
        brushPreviewViews.forEach { (kind, preview) ->
            preview.configure(kind, selectedColor, brushSize, brushOpacity)
        }
    }

    private fun refreshColorSwatches() {
        val scroller = colorSwatchScroller
        if (scroller != null) {
            scroller.removeAllViews()
            scroller.addView(buildColorSwatches())
        } else {
            colorSwatches.forEach { (view, color) ->
                view.background = swatchBackground(color, color == selectedColor)
            }
        }
        activeColorPreview?.background = rounded(selectedColor, dp(7), divider, dp(1))
        activeColorHex?.text = String.format("#%08X", selectedColor)
    }

    private fun currentBrushSettings() = BrushSettings(
        sizeDp = brushSize,
        colorArgb = selectedColor,
        opacity = brushOpacity,
        pressureEnabled = pressureEnabled,
        stabilizer = stabilizer,
        kind = brushKind,
        fastStrokeCorrection = fastStrokeCorrection
    )

    private fun applyBrushSettings() {
        drawingSurface?.let { surface ->
            surface.brushSettings = currentBrushSettings()
            surface.selectedTool = selectedTool
        }
        refreshPresetButtons()
    }

    private fun refreshDocumentStatus() {
        val count = drawingSurface?.layerInfo()?.size ?: 1
        layerSummary?.text = "$count camadas"
    }

    private fun showLayersDialog() {
        val surface = drawingSurface ?: return
        hideEditorDock()

        lateinit var dialog: AlertDialog
        val thumbnails = mutableListOf<Pair<ImageView, Bitmap>>()
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(8))
            background = GradientDrawable().apply {
                setColor(Color.argb(232, 13, 9, 20))
                cornerRadius = dp(16).toFloat()
            }
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                addView(text("PILHA DE CAMADAS", 10f, primaryText, true, true))
                addView(text(
                    "${surface.layerInfo().count { !it.isSelectionLayer }}/8 camadas • Seleção fica no topo",
                    7.5f, muted, false, false
                ))
            },
            LinearLayout.LayoutParams(0, dp(39), 1f)
        )
        header.addView(iconButton("+", "Adicionar camada normal") {
            dialog.dismiss()
            if (surface.layerInfo().size >= 9) {
                Toast.makeText(this, "Limite de 8 camadas de arte mais a camada de seleção.", Toast.LENGTH_SHORT).show()
            } else {
                surface.addLayer()
            }
            refreshDocumentStatus()
            showLayersDialog()
        }, LinearLayout.LayoutParams(dp(38), dp(36)))
        header.addView(iconButton("×", "Fechar camadas") {
            dialog.dismiss()
        }, LinearLayout.LayoutParams(dp(34), dp(36)))
        content.addView(header)

        val scroll = android.widget.ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
        }
        val stack = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(4), 0, dp(4))
        }
        surface.layerInfo().forEachIndexed { index, layer ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = rounded(
                    if (layer.isCurrent) Color.argb(224, 42, 27, 62) else Color.argb(110, 22, 16, 32),
                    dp(10),
                    if (layer.isCurrent) accent else divider,
                    if (layer.isCurrent) dp(1) else 1
                )
                setPadding(dp(5), dp(5), dp(4), dp(5))
            }

            val thumbnail = ImageView(this).apply {
                background = rounded(0xFF30283A.toInt(), dp(7), divider, dp(1))
                scaleType = ImageView.ScaleType.FIT_CENTER
                contentDescription = "Prévia da camada ${layer.name}"
            }
            val bitmap = surface.layerThumbnail(layer.id, dp(44))
            if (bitmap != null) {
                thumbnail.setImageBitmap(bitmap)
                thumbnails.add(thumbnail to bitmap)
            }
            row.addView(thumbnail, LinearLayout.LayoutParams(dp(44), dp(48)))

            val details = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(7), 0, dp(3), 0)
                setOnClickListener {
                    dialog.dismiss()
                    surface.selectLayer(layer.id)
                    refreshDocumentStatus()
                    showLayersDialog()
                }
                setOnLongClickListener {
                    dialog.dismiss()
                    if (layer.isSelectionLayer) {
                        showLayerActionsDialog(layer.id)
                    } else {
                        renameLayer(layer.id, layer.name)
                    }
                    true
                }
                addView(text(
                    layer.name,
                    9f,
                    when {
                        layer.isSelectionLayer -> 0xFFFF8FB3.toInt()
                        layer.isCurrent -> accentBright
                        else -> primaryText
                    },
                    layer.isCurrent,
                    false
                ).apply { maxLines = 1 })
                val type = when {
                    layer.isSelectionLayer -> "MÁSCARA DE SELEÇÃO • NÃO EXPORTA"
                    layer.isImageLayer -> "IMAGEM"
                    else -> "TRAÇOS"
                }
                addView(text(
                    "$type  •  ${(layer.opacity * 100).toInt()}%  •  ${blendShortLabel(layer.blendMode)}",
                    7f, muted, false, false
                ))
            }
            row.addView(details, LinearLayout.LayoutParams(0, dp(48), 1f))

            row.addView(dialogAction(if (layer.visible) "◉" else "○") {
                dialog.dismiss()
                surface.toggleLayerVisibility(layer.id)
                showLayersDialog()
            })
            row.addView(dialogAction(if (layer.isSelectionLayer) "S" else if (layer.locked) "L" else "U") {
                if (!layer.isSelectionLayer) {
                    dialog.dismiss()
                    surface.toggleLayerLock(layer.id)
                    showLayersDialog()
                }
            })
            row.addView(dialogAction("⋯") {
                dialog.dismiss()
                showLayerActionsDialog(layer.id)
            })

            val drag = text("⠿", 16f, accentBright, true, false).apply {
                gravity = Gravity.CENTER
                contentDescription = "Arrastar camada para reordenar"
                setOnTouchListener { view, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            view.tag = event.rawY
                            true
                        }
                        MotionEvent.ACTION_UP -> {
                            val startY = view.tag as? Float
                            if (startY != null) {
                                val delta = event.rawY - startY
                                if (kotlin.math.abs(delta) > dp(16)) {
                                    val steps = (kotlin.math.abs(delta) / dp(49)).toInt().coerceAtLeast(1)
                                    val direction = if (delta < 0f) 1 else -1
                                    repeat(steps.coerceAtMost(7)) {
                                        surface.moveLayer(layer.id, direction)
                                    }
                                    dialog.dismiss()
                                    showLayersDialog()
                                }
                            }
                            true
                        }
                        MotionEvent.ACTION_CANCEL -> true
                        else -> true
                    }
                }
            }
            if (!layer.isSelectionLayer) {
                row.addView(drag, LinearLayout.LayoutParams(dp(25), dp(48)))
            } else {
                row.addView(text("◆", 12f, 0xFFFF8FB3.toInt(), true, false).apply {
                    gravity = Gravity.CENTER
                    contentDescription = "Camada especial fixa no topo"
                }, LinearLayout.LayoutParams(dp(25), dp(48)))
            }
            stack.addView(row, LinearLayout.LayoutParams(-1, dp(58)).apply {
                bottomMargin = dp(5)
            })
        }
        scroll.addView(stack)
        content.addView(scroll, LinearLayout.LayoutParams(-1, dp(166)))

        val current = surface.layerInfo().firstOrNull { it.isCurrent }
        content.addView(text("OPACIDADE DA CAMADA ATIVA", 8f, muted, true, true).apply {
            setPadding(0, dp(6), 0, 0)
        })
        val opacityLine = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val opacityLabel = text("${((current?.opacity ?: 1f) * 100).toInt()}%", 8f, primaryText, true, false)
        opacityLine.addView(opacityLabel, LinearLayout.LayoutParams(dp(42), dp(32)))
        val opacity = SeekBar(this).apply {
            max = 100
            progress = ((current?.opacity ?: 1f) * 100).toInt()
            progressTintList = ColorStateList.valueOf(accent)
            thumbTintList = ColorStateList.valueOf(accentBright)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    current?.let {
                        surface.setLayerOpacity(it.id, progress / 100f)
                        opacityLabel.text = "$progress%"
                    }
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
        }
        opacityLine.addView(opacity, LinearLayout.LayoutParams(0, dp(32), 1f))
        content.addView(opacityLine)

        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        fun footerAction(label: String, action: () -> Unit) {
            footer.addView(dialogAction(label, action), LinearLayout.LayoutParams(0, dp(36), 1f))
        }
        footerAction("Nova") {
            dialog.dismiss()
            if (surface.layerInfo().size >= 9) {
                Toast.makeText(this, "Limite de 8 camadas de arte mais a camada de seleção.", Toast.LENGTH_SHORT).show()
            } else surface.addLayer()
            refreshDocumentStatus()
            showLayersDialog()
        }
        if (current?.isSelectionLayer == true) {
            footerAction("Limpar") {
                dialog.dismiss()
                surface.clearSelectionLayer()
                refreshDocumentStatus()
                showLayersDialog()
            }
            footerAction("Fechar") { dialog.dismiss() }
        } else {
            footerAction("Duplicar") {
                dialog.dismiss()
                if (surface.layerInfo().size >= 9) {
                    Toast.makeText(this, "Limite de 8 camadas de arte mais a camada de seleção.", Toast.LENGTH_SHORT).show()
                } else surface.duplicateCurrentLayer()
                refreshDocumentStatus()
                showLayersDialog()
            }
            footerAction("Exportar") {
                dialog.dismiss()
                current?.let { beginLayerPngExport(it.id, it.name) }
            }
            footerAction("Excluir") {
                dialog.dismiss()
                surface.deleteCurrentLayer()
                refreshDocumentStatus()
                showLayersDialog()
            }
        }
        content.addView(footer, LinearLayout.LayoutParams(-1, dp(42)).apply {
            topMargin = dp(6)
        })

        dialog = AlertDialog.Builder(this)
            .setView(content)
            .create()
        dialog.setOnDismissListener {
            thumbnails.forEach { (view, bitmap) ->
                view.setImageDrawable(null)
                if (!bitmap.isRecycled) bitmap.recycle()
            }
        }
        dialog.show()
        dialog.window?.let { window ->
            window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            val attributes = window.attributes
            attributes.gravity = Gravity.END or Gravity.CENTER_VERTICAL
            attributes.dimAmount = 0.12f
            attributes.x = dp(8)
            window.attributes = attributes
            val panelHeight = (resources.displayMetrics.heightPixels - dp(26)).coerceAtLeast(dp(270))
            window.setLayout(dp(348), panelHeight)
        }
    }

    private fun showLayerActionsDialog(layerId: Int) {
        val surface = drawingSurface ?: return
        val layer = surface.layerInfo().firstOrNull { it.id == layerId } ?: return
        if (layer.isSelectionLayer) {
            AlertDialog.Builder(this)
                .setTitle("Seleção de Camada")
                .setItems(arrayOf("Limpar seleção")) { _, _ ->
                    surface.clearSelectionLayer()
                    refreshDocumentStatus()
                    showLayersDialog()
                }
                .setNegativeButton("Fechar", null)
                .show()
            return
        }
        val actions = arrayOf(
            "Renomear camada",
            "Modo de mesclagem",
            "Duplicar camada",
            "Exportar camada em PNG",
            "Excluir camada"
        )
        AlertDialog.Builder(this)
            .setTitle(layer.name)
            .setItems(actions) { _, which ->
                when (which) {
                    0 -> renameLayer(layer.id, layer.name)
                    1 -> showLayerBlendDialog(layer.id)
                    2 -> {
                        surface.selectLayer(layer.id)
                        if (surface.layerInfo().size >= 9) {
                            Toast.makeText(this, "Limite de 8 camadas de arte mais a camada de seleção.", Toast.LENGTH_SHORT).show()
                        } else {
                            surface.duplicateCurrentLayer()
                        }
                        refreshDocumentStatus()
                        showLayersDialog()
                    }
                    3 -> beginLayerPngExport(layer.id, layer.name)
                    4 -> {
                        surface.selectLayer(layer.id)
                        surface.deleteCurrentLayer()
                        refreshDocumentStatus()
                        showLayersDialog()
                    }
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun blendShortLabel(mode: DrawingSurfaceView.LayerBlendMode): String =
        when (mode) {
            DrawingSurfaceView.LayerBlendMode.NORMAL -> "NORMAL"
            DrawingSurfaceView.LayerBlendMode.MULTIPLY -> "MULT"
            DrawingSurfaceView.LayerBlendMode.SCREEN -> "TELA"
            DrawingSurfaceView.LayerBlendMode.ADD -> "SOMA"
        }

    private fun showLayerBlendDialog(layerId: Int) {
        val modes = DrawingSurfaceView.LayerBlendMode.entries.toTypedArray()
        val labels = arrayOf("Normal", "Multiplicar", "Tela", "Adicionar")
        AlertDialog.Builder(this)
            .setTitle("Modo de mesclagem")
            .setItems(labels) { _, which ->
                drawingSurface?.setLayerBlendMode(layerId, modes[which])
                showLayersDialog()
            }
            .setNegativeButton("Cancelar", null)
            .show()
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
        val hsv = FloatArray(3)
        Color.colorToHSV(selectedColor, hsv)
        var alpha = Color.alpha(selectedColor)
        var previewColor = selectedColor

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        val preview = View(this).apply {
            background = rounded(previewColor, dp(10), divider, dp(1))
        }
        content.addView(preview, LinearLayout.LayoutParams(-1, dp(42)))

        val hexInput = EditText(this).apply {
            setText(String.format("#%08X", previewColor))
            setTextColor(primaryText)
            hint = "#AARRGGBB"
            setSingleLine(true)
        }
        content.addView(hexInput, LinearLayout.LayoutParams(-1, dp(52)).apply {
            topMargin = dp(7)
        })

        fun updatePreview() {
            previewColor = Color.HSVToColor(alpha, hsv)
            preview.background = rounded(previewColor, dp(10), divider, dp(1))
            hexInput.setText(String.format("#%08X", previewColor))
            hexInput.setSelection(hexInput.text.length)
        }

        fun addColorSlider(
            title: String,
            maxValue: Int,
            initial: Int,
            onValue: (Int) -> Unit
        ) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            row.addView(text(title, 8f, muted, true, true), LinearLayout.LayoutParams(dp(35), -2))
            val seek = SeekBar(this).apply {
                max = maxValue
                progress = initial.coerceIn(0, maxValue)
                progressTintList = ColorStateList.valueOf(accent)
                thumbTintList = ColorStateList.valueOf(accentBright)
                progressBackgroundTintList = ColorStateList.valueOf(divider)
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                        onValue(progress)
                        updatePreview()
                    }
                    override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                    override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
                })
            }
            row.addView(seek, LinearLayout.LayoutParams(0, dp(35), 1f))
            content.addView(row, LinearLayout.LayoutParams(-1, dp(39)))
        }

        addColorSlider("H", 360, hsv[0].toInt()) { hsv[0] = it.toFloat() }
        addColorSlider("S", 100, (hsv[1] * 100).toInt()) { hsv[1] = it / 100f }
        addColorSlider("V", 100, (hsv[2] * 100).toInt()) { hsv[2] = it / 100f }
        addColorSlider("A", 255, alpha) { alpha = it }

        AlertDialog.Builder(this)
            .setTitle("Seletor de cor")
            .setView(content)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Aplicar") { _, _ ->
                try {
                    selectedColor = Color.parseColor(hexInput.text.toString().trim())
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
        menu.menu.add("Importar imagem")
        menu.menu.add("Salvar projeto")
        menu.menu.add("Exportar PNG")
        menu.menu.add("Nome do projeto")
        menu.menu.add("Centralizar canvas")
        menu.setOnMenuItemClickListener { item: MenuItem ->
            when (item.title.toString()) {
                "Importar imagem" -> startImageImport()
                "Salvar projeto" -> saveProject(silent = false)
                "Exportar PNG" -> beginPngExport()
                "Nome do projeto" -> editProjectName()
                "Centralizar canvas" -> drawingSurface?.resetViewport()
            }
            true
        }
        menu.show()
    }

    private fun showNewProjectDialog() {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
        }
        val edit = EditText(this).apply {
            setText("Meu desenho")
            setTextColor(primaryText)
            hint = "Nome do projeto"
            setSingleLine(true)
        }
        content.addView(edit)
        content.addView(text("FORMATO DO CANVAS", 8f, muted, true, true).apply {
            setPadding(0, dp(15), 0, dp(4))
        })

        val options = listOf(
            "Retrato — 1800 × 2400" to (1800 to 2400),
            "Quadrado — 1800 × 1800" to (1800 to 1800),
            "Story — 1080 × 1920" to (1080 to 1920),
            "Paisagem — 2400 × 1600" to (2400 to 1600)
        )
        var selectedDimensions = options.first().second
        val group = RadioGroup(this).apply {
            orientation = RadioGroup.VERTICAL
        }
        options.forEachIndexed { index, option ->
            val radio = RadioButton(this).apply {
                id = View.generateViewId()
                text = option.first
                textSize = 11f
                setTextColor(primaryText)
                buttonTintList = ColorStateList.valueOf(accent)
                isChecked = index == 0
                setOnClickListener { selectedDimensions = option.second }
            }
            group.addView(radio, RadioGroup.LayoutParams(-1, dp(42)))
        }
        content.addView(group)

        AlertDialog.Builder(this)
            .setTitle("Novo desenho")
            .setView(content)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Criar") { _, _ ->
                val requestedName = edit.text.toString().trim().ifBlank { "Meu desenho" }
                projectName = uniqueProjectName(requestedName)
                canvasWidth = selectedDimensions.first
                canvasHeight = selectedDimensions.second
                getSharedPreferences("biriri-settings", MODE_PRIVATE).edit()
                    .putString("last-project", projectName).apply()
                drawingSurface = null
                setContentView(buildStudio(loadExisting = false))
                hideSystemBars()
            }
            .show()
    }

    private fun openProject(file: File) {
        val dimensions = DrawingSurfaceView.readDocumentDimensions(file)
        if (dimensions == null) {
            Toast.makeText(this, "Esse arquivo de projeto está inválido.", Toast.LENGTH_LONG).show()
            return
        }
        canvasWidth = dimensions.first
        canvasHeight = dimensions.second
        projectName = file.nameWithoutExtension.replace('_', ' ')
        getSharedPreferences("biriri-settings", MODE_PRIVATE).edit()
            .putString("last-project", projectName).apply()
        drawingSurface = null
        setContentView(buildStudio(loadExisting = true))
        hideSystemBars()
    }

    private fun showProjectMenu(anchor: View, file: File) {
        val menu = PopupMenu(this, anchor)
        menu.menu.add("Abrir")
        menu.menu.add("Renomear")
        menu.menu.add("Excluir")
        menu.setOnMenuItemClickListener { item ->
            when (item.title.toString()) {
                "Abrir" -> openProject(file)
                "Renomear" -> {
                    val edit = EditText(this).apply {
                        setText(file.nameWithoutExtension.replace('_', ' '))
                        setTextColor(primaryText)
                    }
                    AlertDialog.Builder(this)
                        .setTitle("Renomear projeto")
                        .setView(edit)
                        .setNegativeButton("Cancelar", null)
                        .setPositiveButton("Salvar") { _, _ ->
                            val newName = uniqueProjectName(edit.text.toString().trim().ifBlank {
                                file.nameWithoutExtension
                            }, file)
                            val renamedFile = File(projectsDirectory, safeProjectFileName(newName) + ".bpaint")
                            val renamed = file.renameTo(renamedFile)
                            if (renamed) {
                                val oldThumbnail = projectThumbnailFile(file.nameWithoutExtension)
                                if (oldThumbnail.exists()) {
                                    oldThumbnail.renameTo(projectThumbnailFile(renamedFile.nameWithoutExtension))
                                }
                            }
                            setContentView(buildGallery())
                        }
                        .show()
                }
                "Excluir" -> AlertDialog.Builder(this)
                    .setTitle("Excluir projeto?")
                    .setMessage("O arquivo local será removido deste aparelho.")
                    .setNegativeButton("Cancelar", null)
                    .setPositiveButton("Excluir") { _, _ ->
                        file.delete()
                        projectThumbnailFile(file.nameWithoutExtension).delete()
                        setContentView(buildGallery())
                    }
                    .show()
            }
            true
        }
        menu.show()
    }

    private fun showPreferencesDialog() {
        val message = "O BIRIRI PAINTS está em desenvolvimento. O projeto é salvo localmente e a interface usa o tema AMOLED roxo/preto."
        AlertDialog.Builder(this)
            .setTitle("Preferências")
            .setMessage(message)
            .setPositiveButton("Fechar", null)
            .show()
    }

    private fun migrateLegacyProject() {
        val legacyFile = File(filesDir, "workspace/last-project.bpaint")
        if (!legacyFile.exists()) return

        projectsDirectory.mkdirs()
        val preferredTarget = File(
            projectsDirectory,
            safeProjectFileName(projectName) + ".bpaint"
        )
        val target = if (preferredTarget.exists()) {
            File(
                projectsDirectory,
                safeProjectFileName(uniqueProjectName("${projectName} importado")) + ".bpaint"
            )
        } else {
            preferredTarget
        }

        if (legacyFile.renameTo(target)) {
            projectName = target.nameWithoutExtension.replace('_', ' ')
            getSharedPreferences("biriri-settings", MODE_PRIVATE).edit()
                .putString("last-project", projectName).apply()
        }
    }

    private fun uniqueProjectName(requested: String, currentFile: File? = null): String {
        val base = requested.take(35).ifBlank { "Meu desenho" }
        var candidate = base
        var suffix = 2
        while (File(projectsDirectory, safeProjectFileName(candidate) + ".bpaint").exists() &&
            File(projectsDirectory, safeProjectFileName(candidate) + ".bpaint") != currentFile
        ) {
            candidate = "$base ($suffix)"
            suffix++
        }
        return candidate
    }

    private fun safeProjectFileName(value: String): String {
        val cleaned = value.trim()
            .replace(Regex("[^\\p{L}\\p{N} _-]"), "")
            .replace(Regex("\\s+"), "_")
            .trim('_')
        return cleaned.ifBlank { "Meu_desenho" }.take(45)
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
                val oldFile = autoSaveFile
                val newName = uniqueProjectName(
                    edit.text.toString().trim().ifBlank { projectName },
                    oldFile
                )
                projectName = newName
                val newFile = autoSaveFile
                if (oldFile.exists() && oldFile != newFile) {
                    if (!oldFile.renameTo(newFile)) {
                        projectName = oldFile.nameWithoutExtension.replace('_', ' ')
                        Toast.makeText(this, "Não foi possível renomear o arquivo do projeto.", Toast.LENGTH_LONG).show()
                        return@setPositiveButton
                    }
                    val oldThumbnail = projectThumbnailFile(oldFile.nameWithoutExtension)
                    if (oldThumbnail.exists()) {
                        oldThumbnail.renameTo(projectThumbnailFile(newFile.nameWithoutExtension))
                    }
                }
                getSharedPreferences("biriri-settings", MODE_PRIVATE).edit()
                    .putString("last-project", projectName).apply()
                projectTitleView?.text = projectName
                saveProject(silent = true)
            }
            .show()
    }

    private fun saveProject(silent: Boolean) {
        try {
            drawingSurface?.let { surface ->
                surface.saveDocument(autoSaveFile)
                updateProjectThumbnail(surface)
            }
            if (!silent) Toast.makeText(this, "Projeto salvo neste aparelho.", Toast.LENGTH_SHORT).show()
        } catch (error: Exception) {
            Toast.makeText(this, "Não foi possível salvar: ${error.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    private fun projectThumbnailFile(baseName: String): File =
        File(projectsDirectory, "$baseName.preview.png")

    private fun updateProjectThumbnail(surface: DrawingSurfaceView) {
        var fullSize: Bitmap? = null
        var thumbnail: Bitmap? = null
        try {
            val sourceBitmap = surface.exportBitmap()
            fullSize = sourceBitmap
            val previewBitmap = Bitmap.createBitmap(120, 160, Bitmap.Config.ARGB_8888)
            thumbnail = previewBitmap
            val canvas = android.graphics.Canvas(previewBitmap)
            canvas.drawColor(paper)
            val scale = minOf(120f / sourceBitmap.width, 160f / sourceBitmap.height)
            val width = sourceBitmap.width * scale
            val height = sourceBitmap.height * scale
            val left = (120f - width) / 2f
            val top = (160f - height) / 2f
            val paint = android.graphics.Paint(
                android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG
            )
            canvas.drawBitmap(
                sourceBitmap,
                null,
                android.graphics.RectF(left, top, left + width, top + height),
                paint
            )
            projectsDirectory.mkdirs()
            java.io.FileOutputStream(projectThumbnailFile(autoSaveFile.nameWithoutExtension)).use { output ->
                previewBitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            }
        } catch (_: Exception) {
            // Thumbnail failure must never block the project save.
        } finally {
            thumbnail?.recycle()
            fullSize?.recycle()
        }
    }

    private fun startImageImport() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        try {
            startActivityForResult(intent, REQUEST_IMPORT)
        } catch (_: Exception) {
            Toast.makeText(this, "Não foi possível abrir o seletor de imagens.", Toast.LENGTH_LONG).show()
        }
    }

    private fun importImageAsLayer(uri: Uri) {
        val stagedFile = File(cacheDir, "biriri-import-${System.nanoTime()}.image")
        try {
            // Some gallery/cloud providers expose a one-shot stream or expire the
            // grant after returning the picker. Stage it once, then decode locally.
            val input = contentResolver.openInputStream(uri)
                ?: throw IOException("O Android não conseguiu abrir a imagem selecionada.")
            input.use { source ->
                stagedFile.outputStream().use { target ->
                    val buffer = ByteArray(64 * 1024)
                    var totalBytes = 0L
                    while (true) {
                        val count = source.read(buffer)
                        if (count < 0) break
                        totalBytes += count
                        if (totalBytes > MAX_IMPORT_BYTES) {
                            throw IOException("A imagem excede o limite de 80 MB.")
                        }
                        target.write(buffer, 0, count)
                    }
                    target.flush()
                }
            }
            if (!stagedFile.exists() || stagedFile.length() == 0L) {
                throw IOException("O arquivo selecionado está vazio ou indisponível.")
            }

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(stagedFile.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                throw IllegalArgumentException("O arquivo não contém uma imagem compatível.")
            }

            val maxDimension = maxOf(canvasWidth, canvasHeight) * 2
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDimension ||
                bounds.outHeight / sampleSize > maxDimension
            ) {
                sampleSize *= 2
            }
            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bitmap = BitmapFactory.decodeFile(stagedFile.absolutePath, options)
                ?: throw IllegalArgumentException("Não foi possível decodificar a imagem selecionada.")
            showImageImportOptionsDialog(bitmap)
        } catch (error: OutOfMemoryError) {
            Toast.makeText(this, "Memória insuficiente para abrir essa imagem.", Toast.LENGTH_LONG).show()
        } catch (error: Exception) {
            Toast.makeText(
                this,
                "Falha ao abrir a imagem escolhida: ${error.localizedMessage ?: error.javaClass.simpleName}",
                Toast.LENGTH_LONG
            ).show()
        } finally {
            stagedFile.delete()
        }
    }

    private fun showImageImportOptionsDialog(source: Bitmap) {
        val surface = drawingSurface
        if (surface == null) {
            source.recycle()
            return
        }
        var sourceTransferred = false
        val dialog = AlertDialog.Builder(this)
            .setTitle("Como usar esta imagem?")
            .setItems(
                arrayOf(
                    "Preparar base fixa + contorno + cores",
                    "Janela de referência flutuante",
                    "Camada de referência no canvas",
                    "Extrair traço e criar camadas",
                    "Imagem normal na tela"
                )
            ) { _, which ->
                when (which) {
                    0 -> {
                        val imported = surface.importTraceWorkspace(source)
                        source.recycle()
                        if (imported) {
                            saveProject(silent = true)
                            refreshDocumentStatus()
                            Toast.makeText(
                                this,
                                "Espaço de traçado criado: Imagem-base bloqueada, Contorno em cima e Cores abaixo.",
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            Toast.makeText(
                                this,
                                "Não foi possível preparar o traçado. São necessárias duas vagas de camada e memória suficiente.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                    1 -> {
                        sourceTransferred = true
                        showReferenceWindow(source)
                    }
                    2 -> {
                        val imported = surface.importBitmapAsLayer(
                            source,
                            "Referência",
                            opacity = 0.38f,
                            locked = true,
                            selectAfterImport = false,
                            insertBelowCurrent = true
                        )
                        source.recycle()
                        if (imported) {
                            saveProject(silent = true)
                            refreshDocumentStatus()
                            Toast.makeText(this, "Referência inserida atrás do desenho. Ajuste a opacidade na pilha de camadas.", Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(this, "Não foi possível adicionar a referência: limite de camadas ou memória.", Toast.LENGTH_LONG).show()
                        }
                    }
                    3 -> {
                        sourceTransferred = true
                        showLineExtractionDialog(source)
                    }
                    4 -> {
                        val imported = surface.importBitmapAsLayer(
                            source, "Imagem ${surface.layerInfo().size}"
                        )
                        source.recycle()
                        if (imported) {
                            saveProject(silent = true)
                            refreshDocumentStatus()
                            Toast.makeText(this, "Imagem adicionada como camada.", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(this, "Não foi possível importar: verifique o limite de camadas.", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
            .setNegativeButton("Cancelar", null)
            .create()
        dialog.setOnDismissListener {
            if (!sourceTransferred && !source.isRecycled) source.recycle()
        }
        dialog.show()
    }

    private fun toggleReferenceWindow() {
        val current = referenceWindow
        if (current == null) {
            if (referenceImageFile.exists()) restoreReferenceWindow() else startImageImport()
            return
        }
        current.visibility = if (current.visibility == View.VISIBLE) View.GONE else View.VISIBLE
    }

    private fun detachReferenceWindow() {
        referenceWindow?.let { view ->
            (view.parent as? ViewGroup)?.removeView(view)
        }
        referenceWindow = null
        referenceBitmap?.takeIf { !it.isRecycled }?.recycle()
        referenceBitmap = null
    }

    private fun restoreReferenceWindow() {
        val image = BitmapFactory.decodeFile(referenceImageFile.absolutePath) ?: return
        showReferenceBitmap(image, persist = false)
    }

    private fun showReferenceWindow(source: Bitmap) {
        val maxDimension = 1100
        val scale = minOf(
            1f,
            maxDimension.toFloat() / source.width,
            maxDimension.toFloat() / source.height
        )
        val prepared = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                source,
                (source.width * scale).toInt().coerceAtLeast(1),
                (source.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            source
        }
        if (prepared !== source && !source.isRecycled) source.recycle()
        showReferenceBitmap(prepared, persist = true)
    }

    private fun showReferenceBitmap(bitmap: Bitmap, persist: Boolean) {
        val root = studioRootFrame
        if (root == null) {
            if (!bitmap.isRecycled) bitmap.recycle()
            return
        }
        try {
            if (persist) {
                referenceImageFile.parentFile?.mkdirs()
                referenceImageFile.outputStream().use { output ->
                    if (!bitmap.compress(Bitmap.CompressFormat.WEBP, 86, output)) {
                        throw IOException("Falha ao guardar a imagem de referência.")
                    }
                }
            }
            referenceBitmap?.takeIf { it !== bitmap && !it.isRecycled }?.recycle()
            referenceBitmap = bitmap
            referenceWindow?.let { root.removeView(it) }

            val panel = FrameLayout(this).apply {
                background = rounded(
                    Color.argb(218, 13, 9, 20),
                    dp(12),
                    Color.argb(130, 149, 101, 234),
                    dp(1)
                )
                elevation = dp(15).toFloat()
                clipToPadding = true
                clipChildren = true
            }
            val image = ImageView(this).apply {
                setImageBitmap(bitmap)
                scaleType = ImageView.ScaleType.FIT_CENTER
                contentDescription = "Imagem de referência. Arraste a barra superior para mover e o canto inferior para redimensionar."
                setBackgroundColor(Color.argb(90, 255, 255, 255))
            }
            panel.addView(image, FrameLayout.LayoutParams(-1, -1).apply {
                setMargins(dp(6), dp(40), dp(6), dp(27))
            })

            val header = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = rounded(Color.argb(235, 22, 16, 32), dp(9))
                setPadding(dp(7), 0, dp(3), 0)
            }
            header.addView(
                text("REFERÊNCIA", 8f, primaryText, true, true),
                LinearLayout.LayoutParams(0, dp(34), 1f)
            )
            header.addView(iconButton("−", "Ocultar referência") {
                panel.visibility = View.GONE
            }, LinearLayout.LayoutParams(dp(29), dp(29)))
            header.addView(iconButton("×", "Remover referência") {
                root.removeView(panel)
                referenceWindow = null
                referenceBitmap?.takeIf { !it.isRecycled }?.recycle()
                referenceBitmap = null
                referenceImageFile.delete()
            }, LinearLayout.LayoutParams(dp(29), dp(29)))
            panel.addView(header, FrameLayout.LayoutParams(-1, dp(35), Gravity.TOP).apply {
                setMargins(dp(4), dp(4), dp(4), 0)
            })

            val resize = text("↘", 17f, accentBright, true, false).apply {
                gravity = Gravity.CENTER
                background = rounded(Color.argb(225, 42, 27, 62), dp(7))
                contentDescription = "Redimensionar janela de referência"
            }
            panel.addView(resize, FrameLayout.LayoutParams(dp(27), dp(25), Gravity.END or Gravity.BOTTOM).apply {
                rightMargin = dp(4)
                bottomMargin = dp(3)
            })

            var dragRawX = 0f
            var dragRawY = 0f
            var dragTranslationX = 0f
            var dragTranslationY = 0f
            header.setOnTouchListener { _, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        dragRawX = event.rawX
                        dragRawY = event.rawY
                        dragTranslationX = panel.translationX
                        dragTranslationY = panel.translationY
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        panel.translationX = dragTranslationX + event.rawX - dragRawX
                        panel.translationY = dragTranslationY + event.rawY - dragRawY
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> true
                    else -> true
                }
            }

            var resizeRawX = 0f
            var resizeRawY = 0f
            var startWidth = dp(238)
            var startHeight = dp(258)
            resize.setOnTouchListener { _, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        val params = panel.layoutParams
                        startWidth = params.width
                        startHeight = params.height
                        resizeRawX = event.rawX
                        resizeRawY = event.rawY
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val maxWidth = (root.width - dp(24)).coerceAtLeast(dp(150))
                        val maxHeight = (root.height - dp(80)).coerceAtLeast(dp(150))
                        val params = panel.layoutParams as FrameLayout.LayoutParams
                        params.width = (startWidth + event.rawX - resizeRawX).toInt().coerceIn(dp(150), maxWidth)
                        params.height = (startHeight + event.rawY - resizeRawY).toInt().coerceIn(dp(160), maxHeight)
                        panel.layoutParams = params
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> true
                    else -> true
                }
            }

            val layout = FrameLayout.LayoutParams(dp(238), dp(258), Gravity.TOP or Gravity.END).apply {
                topMargin = dp(66)
                rightMargin = dp(68)
            }
            root.addView(panel, layout)
            referenceWindow = panel
            if (persist) Toast.makeText(this, "Referência aberta. Arraste pela barra superior e redimensione pelo canto inferior.", Toast.LENGTH_LONG).show()
        } catch (error: Exception) {
            if (!bitmap.isRecycled) bitmap.recycle()
            referenceBitmap = null
            Toast.makeText(this, "Não foi possível abrir a referência: ${error.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    private fun showLineExtractionDialog(source: Bitmap) {
        val surface = drawingSurface
        if (surface == null) {
            if (!source.isRecycled) source.recycle()
            return
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(6), dp(14), dp(4))
        }
        val preview = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            background = rounded(0xFF2B2533.toInt(), dp(9), divider, dp(1))
            contentDescription = "Prévia do traço extraído"
        }
        content.addView(preview, LinearLayout.LayoutParams(-1, dp(178)))

        var blackPoint = 38
        var whitePoint = 238
        var midpoint = 150
        val blackValue = text("38", 8f, accentBright, true, false)
        val whiteValue = text("238", 8f, accentBright, true, false)
        val midValue = text("150", 8f, accentBright, true, false)

        var whiteSeekBar: SeekBar? = null
        fun currentLevels(): LineArtLevels = LineArtLevels(
            blackPoint = blackPoint.coerceIn(0, 254),
            whitePoint = whitePoint.coerceIn((blackPoint + 1).coerceAtMost(255), 255),
            midpoint = midpoint.coerceIn(0, 255)
        )

        fun refreshPreview() {
            val next = LineArtExtractor.create(source, dp(220), dp(178), currentLevels())
            val previous = preview.tag as? Bitmap
            preview.setImageBitmap(next)
            preview.tag = next
            if (previous != null && !previous.isRecycled) previous.recycle()
        }

        fun levelRow(
            label: String,
            maxValue: Int,
            initial: Int,
            valueLabel: TextView,
            update: (Int) -> Unit
        ) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            row.addView(text(label, 7.5f, muted, true, true), LinearLayout.LayoutParams(dp(75), dp(35)))
            val seek = SeekBar(this).apply {
                if (label == "BRANCO") {
                    min = 1
                    whiteSeekBar = this
                }
                max = maxValue
                progress = initial
                progressTintList = ColorStateList.valueOf(accent)
                thumbTintList = ColorStateList.valueOf(accentBright)
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                        valueLabel.text = progress.toString()
                        update(progress)
                    }
                    override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                    override fun onStopTrackingTouch(seekBar: SeekBar?) {
                        refreshPreview()
                    }
                })
            }
            row.addView(seek, LinearLayout.LayoutParams(0, dp(35), 1f))
            row.addView(valueLabel, LinearLayout.LayoutParams(dp(32), dp(35)))
            content.addView(row)
        }

        levelRow("PRETO", 254, blackPoint, blackValue) {
            blackPoint = it
            val minimumWhite = (blackPoint + 1).coerceAtMost(255)
            whiteSeekBar?.let { seek ->
                seek.min = minimumWhite
                if (whitePoint < minimumWhite) seek.progress = minimumWhite
            }
        }
        levelRow("BRANCO", 255, whitePoint, whiteValue) { whitePoint = it }
        levelRow("MEIO-TOM", 255, midpoint, midValue) { midpoint = it }
        refreshPreview()

        val dialog = AlertDialog.Builder(this)
            .setTitle("Extrair desenho de linha")
            .setMessage("Ajuste o preto, branco e meio-tom. As áreas brancas viram transparência para pintar em uma camada abaixo.")
            .setView(content)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Criar camadas", null)
            .create()
        dialog.setOnDismissListener {
            val bitmap = preview.tag as? Bitmap
            if (bitmap != null && !bitmap.isRecycled) bitmap.recycle()
            if (!source.isRecycled) source.recycle()
        }
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val imported = surface.importLineArtAsLayers(source, currentLevels())
                if (imported) {
                    saveProject(silent = true)
                    refreshDocumentStatus()
                    Toast.makeText(this, "Traço extraído. A camada Cores ficou selecionada abaixo do desenho.", Toast.LENGTH_LONG).show()
                    dialog.dismiss()
                } else {
                    Toast.makeText(this, "Não foi possível extrair: são necessárias duas vagas de camada e espaço de memória.", Toast.LENGTH_LONG).show()
                }
            }
        }
        dialog.show()
    }

    private fun beginPngExport() {
        val surface = drawingSurface ?: run {
            Toast.makeText(this, "Abra um desenho antes de exportar.", Toast.LENGTH_SHORT).show()
            return
        }
        saveProject(silent = true)
        val bitmap = try {
            surface.exportBitmap()
        } catch (_: OutOfMemoryError) {
            Toast.makeText(this, "Memória insuficiente para preparar o PNG. Feche outras telas e tente novamente.", Toast.LENGTH_LONG).show()
            return
        } catch (error: Exception) {
            Toast.makeText(this, "Não foi possível preparar a imagem: ${error.localizedMessage}", Toast.LENGTH_LONG).show()
            return
        }
        val name = "${projectName.replace(Regex("[^A-Za-z0-9_-]"), "_")}.png"
        exportPngBitmap(bitmap, name, REQUEST_EXPORT)
    }

    private fun beginLayerPngExport(layerId: Int, layerName: String) {
        val surface = drawingSurface ?: return
        saveProject(silent = true)
        val bitmap = try {
            surface.exportLayerBitmap(layerId)
        } catch (_: OutOfMemoryError) {
            null
        }
        if (bitmap == null) {
            Toast.makeText(this, "Não foi possível preparar a camada para exportação.", Toast.LENGTH_LONG).show()
            return
        }
        val safeName = layerName.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val project = projectName.replace(Regex("[^A-Za-z0-9_-]"), "_")
        exportPngBitmap(bitmap, "${project}_$safeName.png", REQUEST_LAYER_EXPORT)
    }

    private fun exportPngBitmap(bitmap: Bitmap, fileName: String, fallbackRequestCode: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            var destination: Uri? = null
            try {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                    put(
                        MediaStore.MediaColumns.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + "/BIRIRI PAINTS"
                    )
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val targetUri = contentResolver.insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    values
                ) ?: throw IOException("O Android não criou o destino do arquivo.")
                destination = targetUri

                val output = contentResolver.openOutputStream(targetUri, "w")
                    ?: throw IOException("O Android não abriu o arquivo para gravação.")
                output.use { stream ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                        throw IOException("O codificador PNG não conseguiu gravar a imagem.")
                    }
                    stream.flush()
                }

                val publish = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }
                val updatedRows = contentResolver.update(targetUri, publish, null, null)
                if (updatedRows <= 0) throw IOException("A imagem foi gravada, mas não pôde ser publicada na galeria.")

                if (!bitmap.isRecycled) bitmap.recycle()
                Toast.makeText(
                    this,
                    "Imagem exportada para Pictures/BIRIRI PAINTS.",
                    Toast.LENGTH_LONG
                ).show()
                return
            } catch (error: OutOfMemoryError) {
                destination?.let { runCatching { contentResolver.delete(it, null, null) } }
                if (!bitmap.isRecycled) bitmap.recycle()
                Toast.makeText(this, "Memória insuficiente para exportar esta imagem.", Toast.LENGTH_LONG).show()
                return
            } catch (error: Exception) {
                destination?.let { runCatching { contentResolver.delete(it, null, null) } }
                Toast.makeText(
                    this,
                    "A galeria não aceitou o arquivo (${error.localizedMessage ?: error.javaClass.simpleName}). Escolha uma pasta para salvar o PNG.",
                    Toast.LENGTH_LONG
                ).show()
                openPngSavePicker(bitmap, fileName, fallbackRequestCode)
                return
            }
        }

        openPngSavePicker(bitmap, fileName, fallbackRequestCode)
    }

    private fun openPngSavePicker(bitmap: Bitmap, fileName: String, requestCode: Int) {
        pendingExportBitmap?.takeIf { !it.isRecycled }?.recycle()
        pendingExportBitmap = bitmap
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/png"
            putExtra(Intent.EXTRA_TITLE, fileName)
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            startActivityForResult(intent, requestCode)
        } catch (error: Exception) {
            pendingExportBitmap?.takeIf { !it.isRecycled }?.recycle()
            pendingExportBitmap = null
            Toast.makeText(
                this,
                "Não foi possível abrir o seletor de arquivos: ${error.localizedMessage}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt().coerceAtLeast(1)

    companion object {
        private const val REQUEST_EXPORT = 4102
        private const val REQUEST_IMPORT = 4103
        private const val REQUEST_LAYER_EXPORT = 4104
        private const val MAX_IMPORT_BYTES = 80L * 1024L * 1024L
        private const val TITLE_VIEW_ID = 0xB171
    }
}

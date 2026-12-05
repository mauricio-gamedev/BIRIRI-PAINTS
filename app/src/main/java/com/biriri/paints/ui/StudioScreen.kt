package com.biriri.paints.ui

import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Redo
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.biriri.paints.engine.BrushSettings
import com.biriri.paints.engine.DrawingSurfaceView
import com.biriri.paints.ui.theme.QuartoVerde

@Composable
fun StudioScreen() {
    var brushSize by remember { mutableStateOf(8f) }
    var pressureEnabled by remember { mutableStateOf(false) }
    var selectedTool by remember { mutableStateOf(DrawingSurfaceView.Tool.BRUSH) }
    var drawingView by remember { mutableStateOf<DrawingSurfaceView?>(null) }

    val brushSettings = BrushSettings(
        sizeDp = brushSize,
        pressureEnabled = pressureEnabled
    )

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(QuartoVerde.Background)
    ) {
        ToolRail(
            selectedTool = selectedTool,
            onSelectTool = { selectedTool = it },
            onUndo = { drawingView?.undo() },
            onRedo = { drawingView?.redo() }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            StudioTopBar()

            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(16.dp))
                        .background(QuartoVerde.Surface)
                        .border(
                            width = 1.dp,
                            color = QuartoVerde.Mist.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .padding(8.dp)
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { context ->
                            DrawingSurfaceView(context, QuartoVerde.Paper.toArgb()).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                drawingView = this
                                this.brushSettings = brushSettings
                                selectedTool = selectedTool
                            }
                        },
                        update = { view ->
                            drawingView = view
                            view.brushSettings = brushSettings
                            view.selectedTool = selectedTool
                        }
                    )
                }

                BrushInspector(
                    brushSize = brushSize,
                    pressureEnabled = pressureEnabled,
                    onBrushSizeChange = { brushSize = it },
                    onPressureChange = { pressureEnabled = it }
                )
            }
        }
    }
}

@Composable
private fun ToolRail(
    selectedTool: DrawingSurfaceView.Tool,
    onSelectTool: (DrawingSurfaceView.Tool) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(76.dp)
            .fillMaxHeight()
            .background(QuartoVerde.Surface.copy(alpha = 0.92f))
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "BP",
            color = QuartoVerde.Accent,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )
        Spacer(Modifier.height(18.dp))

        ToolItem(
            icon = Icons.Outlined.Create,
            label = "Pincel",
            selected = selectedTool == DrawingSurfaceView.Tool.BRUSH,
            onClick = { onSelectTool(DrawingSurfaceView.Tool.BRUSH) }
        )
        ToolItem(
            icon = Icons.Outlined.RemoveCircleOutline,
            label = "Borracha",
            selected = selectedTool == DrawingSurfaceView.Tool.ERASER,
            onClick = { onSelectTool(DrawingSurfaceView.Tool.ERASER) }
        )

        Spacer(Modifier.weight(1f))
        IconButton(onClick = onUndo) {
            Icon(
                imageVector = Icons.Outlined.Undo,
                contentDescription = "Desfazer",
                tint = QuartoVerde.Paper
            )
        }
        IconButton(onClick = onRedo) {
            Icon(
                imageVector = Icons.Outlined.Redo,
                contentDescription = "Refazer",
                tint = QuartoVerde.Paper
            )
        }
        Text(
            text = "FERRAMENTAS",
            color = QuartoVerde.Mist,
            fontSize = 8.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun ToolItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val foreground = if (selected) QuartoVerde.Background else QuartoVerde.Paper
    val background = if (selected) QuartoVerde.Accent else Color.Transparent

    Column(
        modifier = Modifier
            .padding(horizontal = 7.dp, vertical = 5.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = foreground
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            color = foreground,
            fontSize = 9.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun StudioTopBar() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(62.dp)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "BIRIRI PAINTS",
                color = QuartoVerde.Paper,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Text(
                text = "DRAW STUDIO  /  NOVO PROJETO",
                color = QuartoVerde.Sage,
                fontSize = 9.sp,
                letterSpacing = 1.sp
            )
        }
        Spacer(Modifier.weight(1f))
        Text(
            text = "RASCUNHO",
            color = QuartoVerde.Mist,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun BrushInspector(
    brushSize: Float,
    pressureEnabled: Boolean,
    onBrushSizeChange: (Float) -> Unit,
    onPressureChange: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier
            .width(226.dp)
            .fillMaxHeight(),
        color = QuartoVerde.Glass,
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            QuartoVerde.Mist.copy(alpha = 0.14f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = null,
                    tint = QuartoVerde.Accent
                )
                Text(
                    text = "PINCEL",
                    modifier = Modifier.padding(start = 8.dp),
                    color = QuartoVerde.Paper,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }

            Spacer(Modifier.height(22.dp))
            Text(
                text = "Espessura  /  " + brushSize.toInt() + " dp",
                color = QuartoVerde.Paper,
                fontSize = 11.sp
            )
            Slider(
                value = brushSize,
                onValueChange = onBrushSizeChange,
                valueRange = 1f..48f,
                steps = 46
            )

            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Pressão", color = QuartoVerde.Paper, fontSize = 11.sp)
                    Text(
                        "Caneta compatível",
                        color = QuartoVerde.Sage,
                        fontSize = 9.sp
                    )
                }
                Switch(
                    checked = pressureEnabled,
                    onCheckedChange = onPressureChange
                )
            }

            Spacer(Modifier.height(22.dp))
            Surface(
                color = QuartoVerde.Surface.copy(alpha = 0.85f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Layers,
                            contentDescription = null,
                            tint = QuartoVerde.Sage
                        )
                        Text(
                            text = "CAMADAS",
                            modifier = Modifier.padding(start = 8.dp),
                            color = QuartoVerde.Paper,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Camada 1",
                        color = QuartoVerde.Paper,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "Camada base",
                        color = QuartoVerde.Sage,
                        fontSize = 9.sp
                    )
                }
            }
        }
    }
}

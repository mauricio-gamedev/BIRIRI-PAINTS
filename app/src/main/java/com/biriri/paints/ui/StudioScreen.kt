package com.biriri.paints.ui

import android.view.ViewGroup
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material.icons.outlined.Redo
import androidx.compose.material.icons.outlined.RemoveCircleOutline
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
import com.biriri.paints.ui.theme.BiririPalette

private val BrushPalette = listOf(
    BiririPalette.Ink,
    Color(0xFF7C3AED),
    Color(0xFFB36BE8),
    Color(0xFFE45B93),
    Color(0xFF3978D4),
    Color(0xFF20A27C),
    Color(0xFFF0A93B),
    Color(0xFFFFFDFF)
)

@Composable
fun StudioScreen() {
    var brushSize by remember { mutableStateOf(8f) }
    var brushOpacity by remember { mutableStateOf(1f) }
    var pressureEnabled by remember { mutableStateOf(false) }
    var selectedColor by remember { mutableStateOf(BiririPalette.Ink) }
    var selectedTool by remember { mutableStateOf(DrawingSurfaceView.Tool.BRUSH) }
    var drawingView by remember { mutableStateOf<DrawingSurfaceView?>(null) }

    val brushSettings = BrushSettings(
        sizeDp = brushSize,
        colorArgb = selectedColor.toArgb(),
        opacity = brushOpacity,
        pressureEnabled = pressureEnabled
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BiririPalette.Background)
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        StudioTopBar(
            onUndo = { drawingView?.undo() },
            onRedo = { drawingView?.redo() }
        )

        Spacer(Modifier.height(7.dp))

        ToolStrip(
            selectedTool = selectedTool,
            onSelectTool = { selectedTool = it }
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 9.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(BiririPalette.Panel)
                .border(
                    width = 1.dp,
                    color = BiririPalette.Divider,
                    shape = RoundedCornerShape(15.dp)
                )
                .padding(5.dp)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    DrawingSurfaceView(context, BiririPalette.Canvas.toArgb()).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        drawingView = this
                        this.brushSettings = brushSettings
                        this.selectedTool = selectedTool
                    }
                },
                update = { view ->
                    drawingView = view
                    view.brushSettings = brushSettings
                    view.selectedTool = selectedTool
                }
            )
        }

        BrushControls(
            brushSize = brushSize,
            brushOpacity = brushOpacity,
            pressureEnabled = pressureEnabled,
            selectedColor = selectedColor,
            onBrushSizeChange = { brushSize = it },
            onBrushOpacityChange = { brushOpacity = it },
            onPressureChange = { pressureEnabled = it },
            onColorChange = { selectedColor = it }
        )
    }
}

@Composable
private fun StudioTopBar(
    onUndo: () -> Unit,
    onRedo: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(43.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(BiririPalette.Accent),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "BP",
                color = BiririPalette.Background,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                fontSize = 13.sp
            )
        }

        Spacer(Modifier.width(9.dp))

        Column {
            Text(
                text = "BIRIRI PAINTS",
                color = BiririPalette.Text,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 0.5.sp
            )
            Text(
                text = "DRAW STUDIO",
                color = BiririPalette.Muted,
                fontSize = 8.sp,
                letterSpacing = 1.2.sp
            )
        }

        Spacer(Modifier.weight(1f))

        IconButton(onClick = onUndo) {
            Icon(
                imageVector = Icons.Outlined.Undo,
                contentDescription = "Desfazer",
                tint = BiririPalette.Text
            )
        }
        IconButton(onClick = onRedo) {
            Icon(
                imageVector = Icons.Outlined.Redo,
                contentDescription = "Refazer",
                tint = BiririPalette.Text
            )
        }
    }
}

@Composable
private fun ToolStrip(
    selectedTool: DrawingSurfaceView.Tool,
    onSelectTool: (DrawingSurfaceView.Tool) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ToolButton(
            icon = Icons.Outlined.Create,
            label = "Pincel",
            selected = selectedTool == DrawingSurfaceView.Tool.BRUSH,
            onClick = { onSelectTool(DrawingSurfaceView.Tool.BRUSH) }
        )
        ToolButton(
            icon = Icons.Outlined.RemoveCircleOutline,
            label = "Borracha",
            selected = selectedTool == DrawingSurfaceView.Tool.ERASER,
            onClick = { onSelectTool(DrawingSurfaceView.Tool.ERASER) }
        )
    }
}

@Composable
private fun ToolButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(11.dp)
    val foreground = if (selected) BiririPalette.AccentBright else BiririPalette.Text
    val container = if (selected) BiririPalette.Selected else BiririPalette.Panel

    Row(
        modifier = Modifier
            .clip(shape)
            .background(container)
            .border(
                width = 1.dp,
                color = if (selected) BiririPalette.Accent else BiririPalette.Divider,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = foreground,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            color = foreground,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
private fun BrushControls(
    brushSize: Float,
    brushOpacity: Float,
    pressureEnabled: Boolean,
    selectedColor: Color,
    onBrushSizeChange: (Float) -> Unit,
    onBrushOpacityChange: (Float) -> Unit,
    onPressureChange: (Boolean) -> Unit,
    onColorChange: (Color) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = BiririPalette.Panel,
        shape = RoundedCornerShape(15.dp),
        border = BorderStroke(1.dp, BiririPalette.Divider)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "ESPESSURA",
                    color = BiririPalette.Muted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = brushSize.toInt().toString() + " dp",
                    color = BiririPalette.Text,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Slider(
                value = brushSize,
                onValueChange = onBrushSizeChange,
                valueRange = 1f..48f,
                steps = 46
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "OPACIDADE",
                    color = BiririPalette.Muted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = ((brushOpacity * 100).toInt()).toString() + "%",
                    color = BiririPalette.Text,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Slider(
                value = brushOpacity,
                onValueChange = onBrushOpacityChange,
                valueRange = 0.05f..1f,
                steps = 18
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "COR",
                    color = BiririPalette.Muted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BrushPalette.forEach { color ->
                        ColorSwatch(
                            color = color,
                            selected = selectedColor == color,
                            onClick = { onColorChange(color) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PRESSÃO",
                        color = BiririPalette.Text,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Variação com caneta compatível",
                        color = BiririPalette.Muted,
                        fontSize = 8.sp
                    )
                }
                Switch(
                    checked = pressureEnabled,
                    onCheckedChange = onPressureChange
                )
            }
        }
    }
}

@Composable
private fun ColorSwatch(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(25.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) BiririPalette.AccentBright else BiririPalette.Divider,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
    )
}

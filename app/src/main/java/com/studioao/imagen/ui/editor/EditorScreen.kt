package com.studioao.imagen.ui.editor

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studioao.imagen.ui.theme.*

@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    initialImagePath: String? = null
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(initialImagePath) {
        if (initialImagePath != null && state.layers.isEmpty()) {
            val bm = BitmapFactory.decodeFile(initialImagePath)
            if (bm != null) {
                viewModel.addLayer("Imagen Base", bm)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PrimaryDark)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Barra superior de herramientas: Deshacer, Rehacer, Guardar, Exportar, Capas
            Surface(
                color = SurfaceDark,
                modifier = Modifier.fillMaxWidth(),
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row {
                        IconButton(onClick = { viewModel.undo() }, enabled = state.canUndo) {
                            Icon(Icons.Default.Undo, contentDescription = "Deshacer", tint = if (state.canUndo) AccentGold else TextSecondary.copy(alpha = 0.3f))
                        }
                        IconButton(onClick = { viewModel.redo() }, enabled = state.canRedo) {
                            Icon(Icons.Default.Redo, contentDescription = "Rehacer", tint = if (state.canRedo) AccentGold else TextSecondary.copy(alpha = 0.3f))
                        }
                    }

                    Row {
                        IconButton(onClick = { viewModel.exportCanvas(true) }) {
                            Icon(Icons.Default.Download, contentDescription = "Exportar PNG", tint = AccentGold)
                        }
                        IconButton(onClick = { viewModel.toggleLayerPanel() }) {
                            Icon(Icons.Default.Layers, contentDescription = "Capas", tint = if (state.isLayerPanelOpen) AccentGoldBright else TextPrimary)
                        }
                    }
                }
            }

            // Lienzo interactivo de capas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color(0xFF0D0717))
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, rotation ->
                            viewModel.updateSelectedTransform(pan.x, pan.y, zoom, rotation)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .size(360.dp)
                        .background(Color(0xFF1E1530))
                        .border(1.dp, AccentGold.copy(alpha = 0.3f))
                ) {
                    drawIntoCanvas { canvas ->
                        val native = canvas.nativeCanvas
                        for (layer in state.layers) {
                            if (!layer.isVisible) continue
                            val bm = layer.bitmap ?: continue

                            native.save()
                            native.translate(layer.x, layer.y)
                            native.rotate(layer.rotation)
                            native.scale(layer.scale, layer.scale)

                            val paint = android.graphics.Paint().apply {
                                alpha = (layer.opacity * 255).toInt()
                            }
                            native.drawBitmap(bm, 0f, 0f, paint)
                            native.restore()
                        }
                    }
                }
            }

            // Barra inferior de edición de objetos
            Surface(
                color = SurfaceDark,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { viewModel.duplicateSelectedLayer() }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Duplicar", tint = AccentGold)
                    }
                    IconButton(onClick = { viewModel.deleteSelectedLayer() }) {
                        Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = Color(0xFFEF5350))
                    }
                    IconButton(onClick = { viewModel.setEraserMode(!state.isEraser) }) {
                        Icon(
                            if (state.isEraser) Icons.Default.Brush else Icons.Default.AutoFixHigh,
                            contentDescription = "Pincel/Borrador",
                            tint = if (state.isEraser) AccentGoldBright else TextPrimary
                        )
                    }
                }
            }
        }

        // Panel lateral deslizante de capas
        if (state.isLayerPanelOpen) {
            Surface(
                color = CardDark,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(260.dp)
                    .fillMaxHeight()
                    .padding(top = 56.dp),
                shadowElevation = 8.dp
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Capas (${state.layers.size})", color = AccentGold, fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))

                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(state.layers.reversed()) { layer ->
                            val isSelected = layer.id == state.selectedLayerId
                            Surface(
                                color = if (isSelected) SurfaceDark else Color.Transparent,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = layer.name,
                                        color = if (isSelected) AccentGold else TextPrimary,
                                        fontSize = 13.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { viewModel.toggleVisibility(layer.id) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            if (layer.isVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                            contentDescription = "Visibilidad",
                                            tint = TextSecondary
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.toggleLock(layer.id) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            if (layer.isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                            contentDescription = "Bloquear",
                                            tint = if (layer.isLocked) AccentGold else TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { viewModel.addLayer("Nueva Capa") },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("+ Agregar Capa", color = PrimaryDark)
                    }
                }
            }
        }
    }
}

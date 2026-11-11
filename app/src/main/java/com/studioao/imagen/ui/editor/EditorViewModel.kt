package com.studioao.imagen.ui.editor

import android.graphics.Bitmap
import android.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studioao.imagen.data.repository.ImageRepository
import com.studioao.imagen.data.repository.ProjectRepository
import com.studioao.imagen.domain.model.CanvasLayer
import com.studioao.imagen.domain.model.CanvasProject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.Stack

data class EditorUiState(
    val currentProject: CanvasProject = CanvasProject(name = "Proyecto Nuevo"),
    val layers: List<CanvasLayer> = emptyList(),
    val selectedLayerId: String? = null,
    val brushColor: Int = Color.parseColor("#E5C07B"),
    val brushSize: Float = 15f,
    val isEraser: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isLayerPanelOpen: Boolean = false,
    val exportedFile: File? = null
)

class EditorViewModel(
    private val projectRepository: ProjectRepository,
    private val imageRepository: ImageRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private val undoStack = Stack<List<CanvasLayer>>()
    private val redoStack = Stack<List<CanvasLayer>>()

    private fun pushHistory() {
        val snapshot = _uiState.value.layers.map { it.copy() }
        undoStack.push(snapshot)
        redoStack.clear()
        updateHistoryFlags()
    }

    private fun updateHistoryFlags() {
        _uiState.value = _uiState.value.copy(
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty()
        )
    }

    fun undo() {
        if (undoStack.isNotEmpty()) {
            val current = _uiState.value.layers.map { it.copy() }
            redoStack.push(current)
            val previous = undoStack.pop()
            _uiState.value = _uiState.value.copy(layers = previous)
            updateHistoryFlags()
        }
    }

    fun redo() {
        if (redoStack.isNotEmpty()) {
            val current = _uiState.value.layers.map { it.copy() }
            undoStack.push(current)
            val next = redoStack.pop()
            _uiState.value = _uiState.value.copy(layers = next)
            updateHistoryFlags()
        }
    }

    fun addLayer(name: String, bitmap: Bitmap? = null) {
        pushHistory()
        val newLayer = CanvasLayer(
            name = name,
            bitmap = bitmap
        )
        val updated = _uiState.value.layers + newLayer
        _uiState.value = _uiState.value.copy(layers = updated, selectedLayerId = newLayer.id)
    }

    fun duplicateSelectedLayer() {
        val selectedId = _uiState.value.selectedLayerId ?: return
        val layer = _uiState.value.layers.find { it.id == selectedId } ?: return
        pushHistory()
        val copy = layer.copy(
            id = java.util.UUID.randomUUID().toString(),
            name = "${layer.name} Copia",
            x = layer.x + 30f,
            y = layer.y + 30f
        )
        _uiState.value = _uiState.value.copy(layers = _uiState.value.layers + copy, selectedLayerId = copy.id)
    }

    fun deleteSelectedLayer() {
        val selectedId = _uiState.value.selectedLayerId ?: return
        pushHistory()
        val updated = _uiState.value.layers.filterNot { it.id == selectedId }
        _uiState.value = _uiState.value.copy(layers = updated, selectedLayerId = updated.lastOrNull()?.id)
    }

    fun selectLayer(layerId: String) {
        _uiState.value = _uiState.value.copy(selectedLayerId = layerId)
    }

    fun updateSelectedTransform(dx: Float, dy: Float, scaleFactor: Float, dRotation: Float) {
        val selectedId = _uiState.value.selectedLayerId ?: return
        val currentLayers = _uiState.value.layers.toMutableList()
        val idx = currentLayers.indexOfFirst { it.id == selectedId }
        if (idx != -1 && !currentLayers[idx].isLocked) {
            val l = currentLayers[idx]
            l.x += dx
            l.y += dy
            l.scale = (l.scale * scaleFactor).coerceIn(0.1f, 10f)
            l.rotation = (l.rotation + dRotation) % 360f
            _uiState.value = _uiState.value.copy(layers = currentLayers)
        }
    }

    fun toggleVisibility(layerId: String) {
        val currentLayers = _uiState.value.layers.toMutableList()
        val idx = currentLayers.indexOfFirst { it.id == layerId }
        if (idx != -1) {
            currentLayers[idx] = currentLayers[idx].copy(isVisible = !currentLayers[idx].isVisible)
            _uiState.value = _uiState.value.copy(layers = currentLayers)
        }
    }

    fun toggleLock(layerId: String) {
        val currentLayers = _uiState.value.layers.toMutableList()
        val idx = currentLayers.indexOfFirst { it.id == layerId }
        if (idx != -1) {
            currentLayers[idx] = currentLayers[idx].copy(isLocked = !currentLayers[idx].isLocked)
            _uiState.value = _uiState.value.copy(layers = currentLayers)
        }
    }

    fun setLayerOpacity(layerId: String, opacity: Float) {
        val currentLayers = _uiState.value.layers.toMutableList()
        val idx = currentLayers.indexOfFirst { it.id == layerId }
        if (idx != -1) {
            currentLayers[idx] = currentLayers[idx].copy(opacity = opacity.coerceIn(0f, 1f))
            _uiState.value = _uiState.value.copy(layers = currentLayers)
        }
    }

    fun toggleLayerPanel() {
        _uiState.value = _uiState.value.copy(isLayerPanelOpen = !_uiState.value.isLayerPanelOpen)
    }

    fun setBrushColor(color: Int) {
        _uiState.value = _uiState.value.copy(brushColor = color, isEraser = false)
    }

    fun setEraserMode(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(isEraser = enabled)
    }

    fun saveProject() {
        viewModelScope.launch {
            projectRepository.saveProject(_uiState.value.currentProject, _uiState.value.layers)
        }
    }

    fun exportCanvas(isPng: Boolean = true) {
        viewModelScope.launch {
            // Combinar todas las capas en un bitmap compuesto a máxima resolución
            val width = 1024
            val height = 1024
            val composite = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(composite)

            for (layer in _uiState.value.layers) {
                if (!layer.isVisible) continue
                val bm = layer.bitmap ?: continue
                val paint = android.graphics.Paint().apply {
                    alpha = (layer.opacity * 255).toInt()
                }
                canvas.save()
                canvas.translate(layer.x, layer.y)
                canvas.rotate(layer.rotation)
                canvas.scale(layer.scale, layer.scale)
                canvas.drawBitmap(bm, 0f, 0f, paint)
                canvas.restore()
            }

            val file = imageRepository.exportImage(composite, "StudioAO_Export_${System.currentTimeMillis()}", isPng)
            _uiState.value = _uiState.value.copy(exportedFile = file)
        }
    }
}

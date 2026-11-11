package com.studioao.imagen.domain.model

import android.graphics.Bitmap

enum class Sender {
    USER,
    AI,
    SYSTEM
}

enum class MessageType {
    TEXT,
    IMAGE_RESULT,
    IMAGE_EDIT,
    ERROR
}

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val sender: Sender,
    val type: MessageType = MessageType.TEXT,
    val text: String = "",
    val imageUri: String? = null,
    val prompt: String = "",
    val providerUsed: String = "gemini",
    val timestamp: Long = System.currentTimeMillis()
)

data class CanvasLayer(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    var x: Float = 0f,
    var y: Float = 0f,
    var scale: Float = 1.0f,
    var rotation: Float = 0f,
    var opacity: Float = 1.0f,
    var isVisible: Boolean = true,
    var isLocked: Boolean = false,
    val imagePath: String? = null,
    var bitmap: Bitmap? = null
)

data class CanvasProject(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val thumbnailPath: String? = null,
    val width: Int = 1024,
    val height: Int = 1024,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class CharacterItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val basePrompt: String,
    val avatarPath: String? = null,
    val tags: List<String> = emptyList()
)

data class OutfitItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val category: String, // prenda, accesorio, fondo
    val promptModifier: String,
    val previewPath: String? = null
)

data class CharacterPreset(
    val id: String = java.util.UUID.randomUUID().toString(),
    val characterId: String,
    val name: String,
    val fullPrompt: String,
    val previewPath: String? = null
)

enum class AIProviderType(val displayName: String) {
    GEMINI("Gemini Imagen 3"),
    FLUX("Flux (fal.ai / Replicate / HF)"),
    STABLE_DIFFUSION_SERVER("Stable Diffusion (Servidor Propio)"),
    LOCAL_DEVICE("IA Interna (100% en dispositivo)")
}

enum class QualityProfile(val displayName: String, val steps: Int) {
    RAPIDO("Rápido (1-2 pasos)", 2),
    EQUILIBRADO("Equilibrado (4 pasos)", 4),
    CALIDAD("Alta Calidad (8 pasos)", 8)
}

data class GenerationResult(
    val success: Boolean,
    val bitmap: Bitmap? = null,
    val imagePath: String? = null,
    val provider: AIProviderType,
    val errorMessage: String? = null,
    val latencyMs: Long = 0
)

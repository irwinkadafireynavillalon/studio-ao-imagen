package com.studioao.imagen.data.provider

import android.graphics.Bitmap
import com.studioao.imagen.domain.model.AIProviderType
import com.studioao.imagen.domain.model.GenerationResult

interface AIProvider {
    val providerType: AIProviderType

    /**
     * Texto a Imagen
     */
    suspend fun generateTextToImage(
        prompt: String,
        negativePrompt: String? = null,
        width: Int = 1024,
        height: Int = 1024
    ): GenerationResult

    /**
     * Imagen a Imagen (foto base + instrucción)
     */
    suspend fun generateImageToImage(
        inputImage: Bitmap,
        instructionPrompt: String,
        strength: Float = 0.75f
    ): GenerationResult

    /**
     * Edición guiada / Inpainting con máscara
     */
    suspend fun inpaint(
        inputImage: Bitmap,
        maskBitmap: Bitmap,
        instructionPrompt: String
    ): GenerationResult

    /**
     * Quitar fondo
     */
    suspend fun removeBackground(inputImage: Bitmap): GenerationResult

    /**
     * Upscale / Aumento de resolución
     */
    suspend fun upscale(inputImage: Bitmap, scaleFactor: Int = 2): GenerationResult

    /**
     * Probar conexión con el proveedor
     */
    suspend fun testConnection(): Pair<Boolean, String>
}

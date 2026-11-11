package com.studioao.imagen.data.repository

import android.content.Context
import android.graphics.Bitmap
import com.studioao.imagen.data.cache.ImageCacheManager
import com.studioao.imagen.data.provider.MultiProviderManager
import com.studioao.imagen.domain.model.GenerationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class ImageRepository(
    private val context: Context,
    private val providerManager: MultiProviderManager,
    private val cacheManager: ImageCacheManager
) {
    suspend fun generateImage(prompt: String): GenerationResult = withContext(Dispatchers.IO) {
        // 1. Revisar caché para evitar peticiones duplicadas
        val cached = cacheManager.getCachedImage(prompt)
        if (cached != null) {
            return@withContext GenerationResult(
                success = true,
                bitmap = cached,
                provider = com.studioao.imagen.domain.model.AIProviderType.LOCAL_DEVICE
            )
        }

        // 2. Ejecutar con la suite multi-proveedor con respaldo automático
        val result = providerManager.generateTextToImage(prompt)
        if (result.success && result.bitmap != null) {
            val savedPath = cacheManager.saveToCache(prompt, result.bitmap)
            return@withContext result.copy(imagePath = savedPath)
        }
        result
    }

    suspend fun editImage(baseBitmap: Bitmap, instruction: String): GenerationResult = withContext(Dispatchers.IO) {
        providerManager.generateImageToImage(baseBitmap, instruction)
    }

    suspend fun removeBackground(baseBitmap: Bitmap): GenerationResult = withContext(Dispatchers.IO) {
        providerManager.removeBackground(baseBitmap)
    }

    suspend fun upscale(baseBitmap: Bitmap, factor: Int = 2): GenerationResult = withContext(Dispatchers.IO) {
        providerManager.upscale(baseBitmap, factor)
    }

    suspend fun inpaint(baseBitmap: Bitmap, maskBitmap: Bitmap, instruction: String): GenerationResult = withContext(Dispatchers.IO) {
        providerManager.inpaint(baseBitmap, maskBitmap, instruction)
    }

    fun exportImage(bitmap: Bitmap, filename: String, isPng: Boolean): File {
        return cacheManager.exportToGallery(bitmap, filename, isPng)
    }
}

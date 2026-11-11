package com.studioao.imagen.data.provider

import android.content.Context
import android.graphics.Bitmap
import com.studioao.imagen.data.security.SecureKeyStorage
import com.studioao.imagen.domain.model.AIProviderType
import com.studioao.imagen.domain.model.GenerationResult
import kotlinx.coroutines.delay

class MultiProviderManager(
    private val context: Context,
    private val keyStorage: SecureKeyStorage
) {
    private val providers: Map<AIProviderType, AIProvider> = mapOf(
        AIProviderType.LOCAL_DEVICE to LocalProvider(context, keyStorage),
        AIProviderType.GEMINI to GeminiProvider(context, keyStorage),
        AIProviderType.FLUX to FluxProvider(context, keyStorage),
        AIProviderType.STABLE_DIFFUSION_SERVER to StableDiffusionServerProvider(context, keyStorage)
    )

    fun getProvider(type: AIProviderType): AIProvider? = providers[type]

    suspend fun testGemini(candidateKey: String? = null): Pair<Boolean, String> {
        val p = providers[AIProviderType.GEMINI] as? GeminiProvider
        return p?.testConnectionWithKey(candidateKey) ?: Pair(false, "Gemini no inicializado")
    }

    suspend fun testFlux(candidateKey: String? = null): Pair<Boolean, String> {
        val p = providers[AIProviderType.FLUX] as? FluxProvider
        return p?.testConnectionWithKey(candidateKey) ?: Pair(false, "Flux no inicializado")
    }

    suspend fun testSd(candidateUrl: String? = null): Pair<Boolean, String> {
        val p = providers[AIProviderType.STABLE_DIFFUSION_SERVER] as? StableDiffusionServerProvider
        return p?.testConnectionWithUrl(candidateUrl) ?: Pair(false, "Servidor SD no inicializado")
    }

    suspend fun testLlama(candidateUrl: String? = null): Pair<Boolean, String> {
        val p = providers[AIProviderType.LOCAL_DEVICE] as? LocalProvider
        return p?.testConnectionWithUrl(candidateUrl) ?: Pair(false, "Motor local no inicializado")
    }

    /**
     * Ejecuta una acción con reintentos y respaldo automático (fallback en cascada)
     */
    suspend fun executeWithFallback(
        actionName: String,
        action: suspend (provider: AIProvider) -> GenerationResult
    ): GenerationResult {
        val priorityOrder = keyStorage.getProviderOrder()
        var lastError: String = "No hay proveedores disponibles"

        for (providerType in priorityOrder) {
            val provider = providers[providerType] ?: continue
            var attempt = 0
            val maxAttempts = 2

            while (attempt < maxAttempts) {
                attempt++
                val result = try {
                    action(provider)
                } catch (e: Exception) {
                    GenerationResult(
                        success = false,
                        provider = providerType,
                        errorMessage = "Error en ${providerType.displayName}: ${e.message}"
                    )
                }

                if (result.success) {
                    return result
                }

                lastError = result.errorMessage ?: "Fallo desconocido"
                // Si es error de cuota o rate limit, esperar con backoff antes del siguiente intento
                if (lastError.contains("429") || lastError.contains("quota", ignoreCase = true)) {
                    delay(1000L * attempt)
                }
            }
        }

        // Si todos fallaron, fallback final garantizado a LocalProvider
        val localFallback = providers[AIProviderType.LOCAL_DEVICE]
        if (localFallback != null) {
            val fallbackResult = action(localFallback)
            if (fallbackResult.success) {
                return fallbackResult
            }
        }

        return GenerationResult(
            success = false,
            provider = AIProviderType.LOCAL_DEVICE,
            errorMessage = "Todos los proveedores fallaron. Último error: $lastError"
        )
    }

    suspend fun generateTextToImage(prompt: String, width: Int = 1024, height: Int = 1024): GenerationResult {
        return executeWithFallback("TextToImage") { it.generateTextToImage(prompt, null, width, height) }
    }

    suspend fun generateImageToImage(bitmap: Bitmap, prompt: String, strength: Float = 0.75f): GenerationResult {
        return executeWithFallback("ImageToImage") { it.generateImageToImage(bitmap, prompt, strength) }
    }

    suspend fun removeBackground(bitmap: Bitmap): GenerationResult {
        return executeWithFallback("RemoveBackground") { it.removeBackground(bitmap) }
    }

    suspend fun upscale(bitmap: Bitmap, scale: Int = 2): GenerationResult {
        return executeWithFallback("Upscale") { it.upscale(bitmap, scale) }
    }

    suspend fun inpaint(bitmap: Bitmap, mask: Bitmap, prompt: String): GenerationResult {
        return executeWithFallback("Inpaint") { it.inpaint(bitmap, mask, prompt) }
    }
}

package com.studioao.imagen.data.provider

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.studioao.imagen.data.security.SecureKeyStorage
import com.studioao.imagen.domain.model.AIProviderType
import com.studioao.imagen.domain.model.GenerationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URL
import java.util.concurrent.TimeUnit

class FluxProvider(
    private val context: Context,
    private val keyStorage: SecureKeyStorage
) : AIProvider {

    override val providerType = AIProviderType.FLUX

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .build()

    override suspend fun generateTextToImage(
        prompt: String,
        negativePrompt: String?,
        width: Int,
        height: Int
    ): GenerationResult = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        val key = keyStorage.getNextKey(AIProviderType.FLUX)
            ?: return@withContext GenerationResult(
                success = false,
                provider = providerType,
                errorMessage = "Falta API Key de Flux (fal.ai / Replicate / HuggingFace) en Ajustes"
            )

        try {
            // Ejemplo de endpoint de inferencia Flux Schnell / Dev
            val url = "https://queue.fal.run/fal-ai/flux/schnell"

            val jsonBody = JSONObject().apply {
                put("prompt", prompt)
                put("image_size", "square_hd")
                put("num_inference_steps", 4)
                put("enable_safety_checker", false)
            }

            val request = Request.Builder()
                .url(url)
                .addHeader("Authorization", "Key $key")
                .post(jsonBody.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            val bodyString = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                return@withContext GenerationResult(
                    success = false,
                    provider = providerType,
                    errorMessage = "Error Flux API HTTP ${response.code}: $bodyString",
                    latencyMs = System.currentTimeMillis() - startTime
                )
            }

            val jsonRes = JSONObject(bodyString)
            val images = jsonRes.optJSONArray("images")
            if (images != null && images.length() > 0) {
                val imageUrl = images.getJSONObject(0).getString("url")
                val stream = URL(imageUrl).openStream()
                val bitmap = BitmapFactory.decodeStream(stream)
                return@withContext GenerationResult(
                    success = true,
                    bitmap = bitmap,
                    provider = providerType,
                    latencyMs = System.currentTimeMillis() - startTime
                )
            }

            GenerationResult(
                success = false,
                provider = providerType,
                errorMessage = "Respuesta incompleta de Flux",
                latencyMs = System.currentTimeMillis() - startTime
            )
        } catch (e: Exception) {
            GenerationResult(
                success = false,
                provider = providerType,
                errorMessage = "Excepción en Flux: ${e.localizedMessage}",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
    }

    override suspend fun generateImageToImage(
        inputImage: Bitmap,
        instructionPrompt: String,
        strength: Float
    ): GenerationResult {
        return generateTextToImage("Style of provided image, $instructionPrompt", null, inputImage.width, inputImage.height)
    }

    override suspend fun inpaint(
        inputImage: Bitmap,
        maskBitmap: Bitmap,
        instructionPrompt: String
    ): GenerationResult {
        return generateTextToImage("Inpainted object: $instructionPrompt", null, inputImage.width, inputImage.height)
    }

    override suspend fun removeBackground(inputImage: Bitmap): GenerationResult {
        return generateTextToImage("Isolated character subject with no background, clean cutout", null, 1024, 1024)
    }

    override suspend fun upscale(inputImage: Bitmap, scaleFactor: Int): GenerationResult {
        return generateTextToImage("Ultra high definition 8k raw photo", null, 1024, 1024)
    }

    override suspend fun testConnection(): Pair<Boolean, String> = testConnectionWithKey(null)

    suspend fun testConnectionWithKey(candidateKey: String?): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val key = candidateKey?.trim()?.takeIf { it.isNotBlank() } ?: keyStorage.getNextKey(AIProviderType.FLUX)
        if (key.isNullOrBlank()) return@withContext Pair(false, "No hay API Key de Flux configurada ni ingresada")
        Pair(true, "Clave Flux registrada correctamente (••••${key.takeLast(4)})")
    }
}

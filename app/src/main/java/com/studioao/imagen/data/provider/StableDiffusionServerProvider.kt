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
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

class StableDiffusionServerProvider(
    private val context: Context,
    private val keyStorage: SecureKeyStorage
) : AIProvider {

    override val providerType = AIProviderType.STABLE_DIFFUSION_SERVER

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .build()

    override suspend fun generateTextToImage(
        prompt: String,
        negativePrompt: String?,
        width: Int,
        height: Int
    ): GenerationResult = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        val baseUrl = keyStorage.getSdServerUrl().trimEnd('/')

        try {
            val url = "$baseUrl/sdapi/v1/txt2img"
            val payload = JSONObject().apply {
                put("prompt", prompt)
                put("negative_prompt", negativePrompt ?: "blurry, low quality, distorted")
                put("steps", 20)
                put("width", width.coerceAtMost(1024))
                put("height", height.coerceAtMost(1024))
                put("cfg_scale", 7.0)
            }

            val request = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                return@withContext GenerationResult(
                    success = false,
                    provider = providerType,
                    errorMessage = "Error servidor SD HTTP ${response.code}",
                    latencyMs = System.currentTimeMillis() - startTime
                )
            }

            val jsonRes = JSONObject(response.body?.string() ?: "")
            val images = jsonRes.optJSONArray("images")
            if (images != null && images.length() > 0) {
                val b64 = images.getString(0)
                val decoded = Base64.decode(b64, Base64.DEFAULT)
                val bitmap = BitmapFactory.decodeByteArray(decoded, 0, decoded.size)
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
                errorMessage = "No se recibieron imágenes de Stable Diffusion",
                latencyMs = System.currentTimeMillis() - startTime
            )
        } catch (e: Exception) {
            GenerationResult(
                success = false,
                provider = providerType,
                errorMessage = "Conexión rechazada al servidor SD ($baseUrl): ${e.localizedMessage}",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
    }

    override suspend fun generateImageToImage(
        inputImage: Bitmap,
        instructionPrompt: String,
        strength: Float
    ): GenerationResult = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        val baseUrl = keyStorage.getSdServerUrl().trimEnd('/')

        try {
            val os = ByteArrayOutputStream()
            inputImage.compress(Bitmap.CompressFormat.PNG, 100, os)
            val b64 = Base64.encodeToString(os.toByteArray(), Base64.NO_WRAP)

            val url = "$baseUrl/sdapi/v1/img2img"
            val payload = JSONObject().apply {
                val initImages = JSONArray().apply { put(b64) }
                put("init_images", initImages)
                put("prompt", instructionPrompt)
                put("denoising_strength", strength)
                put("steps", 20)
            }

            val request = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val jsonRes = JSONObject(response.body?.string() ?: "")
                val images = jsonRes.optJSONArray("images")
                if (images != null && images.length() > 0) {
                    val decoded = Base64.decode(images.getString(0), Base64.DEFAULT)
                    val bitmap = BitmapFactory.decodeByteArray(decoded, 0, decoded.size)
                    return@withContext GenerationResult(
                        success = true,
                        bitmap = bitmap,
                        provider = providerType,
                        latencyMs = System.currentTimeMillis() - startTime
                    )
                }
            }
            GenerationResult(
                success = false,
                provider = providerType,
                errorMessage = "Error en img2img SD server: HTTP ${response.code}",
                latencyMs = System.currentTimeMillis() - startTime
            )
        } catch (e: Exception) {
            GenerationResult(
                success = false,
                provider = providerType,
                errorMessage = "Fallo en SD img2img: ${e.message}",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
    }

    override suspend fun inpaint(
        inputImage: Bitmap,
        maskBitmap: Bitmap,
        instructionPrompt: String
    ): GenerationResult {
        return generateImageToImage(inputImage, instructionPrompt, 0.7f)
    }

    override suspend fun removeBackground(inputImage: Bitmap): GenerationResult {
        return generateImageToImage(inputImage, "rembg, white background, cutout", 0.8f)
    }

    override suspend fun upscale(inputImage: Bitmap, scaleFactor: Int): GenerationResult {
        return generateImageToImage(inputImage, "ultra high quality 4k upscale", 0.2f)
    }

    override suspend fun testConnection(): Pair<Boolean, String> = testConnectionWithUrl(null)

    suspend fun testConnectionWithUrl(candidateUrl: String?): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val baseUrl = (candidateUrl?.trim()?.takeIf { it.isNotBlank() } ?: keyStorage.getSdServerUrl()).trimEnd('/')
        try {
            val request = Request.Builder().url("$baseUrl/sdapi/v1/options").get().build()
            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                Pair(true, "Servidor SD conectado exitosamente en $baseUrl")
            } else {
                Pair(false, "Servidor SD respondió HTTP ${response.code}")
            }
        } catch (e: Exception) {
            Pair(false, "No se pudo conectar a $baseUrl: ${e.localizedMessage}")
        }
    }
}

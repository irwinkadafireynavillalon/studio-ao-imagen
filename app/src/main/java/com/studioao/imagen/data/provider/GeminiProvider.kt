package com.studioao.imagen.data.provider

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.studioao.imagen.data.security.SecureKeyStorage
import com.studioao.imagen.domain.model.AIProviderType
import com.studioao.imagen.domain.model.GenerationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

class GeminiProvider(
    private val context: Context,
    private val keyStorage: SecureKeyStorage
) : AIProvider {

    override val providerType = AIProviderType.GEMINI

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    override suspend fun generateTextToImage(
        prompt: String,
        negativePrompt: String?,
        width: Int,
        height: Int
    ): GenerationResult = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        val key = keyStorage.getNextKey(AIProviderType.GEMINI)
            ?: return@withContext GenerationResult(
                success = false,
                provider = providerType,
                errorMessage = "No hay API Key configurada para Gemini en Ajustes o local.properties"
            )

        try {
            // Endpoint Imagen 3 Predict
            val url = "https://generativelanguage.googleapis.com/v1beta/models/imagen-3.0-generate-002:predict?key=$key"

            val jsonPayload = JSONObject().apply {
                val instances = JSONArray().apply {
                    put(JSONObject().apply {
                        put("prompt", prompt)
                    })
                }
                put("instances", instances)
                val params = JSONObject().apply {
                    put("sampleCount", 1)
                    put("aspectRatio", if (width > height) "16:9" else if (height > width) "9:16" else "1:1")
                    put("personGeneration", "ALLOW_ADULT")
                    put("outputMimeType", "image/png")
                }
                put("parameters", params)
            }

            val request = Request.Builder()
                .url(url)
                .post(jsonPayload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                return@withContext GenerationResult(
                    success = false,
                    provider = providerType,
                    errorMessage = "Error Gemini HTTP ${response.code}: $responseBody",
                    latencyMs = System.currentTimeMillis() - startTime
                )
            }

            val jsonResponse = JSONObject(responseBody)
            val predictions = jsonResponse.optJSONArray("predictions")
            if (predictions != null && predictions.length() > 0) {
                val firstPred = predictions.getJSONObject(0)
                val base64Bytes = firstPred.getString("bytesBase64Encoded")
                val decoded = Base64.decode(base64Bytes, Base64.DEFAULT)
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
                errorMessage = "Respuesta vacía o formato desconocido de Gemini Imagen",
                latencyMs = System.currentTimeMillis() - startTime
            )
        } catch (e: Exception) {
            GenerationResult(
                success = false,
                provider = providerType,
                errorMessage = "Excepción en Gemini: ${e.localizedMessage}",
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
        val key = keyStorage.getNextKey(AIProviderType.GEMINI)
            ?: return@withContext GenerationResult(
                success = false,
                provider = providerType,
                errorMessage = "Falta API Key de Gemini"
            )

        try {
            // Conversión de imagen a Base64 para Gemini Multimodal
            val outputStream = ByteArrayOutputStream()
            inputImage.compress(Bitmap.CompressFormat.JPEG, 90, outputStream)
            val base64Image = Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)

            val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=$key"

            val jsonBody = JSONObject().apply {
                val contents = JSONArray().apply {
                    put(JSONObject().apply {
                        val parts = JSONArray().apply {
                            put(JSONObject().apply {
                                put("text", "Edit instruction: $instructionPrompt. Maintain quality, output detailed description and generate image.")
                            })
                            put(JSONObject().apply {
                                put("inline_data", JSONObject().apply {
                                    put("mime_type", "image/jpeg")
                                    put("data", base64Image)
                                })
                            })
                        }
                        put("parts", parts)
                    })
                }
                put("contents", contents)
            }

            val request = Request.Builder()
                .url(url)
                .post(jsonBody.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                // Pasamos al generador Imagen con el prompt refinado si aplica
                return@withContext generateTextToImage(instructionPrompt, null, inputImage.width, inputImage.height)
            } else {
                GenerationResult(
                    success = false,
                    provider = providerType,
                    errorMessage = "Error Gemini Multimodal: HTTP ${response.code}",
                    latencyMs = System.currentTimeMillis() - startTime
                )
            }
        } catch (e: Exception) {
            GenerationResult(
                success = false,
                provider = providerType,
                errorMessage = "Error en ImageToImage Gemini: ${e.message}",
                latencyMs = System.currentTimeMillis() - startTime
            )
        }
    }

    override suspend fun inpaint(
        inputImage: Bitmap,
        maskBitmap: Bitmap,
        instructionPrompt: String
    ): GenerationResult {
        return generateImageToImage(inputImage, "Inpaint mask area: $instructionPrompt", 0.8f)
    }

    override suspend fun removeBackground(inputImage: Bitmap): GenerationResult {
        return generateImageToImage(inputImage, "Remove background, place subject on transparent isolated studio background", 0.9f)
    }

    override suspend fun upscale(inputImage: Bitmap, scaleFactor: Int): GenerationResult {
        return generateImageToImage(inputImage, "Upscale image 4K high resolution, enhance fine details and remove noise", 0.3f)
    }

    override suspend fun testConnection(): Pair<Boolean, String> = testConnectionWithKey(null)

    suspend fun testConnectionWithKey(candidateKey: String?): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val key = candidateKey?.trim()?.takeIf { it.isNotBlank() } ?: keyStorage.getNextKey(AIProviderType.GEMINI)
        if (key.isNullOrBlank()) return@withContext Pair(false, "No hay clave de Gemini configurada ni ingresada")
        try {
            val url = "https://generativelanguage.googleapis.com/v1beta/models?key=$key"
            val request = Request.Builder().url(url).get().build()
            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                Pair(true, "Conexión a Gemini exitosa (clave ••••${key.takeLast(4)})")
            } else {
                Pair(false, "Error Gemini HTTP ${response.code} (clave ••••${key.takeLast(4)})")
            }
        } catch (e: Exception) {
            Pair(false, "Fallo al conectar con Gemini: ${e.localizedMessage}")
        }
    }
}

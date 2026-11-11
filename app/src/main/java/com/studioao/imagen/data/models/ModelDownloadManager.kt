package com.studioao.imagen.data.models

import android.content.Context
import com.studioao.imagen.domain.model.QualityProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class LocalModelInfo(
    val id: String,
    val name: String,
    val filename: String,
    val downloadUrl: String,
    val expectedSha256: String,
    val sizeBytes: Long,
    val isDownloaded: Boolean = false,
    val downloadProgress: Float = 0f
)

class ModelDownloadManager(private val context: Context) {

    private val modelsDir = File(context.filesDir, "models").apply { mkdirs() }

    private val _currentQualityProfile = MutableStateFlow(QualityProfile.EQUILIBRADO)
    val currentQualityProfile: StateFlow<QualityProfile> = _currentQualityProfile

    private val _downloadStatus = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadStatus: StateFlow<Map<String, Float>> = _downloadStatus

    fun setQualityProfile(profile: QualityProfile) {
        _currentQualityProfile.value = profile
    }

    fun getAvailableModels(): List<LocalModelInfo> {
        return listOf(
            LocalModelInfo(
                id = "sd_turbo_onnx",
                name = "Stable Diffusion Turbo / LCM (512x512)",
                filename = "sd_turbo_quant.onnx",
                downloadUrl = "https://huggingface.co/stabilityai/sd-turbo/resolve/main/model.onnx",
                expectedSha256 = "",
                sizeBytes = 640_000_000L,
                isDownloaded = File(modelsDir, "sd_turbo_quant.onnx").exists()
            ),
            LocalModelInfo(
                id = "real_esrgan",
                name = "Real-ESRGAN Upscale (NCNN/ONNX x2/x4)",
                filename = "realesrgan_x4.bin",
                downloadUrl = "https://huggingface.co/xinntao/Real-ESRGAN/resolve/main/realesrgan-x4plus.bin",
                expectedSha256 = "",
                sizeBytes = 65_000_000L,
                isDownloaded = File(modelsDir, "realesrgan_x4.bin").exists()
            ),
            LocalModelInfo(
                id = "lama_inpaint",
                name = "LaMa Inpainting / Retoque de Objetos",
                filename = "lama_fp16.tflite",
                downloadUrl = "https://huggingface.co/smartcomputer/lama-cleaner/resolve/main/lama.tflite",
                expectedSha256 = "",
                sizeBytes = 190_000_000L,
                isDownloaded = File(modelsDir, "lama_fp16.tflite").exists()
            )
        )
    }

    suspend fun downloadModel(modelInfo: LocalModelInfo, onProgress: (Float) -> Unit): Boolean = withContext(Dispatchers.IO) {
        val destFile = File(modelsDir, modelInfo.filename)
        val tempFile = File(modelsDir, "${modelInfo.filename}.part")

        try {
            val url = URL(modelInfo.downloadUrl)
            val connection = url.openConnection() as HttpURLConnection
            connection.connectTimeout = 15000
            connection.readTimeout = 30000

            var downloadedBytes: Long = 0
            if (tempFile.exists()) {
                downloadedBytes = tempFile.length()
                connection.setRequestProperty("Range", "bytes=$downloadedBytes-")
            }

            connection.connect()
            val totalBytes = connection.contentLengthLong + downloadedBytes
            val input = connection.inputStream
            val output = FileOutputStream(tempFile, downloadedBytes > 0)

            val buffer = ByteArray(8192)
            var bytesRead: Int
            while (input.read(buffer).also { bytesRead = it } != -1) {
                output.write(buffer, 0, bytesRead)
                downloadedBytes += bytesRead
                val progress = if (totalBytes > 0) downloadedBytes.toFloat() / totalBytes else 0.5f
                onProgress(progress)
            }

            output.flush()
            output.close()
            input.close()

            tempFile.renameTo(destFile)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun deleteModel(modelInfo: LocalModelInfo): Boolean {
        val file = File(modelsDir, modelInfo.filename)
        return if (file.exists()) file.delete() else true
    }
}

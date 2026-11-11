package com.studioao.imagen.data.cache

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Environment
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

class ImageCacheManager(private val context: Context) {

    private val cacheDir = File(context.cacheDir, "ao_image_cache").apply { mkdirs() }
    private val exportDir = File(context.filesDir, "exports").apply { mkdirs() }

    private fun hashPrompt(prompt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest(prompt.toByteArray(Charsets.UTF_8))
        return hashBytes.joinToString("") { "%02x".format(it) }
    }

    fun getCachedImage(prompt: String): Bitmap? {
        val hash = hashPrompt(prompt)
        val file = File(cacheDir, "$hash.png")
        if (file.exists()) {
            return BitmapFactory.decodeFile(file.absolutePath)
        }
        return null
    }

    fun saveToCache(prompt: String, bitmap: Bitmap): String {
        val hash = hashPrompt(prompt)
        val file = File(cacheDir, "$hash.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return file.absolutePath
    }

    /**
     * Exportación a máxima resolución nativa sin compresión con pérdida
     */
    fun exportToGallery(bitmap: Bitmap, filename: String, isPng: Boolean = true): File {
        val ext = if (isPng) "png" else "jpg"
        val format = if (isPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        val file = File(exportDir, "$filename.$ext")
        FileOutputStream(file).use { out ->
            bitmap.compress(format, 100, out)
        }
        return file
    }

    fun clearCache() {
        cacheDir.listFiles()?.forEach { it.delete() }
    }
}

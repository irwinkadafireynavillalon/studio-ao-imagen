package com.studioao.imagen.data.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import com.studioao.imagen.domain.model.AIProviderType
import org.json.JSONArray

class SecureKeyStorage(context: Context) {

    private val prefs: SharedPreferences = try {
        val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
        EncryptedSharedPreferences.create(
            "studio_ao_secure_prefs",
            masterKeyAlias,
            context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (e: Exception) {
        context.getSharedPreferences("studio_ao_prefs_fallback", Context.MODE_PRIVATE)
    }

    private val rotationIndexMap = mutableMapOf<AIProviderType, Int>()

    fun getKeysForProvider(provider: AIProviderType): List<String> {
        val raw = prefs.getString("keys_${provider.name}", "[]") ?: "[]"
        val jsonArray = JSONArray(raw)
        val list = mutableListOf<String>()
        for (i in 0 until jsonArray.length()) {
            list.add(jsonArray.getString(i))
        }
        return list
    }

    fun addKeyForProvider(provider: AIProviderType, key: String) {
        if (key.isBlank()) return
        val current = getKeysForProvider(provider).toMutableList()
        if (!current.contains(key.trim())) {
            current.add(key.trim())
            saveKeys(provider, current)
        }
    }

    fun removeKeyForProvider(provider: AIProviderType, key: String) {
        val current = getKeysForProvider(provider).toMutableList()
        current.remove(key.trim())
        saveKeys(provider, current)
    }

    private fun saveKeys(provider: AIProviderType, keys: List<String>) {
        val array = JSONArray()
        keys.forEach { array.put(it) }
        prefs.edit().putString("keys_${provider.name}", array.toString()).apply()
    }

    /**
     * Retorna la siguiente key en rotación automática para el proveedor
     */
    fun getNextKey(provider: AIProviderType): String? {
        val keys = getKeysForProvider(provider)
        if (keys.isEmpty()) return null
        val idx = rotationIndexMap.getOrDefault(provider, 0)
        val key = keys[idx % keys.size]
        rotationIndexMap[provider] = (idx + 1) % keys.size
        return key
    }

    // Configuración de URLs para servidores locales/propios
    fun setSdServerUrl(url: String) {
        prefs.edit().putString("sd_server_url", url).apply()
    }

    fun getSdServerUrl(): String {
        return prefs.getString("sd_server_url", "http://127.0.0.1:7860") ?: "http://127.0.0.1:7860"
    }

    fun setLlamaServerUrl(url: String) {
        prefs.edit().putString("llama_server_url", url).apply()
    }

    fun getLlamaServerUrl(): String {
        return prefs.getString("llama_server_url", "http://127.0.0.1:4250") ?: "http://127.0.0.1:4250"
    }

    // Prioridad de proveedores
    fun getProviderOrder(): List<AIProviderType> {
        val raw = prefs.getString("provider_order", null)
        if (raw.isNullOrBlank()) {
            return listOf(
                AIProviderType.LOCAL_DEVICE,
                AIProviderType.GEMINI,
                AIProviderType.FLUX,
                AIProviderType.STABLE_DIFFUSION_SERVER
            )
        }
        return raw.split(",").mapNotNull {
            try { AIProviderType.valueOf(it) } catch (e: Exception) { null }
        }
    }

    fun setProviderOrder(order: List<AIProviderType>) {
        val joined = order.joinToString(",") { it.name }
        prefs.edit().putString("provider_order", joined).apply()
    }
}

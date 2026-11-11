package com.studioao.imagen.data.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import com.studioao.imagen.BuildConfig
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

    /**
     * Retorna las claves guardadas específicamente en Ajustes (EncryptedSharedPreferences)
     */
    fun getKeysForProvider(provider: AIProviderType): List<String> {
        val raw = prefs.getString("keys_${provider.name}", "[]") ?: "[]"
        val jsonArray = JSONArray(raw)
        val list = mutableListOf<String>()
        for (i in 0 until jsonArray.length()) {
            list.add(jsonArray.getString(i))
        }
        return list
    }

    /**
     * Agrega una nueva clave para el proveedor (permite múltiples keys en rotación)
     */
    fun addKeyForProvider(provider: AIProviderType, key: String) {
        val trimmed = key.trim()
        if (trimmed.isBlank()) return
        val current = getKeysForProvider(provider).toMutableList()
        if (!current.contains(trimmed)) {
            current.add(trimmed)
            saveKeys(provider, current)
        }
    }

    /**
     * Elimina una clave específica
     */
    fun removeKeyForProvider(provider: AIProviderType, key: String) {
        val current = getKeysForProvider(provider).toMutableList()
        current.remove(key.trim())
        saveKeys(provider, current)
    }

    /**
     * Borra todas las claves guardadas en Ajustes para el proveedor
     */
    fun clearKeysForProvider(provider: AIProviderType) {
        prefs.edit().remove("keys_${provider.name}").apply()
        rotationIndexMap.remove(provider)
    }

    private fun saveKeys(provider: AIProviderType, keys: List<String>) {
        val array = JSONArray()
        keys.forEach { array.put(it) }
        prefs.edit().putString("keys_${provider.name}", array.toString()).apply()
    }

    /**
     * Prioridad de claves:
     * 1. Ajustes (EncryptedSharedPreferences)
     * 2. local.properties (BuildConfig)
     * 3. Variable de entorno
     */
    fun getActiveKeys(provider: AIProviderType): List<String> {
        // Prioridad 1: Claves configuradas por el usuario en Ajustes
        val userKeys = getKeysForProvider(provider)
        if (userKeys.isNotEmpty()) {
            return userKeys
        }

        // Prioridad 2: local.properties compilado en BuildConfig
        if (provider == AIProviderType.GEMINI) {
            val buildKey = BuildConfig.GEMINI_API_KEY
            if (buildKey.isNotBlank()) {
                return listOf(buildKey.trim())
            }

            // Prioridad 3: Variable de entorno del sistema
            val envKey = System.getenv("GEMINI_API_KEY")
            if (!envKey.isNullOrBlank()) {
                return listOf(envKey.trim())
            }
        } else if (provider == AIProviderType.FLUX) {
            val envKey = System.getenv("FLUX_API_KEY")
            if (!envKey.isNullOrBlank()) {
                return listOf(envKey.trim())
            }
        }

        return emptyList()
    }

    /**
     * Verifica si hay alguna clave activa (en Ajustes, local.properties o entorno)
     */
    fun hasAnyKey(provider: AIProviderType): Boolean {
        return getActiveKeys(provider).isNotEmpty()
    }

    /**
     * Origen de la clave activa para mostrar en la interfaz de Ajustes
     */
    fun getKeySourceDescription(provider: AIProviderType): String {
        val userKeys = getKeysForProvider(provider)
        if (userKeys.isNotEmpty()) {
            return "Ajustes cifrados (${userKeys.size} en rotación)"
        }
        if (provider == AIProviderType.GEMINI) {
            if (BuildConfig.GEMINI_API_KEY.isNotBlank()) {
                return "local.properties (••••${BuildConfig.GEMINI_API_KEY.takeLast(4)})"
            }
            if (!System.getenv("GEMINI_API_KEY").isNullOrBlank()) {
                return "Variable de entorno GEMINI_API_KEY"
            }
        } else if (provider == AIProviderType.FLUX) {
            if (!System.getenv("FLUX_API_KEY").isNullOrBlank()) {
                return "Variable de entorno FLUX_API_KEY"
            }
        }
        return "Sin clave configurada"
    }

    /**
     * Retorna la siguiente key en rotación automática para el proveedor
     */
    fun getNextKey(provider: AIProviderType): String? {
        val keys = getActiveKeys(provider)
        if (keys.isEmpty()) return null
        val idx = rotationIndexMap.getOrDefault(provider, 0)
        val key = keys[idx % keys.size]
        rotationIndexMap[provider] = (idx + 1) % keys.size
        return key
    }

    /**
     * Muestra solo los últimos 4 caracteres de la clave guardada
     */
    fun maskKey(key: String): String {
        val clean = key.trim()
        return if (clean.length <= 4) {
            "••••"
        } else {
            "••••••••" + clean.takeLast(4)
        }
    }

    // Configuración de URLs para servidores locales/propios
    fun setSdServerUrl(url: String) {
        val trimmed = url.trim()
        if (trimmed.isNotBlank()) {
            prefs.edit().putString("sd_server_url", trimmed).apply()
        }
    }

    fun resetSdServerUrl() {
        prefs.edit().remove("sd_server_url").apply()
    }

    fun getSdServerUrl(): String {
        return prefs.getString("sd_server_url", "http://127.0.0.1:7860") ?: "http://127.0.0.1:7860"
    }

    fun setLlamaServerUrl(url: String) {
        val trimmed = url.trim()
        if (trimmed.isNotBlank()) {
            prefs.edit().putString("llama_server_url", trimmed).apply()
        }
    }

    fun resetLlamaServerUrl() {
        prefs.edit().remove("llama_server_url").apply()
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

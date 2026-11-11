package com.studioao.imagen.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studioao.imagen.data.models.LocalModelInfo
import com.studioao.imagen.data.models.ModelDownloadManager
import com.studioao.imagen.data.provider.MultiProviderManager
import com.studioao.imagen.data.security.SecureKeyStorage
import com.studioao.imagen.domain.model.AIProviderType
import com.studioao.imagen.domain.model.QualityProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SettingsUiState(
    val providerOrder: List<AIProviderType> = emptyList(),
    val geminiKeys: List<String> = emptyList(),
    val geminiKeySource: String = "",
    val fluxKeys: List<String> = emptyList(),
    val fluxKeySource: String = "",
    val sdServerUrl: String = "",
    val llamaServerUrl: String = "",
    val qualityProfile: QualityProfile = QualityProfile.EQUILIBRADO,
    val availableModels: List<LocalModelInfo> = emptyList(),
    val connectionStatus: Map<String, Pair<Boolean, String>> = emptyMap(),
    val isTesting: Map<String, Boolean> = emptyMap()
)

class SettingsViewModel(
    val keyStorage: SecureKeyStorage,
    private val providerManager: MultiProviderManager,
    private val modelManager: ModelDownloadManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadSettings()
    }

    fun loadSettings() {
        _uiState.value = _uiState.value.copy(
            providerOrder = keyStorage.getProviderOrder(),
            geminiKeys = keyStorage.getKeysForProvider(AIProviderType.GEMINI),
            geminiKeySource = keyStorage.getKeySourceDescription(AIProviderType.GEMINI),
            fluxKeys = keyStorage.getKeysForProvider(AIProviderType.FLUX),
            fluxKeySource = keyStorage.getKeySourceDescription(AIProviderType.FLUX),
            sdServerUrl = keyStorage.getSdServerUrl(),
            llamaServerUrl = keyStorage.getLlamaServerUrl(),
            qualityProfile = modelManager.currentQualityProfile.value,
            availableModels = modelManager.getAvailableModels()
        )
    }

    fun addApiKey(provider: AIProviderType, key: String) {
        if (key.isNotBlank()) {
            keyStorage.addKeyForProvider(provider, key.trim())
            loadSettings()
        }
    }

    fun removeApiKey(provider: AIProviderType, key: String) {
        keyStorage.removeKeyForProvider(provider, key)
        loadSettings()
    }

    fun clearApiKeys(provider: AIProviderType) {
        keyStorage.clearKeysForProvider(provider)
        loadSettings()
    }

    fun maskKey(key: String): String {
        return keyStorage.maskKey(key)
    }

    fun updateSdServerUrl(url: String) {
        keyStorage.setSdServerUrl(url)
        loadSettings()
    }

    fun resetSdServerUrl() {
        keyStorage.resetSdServerUrl()
        loadSettings()
    }

    fun updateLlamaServerUrl(url: String) {
        keyStorage.setLlamaServerUrl(url)
        loadSettings()
    }

    fun resetLlamaServerUrl() {
        keyStorage.resetLlamaServerUrl()
        loadSettings()
    }

    fun setQualityProfile(profile: QualityProfile) {
        modelManager.setQualityProfile(profile)
        _uiState.value = _uiState.value.copy(qualityProfile = profile)
    }

    fun testGemini(candidateKey: String? = null) {
        viewModelScope.launch {
            setTestingFlag("GEMINI", true)
            val result = providerManager.testGemini(candidateKey)
            setStatus("GEMINI", result)
            setTestingFlag("GEMINI", false)
        }
    }

    fun testFlux(candidateKey: String? = null) {
        viewModelScope.launch {
            setTestingFlag("FLUX", true)
            val result = providerManager.testFlux(candidateKey)
            setStatus("FLUX", result)
            setTestingFlag("FLUX", false)
        }
    }

    fun testSdServer(candidateUrl: String? = null) {
        viewModelScope.launch {
            setTestingFlag("SD", true)
            val result = providerManager.testSd(candidateUrl)
            setStatus("SD", result)
            setTestingFlag("SD", false)
        }
    }

    fun testLlamaServer(candidateUrl: String? = null) {
        viewModelScope.launch {
            setTestingFlag("LLAMA", true)
            val result = providerManager.testLlama(candidateUrl)
            setStatus("LLAMA", result)
            setTestingFlag("LLAMA", false)
        }
    }

    private fun setTestingFlag(key: String, testing: Boolean) {
        val updated = _uiState.value.isTesting.toMutableMap()
        updated[key] = testing
        _uiState.value = _uiState.value.copy(isTesting = updated)
    }

    private fun setStatus(key: String, status: Pair<Boolean, String>) {
        val updated = _uiState.value.connectionStatus.toMutableMap()
        updated[key] = status
        _uiState.value = _uiState.value.copy(connectionStatus = updated)
    }

    fun downloadModel(model: LocalModelInfo) {
        viewModelScope.launch {
            modelManager.downloadModel(model) { progress -> }
            _uiState.value = _uiState.value.copy(availableModels = modelManager.getAvailableModels())
        }
    }

    fun deleteModel(model: LocalModelInfo) {
        modelManager.deleteModel(model)
        _uiState.value = _uiState.value.copy(availableModels = modelManager.getAvailableModels())
    }
}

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
    val fluxKeys: List<String> = emptyList(),
    val sdServerUrl: String = "",
    val llamaServerUrl: String = "",
    val qualityProfile: QualityProfile = QualityProfile.EQUILIBRADO,
    val availableModels: List<LocalModelInfo> = emptyList(),
    val connectionStatus: Map<AIProviderType, Pair<Boolean, String>> = emptyMap(),
    val isTestingConnection: Boolean = false
)

class SettingsViewModel(
    private val keyStorage: SecureKeyStorage,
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
            fluxKeys = keyStorage.getKeysForProvider(AIProviderType.FLUX),
            sdServerUrl = keyStorage.getSdServerUrl(),
            llamaServerUrl = keyStorage.getLlamaServerUrl(),
            qualityProfile = modelManager.currentQualityProfile.value,
            availableModels = modelManager.getAvailableModels()
        )
    }

    fun addApiKey(provider: AIProviderType, key: String) {
        keyStorage.addKeyForProvider(provider, key)
        loadSettings()
    }

    fun removeApiKey(provider: AIProviderType, key: String) {
        keyStorage.removeKeyForProvider(provider, key)
        loadSettings()
    }

    fun updateSdServerUrl(url: String) {
        keyStorage.setSdServerUrl(url)
        loadSettings()
    }

    fun updateLlamaServerUrl(url: String) {
        keyStorage.setLlamaServerUrl(url)
        loadSettings()
    }

    fun setQualityProfile(profile: QualityProfile) {
        modelManager.setQualityProfile(profile)
        _uiState.value = _uiState.value.copy(qualityProfile = profile)
    }

    fun testConnection(providerType: AIProviderType) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isTestingConnection = true)
            val provider = providerManager.getProvider(providerType)
            val result = provider?.testConnection() ?: Pair(false, "Proveedor no inicializado")
            val updated = _uiState.value.connectionStatus.toMutableMap()
            updated[providerType] = result
            _uiState.value = _uiState.value.copy(connectionStatus = updated, isTestingConnection = false)
        }
    }

    fun downloadModel(model: LocalModelInfo) {
        viewModelScope.launch {
            modelManager.downloadModel(model) { progress ->
                // Actualizar progreso
            }
            _uiState.value = _uiState.value.copy(availableModels = modelManager.getAvailableModels())
        }
    }

    fun deleteModel(model: LocalModelInfo) {
        modelManager.deleteModel(model)
        _uiState.value = _uiState.value.copy(availableModels = modelManager.getAvailableModels())
    }
}

package com.studioao.imagen.ui.chat

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studioao.imagen.data.repository.ChatRepository
import com.studioao.imagen.data.repository.ImageRepository
import com.studioao.imagen.data.security.SecureKeyStorage
import com.studioao.imagen.domain.model.AIProviderType
import com.studioao.imagen.domain.model.ChatMessage
import com.studioao.imagen.domain.model.MessageType
import com.studioao.imagen.domain.model.Sender
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val inputText: String = "",
    val attachedBitmap: Bitmap? = null,
    val isGenerating: Boolean = false,
    val progressMessage: String = "",
    val selectedImageMessage: ChatMessage? = null,
    val hasGeminiKey: Boolean = true
)

class ChatViewModel(
    private val chatRepository: ChatRepository,
    private val imageRepository: ImageRepository,
    private val keyStorage: SecureKeyStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private var currentJob: Job? = null

    init {
        checkKeyStatus()
        viewModelScope.launch {
            chatRepository.getChatHistory().collect { msgs ->
                _uiState.value = _uiState.value.copy(messages = msgs)
            }
        }
    }

    fun checkKeyStatus() {
        val hasKey = keyStorage.hasAnyKey(AIProviderType.GEMINI)
        _uiState.value = _uiState.value.copy(hasGeminiKey = hasKey)
    }

    fun onInputTextChanged(text: String) {
        _uiState.value = _uiState.value.copy(inputText = text)
    }

    fun onBitmapAttached(bitmap: Bitmap?) {
        _uiState.value = _uiState.value.copy(attachedBitmap = bitmap)
    }

    fun sendMessage() {
        val text = _uiState.value.inputText.trim()
        val attached = _uiState.value.attachedBitmap
        if (text.isEmpty() && attached == null) return

        checkKeyStatus()

        val userMsg = ChatMessage(
            sender = Sender.USER,
            type = if (attached != null) MessageType.IMAGE_EDIT else MessageType.TEXT,
            text = text,
            timestamp = System.currentTimeMillis()
        )

        viewModelScope.launch {
            chatRepository.saveMessage(userMsg)
            _uiState.value = _uiState.value.copy(inputText = "", isGenerating = true, progressMessage = "Procesando con IA...")

            currentJob = launch {
                if (attached != null) {
                    val result = imageRepository.editImage(attached, text.ifEmpty { "Mejora y estiliza esta imagen" })
                    if (result.success && result.bitmap != null) {
                        chatRepository.saveMessage(
                            ChatMessage(
                                sender = Sender.AI,
                                type = MessageType.IMAGE_RESULT,
                                text = "Edición completada con éxito.",
                                imageUri = result.imagePath,
                                prompt = text,
                                providerUsed = result.provider.displayName
                            )
                        )
                    } else {
                        val errMsg = result.errorMessage ?: "Fallo al procesar imagen"
                        chatRepository.saveMessage(
                            ChatMessage(
                                sender = Sender.AI,
                                type = MessageType.ERROR,
                                text = if (!keyStorage.hasAnyKey(AIProviderType.GEMINI)) {
                                    "Aviso: No se ha configurado la API key de Gemini. Pulsa el botón de Ajustes arriba para ingresarla."
                                } else {
                                    "Error: $errMsg"
                                },
                                providerUsed = result.provider.displayName
                            )
                        )
                    }
                } else {
                    val result = imageRepository.generateImage(text)
                    if (result.success && result.bitmap != null) {
                        chatRepository.saveMessage(
                            ChatMessage(
                                sender = Sender.AI,
                                type = MessageType.IMAGE_RESULT,
                                text = "Generada con ${result.provider.displayName}",
                                imageUri = result.imagePath,
                                prompt = text,
                                providerUsed = result.provider.displayName
                            )
                        )
                    } else {
                        val errMsg = result.errorMessage ?: "Fallo desconocido"
                        chatRepository.saveMessage(
                            ChatMessage(
                                sender = Sender.AI,
                                type = MessageType.ERROR,
                                text = if (!keyStorage.hasAnyKey(AIProviderType.GEMINI)) {
                                    "Aviso: No hay API key de Gemini configurada. Ve a la pestaña Ajustes para configurarla sin recompilar."
                                } else {
                                    "No se pudo generar: $errMsg"
                                },
                                providerUsed = result.provider.displayName
                            )
                        )
                    }
                }
                _uiState.value = _uiState.value.copy(isGenerating = false, attachedBitmap = null)
            }
        }
    }

    fun cancelGeneration() {
        currentJob?.cancel()
        _uiState.value = _uiState.value.copy(isGenerating = false)
    }

    // Chips de acciones rápidas
    fun applyQuickChip(action: String) {
        when (action) {
            "Crear" -> _uiState.value = _uiState.value.copy(inputText = "Crea un retrato cinematográfico de ")
            "Editar" -> _uiState.value = _uiState.value.copy(inputText = "Cambia el color de ")
            "Vestuario" -> _uiState.value = _uiState.value.copy(inputText = "Ponle un traje elegante de noche y accesorios dorados ")
            "Mejorar calidad" -> {
                val attached = _uiState.value.attachedBitmap
                if (attached != null) {
                    _uiState.value = _uiState.value.copy(inputText = "Mejora la calidad al máximo, aumenta resolución y elimina ruido")
                    sendMessage()
                } else {
                    _uiState.value = _uiState.value.copy(inputText = "Mejora calidad y super-resolución de ")
                }
            }
            "Quitar fondo" -> {
                val attached = _uiState.value.attachedBitmap
                if (attached != null) {
                    _uiState.value = _uiState.value.copy(inputText = "Quita el fondo y deja el sujeto completamente aislado")
                    sendMessage()
                } else {
                    _uiState.value = _uiState.value.copy(inputText = "Quita el fondo de ")
                }
            }
        }
    }

    fun openImageMenu(msg: ChatMessage) {
        _uiState.value = _uiState.value.copy(selectedImageMessage = msg)
    }

    fun closeImageMenu() {
        _uiState.value = _uiState.value.copy(selectedImageMessage = null)
    }
}

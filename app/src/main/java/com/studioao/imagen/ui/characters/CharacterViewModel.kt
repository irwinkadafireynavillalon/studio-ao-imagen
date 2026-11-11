package com.studioao.imagen.ui.characters

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studioao.imagen.data.repository.CharacterRepository
import com.studioao.imagen.domain.model.CharacterItem
import com.studioao.imagen.domain.model.CharacterPreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CharacterUiState(
    val characters: List<CharacterItem> = emptyList(),
    val selectedCharacter: CharacterItem? = null,
    val presets: List<CharacterPreset> = emptyList()
)

class CharacterViewModel(
    private val characterRepository: CharacterRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CharacterUiState())
    val uiState: StateFlow<CharacterUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            characterRepository.getAllCharacters().collect { list ->
                _uiState.value = _uiState.value.copy(characters = list)
                if (_uiState.value.selectedCharacter == null && list.isNotEmpty()) {
                    selectCharacter(list.first())
                }
            }
        }
    }

    fun selectCharacter(character: CharacterItem) {
        _uiState.value = _uiState.value.copy(selectedCharacter = character)
        viewModelScope.launch {
            characterRepository.getPresetsForCharacter(character.id).collect { presets ->
                _uiState.value = _uiState.value.copy(presets = presets)
            }
        }
    }

    fun addCharacter(name: String, basePrompt: String, avatarPath: String? = null) {
        viewModelScope.launch {
            val item = CharacterItem(name = name, basePrompt = basePrompt, avatarPath = avatarPath)
            characterRepository.saveCharacter(item)
            selectCharacter(item)
        }
    }

    fun addPreset(name: String, fullPrompt: String) {
        val current = _uiState.value.selectedCharacter ?: return
        viewModelScope.launch {
            val preset = CharacterPreset(characterId = current.id, name = name, fullPrompt = fullPrompt)
            characterRepository.savePreset(preset)
        }
    }
}

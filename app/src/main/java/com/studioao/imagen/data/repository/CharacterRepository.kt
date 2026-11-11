package com.studioao.imagen.data.repository

import com.studioao.imagen.data.local.CharacterDao
import com.studioao.imagen.data.local.CharacterEntity
import com.studioao.imagen.data.local.CharacterPresetEntity
import com.studioao.imagen.domain.model.CharacterItem
import com.studioao.imagen.domain.model.CharacterPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CharacterRepository(private val characterDao: CharacterDao) {

    fun getAllCharacters(): Flow<List<CharacterItem>> {
        return characterDao.getAllCharacters().map { entities ->
            entities.map {
                CharacterItem(
                    id = it.id,
                    name = it.name,
                    basePrompt = it.basePrompt,
                    avatarPath = it.avatarPath
                )
            }
        }
    }

    suspend fun saveCharacter(character: CharacterItem) {
        characterDao.insertCharacter(
            CharacterEntity(
                id = character.id,
                name = character.name,
                basePrompt = character.basePrompt,
                avatarPath = character.avatarPath
            )
        )
    }

    fun getPresetsForCharacter(characterId: String): Flow<List<CharacterPreset>> {
        return characterDao.getPresetsForCharacter(characterId).map { entities ->
            entities.map {
                CharacterPreset(
                    id = it.id,
                    characterId = it.characterId,
                    name = it.name,
                    fullPrompt = it.fullPrompt,
                    previewPath = it.previewPath
                )
            }
        }
    }

    suspend fun savePreset(preset: CharacterPreset) {
        characterDao.insertPreset(
            CharacterPresetEntity(
                id = preset.id,
                characterId = preset.characterId,
                name = preset.name,
                fullPrompt = preset.fullPrompt,
                previewPath = preset.previewPath
            )
        )
    }
}

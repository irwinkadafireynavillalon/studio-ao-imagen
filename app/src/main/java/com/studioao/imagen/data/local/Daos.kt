package com.studioao.imagen.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun getAllMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity)

    @Delete
    suspend fun deleteMessage(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages")
    suspend fun clearHistory()
}

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun getAllProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :projectId")
    suspend fun getProjectById(projectId: String): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: ProjectEntity)

    @Update
    suspend fun updateProject(project: ProjectEntity)

    @Delete
    suspend fun deleteProject(project: ProjectEntity)

    @Query("SELECT * FROM canvas_layers WHERE projectId = :projectId ORDER BY zIndex ASC")
    fun getLayersForProject(projectId: String): Flow<List<CanvasLayerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLayers(layers: List<CanvasLayerEntity>)

    @Query("DELETE FROM canvas_layers WHERE projectId = :projectId")
    suspend fun deleteLayersForProject(projectId: String)
}

@Dao
interface CharacterDao {
    @Query("SELECT * FROM characters ORDER BY name ASC")
    fun getAllCharacters(): Flow<List<CharacterEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCharacter(character: CharacterEntity)

    @Delete
    suspend fun deleteCharacter(character: CharacterEntity)

    @Query("SELECT * FROM character_presets WHERE characterId = :characterId")
    fun getPresetsForCharacter(characterId: String): Flow<List<CharacterPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreset(preset: CharacterPresetEntity)

    @Delete
    suspend fun deletePreset(preset: CharacterPresetEntity)
}

@Dao
interface QueueDao {
    @Query("SELECT * FROM generation_queue WHERE status = 'PENDING' ORDER BY priority DESC, createdAt ASC")
    suspend fun getPendingTasks(): List<GenerationQueueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueueTask(task: GenerationQueueEntity)

    @Update
    suspend fun updateTask(task: GenerationQueueEntity)

    @Query("DELETE FROM generation_queue WHERE id = :taskId")
    suspend fun removeTask(taskId: String)
}

package com.studioao.imagen.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val sender: String,
    val messageType: String,
    val text: String,
    val imageUri: String?,
    val prompt: String,
    val providerUsed: String,
    val timestamp: Long
)

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val thumbnailPath: String?,
    val width: Int,
    val height: Int,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "canvas_layers")
data class CanvasLayerEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val name: String,
    val zIndex: Int,
    val x: Float,
    val y: Float,
    val scale: Float,
    val rotation: Float,
    val opacity: Float,
    val isVisible: Boolean,
    val isLocked: Boolean,
    val imagePath: String?
)

@Entity(tableName = "characters")
data class CharacterEntity(
    @PrimaryKey val id: String,
    val name: String,
    val basePrompt: String,
    val avatarPath: String?
)

@Entity(tableName = "character_presets")
data class CharacterPresetEntity(
    @PrimaryKey val id: String,
    val characterId: String,
    val name: String,
    val fullPrompt: String,
    val previewPath: String?
)

@Entity(tableName = "generation_queue")
data class GenerationQueueEntity(
    @PrimaryKey val id: String,
    val prompt: String,
    val actionType: String,
    val inputImagePath: String?,
    val status: String, // PENDING, PROCESSING, COMPLETED, FAILED
    val priority: Int,
    val retryCount: Int,
    val createdAt: Long
)

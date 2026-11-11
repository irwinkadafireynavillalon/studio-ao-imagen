package com.studioao.imagen.data.repository

import com.studioao.imagen.data.local.ChatDao
import com.studioao.imagen.data.local.ChatMessageEntity
import com.studioao.imagen.domain.model.ChatMessage
import com.studioao.imagen.domain.model.MessageType
import com.studioao.imagen.domain.model.Sender
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ChatRepository(private val chatDao: ChatDao) {

    fun getChatHistory(): Flow<List<ChatMessage>> {
        return chatDao.getAllMessages().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    suspend fun saveMessage(message: ChatMessage) {
        chatDao.insertMessage(message.toEntity())
    }

    suspend fun clearHistory() {
        chatDao.clearHistory()
    }

    private fun ChatMessageEntity.toDomain(): ChatMessage {
        return ChatMessage(
            id = id,
            sender = try { Sender.valueOf(sender) } catch (e: Exception) { Sender.USER },
            type = try { MessageType.valueOf(messageType) } catch (e: Exception) { MessageType.TEXT },
            text = text,
            imageUri = imageUri,
            prompt = prompt,
            providerUsed = providerUsed,
            timestamp = timestamp
        )
    }

    private fun ChatMessage.toEntity(): ChatMessageEntity {
        return ChatMessageEntity(
            id = id,
            sender = sender.name,
            messageType = type.name,
            text = text,
            imageUri = imageUri,
            prompt = prompt,
            providerUsed = providerUsed,
            timestamp = timestamp
        )
    }
}

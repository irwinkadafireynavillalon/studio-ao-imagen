package com.studioao.imagen

import android.app.Application
import com.studioao.imagen.data.cache.ImageCacheManager
import com.studioao.imagen.data.local.AppDatabase
import com.studioao.imagen.data.models.ModelDownloadManager
import com.studioao.imagen.data.provider.MultiProviderManager
import com.studioao.imagen.data.repository.CharacterRepository
import com.studioao.imagen.data.repository.ChatRepository
import com.studioao.imagen.data.repository.ImageRepository
import com.studioao.imagen.data.repository.ProjectRepository
import com.studioao.imagen.data.security.SecureKeyStorage
import com.studioao.imagen.domain.model.AIProviderType

class StudioAoImagenApp : Application() {

    lateinit var database: AppDatabase
        private set
    lateinit var keyStorage: SecureKeyStorage
        private set
    lateinit var cacheManager: ImageCacheManager
        private set
    lateinit var providerManager: MultiProviderManager
        private set
    lateinit var modelDownloadManager: ModelDownloadManager
        private set

    lateinit var imageRepository: ImageRepository
        private set
    lateinit var chatRepository: ChatRepository
        private set
    lateinit var projectRepository: ProjectRepository
        private set
    lateinit var characterRepository: CharacterRepository
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this

        database = AppDatabase.getInstance(this)
        keyStorage = SecureKeyStorage(this)
        cacheManager = ImageCacheManager(this)
        providerManager = MultiProviderManager(this, keyStorage)
        modelDownloadManager = ModelDownloadManager(this)

        imageRepository = ImageRepository(this, providerManager, cacheManager)
        chatRepository = ChatRepository(database.chatDao())
        projectRepository = ProjectRepository(database.projectDao())
        characterRepository = CharacterRepository(database.characterDao())

        // Inyectar API key inicial desde BuildConfig o entorno si no se ha configurado
        val envKey = System.getenv("GEMINI_API_KEY")
        if (!envKey.isNullOrBlank() && keyStorage.getKeysForProvider(AIProviderType.GEMINI).isEmpty()) {
            keyStorage.addKeyForProvider(AIProviderType.GEMINI, envKey)
        }
    }

    companion object {
        lateinit var instance: StudioAoImagenApp
            private set
    }
}
